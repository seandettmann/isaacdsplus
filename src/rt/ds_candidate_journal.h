#pragma once
#include "ds_achievement_observer.h"
#include "ds_save_backup.h"

namespace isaac_ds {
// Stage evidence before replacing the primary. On restart only the exact
// committed serialization may promote it. Never install a save from here.
inline bool stageCandidates(const std::string& ledger,std::string_view edition,
                            SecretFlags bits,const std::string& save) {
    const auto encoded=encodeCandidates(edition,bits);
    return !encoded.empty() && validSaveWire(save) && writeBackup(ledger+".pending",encoded+save);
}

inline bool recoverCandidates(const std::string& ledger,const std::string& primary,
                              std::string_view edition,SecretFlags& previous) {
    const auto pending=ledger+".pending";
    FILE* f=std::fopen(pending.c_str(),"rb");
    if(!f)return errno==ENOENT;
    std::string header=encodeCandidates(edition,{});
    std::string save;
    bool ok=std::fread(header.data(),1,header.size(),f)==header.size() &&
        readSaveBytes(primary,save)==SaveRead::Valid;
    auto bits=decodeCandidates(edition,header);
    if(!bits || (previous & ~*bits).any())ok=false;
    char buffer[8192];
    for(size_t pos=0;ok && pos<save.size();) {
        size_t n=std::fread(buffer,1,sizeof buffer,f);
        ok=n>0 && save.compare(pos,n,buffer,n)==0;
        pos+=n;
    }
    ok=ok && std::fgetc(f)==EOF && !std::ferror(f);
    if(std::fclose(f)!=0)ok=false;
    if(!ok || !writeBackup(ledger,header))return false;
    previous=*bits;
    return std::remove(pending.c_str())==0;
}
}
