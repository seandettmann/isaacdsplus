#pragma once
// Android-only backup helper, also compiled by host tests. No game or account writes.
#include <cerrno>
#include <cstdio>
#include <cstdlib>
#include <string>
#include <string_view>
#include <unistd.h>

namespace isaac_ds {
constexpr size_t kMaxSaveBytes = 16u * 1024u * 1024u;
// Validate the wire structure before native deserialization or backup. Matches
// ISAACSO1's byte lengths and legacy numeric spellings; not a gameplay validator.
class SaveWireReader {
    std::string_view s_; size_t p_=8;
    bool length(size_t& n) {
        n=0; size_t digits=0;
        while(p_<s_.size() && s_[p_]>='0' && s_[p_]<='9') {
            if(++digits>12 || n>(kMaxSaveBytes/10)) return false;
            n=n*10+size_t(s_[p_++]-'0');
            if(n>kMaxSaveBytes) return false;
        }
        return digits && p_<s_.size() && s_[p_++]==':' && n<=s_.size()-p_;
    }
    bool text() {size_t n; if(!length(n)) return false; p_+=n; return true;}
    bool number() {
        auto end=s_.find(';',p_);
        if(end==std::string_view::npos || end==p_ || end-p_>40) return false;
        std::string t(s_.substr(p_,end-p_)); p_=end+1;
        for(char& c:t) if(c>='A'&&c<='Z') c=char(c+32);
        for(auto legacy:{"inf","-inf","+inf","infinity","-infinity","+infinity","nan","-nan","+nan","nan(ind)","-nan(ind)","1.#inf","-1.#inf","1.#ind","-1.#ind","1.#qnan","-1.#qnan"}) if(t==legacy) return true;
        // Native serializer emits decimal numbers (optionally exponent notation).
        size_t i=0; if(t[i]=='+'||t[i]=='-') ++i;
        auto digits=[&](){size_t start=i; while(i<t.size()&&t[i]>='0'&&t[i]<='9') ++i; return i-start;};
        size_t n=digits(); if(i<t.size()&&t[i]=='.'){++i;n+=digits();}
        if(!n) return false;
        if(i<t.size()&&t[i]=='e'){++i;if(i<t.size()&&(t[i]=='+'||t[i]=='-'))++i;if(!digits())return false;}
        return i==t.size();
    }
    bool value(unsigned depth) {
        if(depth>40 || p_>=s_.size()) return false;
        switch(s_[p_++]) {
            case 't':case 'f':case 'u':case 'z':return true;
            case 'n':return number();
            case 's':return text();
            case 'a':case 'o': {
                bool object=s_[p_-1]=='o'; size_t n;
                if(!length(n)) return false;
                for(size_t j=0;j<n;++j) if((object&&!text())||!value(depth+1))return false;
                return true;
            }
            default:return false;
        }
    }
public:
    explicit SaveWireReader(std::string_view bytes):s_(bytes){}
    bool valid(){return s_.size()<=kMaxSaveBytes&&s_.substr(0,9)=="ISAACSO1o"&&value(0)&&p_==s_.size();}
};
inline bool validSaveWire(std::string_view bytes){return SaveWireReader(bytes).valid();}
enum class SaveRead {Missing, Invalid, Error, TooLarge, Valid};
inline SaveRead readSaveBytes(const std::string& path,std::string& out) {
    out.clear(); FILE* f=std::fopen(path.c_str(),"rb");
    if(!f) return errno==ENOENT?SaveRead::Missing:SaveRead::Error;
    char buf[16384]; size_t n; bool tooBig=false;
    while((n=std::fread(buf,1,sizeof buf,f))>0) {
        if(n>kMaxSaveBytes-out.size()){tooBig=true;break;} out.append(buf,n);
    }
    bool ok=!std::ferror(f); if(std::fclose(f)!=0)ok=false;
    if(!ok)return SaveRead::Error;
    if(tooBig)return SaveRead::TooLarge;
    return validSaveWire(out)?SaveRead::Valid:SaveRead::Invalid;
}
inline std::string backupPath(const std::string& path,int slot){return path+".ds-bak"+std::to_string(slot);}
// Only overwrite a slot once the replacement is fully written. POSIX rename
// leaves the original destination intact on failure. fsync covers file data,
// not directory metadata or storage-controller power-loss guarantees.
inline bool writeBackup(const std::string& path,std::string_view data) {
    const std::string temp=path+".tmp";
    FILE* f=std::fopen(temp.c_str(),"wb"); if(!f)return false;
    bool ok=std::fwrite(data.data(),1,data.size(),f)==data.size();
    if(ok&&std::fflush(f)!=0)ok=false;
    if(ok&&::fsync(::fileno(f))!=0)ok=false;
    if(std::fclose(f)!=0)ok=false;
    if(ok&&std::rename(temp.c_str(),path.c_str())==0)return true;
    std::remove(temp.c_str()); return false;
}
enum class BackupResult {Unchanged, Written, Invalid, Failed};
// At most 3 distinct consecutive committed snapshots. Rotate oldest first;
// a failed rotation may duplicate a generation but leaves the newest intact.
inline BackupResult retainSave(const std::string& path,std::string_view data) {
    if(!validSaveWire(data))return BackupResult::Invalid;
    std::string latest, previous;
    auto a=readSaveBytes(backupPath(path,1),latest);
    if(a==SaveRead::Error||a==SaveRead::TooLarge)return BackupResult::Failed;
    if(a==SaveRead::Valid&&latest==data)return BackupResult::Unchanged;
    auto b=readSaveBytes(backupPath(path,2),previous);
    if(b==SaveRead::Error||b==SaveRead::TooLarge)return BackupResult::Failed;
    // Only displace slot 3 when slot 2 will actually be replaced.
    if(a==SaveRead::Valid&&b==SaveRead::Valid&&previous!=latest&&!writeBackup(backupPath(path,3),previous))return BackupResult::Failed;
    if(a==SaveRead::Valid&&!writeBackup(backupPath(path,2),latest))return BackupResult::Failed;
    return writeBackup(backupPath(path,1),data)?BackupResult::Written:BackupResult::Failed;
}
}
