#include "ds_mod_policy.h"
#include "ds_achievement_observer.h"
#include <array>
#include <cassert>
#include <iostream>
#include <string>
using namespace isaac_ds;
int main(){
    struct Mod {std::string_view engine; bool enabled,forced;};
    std::array<Mod,1> mods{};
    assert(!anyMod(mods) && !nativeHud(mods));
    for(auto engine:{"staton","genesis","widesaac","pilllog","itemnomicon","basetime",
                     "thegone","rainbow","goodsaac","continuum","challengelab","marksman",
                     "flashseed","bumba","basementory","laq"}){
        std::string_view e=engine;
        for(bool forced:{false,true}){
            mods[0]={e,!forced,forced};
            assert(anyMod(mods));
            assert(nativeHud(mods)==(e=="staton" || e=="widesaac" || e=="pilllog" ||
                    e=="itemnomicon" || e=="basetime"));
        }
    }
    // Every enabled subset, with a separate forced-character pass.
    std::array<Mod,16> mix{};
    int j=0;
    for(auto id:{"staton","widesaac","pilllog","itemnomicon","basetime","flashseed","challengelab",
                 "basementory","laq","rainbow","genesis","goodsaac","marksman","continuum","thegone","bumba"})
        mix[j++].engine=id;
    for(unsigned mask=0;mask<65536;++mask){
        for(unsigned i=0;i<mix.size();++i)mix[i].enabled=mask&(1u<<i);
        for(bool forced:{false,true}){
            mix[14].forced=mix[15].forced=forced;
            assert(anyMod(mix)==(mask!=0 || forced));
            assert(nativeHud(mix)==bool(mask&31));
            assert(canRestoreChallenge("2\0361\036-2\036daily",mix[5].enabled,mix[6].enabled)==bool(mask&32));
            assert(canRestoreChallenge("2\0361\0367\036lab",mix[5].enabled,mix[6].enabled)==bool(mask&64));
            for(bool resumed:{false,true}){
                CandidateObserver observer;
                observer.begin(SecretFlags{});
                auto added=observer.committed(SecretFlags{1},!resumed && !anyMod(mix));
                assert(added.any()==(!mask && !forced && !resumed));
            }
        }
    }
    std::cout<<"PASS: 65,536 mod subsets with forced characters and stock/resumed candidate checks\n";
    MenuShortcut batch;
    assert(!batch.claim(true,false) && !batch.claim(false,true));
    assert(batch.claim(false,false) && !batch.claim(false,false));
    assert(MenuShortcut{}.claim(false,false));
    assert(modShortcut(false,3) && modShortcut(true,-1));
    for(int action=0;action<13;++action)assert(!modShortcut(true,action));
    for(bool seed:{false,true})for(bool lab:{false,true}){
        for(auto slot:{"-2","0","1","2","3","4","5","6","7","8","-1",""}){
            auto record=std::string("2\0361\036")+slot+"\036name=test";
            assert(canRestoreChallenge(record,seed,lab)==(slot[0]=='-' && slot[1]=='2' ? seed :
                   lab && slot[0]>='0' && slot[0]<='7'));
            for(size_t i=0;i<7;i++)assert(!canRestoreChallenge(record.substr(0,i),seed,lab));
        }
    }
    std::cout<<"PASS: 16 mod engines, forced mods, HUD routing, controller priority and challenge requirements\n";
}
