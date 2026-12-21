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
    for (int w : {320,640,960}) for (int h : {240,480,557,558,960}) {
        auto fit=LowerHud::fit(w,h);
        assert(fit.x==0 && fit.scale*640==w);
        assert(fit.height==std::ceil(77.5*fit.scale) && fit.height<=h-96);
    }
    auto placed=[](const LowerHud& strip,uint32_t uid,Bounds b) {
        auto* p=strip.find(uid);
        assert(p && p->scale>0);
        Bounds r{b.x0*p->scale+p->x,b.y0*p->scale+p->y,
                 b.x1*p->scale+p->x,b.y1*p->scale+p->y};
        assert(r.x0>=0 && r.x1<=640 && r.y0>=0 && r.y1<=LowerHud::height);
        return r;
    };
    // Native coin, bomb, key and edit field bounds in their parent spaces.
    Bounds icons[]={{-14.1,-27.6,3.9,-10.5},{-14.8,-9.05,3.75,9.94},{252,50,267,69}};
    for (int trinkets=0;trinkets<=2;++trinkets) for (int pockets=0;pockets<=2;++pockets) {
        LowerHud strip;
        for (int col=0;col<3;++col) {
            Bounds digits{279.45,11.2+col*19.65,305.25,35.3+col*19.65};
            strip.pickup(1+col,icons[col],col,false);
            strip.pickup(4+col,digits,col,true);
            auto icon=placed(strip,1+col,icons[col]), label=placed(strip,4+col,digits);
            assert(icon.y1<label.y0 && icon.x0>140 && label.x1<305);
            assert(std::abs(icon.x0+icon.x1-label.x0-label.x1)<1e-6);
        }
        for (int pocket=0;pocket<2;++pocket) {
            int count=pocket?pockets:trinkets;
            unsigned id=pocket?10:8;
            Bounds art{11,77,46,112};
            for (int i=0;i<count;++i) strip.inventory(id+i,art,pocket,count==2,i==1);
            assert(bool(strip.find(id))==(count>0) && bool(strip.find(id+1))==(count==2));
            if (!count) continue;
            auto main=placed(strip,id,art);
            assert(main.x0>(pocket?535:450) && main.x1<(pocket?638:535));
            if (count==2) {
                auto other=placed(strip,id+1,art);
                assert(other.x0<main.x1 && other.x1>main.x1);
                assert(other.y0<main.y1 && other.y1>main.y0);
                assert(other.x1<(pocket?638:535));
            }
        }
        strip.inventory(12,{},false,false,false);
        assert(!strip.find(12));
    }
    std::cout<<"PASS: fixed HUD across 15 viewports, pickup alignment and 9 inventory layouts\n";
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
    for (int slot : {0,1,3}) {
        for (Bounds box : {Bounds{120,14,520,43},Bounds{80,430,1160,490}}) {
            ContextOverlays out{};
            std::array<Bounds,4> boxes{};
            boxes[slot]=box;
            placeOverlays(out,boxes,room);
            auto o=out[slot];
            assert(std::abs(o.scale*box.y0+o.dy-101.65)<1e-8);
            assert(std::abs(o.scale*(box.x0+box.x1)/2+o.dx-320)<1e-8);
            assert(o.scale*(box.x1-box.x0)<=512.00001);
            assert(o.scale==(box.x1==520 ? 1.0 : 512.0/1080));
        }
    }
    for (int slot : {1,3}) for (double width : {36.,220.,464.,720.}) {
        ContextOverlays banners{};
        std::array<Bounds,4> boxes{};
        boxes[slot]={-200,380,900,430};
        boxes[0]={120,14,520,43};
        auto& banner=banners[slot];
        fitBanner(banner,boxes[slot],{30,0,30+width,20},42,{-200,380,900,430},640);
        placeOverlays(banners,boxes,room);
        double drawn=1100*banner.art.stretch*banner.scale;
        assert(std::abs(drawn-std::min(width+48,512.))<1e-8);
        assert(std::abs(drawn-width*banner.scale-48)<1e-8);
        assert(std::abs((30+width/2)*banner.scale+banner.dx-320)<1e-8);
        assert(width>464 || banner.scale==1);
        assert(banners[0].scale==1 && !banners[0].art.uid);
    }
    ContextOverlays out{};
    placeOverlays(out,{{{120,14,520,43},{100,420,540,465},{0,0,640,480},{}}},room);
    assert(out[0].dy+14>out[1].dy+465);
    assert(out[2].scale==1 && out[2].dy==0);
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
