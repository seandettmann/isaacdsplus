#pragma once
// Atlas edits at most two character files and one native save. Keep exact
// before/after images until every replacement is durable. Never infer intent
// from an orphan stage or a .bak left by an unrelated game save.
#if defined(__linux__) || defined(__APPLE__)
#include <fcntl.h>
#include <sys/stat.h>
#include <unistd.h>
#include <cerrno>
#include <cstdio>
#include <utility>
#include <cstdint>
#include <string>
#include <vector>

namespace ds_group {
using std::string;
constexpr size_t limit = 16 * 1024 * 1024;
struct Entry {
    string name, before, after;
    bool existed;
};
inline bool valid(const string& name) {
    for (auto n : {"isaac_save.sol","isaac_og_save.sol","isaac_eternal_save.sol",
                   "thegone_og.txt","thegone_wotl.txt","thegone_eternal.txt",
                   "bumba_wotl.txt","bumba_eternal.txt"})
        if (name==n) return true;
    return false;
}
inline bool syncFile(const string& path) {
    int fd=open(path.c_str(),O_RDONLY|O_NOFOLLOW);
    if(fd<0) return false;
    bool ok=fsync(fd)==0;
    close(fd);
    return ok;
}
inline bool syncDir(const string& dir) {
    int fd=open(dir.c_str(),O_RDONLY|O_DIRECTORY);
    if(fd<0) return false;
    bool ok=fsync(fd)==0;
    close(fd);
    return ok;
}
inline bool readFile(const string& path,string& bytes,bool& exists,size_t max=limit) {
    int fd=open(path.c_str(),O_RDONLY|O_NOFOLLOW|O_NONBLOCK);
    exists=fd>=0;
    if(!exists) return errno==ENOENT;
    struct stat st{};
    bool ok=fstat(fd,&st)==0 && S_ISREG(st.st_mode) && st.st_size>=0 && size_t(st.st_size)<=max;
    if(ok) {
        bytes.resize(st.st_size);
        size_t off=0;
        while(off<bytes.size()) {
            ssize_t n=read(fd,bytes.data()+off,bytes.size()-off);
            if(n<=0) { ok=false; break; }
            off+=n;
        }
        char extra;
        ok=ok && read(fd,&extra,1)==0;
    }
    close(fd);
    return ok;
}
inline bool replace(const string& dir,const string& path,const string& bytes) {
    string tmp=dir+".ds-group-writing";
    if(unlink(tmp.c_str()) && errno!=ENOENT) return false;
    int fd=open(tmp.c_str(),O_WRONLY|O_CREAT|O_EXCL,0600);
    if(fd<0) return false;
    size_t off=0;
    while(off<bytes.size()) {
        ssize_t n=write(fd,bytes.data()+off,bytes.size()-off);
        if(n<=0) break;
        off+=n;
    }
    bool ok=off==bytes.size() && fsync(fd)==0;
    ok=close(fd)==0 && ok;
    if(ok && rename(tmp.c_str(),path.c_str())==0) return true;
    // Do not keep a partial recovery copy on an already full volume.
    unlink(tmp.c_str());
    return false;
}
inline uint32_t checksum(const string& s) {
    uint32_t v=2166136261u;
    for(unsigned char c:s) v=(v^c)*16777619u;
    return v;
}
inline void put(string& s,uint32_t v) {
    for(int i=0;i<4;++i) s.push_back(char(v>>(8*i)));
}
inline bool prepare(const string& dir,const std::vector<Entry>& entries) {
    // Refuse unsupported storage before publishing a journal that would
    // otherwise block every launch on a filesystem without directory sync.
    if(entries.size()<2 || entries.size()>3 || !syncDir(dir)) return false;
    string data="DSG1";
    for(auto& e:entries) {
        if(!valid(e.name) || e.before.size()>limit || e.after.size()>limit) return false;
        data+=char(e.existed);
        for(auto s:{&e.name,&e.before,&e.after}) { put(data,s->size()); data+=*s; }
    }
    put(data,checksum(data));
    return replace(dir,dir+".ds-group",data) && syncDir(dir);
}
inline bool recover(const string& dir) {
    string path=dir+".ds-group", data;
    bool found;
    if(!readFile(path,data,found,6*limit+512)) return false;
    if(!found) {
        // ENOENT can also mean that storage disappeared during startup.
        struct stat st{};
        return stat(dir.c_str(),&st)==0 && S_ISDIR(st.st_mode);
    }
    if(data.size()<8 || data.compare(0,4,"DSG1")) return false;
    auto number=[&](size_t i) {
        uint32_t n=0;
        for(int j=3;j>=0;--j) n=(n<<8)|static_cast<unsigned char>(data[i+j]);
        return n;
    };
    auto expected=number(data.size()-4);
    data.resize(data.size()-4);
    if(checksum(data)!=expected) return false;
    std::vector<Entry> entries;
    std::vector<size_t> changed;
    for(size_t i=4;i<data.size();) {
        if(entries.size()==3 || (data[i]!=0 && data[i]!=1)) return false;
        Entry e{};
        e.existed=data[i++]!=0;
        for(auto s:{&e.name,&e.before,&e.after}) {
            if(data.size()-i<4) return false;
            auto n=number(i); i+=4;
            if(n>limit || n>data.size()-i) return false;
            s->assign(data,i,n); i+=n;
        }
        if(!valid(e.name) || (!e.existed && !e.before.empty())) return false;
        for(auto& other:entries) if(e.name==other.name) return false;
        string current;
        bool exists;
        struct stat st{};
        if(lstat((dir+e.name+".tmp").c_str(),&st)==0 || errno!=ENOENT) return false;
        if(!readFile(dir+e.name,current,exists)) return false;
        if(exists && current==e.after) changed.push_back(entries.size());
        else if(exists!=e.existed || current!=e.before) return false;
        entries.push_back(std::move(e));
    }
    if(entries.size()<2) return false;
    // Validate the whole set first. A second interruption during rollback
    // still leaves each path at either its original or intended value.
    if(changed.size()<entries.size()) for(auto index:changed) {
        const auto& e=entries[index];
        string target=dir+e.name;
        if(e.existed) {
            if(!replace(dir,target,e.before)) return false;
        } else if(unlink(target.c_str()) && errno!=ENOENT) return false;
    }
    return syncDir(dir) && unlink(path.c_str())==0 && syncDir(dir);
}
}
#endif
