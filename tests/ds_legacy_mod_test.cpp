// Load actual Android mod selections without booting the game or touching player data.
#include <cassert>
#include <filesystem>
#include <fstream>
#include <iostream>
#include <unistd.h>
#define __ANDROID__ 1
#include "../rt/mods.cpp"
#include "ds_mod_policy.h"
namespace fl {
void genesisOff() {}
void genesisInit(const ModInfo&) { assert(false); }
}
int main() {
    using namespace fl;
    char tmp[]="/tmp/ds-legacy-XXXXXX";
    assert(mkdtemp(tmp));
    std::string dir=std::string(tmp)+"/";
    unsetenv("ISAAC_MODS");
    std::string settings;
    for (std::string engine : {"staton","genesis","widesaac","pilllog","itemnomicon","basetime",
            "thegone","rainbow","goodsaac","continuum","challengelab","marksman","flashseed",
            "bumba","laq","basementory"}) {
        std::string id="old"+engine;
        std::ofstream(dir+id+".mod")<<"id = "<<id<<"\nengine = "<<engine<<"\n";
        settings+="["+id+"]\non = 1\ncolor = blue\n";
    }
    std::ofstream(dir+"mods.txt")<<settings;
    std::filesystem::create_directory(dir+"LAQ");
    std::ofstream(dir+"LAQ/marker")<<"keep";
    modsInit(dir,"");
    assert(!isaac_ds::anyMod(modsAll()) && !isaac_ds::nativeHud(modsAll()));
    assert(dsResumeEngines(true,false,true,false,true));
    assert(modActive("flashseed") && modActive("thegone") && modActive("basetime"));
    assert(modActive("thegone")->opt("color")=="blue");
    assert(!modActive("bumba") && !modActive("laq") && !modActive("widesaac"));
    assert(isaac_ds::anyMod(modsAll()) && isaac_ds::nativeHud(modsAll()));
    dsLeaveLegacyRun();
    assert(dsResumeEngines(false,true,false,false,false));
    modForce("bumba",true);
    assert(modActive("challengelab") && modActive("bumba"));
    dsLeaveLegacyRun();
    assert(!isaac_ds::anyMod(modsAll()));
    std::ifstream file(dir+"mods.txt");
    assert(std::string(std::istreambuf_iterator<char>(file),{})==settings);
    assert(std::filesystem::file_size(dir+"LAQ/marker")==4);
    std::filesystem::remove(dir+"mods.txt");
    for (bool fromFile : {false,true}) {
        if (fromFile) std::ofstream(dir+"enabled.txt")<<"oldbumba\n";
        modsInit(dir,fromFile?"oldthegone":"oldbumba");
        assert(!isaac_ds::anyMod(modsAll()));
        assert(!dsResumeEngines(true,false,false,true,false));
        assert(!isaac_ds::anyMod(modsAll()));
        assert(dsResumeEngines(false,false,false,true,false) && modActive("bumba"));
        dsLeaveLegacyRun();
        assert(!std::filesystem::exists(dir+"mods.txt"));
    }
    std::filesystem::remove_all(dir);
    std::cout<<"PASS: dormant Android mods, isolated Continue, unchanged settings and LAQ files\n";
}
