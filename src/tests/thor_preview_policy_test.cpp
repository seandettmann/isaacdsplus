#include "thor_preview_policy.h"
#include <cassert>
#include <iostream>
using namespace isaac_ds;
int main(){
    PreviewCadence c;
    assert(!c.due(0,false,true,15));
    assert(c.due(1,true,false,15));
    assert(!c.due(1.02,true,false,15));
    assert(c.due(1.02,true,true,15));
    c.busy(1.02,1./60);
    assert(!c.due(1.03,true,false,15));
    assert(c.due(1.037,true,false,15));
    assert(!c.due(1.03,false,true,15));
    assert(c.due(1.04,true,false,15));
    for(int i=0;i<10;++i)c.measured(2+i,0.02,1./60,15);
    assert(c.rate()==5);
    assert(!c.due(11.1,true,false,15));
    assert(c.due(11.21,true,false,15));
    for(int i=0;i<300;++i)c.measured(12+i,0.001,1./60,15);
    assert(c.rate()==15);
    assert(!c.due(400,false,false,30));
    assert(c.due(401,true,false,30)); assert(c.rate()==30);
    assert(!c.due(401.01,true,false,1)); assert(c.rate()==5);
    assert(!c.due(NAN,true,true,30));
    for(unsigned i=0;i<128;++i){
      auto s=previewStatus(i&1,i&2,i&4,i&8,i&16,i&32,i&64);
      assert((s==PreviewStatus::Split)==(i==127));
    }
    std::cout<<"PASS: bounded preview cadence, detach/reattach, epoch bypass, adaptive throttling/recovery, invalid clock and 128 diagnostic states\n";
}
