#include "thor_map_motion.h"
#include <cassert>
#include <iostream>
#include <limits>
#include <random>
using namespace isaac_flash;
static void fits(MapTransform t,Rect b,Rect v){
    auto p=t.apply({b.left,b.top}),q=t.apply({b.right,b.bottom});
    assert(p.x>=v.left-1e-7 && p.y>=v.top-1e-7 && q.x<=v.right+1e-7 && q.y<=v.bottom+1e-7);
}
int main(){
    Rect v{20,130,620,530}, b{0,0,100,20}; MapMotion m;
    auto a=m.update(1,b,v,3,0).value(); assert(a.scale==3);
    Rect wide{-100,-10,200,30};
    auto c=m.update(1,wide,v,3,.067).value(); assert(c.scale==2); fits(c,wide,v);
    auto d=m.update(1,b,v,3,.134).value(); assert(d.scale==2); fits(d,b,v);
    auto e=m.update(1,b,v,3,.201,true).value(); assert(e.scale>2&&e.scale<3); fits(e,b,v);
    for(int i=0;i<20;i++) { e=m.update(1,b,v,3,.268+i*.067).value(); fits(e,b,v); }
    assert(e.scale>2.999);
    assert(m.update(2,b,v,3,2).value().scale==3);
    assert(!m.update(2,std::nullopt,v,3,2.1));
    assert(m.update(2,b,v,3,2.2).value().scale==3);
    assert(!m.update(2,b,v,3,std::numeric_limits<double>::quiet_NaN()));
    std::mt19937 rng(113200); std::uniform_real_distribution<double> u(1,500), jitter(0,.2);
    double now=0;
    for(int i=0;i<2000;i++) {
        Rect r{-u(rng),-u(rng),u(rng),u(rng)};
        Rect view{20,130,320+u(rng),300+u(rng)}; now+=jitter(rng);
        auto t=m.update(3+i/50,r,view,3,now,i%19==0).value(); fits(t,r,view); assert(t.scale<=3);
        if(i%17==0)m.suspend();
    }
    std::cout<<"PASS: safe map motion, forced fit, eased enlargement, floor/hidden/clock reset, and 2000 randomized frames\n";
}
