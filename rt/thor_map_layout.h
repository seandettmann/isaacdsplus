#pragma once
#include <algorithm>
#include <cmath>
#include <cstdint>
#include <optional>

// Original, engine-independent layout code. All map coordinates must be in a
// stable map-local coordinate space; the caller supplies only visible content.
namespace isaac_flash {
struct Rect { double left, top, right, bottom; };
struct Point { double x, y; };
struct MapTransform {
    double scale, tx, ty;
    Point apply(Point p) const { return {scale*p.x+tx, scale*p.y+ty}; }
    Point inverse(Point p) const { return {(p.x-tx)/scale,(p.y-ty)/scale}; }
};
inline bool valid(Rect r) {
    return std::isfinite(r.left) && std::isfinite(r.top) &&
           std::isfinite(r.right) && std::isfinite(r.bottom) &&
           std::isfinite(r.right-r.left) && std::isfinite(r.bottom-r.top) &&
           r.right>r.left && r.bottom>r.top;
}
class MapLayout {
    std::optional<MapTransform> last_;
    std::optional<std::uint64_t> floor_;
public:
    void reset() { last_.reset(); floor_.reset(); }
    // viewport is the usable region below the HUD, already padded by caller.
    // preferredScale is in display pixels per map unit. No growth during a
    // floor unless reset is requested; room discovery never exposes hidden data.
    // The transform is safe immediately; animation is a separate render concern.
    std::optional<MapTransform> update(std::uint64_t floor, std::optional<Rect> visible,
            Rect viewport, double preferredScale, bool recenter=false) {
        if (!floor_ || *floor_!=floor) { reset(); floor_=floor; }
        if (!visible || !valid(*visible) || !valid(viewport) ||
            !std::isfinite(preferredScale) || preferredScale<=0) return std::nullopt;
        const Rect b=*visible, v=viewport;
        const double fit=std::min((v.right-v.left)/(b.right-b.left),
                                  (v.bottom-v.top)/(b.bottom-b.top));
        double s=std::min(preferredScale,fit);
        if(last_ && !recenter) s=std::min(s,last_->scale);
        if(!std::isfinite(s) || s<=0) return std::nullopt;
        const double loX=v.left-b.left*s, hiX=v.right-b.right*s;
        const double loY=v.top-b.top*s, hiY=v.bottom-b.bottom*s;
        const double cx=(loX+hiX)*0.5, cy=(loY+hiY)*0.5;
        if(!std::isfinite(cx)||!std::isfinite(cy)) return std::nullopt;
        double x=cx,y=cy;
        if(last_ && !recenter) {
            // Preserve the screen position of the map center as closely as
            // possible when zoom changes, then clamp to a legal position.
            const double mx=b.left+(b.right-b.left)*0.5;
            const double my=b.top+(b.bottom-b.top)*0.5;
            x=last_->tx+(last_->scale-s)*mx;
            y=last_->ty+(last_->scale-s)*my;

        }
        // Immediate correction is intentional: visible tiles must never clip.
        x=loX<=hiX?std::clamp(x,loX,hiX):cx;
        y=loY<=hiY?std::clamp(y,loY,hiY):cy;
        last_=MapTransform{s,x,y}; return last_;
    }
};
} // namespace isaac_flash
