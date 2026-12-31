// Test upstream daily planning and records without starting a game or using real saves.
#include <cassert>
#include <filesystem>
#include <unistd.h>
#define __ANDROID__ 1
#include "../rt/mod_flashseed.cpp"
namespace fl {
const KnownGame* g_game = nullptr;
std::string g_modsSaveDir;
const ModInfo* modActive(const char*) { return nullptr; }
bool genesisActive() { return false; }
bool clabDaily() { return true; }
std::string day="Daily 2026-12-24";
std::string clabName() { return day; }
uint32_t resumes=0;
uint32_t continuumResumes() { return resumes; }
uint32_t serial=0;
uint32_t modsRunSerial() { return serial; }
bool saved = false;
bool continuumHasSave() { return saved; }
}
int main() {
    using namespace fl;
    // A dormant hook must not put the prior seed into a later stock suspension.
    s_seed="ABCDEFGH";
    assert(seedCurrent().empty());
    s_seed.clear();
    char dir[]="/tmp/ds-daily-XXXXXX";
    assert(mkdtemp(dir));
    g_modsSaveDir=std::string(dir)+"/";
    // No network or system clock changes. POSIX rules cover both DST transitions.
    setenv("TZ","EST5EDT,M3.2.0/2,M11.1.0/2",1); tzset();
    auto midnight=[](int month,int day){
        struct tm t{}; t.tm_year=126; t.tm_mon=month-1; t.tm_mday=day; t.tm_isdst=-1;
        return mktime(&t);
    };
    assert(secondsToMidnight(midnight(3,8))==23*3600);
    assert(secondsToMidnight(midnight(11,1))==25*3600);
    auto dec=midnight(12,25);
    assert(secondsToMidnight(dec-1)==1 && secondsToMidnight(dec)==86400);
    setenv("TZ","UTC0",1); tzset();
    assert(secondsToMidnight(dec)==19*3600);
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
        s_dSerial=serial;
        assert(!dailyPractice());
        dailyWon(); s_dWon=false; s_dPractice=true;
        assert(dailyPractice());
        dailyWon();
        ++serial;
        assert(!dailyPractice());
        assert(s_rec.wins==1 && s_rec.maxStreak==3 && s_rec.streak==3);
        s_rec.active=20261225; recSave(); saved=false;
        s_rec={}; recLoad();
        assert(s_rec.wins==1 && s_rec.streak==0 && s_rec.maxStreak==3);
        assert(std::filesystem::remove(recPath()));
    }
    KnownGame edition{nullptr,"eternal",0,0,nullptr};
    g_game=&edition;
    s_rec={}; s_dRunning=false; s_dSuspending=false;
    dailyRunTick(true,false);
    assert(!dailyPractice() && s_rec.active==20261224);
    dailySuspend(); dailyRunTick(false,true);
    dailyRunTick(true,false); // New attempt is not Continue.
    assert(dailyPractice() && s_rec.suspended);
    dailyRunTick(false,true);
    ++resumes;
    setenv("ISAAC_DAILY_DATE","20261225",1);
    dailyRunTick(true,false);
    assert(!dailyPractice() && s_rec.active==20261224 && !s_rec.suspended);
    dailyWon(); dailyRunTick(false,true);
    day="Daily 2026-12-23"; // clock moved backwards
    dailyRunTick(true,false);
    assert(dailyPractice()); dailyWon(); dailyRunTick(false,true);
    assert(s_rec.wins==1 && s_rec.lastPlayed==20261224);
    day="Daily 2026-12-25"; dailyRunTick(true,false);
    assert(!dailyPractice()); dailyWon();
    assert(s_rec.wins==2 && s_rec.streak==2);
    assert(std::filesystem::remove(recPath()));
    assert(themes.size()==kThemeCount);
    assert(std::filesystem::remove(dir));
    puts("PASS: 1,008 daily plans, 17 themes, suspension, practice, streaks and edition isolation");
}
