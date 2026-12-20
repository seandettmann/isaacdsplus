// Host test. Use the actual Continuum codec and platform file operations.
#include <cassert>
#include <filesystem>
#include <fstream>
#define __ANDROID__ 1
#include "../rt/mod_continuum.cpp"
namespace fl {
namespace protos { Object *array = nullptr, *object = nullptr; }
const KnownGame* g_game = nullptr;
}
int main() {
    using namespace fl;
    char temp[] = "/tmp/ds-suspend-XXXXXX";
    assert(mkdtemp(temp));
    std::string dir(temp);
    Writer w;
    Array map;
    map.el = {Value(7.0), Value((Object*)&map)};
    w.str("levz"); w.val(Value((Object*)&map));
    w.str("lev"); w.val(Value(42.0));
    w.str("chaps"); w.val(Value(2.0));
    RunValues values;
    assert(decodeRun(w.out, 3, values));
    auto restored = static_cast<Array*>(values[0].second.o);
    assert(restored->el[0].n == 7 && restored->el[1].o == restored);
    for (auto bad : {w.out.substr(0,w.out.size()-1), w.out+"x", std::string("1:xr4;"), std::string("1:xA1000000;")}) {
        RunValues out;
        assert(!decodeRun(bad, 3, out));
    }
    for (auto tag : {"og","wotl","eternal"}) {
        KnownGame edition{nullptr,tag,0,0,nullptr};
        g_game = &edition;
        auto path = dir + "/" + tag;
        auto data = "continuum 1\ngame " + game() + "\nspawn 320 280\nvars 3 " + std::to_string(w.out.size()) + "\n" + w.out;
        assert(!suspend::save(dir+"/missing/run",data));
        std::ofstream(path+".tmp") << "interrupted";
        assert(!suspend::occupied(path));
        assert(suspend::save(path,data));
        assert(!suspend::save(path,"overwrite"));
        assert(suspend::read(path,"wrong").empty());
        assert(readSave(path).vars == w.out);
        std::ofstream(path, std::ios::app) << "x";
        assert(!readSave(path).ok && readSave(path+".bak").ok);
        assert(suspend::occupied(path));
        assert(suspend::consume(path) && !suspend::occupied(path));
        std::ofstream(path) << data;
        assert(readSave(path).ok);
        assert(suspend::consume(path));
    }
    assert(std::filesystem::remove(dir));
}
