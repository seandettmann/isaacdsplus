#include "thor_hud_policy.h"
#include <cassert>
#include <iostream>
#include <limits>
#include <random>
using namespace isaac_ds;
static void testHearts(){
    HeartGrid grid;
    assert(!grid.cell(0) && !grid.cell(1));
    assert(HeartGrid::slot("h0")==0 && HeartGrid::slot("h11")==11);
    assert(HeartGrid::slot("h12")==12 && HeartGrid::slot("hud")==-1);
    assert(HeartGrid::slot("h")==-1 && HeartGrid::slot("h-1")==-1);
    for (int count=1;count<=12;++count) {
        grid.ids[count-1]=count;
        double expected=count<=3?2.:count==4?1.5:count==5?1.2:1.;
        for (int i=0;i<count;++i) {
            auto cell=grid.cell(i+1);
            assert(cell && cell->scale==expected);
            double x=cell->x,y=cell->y;
            assert(x>=0 && x+25*expected<=162 && y>=0 && y+20*expected<=45);
            if (i%6) assert(grid.cell(i)->x+25*expected<x);
            if (i>=6) {
                auto above=grid.cell(i-5);
                assert(above->x==x && above->y+20<y);
            }
        }
        assert(!grid.cell(13));
        if(count<=6)assert(std::abs(grid.cell(1)->x+grid.cell(count)->x+25*expected-162)<1e-6);
    }
    grid.ids={11,0,13,14};
    auto before=grid.cell(13);
    grid.ids[1]=12;
    assert(before->scale==2 && grid.cell(13)->scale==1.5);
    grid.ids[1]=0;
    assert(grid.cell(13)->x==before->x);
    std::cout<<"PASS: zero to twelve hearts, two rows, sparse slots and stable return\n";
}
int main(){
    testHearts();
    LowerHud strip;
    strip.include({0,0,640,77.5});
    auto thor=strip.fit(640,557);
    assert(thor.scale==1.8 && thor.height==141);
    assert(std::abs(412*thor.scale+thor.x-320)<1e-6);
    strip.include({565,29,636,71}); // extra hearts
    strip.include({203,74,261,119}); // pocket
    for(int w : {320,640,960}) for(int h : {240,480,557,558,960}){
        auto fit=strip.fit(w,h);
        assert(203*fit.scale+fit.x>=0 && 636*fit.scale+fit.x<=w);
        assert(fit.height>=119*fit.scale && fit.height<=h-96);
    }
    std::cout<<"PASS: lower HUD fit, extra hearts and pocket across 15 viewports\n";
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
    // A pause backdrop spans the old HUD strip. It must not cancel the
    // independent boss or pickup offsets when they share a frame.
    auto pause=fitOverlay({0,0,640,480},room);
    assert(pause && pause->x==0 && pause->y==0);
    auto wide=fitOverlay({-12,10,652,63},room);
    assert(wide && wide->x==0 && wide->y==67.5);
    auto tall=fitOverlay({-5,-10,630,490},room);
    assert(tall && tall->x==5 && tall->y==0);
    auto topBar=fitOverlay({250,14,390,41},room);
    assert(topBar && topBar->x==0 && topBar->y==63.5);
    assert(!fitOverlay({0,0,0,0},room));
    assert(!fitOverlay({0,0,std::numeric_limits<double>::infinity(),10},room));
    std::mt19937 rng(42); std::uniform_real_distribution<double> pos(-1000,1000),size(1,400);
    for(int i=0;i<1000;++i){double x=pos(rng),y=pos(rng),w=size(rng),h=size(rng); Bounds b{x,y,x+w,y+h};auto r=fitOverlay(b,room);assert(r); assert(b.x0+r->x>=room.x0-1e-8&&b.y0+r->y>=room.y0-1e-8&&b.x1+r->x<=room.x1+1e-8&&b.y1+r->y<=room.y1+1e-8);}
    std::cout<<"PASS: 48 routing combinations, map visibility policy, contextual overlay placement and 1000 randomized placements\n";
}
