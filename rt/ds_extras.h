#pragma once
#include <string>

namespace isaac_ds {
// The one-shot Android restart carries the selected tool and original edition.
inline const char* extraTool(int action) {
    return action==11 ? "runs" : nullptr;
}
inline std::string extraTarget(int action,const std::string& game) {
    return extraTool(action) ? "ds-atlas:1:"+game : std::string{};
}
inline std::string takeExtra(std::string& game) {
    if (game.rfind("ds-atlas:",0)!=0) return {};
    // Discard old one-shot routes, including direct editor launches.
    if (game!="ds-atlas:1:og" && game!="ds-atlas:1:wotl" && game!="ds-atlas:1:eternal") {
        game.clear();
        return {};
    }
    game.erase(0,11);
    return "runs";
}
}
