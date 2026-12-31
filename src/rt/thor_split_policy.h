#pragma once
#include <cstdint>
#include <limits>
#include <tuple>
namespace isaac_ds {
inline int checkedRoomId(double lev) {
    if (!(lev >= 0 && lev <= std::numeric_limits<int>::max())) return -1;
    const int id = static_cast<int>(lev);
    return lev == id ? id : -1;
}
// Native epoch is distinct from Android's presentation generation. A new run/floor/room,
// geometry, surface, or eligibility state invalidates acknowledgements from old frames.
class SplitEpoch {
    using Key=std::tuple<int,int,bool,uint32_t,int,uint32_t,uint32_t,int,uint32_t,int>;
    Key key_{};
    int token_=1;
public:
    bool update(int generation,int height,bool eligible,uint32_t run,int floor,uint32_t hud,uint32_t map,int mapState=0,uint32_t bitmap=0,int roomId=-1) {
        Key next{generation,height,eligible,run,floor,hud,map,mapState,bitmap,roomId};
        if(next==key_) return false;
        key_=next;
        invalidate();
        return true;
    }
    void invalidate() { token_=token_==std::numeric_limits<int>::max()?1:token_+1; }
    int token() const { return token_; }
};
// The upper pass must be stable before the first lower draw and across
// room/epoch changes. Acknowledgements describe lower health only.
constexpr bool cleanPrimary(bool requested, int height, bool gameFrame, bool stock, bool touch) {
    return requested && height > 0 && gameFrame && stock && !touch;
}
}
