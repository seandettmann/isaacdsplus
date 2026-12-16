#include "thor_title_visit.h"
#include <cassert>
int main() {
    isaac_ds::TitleVisit v;
    v.update(false,false);
    assert(!v.due(1,558));
    v.update(true,false);
    assert(!v.due(1,0) && v.due(1,558));
    v.photo=4;
    v.sentGeneration=1;
    v.update(true,false);
    assert(!v.due(1,558));
    v.update(false,false); // loading
    assert(!v.due(1,558) && v.due(2,558) && v.photo==4);
    v.update(false,true);
    assert(!v.due(2,558));
    v.update(false,false); // pause
    assert(!v.due(2,558));
    v.update(true,false);
    assert(v.due(2,558) && v.photo==-1);
}
