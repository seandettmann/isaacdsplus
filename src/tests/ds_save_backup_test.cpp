#include "ds_candidate_journal.h"
#include <cassert>
#include <filesystem>
#include <iostream>
#include <random>
namespace fs=std::filesystem;
using namespace isaac_ds;
int main(){
    char dir[]="/tmp/isaacds-save-XXXXXX"; assert(mkdtemp(dir));
    const std::string p=std::string(dir)+"/isaac_save.sol";
    const std::string a="ISAACSO1o1:4:locka2:tf", b="ISAACSO1o1:4:locka2:tt", c="ISAACSO1o1:4:locka3:ttt", d="ISAACSO1o1:4:locka3:ttf";
    const auto ledger=p+".ds-candidates";
    SecretFlags old(1), next(3);
    assert(writeBackup(p,a));
    assert(stageCandidates(ledger,"wotl",next,b));
    assert(!recoverCandidates(ledger,p,"wotl",old)); // killed before primary rename
    assert(!fs::exists(ledger) && old==SecretFlags(1));
    assert(writeBackup(p,b)); // killed after primary rename
    assert(!recoverCandidates(ledger,p,"eternal",old));
    fs::create_directory(ledger+".tmp");
    assert(!recoverCandidates(ledger,p,"wotl",old));
    assert(fs::exists(ledger+".pending"));
    fs::remove(ledger+".tmp");
    assert(recoverCandidates(ledger,p,"wotl",old) && old==next);
    assert(!fs::exists(ledger+".pending"));
    assert(recoverCandidates(ledger,p,"wotl",old));
    fs::remove(ledger);
    fs::remove(p);
    std::string got;
    auto expect=[&](int slot,const std::string& want){assert(readSaveBytes(backupPath(p,slot),got)==SaveRead::Valid&&got==want);};
    assert(readSaveBytes(p,got)==SaveRead::Missing);
    assert(retainSave(p,a)==BackupResult::Written); expect(1,a);
    assert(retainSave(p,a)==BackupResult::Unchanged); assert(!fs::exists(backupPath(p,2)));
    assert(retainSave(p,b)==BackupResult::Written); expect(1,b);expect(2,a);
    assert(retainSave(p,c)==BackupResult::Written); expect(1,c);expect(2,b);expect(3,a);
    assert(retainSave(p,d)==BackupResult::Written);expect(1,d);expect(2,c);expect(3,b);
    assert(!fs::exists(p)); // helper never touches the primary
    assert(retainSave(p,"ISAACSO1o1:4:locka2:t")==BackupResult::Invalid);expect(1,d);
    // Simulate a failed write to the oldest slot; newest must be retained.
    fs::create_directory(backupPath(p,3)+".tmp");
    assert(retainSave(p,a)==BackupResult::Failed);expect(1,d);expect(2,c);expect(3,b);
    fs::remove(backupPath(p,3)+".tmp");
    // A corrupt newest backup must never be copied into a valid older slot.
    assert(writeBackup(backupPath(p,1),"bad"));assert(retainSave(p,a)==BackupResult::Written);expect(1,a);expect(2,c);expect(3,b);
    // Interrupted last step of rotation. Retry must retain the third generation.
    fs::create_directory(backupPath(p,1)+".tmp");
    assert(retainSave(p,d)==BackupResult::Failed);expect(1,a);expect(3,c);
    fs::remove(backupPath(p,1)+".tmp");
    assert(retainSave(p,d)==BackupResult::Written);expect(1,d);expect(2,a);expect(3,c);
    assert(validSaveWire("ISAACSO1o0:"));
    assert(validSaveWire("ISAACSO1o1:1:xa5:n-1.23e+7;n1.#INF;nnan(ind);nInfinity;s3:abc"));
    for(auto bad:{"","ISAACSO1a0:","ISAACSO1o0:extra","ISAACSO1o1:1:xn1z;","ISAACSO1o1:1:xn1e;","ISAACSO1o1:1:xnnotinf;","ISAACSO1o1:1:xn;","ISAACSO1o999999999999:","ISAACSO1o1:1:xs5:a"})assert(!validSaveWire(bad));
    std::mt19937 rng(17);
    for(int i=0;i<1000;++i){std::string payload(rng()%300,'x');for(char& ch:payload)ch=char(rng()%256);std::string s="ISAACSO1o1:1:xs"+std::to_string(payload.size())+":"+payload;assert(validSaveWire(s));assert(!validSaveWire(s+"x"));s.pop_back();assert(!validSaveWire(s));}
    std::string huge(kMaxSaveBytes+1,'x'); assert(writeBackup(p,huge));assert(readSaveBytes(p,got)==SaveRead::TooLarge);
    fs::remove_all(dir);
    std::cout<<"PASS: rotating committed backups, deduplication, invalid input, failed writes, older-generation preservation, size limits and 1000 randomized wire records\n";
}
