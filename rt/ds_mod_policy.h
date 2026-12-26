#pragma once
#include <string_view>
namespace isaac_ds {
// Logic thread only. Once a modded suspension is resumed, keep the current
// session out of the stock candidate journal, including subsequent saves.
inline bool resumedModded = false;
template<class Mods> bool anyMod(const Mods& mods) {
    for (const auto& m : mods) if (m.enabled || m.forced) return true;
    return false;
}
template<class Mods> bool nativeHud(const Mods& mods) {
    // These engines rearrange the HUD or draw outside the lower strip.
    for (const auto& m : mods) if (m.enabled || m.forced) {
        const auto& e=m.engine;
        if (e=="widesaac" || e=="staton" || e=="basetime" ||
            e=="pilllog" || e=="itemnomicon") return true;
    }
    return false;
}
// Seed and Daily commands are queued to the logic thread. Choose once
// per event batch, and let rebinding capture every button first.
struct MenuShortcut {
    bool queued=false;
    bool claim(bool rebinding, bool inGame) {
        if (rebinding || inGame || queued) return false;
        queued=true;
        return true;
    }
};
constexpr bool modShortcut(bool custom, int action) {
    return !custom || action < 0;
}
// Challenge Lab's version 2 run record, including Flash Seed daily slot -2.
inline bool canRestoreChallenge(std::string_view record, bool flashSeed, bool lab) {
    if (record.size()<7 || record[0]!='2' || record[1]!=30 ||
        (record[2]!='0' && record[2]!='1') || record[3]!=30) return false;
    auto end=record.find(char(30),4);
    if (end==record.npos || end+1>=record.size()) return false;
    auto slot=record.substr(4,end-4);
    if (slot=="-2") return flashSeed;
    return lab && slot.size()==1 && slot[0]>='0' && slot[0]<='7';
}
}
