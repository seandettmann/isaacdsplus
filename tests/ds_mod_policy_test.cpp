#include "ds_mod_policy.h"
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
