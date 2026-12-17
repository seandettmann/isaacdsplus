#include "controls.h"
#include "menuui.h"
#include <cassert>
#include <iostream>
#include <map>

using namespace fl;
static UiModel screen;
void fl::uiPublish(const UiModel& m){screen=m;}

int main(){
    std::map<std::string,std::string> ini;
    auto load=[&]{bindingsLoad([&](const std::string& key){return ini[key];});};
    auto save=[&]{bindingsSave([&](const std::string& key,const std::string& value){ini[key]=value;});};
    const bool devices[DEV_COUNT]={false,true,false};
    RebindScreen menu;
    auto defaults=[&]{
        assert(!g_bind.padCustom && g_bind.padMoveStick==0);
        const char* names[A_COUNT]={"D-PAD UP","D-PAD DOWN","D-PAD LEFT","D-PAD RIGHT",
                                     "X","B","Y","A","LB","LT","RB","START"};
        for(int a=0;a<A_COUNT;++a){
            assert(screen.rows.at(a+2).value==names[a]);
            assert(padActionOf(g_bind.pad[a][0])==a);
            for(int k=1;k<kMaxBind;k++)assert(g_bind.pad[a][k]==-1);
        }
        assert(padActionOf(PAD_RT)==-1);
    };
    load();
    menu.open(devices,DEV_PAD,0);
    defaults();
    menu.close();
    const std::string custom="dpup;dpdown;dpleft;dpright;y;a;x;b;righttrigger;lefttrigger;rightstick;back|leftstick";
    ini["bind_controller"]=custom;
    ini["controller_move_stick"]="right";
    load();
    assert(g_bind.padCustom && g_bind.padMoveStick==1 && padActionOf(PAD_RT)==A_BOMB);
    save();
    assert(ini["bind_controller"]==custom && ini["controller_move_stick"]=="right");
    menu.open(devices,DEV_PAD,0);
    for(int i=0;i<A_COUNT+1;++i)menu.nav(NAV_DOWN);
    assert(screen.rows.at(screen.sel).label=="RESET TO DEFAULTS");
    menu.nav(NAV_CONFIRM);
    defaults();
    menu.close();
    save();
    assert(ini["bind_controller"].empty() && ini["controller_move_stick"].empty());
    load();
    menu.open(devices,DEV_PAD,0);
    defaults();
    std::cout<<"PASS: Android controller defaults, custom bindings, reset and reload\n";
}
