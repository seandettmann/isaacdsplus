#pragma once
#include <string>

namespace isaac_ds {
// The one-shot Android restart carries the selected tool and original edition.
inline const char* extraTool(int action) {
    static constexpr const char* tools[]={"mods","runs","challenges","genesis","saves"};
    return action>=10 && action<=14 ? tools[action-10] : nullptr;
}
inline std::string extraTarget(int action,const std::string& game) {
    if (!extraTool(action)) return {};
    return "ds-atlas:" + std::to_string(action-10) + ":" + game;
}
inline std::string takeExtra(std::string& game) {
    if (game.rfind("ds-atlas:",0)!=0) return {};
    if (game.size()<=11 || game[10]!=':' || game[9]<'0' || game[9]>'4') {
        game.clear();
        return {};
    }
    auto tool=extraTool(10+game[9]-'0');
    game.erase(0,11);
    return tool;
}
}
