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
struct BannerArt {
    uint32_t uid=0;
    double center=0, stretch=1;
};
struct Overlay {
    uint32_t uid=0;
    double dx=0, dy=0, scale=1;
    BannerArt art{};
};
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
        int index=0;
        for (auto id:ids) {
            if (!id) continue;
            if (id==uid) return Cell{1.6,42.*(index%6),35.*(index/6)};
            ++index;
        }
        return {};
    }
};

// Lower pass only. Coordinates are in the native 640-wide Flash stage.
// Use a fixed strip so item changes never alter the viewport below it.
struct LowerHud {
    static constexpr double originalHeight=77.5;
    static constexpr double height=124;
    static bool backdrop(Bounds b) {
        // The stock strip spans the stage and bleeds past the top edge.
        return b.x0<=1 && b.x1>=639 && b.y0<=1 && b.y0>=-20 &&
               b.y1>=72 && b.y1<=82;
    }
    // Stock shape dimensions before scaling. Only the panel frames and
    // charge ticks need lighter ink against the black lower-screen clear.
    static bool panelInk(double w,double h) {
        return (std::abs(w-57.1)<1 && std::abs(h-69.5)<1) ||
               (std::abs(w-11.3)<1 && std::abs(h-9.65)<1);
    }
    struct Fit { double scale, x; int height; };
    static Fit fit(int w,int h) {
        // Leave room for the map even on a short secondary surface.
        double k=std::min(w/640.,(h-96)/height);
        return {k,(w-640*k)/2,int(std::ceil(height*k))};
    }
    struct Placement { uint32_t uid; double scale,x,y,scaleY; };
    std::array<Placement,32> entries{};
    size_t count=0;
    uint32_t cacher=0;
    const Placement* find(uint32_t uid) const {
        for (size_t i=0;i<count;++i) if (entries[i].uid==uid) return &entries[i];
        return nullptr;
    }
    void place(uint32_t uid,double scale,double x=0,double y=0,double scaleY=0) {
        if (count<entries.size()) entries[count++]={uid,scale,x,y,scaleY?scaleY:scale};
    }
    // Recenter the original parent-space bounds, retaining reflection, rotation
    // and aspect ratio. Blank timeline frames have no drawable bounds.
    void center(uint32_t uid,Bounds b,double x,double y,double w,double h) {
        if (!(b.x1>b.x0 && b.y1>b.y0)) return;
        double k=std::min(w/(b.x1-b.x0),h/(b.y1-b.y0));
        if (std::isfinite(k) && k>0)
            place(uid,k,x-k*(b.x0+b.x1)/2,y-k*(b.y0+b.y1)/2);
    }
    void pickup(uint32_t uid,Bounds b,int column,bool digits) {
        double x=277+50*column;
        if (!digits) return center(uid,b,x,38,43,43);
        // The Flash edit field includes leading. Increase its height independently
        // while keeping two-digit counters within their 50-unit columns.
        if (!(b.x1>b.x0 && b.y1>b.y0)) return;
        double sy=54/(b.y1-b.y0), sx=std::min(sy,45/(b.x1-b.x0));
        if (std::isfinite(sx) && std::isfinite(sy) && sx>0)
            place(uid,sx,x-sx*(b.x0+b.x1)/2,88-sy*(b.y0+b.y1)/2,sy);
    }
    void panel(uint32_t uid,bool weapon,double tx,double ty) {
        // Scale the full clip so the charge segments stay attached to SPACE.
        place(uid,1.25,(weapon?440:515)-1.25*tx,63-1.25*ty);
    }
    void inventory(uint32_t uid,Bounds b,bool pocket,bool secondary) {
        if (pocket) center(uid,b,620,62,31,48);
        else if (secondary) center(uid,b,592,29,22,26);
        else center(uid,b,585,62,34,39);
    }
};
struct Offset { double x,y; };
inline bool valid(Bounds b) {
    return std::isfinite(b.x0)&&std::isfinite(b.y0)&&std::isfinite(b.x1)&&std::isfinite(b.y1)&&b.x1>b.x0&&b.y1>b.y0;
}
// Keep the pause/death backdrop at stock size and move only when necessary.
inline std::optional<Offset> fitOverlay(Bounds b,Bounds room) {
    if(!valid(b)||!valid(room)) return std::nullopt;
    double loX=room.x0-b.x0,hiX=room.x1-b.x1,loY=room.y0-b.y0,hiY=room.y1-b.y1;
    return Offset{loX<=hiX ? std::clamp(0.0,loX,hiX) : 0.,
                  loY<=hiY ? std::clamp(0.0,loY,hiY) : 0.};
}

// A measured banner and all its children must use the same tick as its bounds.
// Leave color interpolation and other display-list branches alone.
struct BannerScope {
    bool& active;
    bool previous;
    BannerScope(bool& state, bool root):active(state),previous(state) { active |= root; }
    ~BannerScope() { active=previous; }
};

template<class Matrix, class Nodes>
Matrix bannerMatrix(const Nodes& nodes, int index, const Matrix& stage) {
    Matrix world=nodes[index].m;
    for (int parent=nodes[index].parent; parent>=0; parent=nodes[parent].parent)
        world=nodes[parent].m*world;
    return stage*world;
}

// Project all four corners, including reflected and tilted text fields.
inline Bounds bannerLabel(Bounds ink, double a, double c, double tx, Bounds field) {
    if (!valid(ink)) return field;
    double x=a*ink.x0+tx, y=a*ink.x1+tx, u=c*ink.y0, v=c*ink.y1;
    Bounds projected{std::min(x,y)+std::min(u,v),0,std::max(x,y)+std::max(u,v),1};
    return valid(projected)?projected:field;
}

// Center the label independently of the original Flash field. Only stretch
// separate background art. Reserve the same margins even at the width cap.
inline void fitBanner(Overlay& o, Bounds& box, Bounds label, uint32_t uid, Bounds art, double roomWidth) {
    if (!valid(box) || !valid(label) || !valid(art) || !uid || !(roomWidth>0)) return;
    const double textWidth=label.x1-label.x0, padding=roomWidth*24/640;
    // The strip bounds include detached drops and tapering brush strokes.
    // Keep titles in the middle 70% and retain the minimum inset on short ones.
    const double width=std::max(textWidth+2*padding,textWidth/0.70);
    const double center=(label.x0+label.x1)*0.5;
    box.x0=center-width*0.5;
    box.x1=center+width*0.5;
    o.art={uid,(art.x0+art.x1)*0.5,width/(art.x1-art.x0)};
}

// In stage coordinates, destination = scale * source + (dx,dy).
inline void placeOverlays(ContextOverlays& overlays, const std::array<Bounds,4>& boxes, Bounds room) {
    if (!valid(room)) return;
    if (auto offset=fitOverlay(boxes[2],room)) {
        overlays[2].dx=offset->x;
        overlays[2].dy=offset->y;
    }
    const double width=room.x1-room.x0, height=room.y1-room.y0;
    double top=room.y0+height*0.06;
    // HUD and root announcements take priority over the persistent boss bar.
    for (int i : {1,3,0}) {
        const auto b=boxes[i];
        if (!valid(b)) continue;
        auto& o=overlays[i];
        o.scale=std::min({1.0,width*0.80/(b.x1-b.x0),height*0.25/(b.y1-b.y0)});
        o.dx=room.x0+width*0.5-o.scale*(b.x0+b.x1)*0.5;
        o.dy=top-o.scale*b.y0;
        top+=o.scale*(b.y1-b.y0)+height*0.015;
    }
}
}
