#include "ds_extras.h"
#include <cassert>
#include <iostream>
using namespace isaac_ds;
int main() {
    for(auto game:{"og","wotl","eternal"}) {
        auto arg=extraTarget(11,game);
        assert(takeExtra(arg)=="runs" && arg==game);
        assert(takeExtra(arg).empty() && arg==game);
    }
    for(int i=-1;i<=15;++i)if(i!=11){
        assert(!extraTool(i) && extraTarget(i,"og").empty());
        auto old="ds-atlas:"+std::to_string(i-10)+":og";
        assert(takeExtra(old).empty() && old.empty());
    }
    for(auto arg:{"ds-atlas:","ds-atlas:eternal","ds-atlas:1:","ds-atlas:1:ds-editions","ds-atlas:1:og:4"}) {
        std::string value=arg;
        assert(takeExtra(value).empty() && value.empty());
    }
    std::cout<<"Only Run History can launch, preserving each edition\n";
}
