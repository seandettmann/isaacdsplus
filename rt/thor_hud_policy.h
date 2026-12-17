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
// The original life clip uses 27 x 22.5 cells with 25 x 20 artwork.
// Keep the LIFE heading separate and scale only occupied container sprites.
struct HeartGrid {
    uint32_t parent=0;
    std::array<uint32_t,12> ids{};
    struct Cell { double scale,x,y; };
    static int slot(std::string_view name) {
        if (name.size()<2 || name.size()>3 || name[0]!='h') return -1;
        int index=0;
        for (char c:name.substr(1)) {
            if (c<'0' || c>'9') return -1;
            index=index*10+c-'0';
        }
        return index;
    }
    std::optional<Cell> cell(uint32_t uid) const {
        if (!uid) return {};
        int count=0, index=-1;
        for (auto id:ids) if (id) {
            if (id==uid) index=count;
            ++count;
        }
        if (index<0) return {};
        int cols=std::min(count,6);
        double scale=6./std::max(3,cols);
        double cx=81.+(index%6-(cols-1)*.5)*27.*scale;
        double cy=count<=6 ? 21.75 : 10.5+22.5*(index/6);
        return Cell{scale,cx-12.5*scale,cy-10.*scale};
    }
};

// Fit the original strip without its empty map column. Keep a stable minimum
// span so pickup digits, heart flashes and item animation don't move the row.
struct LowerHud {
    double left=244, right=580, bottom=78;
    void include(Bounds b) {
        if (!(b.x0<b.x1 && b.y0<b.y1 && b.y1>0 && b.y0<120)) return;
        // The stage-wide backdrop fills the crop, but must not dictate the zoom.
        if (b.x0<=8 && b.x1>=632) return;
        left=std::min(left,std::max(0.,b.x0));
        right=std::max(right,std::min(640.,b.x1));
        bottom=std::max(bottom,std::min(120.,b.y1));
    }
    struct Fit { double scale, x; int height; };
    Fit fit(int w,int h) const {
        // Leave space for map margins even on a short external display.
        double scale=std::min({1.8*w/640.,w/(right-left+16.),(h-96.)/bottom});
        return {scale,(w-(left+right)*scale)*.5,int(std::ceil(bottom*scale))};
    }
};
struct Offset { double x,y; };
inline bool valid(Bounds b) {
    return std::isfinite(b.x0)&&std::isfinite(b.y0)&&std::isfinite(b.x1)&&std::isfinite(b.y1)&&b.x1>b.x0&&b.y1>b.y0;
}
// Preserve the stock position when it fits inside the cropped room. Move only
// as far as required on each axis. A stage-wide banner can still move down,
// while a full-stage pause backdrop retains its original transform.
inline std::optional<Offset> fitOverlay(Bounds b,Bounds room) {
    if(!valid(b)||!valid(room)) return std::nullopt;
    double loX=room.x0-b.x0,hiX=room.x1-b.x1,loY=room.y0-b.y0,hiY=room.y1-b.y1;
    return Offset{loX<=hiX ? std::clamp(0.0,loX,hiX) : 0.,
                  loY<=hiY ? std::clamp(0.0,loY,hiY) : 0.};
}
}
