// Compile the actual editor and pages. Serialize raster jobs in the windowless test.
#include "../rt/atlas/sec_saves.cpp"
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
int main(){
    atlas::Env env;
    env.base="./";env.modsDir="mods/";env.savesDir="saves/";
    env.platform="android";env.touchFirst=true;env.games={"og","wotl","eternal"};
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
