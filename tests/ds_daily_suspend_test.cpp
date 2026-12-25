// Test upstream daily planning and records without starting a game or using real saves.
#include <cassert>
#include <filesystem>
#include "../rt/mod_flashseed.cpp"
namespace fl {
const KnownGame* g_game = nullptr;
std::string g_modsSaveDir;
const ModInfo* modActive(const char*) { return nullptr; }
bool genesisActive() { return false; }
bool clabDaily() { return true; }
std::string clabName() { return ""; }
bool saved = false;
bool continuumHasSave() { return saved; }
}
int main() {
    using namespace fl;
    char dir[]="/tmp/ds-daily-XXXXXX";
    assert(mkdtemp(dir));
    g_modsSaveDir=std::string(dir)+"/";
    std::set<std::string> themes;
    for (auto tag : {"og","wotl","eternal"}) {
        KnownGame edition{nullptr,tag,0,0,nullptr};
        g_game=&edition;
        for(int month=1;month<=12;++month) for(int day=1;day<=28;++day){
            int date=20260000+100*month+day;
            auto p=dailyPlan(date);
            assert(p.seed.size()==8 && p.seed==dailySeedOf(date));
            assert(p.kv==dailyPlan(date).kv && p.kv.find("goal=")!=std::string::npos);
            assert(p.character>=0 && p.character<(gameLevel()==0?5:7));
            themes.insert(p.theme);
        }
        s_rec={}; recLoad(); assert(!s_rec.wins);
        s_dDate=20261224; s_dRunning=true; s_dPractice=s_dWon=false;
        s_rec.active=s_dDate; s_rec.streak=2;
        dailySuspend(); saved=true;
        s_rec={}; recLoad();
        assert(s_rec.suspended && s_rec.streak==2);
        dailyWon(); s_dWon=false; s_dPractice=true; dailyWon();
        assert(s_rec.wins==1 && s_rec.maxStreak==3 && s_rec.streak==3);
        s_rec.active=20261225; recSave(); saved=false;
        s_rec={}; recLoad();
        assert(s_rec.wins==1 && s_rec.streak==0 && s_rec.maxStreak==3);
        assert(std::filesystem::remove(recPath()));
    }
    assert(themes.size()==kThemeCount);
    assert(std::filesystem::remove(dir));
    puts("PASS: 1,008 daily plans, 17 themes, suspension, practice, streaks and edition isolation");
}
