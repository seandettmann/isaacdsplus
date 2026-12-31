#include "ds_feedback.h"
#include "ds_achievement_observer.h"
#include <cassert>
#include <iostream>
using namespace isaac_ds;
int main(){
    Feedback f; assert(f.warning()==SaveWarning::None);
    f.failed(); assert(f.warning()==SaveWarning::Failed); f.committed(); assert(f.warning()==SaveWarning::None);
    f.failed(true); f.failed(); f.committed(); assert(f.warning()==SaveWarning::Blocked);
    f.publish(1); f.publish(3); assert(f.take()==4); assert(f.take()==0);
    f.publish(200); f.publish(1); assert(f.take()==114);
    Notice n; assert(n.text(0).empty()); n.add(1,1); assert(n.text(1)=="LOCAL SECRET SAVED");
    n.add(2,3); assert(n.text(6)=="3 LOCAL SECRETS SAVED"); assert(n.text(7).empty());
    n.add(500,8); assert(n.text(8)=="114 LOCAL SECRETS SAVED"); assert(n.text(NAN).empty());
    CandidateObserver o; SecretFlags flags; o.begin(flags); flags.set(1); o.committed(flags,true);
    assert(o.pending().count()==1); o.committed(flags,true); assert(o.pending().count()==1); o.persisted(); assert(o.pending().none());
    std::cout<<"PASS: sticky save warnings, bounded notification batches, expiry, and retry-safe persisted candidate delta\n";
}
