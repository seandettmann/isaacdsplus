#include "SDL.h"
#include "controls.h"
#include "ds_mod_policy.h"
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
        // 1.9 uses icon tokens. Fullscreen has no mobile row.
        const int icons[A_FULLSCREEN]={11,12,13,14,2,1,3,0,9,15,10,6};
        for(int a=0;a<A_FULLSCREEN;++a){
            assert(screen.rows.at(a+2).value==std::string(1,'\1')+char(32+icons[a]));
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
    ini["touch_move_side"]="right";
    ini["touch_joystick_size"]="large";
    ini["touch_joystick_type"]="2";
    ini["thor_fps"]="20";
    ini["bind_controller"]=custom;
    ini["controller_move_stick"]="right";
    load();
    assert(g_bind.padCustom && g_bind.padMoveStick==1 && padActionOf(PAD_RT)==A_BOMB);
    save();
    assert(ini["touch_move_side"]=="right" && ini["touch_joystick_size"]=="large");
    assert(ini["touch_joystick_type"]=="2" && ini["thor_fps"]=="20");
    assert(padActionOf(SDL_CONTROLLER_BUTTON_BACK)==A_PAUSE && padActionOf(SDL_CONTROLLER_BUTTON_LEFTSTICK)==A_PAUSE);
    // Both mod shortcut buttons may be bound to the same action.
    for(int b:{SDL_CONTROLLER_BUTTON_BACK,SDL_CONTROLLER_BUTTON_LEFTSTICK}) {
        assert(!isaac_ds::modShortcut(g_bind.padCustom,padActionOf(b)));
    }
    assert(ini["bind_controller"]==custom+";" && ini["controller_move_stick"]=="right");
    load();
    assert(g_bind.padCustom && padActionOf(PAD_RT)==A_BOMB && g_bind.pad[A_FULLSCREEN][0]==-1);
    menu.open(devices,DEV_PAD,0);
    for(int i=0;i<A_FULLSCREEN+1;++i)menu.nav(NAV_DOWN);
    assert(screen.rows.at(screen.sel).label=="RESET TO DEFAULTS");
    menu.nav(NAV_CONFIRM);
    defaults();
    menu.close();
    save();
    for(int b:{SDL_CONTROLLER_BUTTON_BACK,SDL_CONTROLLER_BUTTON_LEFTSTICK})
        assert(isaac_ds::modShortcut(g_bind.padCustom,padActionOf(b)));
    assert(ini["bind_controller"].empty() && ini["controller_move_stick"].empty());
    load();
    menu.open(devices,DEV_PAD,0);
    defaults();
    std::cout<<"PASS: Android controller defaults, custom bindings, reset and reload\n";
}
