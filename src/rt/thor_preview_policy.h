#pragma once
#include <algorithm>
#include <cmath>
namespace isaac_ds {
// Limit expensive GL readbacks to a configurable cap. Never render while no
// presentation/gameplay is available. A topology/epoch change bypasses the cap.
// A slow readback reduces cadence, then cautiously recovers after cheap frames.
class PreviewCadence {
    double next_=0, effective_=15;
    int cheap_=0;
    bool active_=false;
public:
    bool due(double now,bool active,bool changed,int cap) {
        if(!active || !std::isfinite(now)) {active_=false; next_=0; cheap_=0; return false;}
        cap=std::clamp(cap,5,30);
        if(!active_) {effective_=cap; cheap_=0;}
        effective_=std::clamp(effective_,5.0,(double)cap);
        bool draw=!active_||changed||now>=next_;
        active_=true;
        if(draw) next_=now+1.0/effective_;
        return draw;
    }
    // A busy mailbox did no GPU work. Retry after one primary tick instead
    // of losing a full preview interval following a room or display change.
    void busy(double now,double period) {
        if(active_ && std::isfinite(now) && std::isfinite(period) && period>0)
            next_=std::min(next_,now+period);
    }
    void measured(double now,double seconds,double primaryPeriod,int cap) {
        if(!active_||!std::isfinite(seconds)||!std::isfinite(now)||!std::isfinite(primaryPeriod)||seconds<0||primaryPeriod<=0) return;
        cap=std::clamp(cap,5,30);
        // At 60 Hz a 6 ms readback is substantial. Reduce update rate, not resolution.
        if(seconds>primaryPeriod*0.35) {effective_=std::max(5.0,effective_*0.75); cheap_=0;}
        else if(seconds<primaryPeriod*0.15) {
            if(++cheap_>=30) {effective_=std::min((double)cap,effective_+1);cheap_=0;}
        } else cheap_=0;
        // 5 Hz minimum stays below the existing 350 ms acknowledgement expiry.
        next_=now+1.0/effective_;
    }
    double rate() const {return effective_;}
};
enum class PreviewStatus { Detached, NotPlaying, Mirror, Incompatible, RenderFailed, AwaitingAck, Split };
constexpr PreviewStatus previewStatus(bool attached,bool playing,bool requested,bool eligible,bool frame,bool map,bool ack) {
    if(!attached) return PreviewStatus::Detached;
    if(!playing) return PreviewStatus::NotPlaying;
    if(!requested) return PreviewStatus::Mirror;
    if(!eligible) return PreviewStatus::Incompatible;
    if(!frame||!map) return PreviewStatus::RenderFailed;
    return ack?PreviewStatus::Split:PreviewStatus::AwaitingAck;
}
constexpr const char* statusName(PreviewStatus s) {
    switch(s){
        case PreviewStatus::Detached:return "detached";
        case PreviewStatus::NotPlaying:return "not-playing";
        case PreviewStatus::Mirror:return "mirror";
        case PreviewStatus::Incompatible:return "incompatible";
        case PreviewStatus::RenderFailed:return "render-failed";
        case PreviewStatus::AwaitingAck:return "awaiting-ack";
        case PreviewStatus::Split:return "split";
    }
    return "unknown";
}
}
