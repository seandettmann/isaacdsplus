#pragma once
namespace ds {
struct MapSettings { double scale; float shadeR, shadeG, shadeB; bool fit; };
constexpr MapSettings mapSettings(int wire) {
    if(wire<0 || wire>10 || (wire&3)==3) wire=0;
    int size=wire&3, background=wire>>2;
    return {size==1?2.25:size==2?6.0:3.0,
      background==1?0.075f:background==2?0.12f:0.0f,
      background==1?0.075f:background==2?0.075f:0.0f,
      background==1?0.075f:background==2?0.045f:0.0f,size==2};
}
}
