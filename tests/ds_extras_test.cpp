#include "ds_extras.h"
#include <cassert>
#include <iostream>
using namespace isaac_ds;
int main() {
    const char* ids[]={"mods","runs","challenges","genesis","saves"};
    for(int i=0;i<5;++i) for(auto game:{"og","wotl","eternal"}) {
        auto arg=extraTarget(10+i,game);
        assert(takeExtra(arg)==ids[i] && arg==game);
        assert(takeExtra(arg).empty() && arg==game);
    }
    for(auto arg:{"ds-atlas:","ds-atlas:eternal","ds-atlas:5:og","ds-atlas:4:"}) {
        std::string value=arg;
        assert(takeExtra(value).empty() && value.empty());
    }
    assert(!extraTool(-1) && !extraTool(2) && !extraTool(15));
    std::cout<<"Direct tool routes and edition round trips passed\n";
}
