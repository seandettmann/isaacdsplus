#include "ds_display_settings.h"
#include <cassert>
#include <iostream>
int main(){for(int p=-100;p<1000;p++){int m=p&3,r=p>=0?p/4:0;bool valid=p>=0&&m<3&&(r==0||(r>=5&&r<=30));assert(ds::validDisplaySettings(p)==valid);for(bool initial:{false,true}){bool split=initial,touch=true;int rate=15;ds::applyDisplaySettings(p,split,touch,rate);assert(split==(valid&&m==2?true:valid&&m==1?false:initial));assert(touch==!(valid&&m==2));assert(rate==(valid&&r?r:15));}}std::cout<<"PASS: exhaustive startup override wire, INI preservation, controller-only split\n";}
