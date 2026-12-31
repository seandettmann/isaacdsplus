#include "thor_split_policy.h"
#include <cassert>
#include <iostream>
using namespace isaac_ds;
int main(){
  for(unsigned i=0;i<32;i++)
    assert(cleanPrimary(i&1,(i&2)?500:0,i&4,i&8,i&16)==(i==15));
  assert(cleanPrimary(true,558,true,true,false)); // first frame, no map or acknowledgement
  assert(!cleanPrimary(true,0,true,true,false)); // disconnect
  assert(!cleanPrimary(true,558,false,true,false)); // menu
  SplitEpoch e; assert(e.update(1,560,true,1,1,100,101)); int first=e.token();
  assert(!e.update(1,560,true,1,1,100,101)); assert(first==e.token());
  assert(e.update(1,560,false,1,1,100,101)); assert(first!=e.token());
  assert(e.update(1,560,true,1,1,100,101));
  assert(e.update(2,560,true,1,1,100,101)); // reattach same dimensions
  assert(e.update(2,540,true,1,1,100,101)); // resize
  assert(e.update(2,540,true,2,1,100,101)); // new run, same floor
  assert(e.update(2,540,true,2,2,100,101)); // next floor
  assert(e.update(2,540,true,2,2,102,101)); // HUD replaced
  assert(e.update(2,540,true,2,2,102,103)); // map replaced
  assert(e.update(2,540,true,2,2,102,103,1)); // explicit map visibility state changes
  assert(e.update(2,540,true,2,2,102,103,2));
  assert(e.update(2,540,true,2,2,102,103,2,200)); // bitmap child replaced
  assert(e.update(2,540,true,2,2,102,103,2,201));
  assert(checkedRoomId(0)==0 && checkedRoomId(35)==35);
  assert(checkedRoomId(-1)==-1 && checkedRoomId(2.5)==-1);
  assert(checkedRoomId(std::numeric_limits<double>::quiet_NaN())==-1);
  assert(checkedRoomId(std::numeric_limits<double>::infinity())==-1);
  assert(e.update(2,540,true,2,2,102,103,2,201,35));
  first=e.token();
  assert(!e.update(2,540,true,2,2,102,103,2,201,35));
  assert(e.update(2,540,true,2,2,102,103,2,201,36)); // same map bitmap, next room
  assert(first!=e.token());
  first=e.token(); e.invalidate(); assert(first!=e.token());
  std::cout<<"PASS: 32 primary routing combinations and epoch invalidation scenarios\n";
}
