#pragma once
#include "swfdata.h"
#include <plutovg.h>
#include <cmath>

namespace fl {
void paintText(plutovg_canvas_t*, const TextDef*, const Mat&, const CX*);
// Existing CPU vector renderer in raster.cpp. No second GL pass or readback.
void paintShape(plutovg_canvas_t*, const ShapeDef*, const Mat&, const CX*);
}

namespace isaac_ds {
// Character numbers can shift between editions. Identify the photo sequence
// by consecutive SWF bounds in twips. Never guess an unrelated character.
struct TitleArt {
    // Four transparent strips for the lower touch overlay. Use the loaded
    // game's own outlines and advances, without packaging a font.
    static std::vector<uint32_t> labels(const fl::Movie& movie) {
        const fl::FontDef* font=nullptr;
        for (auto* c : movie.chars) {
            if (c && c->type==fl::CH_FONT) {
                auto* f=static_cast<const fl::FontDef*>(c);
                if (f->name.find("Upheaval")==0) { font=f; break; }
            }
        }
        if (!font) return {};
        const char* rows[]={"Settings","Save Management","Display & Map","Back"};
        fl::TextDef text{};
        for (int row=0; row<4; ++row) {
            float width=0;
            for (const char* p=rows[row]; *p; ++p) {
                auto it=font->codeToIdx.find(*p);
                if (it==font->codeToIdx.end() || size_t(it->second)>=font->advances.size()) return {};
                width+=font->advances[it->second];
            }
            if (!(width>0)) return {};
            float size=std::min(row==0 ? 96.f : 72.f, 598.f/width);
            float x=(640-size*width)/2;
            for (const char* p=rows[row]; *p; ++p) {
                int i=font->codeToIdx.at(*p);
                text.glyphs.push_back({i,x,row*96.f+48+size*.23f,size,0xff453736u,font->id});
                x+=size*font->advances[i];
            }
        }
        std::vector<uint32_t> pixels(640*384);
        auto* surface=plutovg_surface_create_for_data(reinterpret_cast<unsigned char*>(pixels.data()),640,384,640*4);
        auto* canvas=plutovg_canvas_create(surface);
        fl::paintText(canvas,&text,fl::Mat{},nullptr);
        plutovg_canvas_destroy(canvas);
        plutovg_surface_destroy(surface);
        return pixels;
    }

    using Shape = const fl::ShapeDef*;
    Shape wall = nullptr, paper = nullptr, pin = nullptr;
    Shape photos[8]{};

    static bool matches(Shape s, int l, int t, int r, int b) {
        return s && std::lround(s->bounds.x0*20)==l && std::lround(s->bounds.y0*20)==t &&
            std::lround(s->bounds.x1*20)==r && std::lround(s->bounds.y1*20)==b;
    }

    bool find(const fl::Movie& movie) {
        auto shape = [&](size_t i) -> Shape {
            auto* c = movie.chars[i];
            return c && c->type == fl::CH_SHAPE ? static_cast<Shape>(c) : nullptr;
        };
        for (size_t i=0; i<movie.chars.size(); ++i) {
            Shape s=shape(i);
            if (!s) continue;
            if (matches(s,0,0,13697,10371)) wall=s;
            if (matches(s,0,0,6805,8138)) paper=s;
            if (matches(s,0,0,544,480)) pin=s;
            if (i+8>movie.chars.size() || !matches(s,-2328,-2453,2387,2579) ||
                !matches(shape(i+1),-2776,-2678,2827,2829)) continue;
            bool valid=true;
            for (int j=2;j<8;++j)
                valid &= matches(shape(i+j),j<6?-2795:-3086,-2884,2839,3020);
            if (valid) for (int j=0;j<8;++j) photos[j]=shape(i+j);
        }
        return photos[0]!=nullptr;
    }

    void render(int index, int height, std::vector<uint32_t>& pixels) const {
        // Layout in original menu coordinates. Center-crop wallpaper and
        // keep the pinned stack entirely visible on shorter displays.
        pixels.assign(640*height,0xffe0dad1u);
        auto* surface=plutovg_surface_create_for_data(reinterpret_cast<unsigned char*>(pixels.data()),640,height,640*4);
        auto* canvas=plutovg_canvas_create(surface);
        double scale=std::max(640./9610,height/8370.);
        fl::Mat view{scale,0,0,scale,320-10833*scale,height*.5-17760*scale};
        if (wall) fl::paintShape(canvas,wall,view*fl::Mat{20,0,0,-20,4395,23621},nullptr);
        if (paper) fl::paintShape(canvas,paper,view*fl::Mat{20,0,0,20,7609,5692},nullptr);
        double fit=std::min(640./9610,height/8370.);
        auto place = [&](Shape s, double width, double degrees, double y, const fl::CX* tint) {
            const auto& b=s->bounds;
            double k=fit*width/(b.x1-b.x0), a=degrees*3.141592653589793/180;
            double c=k*std::cos(a), d=k*std::sin(a);
            fl::Mat m{c,d,-d,c,320,height*.5+fit*y};
            fl::paintShape(canvas,s,m*fl::Mat{1,0,0,1,-(b.x0+b.x1)/2,-(b.y0+b.y1)/2},tint);
        };
        const fl::CX ink{.624f,.651f,.655f,1,96,89,88,0};
        constexpr int angles[]={-7,7,-5,5,-5,6,-1,4};
        if (index==0) place(photos[1],5320,7,0,&ink);
        place(photos[index],index==0?4960:5510,angles[index],0,&ink);
        if (pin) place(pin,398,0,-2090,nullptr);
        plutovg_canvas_destroy(canvas);
        plutovg_surface_destroy(surface);
    }
};
}
