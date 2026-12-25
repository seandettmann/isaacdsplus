// Compile the actual editor and pages. Serialize raster jobs in the windowless test.
#include "../rt/atlas/sec_saves.cpp"
#include "../rt/ds_atlas.h"
#include <functional>
namespace fl {
int atlasThreads() { return 0; }
void atlasParallelFor(int n,const std::function<void(int)>& draw) {
    for(int i=0;i<n;++i)draw(i);
}
}
#include <cassert>
#include <cstdio>
#include <filesystem>
#include <set>
static void testLower(const atlas::Env& env) {
    atlas::App app(env);
    double now=1;
    atlas::LowerAtlas lower;
    auto key = [&](int k) {
        atlas::Input in; in.nav={k}; in.now=now++;
        return lower.route(app,in,0);
    };
    auto tap = [&](int x,int y) {
        atlas::Input in; in.now=now++;
        return lower.route(app,in,1+y*640+x);
    };
    auto render = [&] {
        auto px=lower.draw(app,true);
        int white=0;
        for(int j=0;j<640*558;j++) if(px[j]==0xffffffff) ++white;
        assert(white>500 && white<640*558/3);
        assert(!lower.draw(app));
    };
    render();
    assert(lower.arrow/640==139);
    assert(tap(320,518) && lower.upper);
    assert(tap(320,518) && !lower.upper);
    assert(tap(345,139) && app.current=="mods");
    render();
    auto mods=lower.page(app);
    assert(mods.rows.size()>5);
    assert(key(atlas::N_TABR) && key(atlas::N_TABL));
    auto openMod=[&](std::string name) {
        auto p=lower.page(app);
        for(int j=0;j<(int)p.rows.size();++j) {
            if(p.rows[j].find(name)==0) { p.choose(j,0); return; }
        }
        assert(false);
    };
    openMod("Flash Seed");
    render();
    auto flash=lower.page(app);
    assert(flash.rows.size()==2 && flash.rows[0]=="Enabled: Off");
    assert(tap(450,235) && lower.page(app).rows[0]=="Enabled: On");
    assert(key(atlas::N_OK));
    assert(lower.page(app).key=="mods");
    openMod("Basementory");
    render();
    assert(key(atlas::N_DOWN) && key(atlas::N_RIGHT));
    assert(lower.page(app).rows[1]=="Keep: < 10 >");
    assert(key(atlas::N_OK) && key(atlas::N_BACK));
    assert(app.current.empty());
    app.go("mods");
    openMod("Flash Seed");
    assert(lower.page(app).rows[0]=="Enabled: On");
    assert(key(atlas::N_BACK));
    openMod("Basementory");
    assert(lower.page(app).rows[1]=="Keep: < 10 >");
    assert(key(atlas::N_DOWN) && key(atlas::N_OK) && app.current=="runs");
    for(auto id:{"runs","challenges","genesis","saves"}) {
        app.go(id);
        render();
        if (app.current!="saves") {
            assert(key(atlas::N_OK) && lower.upper);
            assert(!key(atlas::N_DOWN));
            assert(key(atlas::LowerAtlas::swapFocus) && !lower.upper);
        } else assert(lower.page(app).rows.empty());
    }
    app.go("mods");
    openMod("Flash Seed");
    assert(key(atlas::N_LEFT));
    std::filesystem::create_directory("mods/mods.txt.tmp");
    assert(key(atlas::N_OK) && lower.page(app).key=="mods/flashseed");
    std::filesystem::remove("mods/mods.txt.tmp");
    app.ask("Test","OK",false,[](bool){});
    assert(!key(atlas::N_OK) && !tap(420,267));
    puts("PASS: lower Atlas rendering, touch, controller, editor handoff, persisted settings and modal isolation");
}

int main(){
    atlas::Env env;
    env.base="./";env.modsDir="mods/";env.savesDir="saves/";
    env.platform="android";env.touchFirst=true;env.games={"og","wotl","eternal"};
    testLower(env);
    atlas::App app(env);
    std::set<unsigned long long> hashes;
    double now=1;
    for(auto name:{"","mods","runs","challenges","saves","genesis"}){
        if(*name)app.go(name);
        for(int i=0;i<3;i++){
            atlas::Input input;input.now=now++;input.pad=true;
            app.g.begin(1280,720,1);
            assert(app.frame(input));
            app.g.end();
        }
        assert(app.current==name);
        unsigned long long hash=0;
        for(int i=0;i<1280*720;i+=53)hash=hash*131+app.g.pixels()[i];
        assert(hash && hashes.insert(hash).second);
        printf("PASS: Atlas %s\n",*name?name:"home");
    }
    auto& editor=static_cast<atlas::Saves&>(*app.secs.at("saves"));
    std::string file="saves/disposable.sol", data;
    assert(app.writeFile(file,"original"));
    assert(app.writeFile(file+".tmp","pending"));
    assert(!editor.writeWithBackup(app,file,"changed"));
    assert(app.readFile(file+".tmp",data) && data=="pending");
    std::filesystem::remove(file+".tmp");
    std::filesystem::create_directory(file+".bak.tmp");
    assert(!editor.writeWithBackup(app,file,"changed"));
    assert(app.readFile(file,data) && data=="original");
    std::filesystem::remove(file+".bak.tmp");
    assert(editor.writeWithBackup(app,file,"changed"));
    assert(app.readFile(file+".bak",data) && data=="original");
    assert(app.readFile(file,data) && data=="changed");
    puts("PASS: Atlas pending writes, backup failure and successful replacement");
}
