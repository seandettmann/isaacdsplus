#include "ds_map_settings.h"
#include "thor_map_motion.h"
#include <cassert>
#include <iostream>
int main(){for(int p=-100;p<100;p++){auto s=ds::mapSettings(p);bool valid=p>=0&&p<=10&&(p&3)!=3;int z=valid?p&3:0,b=valid?p>>2:0;assert(s.scale==(z==1?2.25:z==2?6.0:3.0));assert(s.fit==(z==2));assert((s.shadeR>0)==(b!=0));isaac_flash::MapMotion m;isaac_flash::Rect v{20,120,620,540};for(int k=1;k<50;k++){isaac_flash::Rect r{-k*1.,-k*1.,k*30.,k*20.};auto t=m.update(1,r,v,s.scale,k*.1,s.fit);assert(t);auto a=t->apply({r.left,r.top}),c=t->apply({r.right,r.bottom});assert(a.x>=v.left-1e-8&&a.y>=v.top-1e-8&&c.x<=v.right+1e-8&&c.y<=v.bottom+1e-8);}}std::cout<<"PASS: map appearance wire and containment across 9 valid styles and invalid values\n";}
