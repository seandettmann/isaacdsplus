// Host test. Use the actual Continuum codec and platform file operations.
#include <cassert>
#include <filesystem>
#include <fstream>
#define __ANDROID__ 1
#include "../rt/mod_continuum.cpp"
namespace fl {
namespace protos { Object *array = nullptr, *object = nullptr; }
const KnownGame* g_game = nullptr;
std::string g_modsSaveDir;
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
    for (size_t n = 0; n < w.out.size(); ++n) {
        RunValues partial;
        assert(!decodeRun(w.out.substr(0,n), 3, partial));
    }
    for (auto bad : {"3:levdnan;", "5:chapsdinf;", "4:levzu"}) {
        RunValues out;
        assert(!decodeRun(w.out + bad, 4, out));
    }
    for(auto extra : {"3:levd3;", "7:clabRunt", "7:clabRund2;"}) {
        RunValues invalid;
        assert(!decodeRun(w.out+extra,4,invalid));
    }
    for (auto tag : {"og","wotl","eternal"}) {
        KnownGame edition{nullptr,tag,0,0,nullptr};
        g_game = &edition;
        g_modsSaveDir=dir+"/";
        auto path=savePath();
        // The tagged 0.1.0 writer emitted these synthetic cyclic room fixtures.
        auto checksum=game()=="og"?"3764352154":game()=="wotl"?"3869950802":"1878724427";
        std::ofstream(path)<<"dsplus 1 "<<checksum<<"\ncontinuum 1\ngame "<<game()
            <<"\ngone 0\nspawn 320 280\nvars 3 37\n4:levzA2;d7;r0;-0;3:levd42;5:chapsd2;";
        auto legacy=readSave(path);
        RunValues old;
        assert(legacy.ok && !legacy.modded && decodeRun(legacy.vars,legacy.nvars,old));
        assert(old[1].second.n==42 && old[2].second.n==2);
        assert(suspend::consume(path));
        // Synthetic test.33 native history header. A backup alone is a valid slot.
        auto previous=game()=="og"?"138326985":game()=="wotl"?"611969409":"2466900042";
        std::ofstream(path+".bak")<<"dsplus 1 "<<previous<<"\ncontinuum 1\ngame "<<game()
            <<"\ngone 0\nspawn 320 280\ndshistory sample\nvars 3 37\n4:levzA2;d7;r0;-0;3:levd42;5:chapsd2;";
        auto recent=readSave(path+".bak");
        RunValues room;
        assert(continuumHasSave() && recent.ok && !recent.modded && recent.basementory=="sample");
        assert(decodeRun(recent.vars,recent.nvars,room) && room[1].second.n==42 && room[2].second.n==2);
        assert(suspend::consume(path));
        assert(!continuumHasSave());
        s_resume=1; assert(continuumResuming());
        s_resume=0; assert(!continuumResuming());
        auto data = "continuum 1\ngame " + game() + "\nspawn 320 280\nvars 3 " + std::to_string(w.out.size()) + "\n" + w.out;
        assert(!suspend::save(dir+"/missing/run",data));
        for(auto header:{"gone 2","bumba 10","dsmod 0","spawn 1 2","gone 1\nbumba 1"}) {
            auto invalid=data;
            invalid.insert(invalid.find("vars "),std::string(header)+"\n");
            std::ofstream(path)<<invalid;
            assert(!readSave(path).ok);
            std::filesystem::remove(path);
        }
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
        // Damaged legacy primary must not prevent fallback to a valid backup.
        std::ofstream(path+".bak") << data;
        for (auto spawn : {"bad", "320", "320 280 extra", "nan 280", "320 inf"}) {
            auto broken = data;
            broken.replace(broken.find("320 280"), 7, spawn);
            std::ofstream(path) << broken;
            assert(!readSave(path).ok && readSave(path+".bak").ok);
        }
        std::filesystem::remove(path);
        assert(continuumHasSave() && suspend::occupied(path) && !suspend::save(path,data));
        assert(suspend::consume(path));
        for(auto tag:{"dshistory ","basementory ","dsmod 1\ndshistory "}) {
            auto marked=data;
            marked.insert(marked.find("vars "),std::string(tag)+"run-data\n");
            assert(suspend::save(path,marked));
            auto saved=readSave(path);
            assert(saved.ok && saved.basementory=="run-data");
            assert(saved.modded==(std::string(tag)!="dshistory "));
            assert(suspend::consume(path));
        }
        auto history=data;
        history.insert(history.find("vars "), "dsmod 1\nbasementory sample-record\n");
        assert(suspend::save(path,history));
        assert(readSave(path).modded && readSave(path).basementory=="sample-record" && readSave(path).vars==w.out);
        assert(suspend::consume(path));
        std::ofstream(path) << data;
        assert(readSave(path).ok);
        assert(suspend::consume(path));
    }
    assert(std::filesystem::remove(dir));
}
