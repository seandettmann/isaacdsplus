#include "ds_achievement_observer.h"
#include <cassert>
#include <iostream>
using namespace isaac_ds;
static SecretFlags flags(std::initializer_list<size_t> indexes) {SecretFlags f;for(auto i:indexes)f.set(i);return f;}
int main(){
    CandidateObserver o;
    // Imported baseline must not become a new unlock batch.
    o.begin(flags({1,2})); assert(o.committed(flags({1,2}),true).none()); assert(!o.dirty());
    assert(o.committed(flags({1,2,4}),true)==flags({4})); assert(o.dirty());
    assert(o.committed(flags({1,2,4}),true).none()); assert(o.dirty()); // retry after failed ledger write
    o.persisted(); assert(!o.dirty());
    // No candidates from ineligible sessions or unknown/malformed baseline.
    assert(o.committed(flags({1,2,4,8}),false).none());
    assert(o.committed(flags({1,2,4,8}),true).none());
    assert(o.committed(std::nullopt,true).none());
    assert(o.committed(flags({1,2,4,8,10}),true).none());
    assert(o.committed(flags({1,2,4,8,10,11}),true)==flags({11}));
    o.invalidate(); assert(o.committed(flags({1,2,4,8,10,11,12}),true).none());
    auto previous=o.candidates();
    // Restart, imported save, dedupe even after deletion/re-earning.
    o.begin(flags({1}),previous); assert(!o.dirty());
    assert(o.committed(flags({1,4}),true).none());
    assert(o.committed(flags({1,4,13}),true)==flags({13}));
    // A new save with no prior trustworthy flags establishes a baseline.
    o.begin(std::nullopt); assert(o.committed(flags({1}),true).none());
    assert(o.committed(flags({1,2}),true)==flags({2}));
    for(auto ed:{"og","wotl","eternal"}) {
        // A short baseline has a hole at 2 and an absent final slot. Only
        // slot 1 was explicitly locked, even if all four are true later.
        const size_t last = slotsFor(ed)-1;
        SecretSnapshot sparse;
        sparse.observe(1,false);
        sparse.observe(3,true);
        o.begin(sparse);
        SecretSnapshot expanded;
        for(size_t i : {size_t(1),size_t(2),size_t(3),last}) expanded.observe(i,true);
        assert(o.committed(expanded,true)==flags({1}));
        assert(o.pending()==flags({1}));
        o.persisted();
        // A gap breaks the chain for that slot alone, including when
        // the last known value before the gap was false.
        SecretSnapshot locked;
        locked.observe(2,false);
        locked.observe(last,false);
        assert(o.committed(locked,true).none());
        SecretSnapshot hole;
        hole.observe(last,false);
        assert(o.committed(hole,true).none());
        assert(o.committed(expanded,true)==flags({last}));
        assert(o.committed(locked,true).none());
        assert(o.committed(expanded,true)==flags({2}));
        assert(o.pending()==flags({2,last}));
        assert(o.candidates()==flags({1,2,last}));
        assert(decodeCandidates(ed,encodeCandidates(ed,o.candidates()))==o.candidates());
        auto bits=flags({1,4,slotsFor(ed)-1}); auto bytes=encodeCandidates(ed,bits);
        assert(decodeCandidates(ed,bytes)==bits);
        assert(!decodeCandidates(ed,bytes+"x"));
        assert(!decodeCandidates(ed,bytes.substr(0,bytes.size()-1)));
        auto bad=bytes;bad[bad.size()-2]='x';assert(!decodeCandidates(ed,bad));
        assert(!decodeCandidates("bogus",bytes));
    }
    assert(encodeCandidates("og",flags({65})).empty());
    assert(encodeCandidates("wotl",flags({99})).empty());
    assert(!decodeCandidates("og",encodeCandidates("eternal",flags({113}))));
    std::cout<<"PASS: sparse and imported baselines, explicit false-to-true committed candidates, deduplication, ineligible saves, invalidation, retry, restart and strict edition ledger serialization\n";
}
