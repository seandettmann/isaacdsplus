#pragma once
#include "thor_map_layout.h"

namespace isaac_flash {
// Presentation-only motion. Newly visible content must fit on the *first*
// frame: never animate through a clipped intermediate zoom or translation.
// After a forced zoom-out, gently settle toward a centered legal position.
class MapMotion {
    MapLayout layout_;
    std::optional<MapTransform> shown_;
    std::optional<std::uint64_t> floor_;
    double time_=0;
public:
    void reset() { layout_.reset(); shown_.reset(); floor_.reset(); time_=0; }
    // A hidden/unavailable map must not resume an old visual transition.
    // Retain the per-floor scale policy, but discard the displayed pose.
    void suspend() { shown_.reset(); }
    std::optional<MapTransform> update(std::uint64_t floor, std::optional<Rect> visible,
            Rect viewport, double preferred, double now, bool recenter=false) {
        if(!floor_ || *floor_!=floor) { reset(); floor_=floor; }
        auto goal=layout_.update(floor,visible,viewport,preferred,recenter);
        if(!goal || !std::isfinite(now)) { suspend(); return {}; }
        const Rect b=*visible, v=viewport;
        if(!shown_ || now<time_ || now-time_>0.5) {
            shown_=goal; time_=now; return shown_;
        }
        const double dt=now-time_; time_=now;
        const auto old=*shown_;
        // The scale drops immediately if needed for containment. A requested
        // enlargement (e.g. recenter) can ease in because the smaller pose fits.
        if(goal->scale < old.scale && !recenter) {
            // Recenter once after shrinking; subsequent calls preserve this goal.
            goal=layout_.update(floor,visible,viewport,goal->scale,true);
            if(!goal) { suspend(); return {}; }
        }
        const double a=-std::expm1(-dt/0.075); // ~95% settled after 225 ms
        const double s=goal->scale<=old.scale ? goal->scale :
            std::min(goal->scale,old.scale+(goal->scale-old.scale)*a);
        const double mx=b.left+(b.right-b.left)*0.5, my=b.top+(b.bottom-b.top)*0.5;
        // Interpolate screen-space center rather than raw translation, so a
        // scale change around a distant map origin does not cause a jump.
        const double x0=old.tx+(old.scale-s)*mx, y0=old.ty+(old.scale-s)*my;
        const double x1=goal->tx+(goal->scale-s)*mx, y1=goal->ty+(goal->scale-s)*my;
        const double lx=v.left-b.left*s, hx=v.right-b.right*s;
        const double ly=v.top-b.top*s, hy=v.bottom-b.bottom*s;
        auto clamp=[](double x,double lo,double hi){return lo<=hi?std::clamp(x,lo,hi):(lo+hi)*0.5;};
        double x=clamp(x0+(x1-x0)*a,lx,hx), y=clamp(y0+(y1-y0)*a,ly,hy);
        if(!std::isfinite(x)||!std::isfinite(y)||!std::isfinite(s)||s<=0) { suspend(); return {}; }
        if(std::abs(x-x1)<0.05) x=clamp(x1,lx,hx);
        if(std::abs(y-y1)<0.05) y=clamp(y1,ly,hy);
        shown_=MapTransform{s,x,y}; return shown_;
    }
};
}
