#pragma once
#include <array>
#include <algorithm>
#include <cmath>
#include <cstdint>
#include <optional>
#include <string_view>

namespace isaac_ds {
// No gameplay state or artwork is fabricated. The renderer routes the original
// display-list subtrees and honors the game's own visibility and color transforms.
enum class Pass { Normal, Primary, Lower };
enum class MapState : uint8_t { Unavailable, Hidden, Visible };
constexpr bool mapReady(MapState state, bool drawn) {
    return state==MapState::Hidden || (state==MapState::Visible && drawn);
}
constexpr bool mapEligible(MapState state) { return state!=MapState::Unavailable; }
constexpr bool isHudContext(std::string_view name) { return name=="bar" || name=="st1" || name=="paus"; }
struct Overlay { uint32_t uid=0; double dx=0, dy=0; };
using ContextOverlays=std::array<Overlay,4>; // boss, HUD announcement, pause/death, root announcement
inline const Overlay* contextFor(const ContextOverlays& overlays,uint32_t uid) {
    if(uid) for(const auto& o:overlays) if(o.uid==uid) return &o;
    return nullptr;
}
constexpr bool drawNode(Pass pass,bool map,bool directHudChild,bool contextual,bool maskPass) {
    // Mask geometry is not visible in its own right. Preserve it in both passes.
    if(pass==Pass::Normal || maskPass) return true;
    if(map) return false; // original map gets its own lower-screen draw
    if(pass==Pass::Primary && directHudChild && !contextual) return false;
    if(pass==Pass::Lower && contextual) return false;
    return true;
}
struct Bounds { double x0,y0,x1,y1; };
struct Offset { double x,y; };
inline bool valid(Bounds b) {
    return std::isfinite(b.x0)&&std::isfinite(b.y0)&&std::isfinite(b.x1)&&std::isfinite(b.y1)&&b.x1>b.x0&&b.y1>b.y0;
}
// Preserve the stock position when it fits inside the cropped room. Move only
// as far as required if it would be cut off. Oversized/invalid art falls back.
inline std::optional<Offset> fitOverlay(Bounds b,Bounds room) {
    if(!valid(b)||!valid(room)) return std::nullopt;
    double loX=room.x0-b.x0,hiX=room.x1-b.x1,loY=room.y0-b.y0,hiY=room.y1-b.y1;
    if(loX>hiX||loY>hiY) return std::nullopt;
    return Offset{std::clamp(0.0,loX,hiX),std::clamp(0.0,loY,hiY)};
}
}
