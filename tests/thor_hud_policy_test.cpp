#include "thor_hud_policy.h"
#include <cassert>
#include <iostream>
#include <limits>
#include <random>
using namespace isaac_ds;
int main(){
    ContextOverlays c{}; c[0].uid=1; c[1].uid=4;
    assert(contextFor(c,1)==&c[0] && contextFor(c,4)==&c[1]);
    assert(!contextFor(c,0) && !contextFor(c,99));
    assert(isHudContext("bar") && isHudContext("st1") && isHudContext("paus") && !isHudContext("lif"));
    for(unsigned i=0;i<16;i++) {
        bool map=i&1,hud=i&2,ctx=i&4,mask=i&8;
        assert(drawNode(Pass::Normal,map,hud,ctx,mask));
        assert(drawNode(Pass::Primary,map,hud,ctx,mask)==(mask||(!map&&(!hud||ctx))));
        assert(drawNode(Pass::Lower,map,hud,ctx,mask)==(mask||(!map&&!ctx)));
    }
    for(auto s:{MapState::Unavailable,MapState::Hidden,MapState::Visible}) {
        assert(mapEligible(s)==(s!=MapState::Unavailable));
        assert(mapReady(s,false)==(s==MapState::Hidden));
        assert(mapReady(s,true)==(s!=MapState::Unavailable));
    }
    Bounds room{0,77.5,640,480};
    auto boss=fitOverlay({120,430,520,459},room); assert(boss && boss->x==0 && boss->y==0);
    auto banner=fitOverlay({100,20,540,65},room); assert(banner&&banner->x==0&&banner->y==57.5);
    assert(!fitOverlay({0,0,640,480},room));
    assert(!fitOverlay({0,0,std::numeric_limits<double>::infinity(),10},room));
    std::mt19937 rng(42); std::uniform_real_distribution<double> pos(-1000,1000),size(1,400);
    for(int i=0;i<1000;++i){double x=pos(rng),y=pos(rng),w=size(rng),h=size(rng); Bounds b{x,y,x+w,y+h};auto r=fitOverlay(b,room);assert(r); assert(b.x0+r->x>=room.x0-1e-8&&b.y0+r->y>=room.y0-1e-8&&b.x1+r->x<=room.x1+1e-8&&b.y1+r->y<=room.y1+1e-8);}
    std::cout<<"PASS: 48 routing combinations, map visibility policy, contextual overlay placement and 1000 randomized placements\n";
}
