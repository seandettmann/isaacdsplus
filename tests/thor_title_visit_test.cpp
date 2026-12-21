#include "thor_title_visit.h"
#include <cassert>
int main() {
    isaac_ds::TitleVisit v;
    v.update(false,false); // intro
    assert(!v.due(1,558) && !v.due(1,0) && !v.menuDue(1,558));
    v.update(false,false);
    assert(!v.due(2,558) && v.photo==-1);
    v.update(true,false);
    assert(v.due(1,558) && !v.due(1,0) && !v.menuDue(1,558));
    v.photo=4;
    assert(!v.menuDue(1,558));
    v.sentGeneration=1;
    v.update(true,false);
    assert(!v.due(1,558) && v.menuDue(1,558) && v.photo==4);
    v.menuGeneration=1;
    v.update(true,false);
    assert(!v.menuDue(1,558));
    v.update(false,false); // loading or display reconnect
    assert(!v.due(1,558) && v.due(2,558) && !v.menuDue(2,558) && v.photo==4);
    v.sentGeneration=2;
    assert(v.menuDue(2,558));
    v.update(false,true);
    assert(!v.due(2,558) && !v.menuDue(2,558));
    v.update(false,false); // pause
    assert(!v.due(2,558) && !v.menuDue(2,558));
    v.update(true,false);
    assert(v.due(2,558) && v.photo==-1);
    isaac_ds::TitleVisit skipped;
    skipped.update(true,false);
    assert(skipped.due(1,558));
    skipped.update(false,true);
    skipped.update(false,false);
    assert(!skipped.due(1,558) && !skipped.menuDue(1,558));
}
