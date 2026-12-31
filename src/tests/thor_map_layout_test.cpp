#include "thor_map_layout.h"
#include <cassert>
#include <iostream>
#include <random>
using namespace isaac_flash;
static bool near(double a,double b){return std::abs(a-b)<1e-7;}
static void fits(MapTransform t,Rect b,Rect v){
    auto p=t.apply({b.left,b.top}),q=t.apply({b.right,b.bottom});
    assert(p.x>=v.left-1e-7 && p.y>=v.top-1e-7 && q.x<=v.right+1e-7 && q.y<=v.bottom+1e-7);
    auto r=t.inverse(p); assert(near(r.x,b.left)&&near(r.y,b.top));
}
int main(){
    const Rect v{40,180,1200,1040}; MapLayout m;
    Rect small{0,0,75,30}; auto a=m.update(1,small,v,8).value(); assert(near(a.scale,8)); fits(a,small,v);
    auto b=m.update(1,small,v,8).value(); assert(near(a.tx,b.tx)&&near(a.ty,b.ty));
    Rect next{-25,0,75,30}; auto c=m.update(1,next,v,8).value(); assert(near(c.scale,8)); assert(near(c.tx,b.tx)); fits(c,next,v);
    Rect large{-50,-40,200,100}; auto d=m.update(1,large,v,8).value(); assert(d.scale<a.scale); fits(d,large,v);
    auto e=m.update(1,small,v,8).value(); assert(near(e.scale,d.scale)); fits(e,small,v);
    auto f=m.update(1,small,v,8,true).value(); assert(near(f.scale,8));
    m.update(1,large,v,8); auto g=m.update(2,small,v,8).value(); assert(near(g.scale,8));
    assert(!m.update(2,std::nullopt,v,8)); assert(!m.update(2,Rect{0,0,0,0},v,8)); assert(!m.update(2,small,v,0));
    Rect narrow{20,250,350,650}; fits(m.update(2,large,narrow,8).value(),large,narrow);
    std::mt19937 rng(2011); std::uniform_real_distribution<double> u(1,500);
    for(int i=0;i<1000;i++){
      Rect r{-u(rng),-u(rng),u(rng),u(rng)};
      auto t=m.update(3,r,v,8).value(); fits(t,r,v); assert(t.scale<=8);
    }
    std::cout<<"PASS: fixed scale, stability, auto-fit, reset, floor changes, invalid/empty bounds, resize, inverse, and 1000 randomized layouts\n";
}
