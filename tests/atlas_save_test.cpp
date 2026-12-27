// Compile the actual editor and pages. Serialize raster jobs in the windowless test.
#include "../rt/platform.h"
#ifdef __linux__
#include <sys/wait.h>
#include <sys/resource.h>
#include <csignal>
#include <unistd.h>
#include <sys/stat.h>
// Model a shared volume that can write files but cannot sync a directory.
static bool denyDirSync=false;
static int storageSync(int fd) {
    struct stat s{};
    if(denyDirSync && fstat(fd,&s)==0 && S_ISDIR(s.st_mode)) { errno=EINVAL; return -1; }
    return fsync(fd);
}
#define fsync storageSync
#include "../rt/ds_save_group.h"
#undef fsync
#endif
namespace fl {
static std::string failTarget;
#ifdef __linux__
static int stopAfter;
#endif
static bool testReplace(const std::string& from,const std::string& to) {
    if(to==failTarget || !platformReplaceFile(from,to)) return false;
#ifdef __linux__
    if(stopAfter>0 && --stopAfter==0) _exit(76);
#endif
    return true;
}
}
#define platformReplaceFile testReplace
#include "../rt/atlas/sec_saves.cpp"
#undef platformReplaceFile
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
    for(const auto& row:mods.rows) assert(row.find("Continuum")==std::string::npos);
    assert(!tap(320,45) && !tap(110,91) && !tap(639,558));
    assert(tap(500,91) && key(atlas::N_TABL));
    assert(key(atlas::N_TABR) && tap(350,91));
    render();
    assert(lower.arrow/640==139);
    assert(mods.rows.front()=="Presets");
    assert(key(atlas::N_OK) && lower.page(app).key=="mods/presets");
    auto presets=lower.page(app);
    assert(presets.rows.size()>=5 && presets.rows.back()=="Save changes");
    render();
    assert(key(atlas::N_DOWN) && key(atlas::N_OK));
    assert(lower.page(app).rows[1].find("Active")!=std::string::npos);
    assert(tap(400,139) && lower.page(app).rows[0].find("Active")!=std::string::npos);
    assert(key(atlas::N_UP) && key(atlas::N_OK) && lower.page(app).key=="mods");
    assert(key(atlas::N_OK) && key(atlas::N_BACK));
    auto openMod=[&](std::string name) {
        auto p=lower.page(app);
        for(int j=0;j<(int)p.rows.size();++j) {
            if(p.rows[j].find(name)==0) { p.choose(j,0); return; }
        }
        assert(false);
    };
    openMod("LAQ");
    assert(lower.page(app).title=="LAQ Soundtrack");
    assert(key(atlas::N_BACK));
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
    assert(lower.page(app).note=="No runs yet");
    assert(key(atlas::N_OK) && lower.page(app).key=="mods/basementory");
    assert(key(atlas::N_BACK));
    openMod("StatOn");
    render();
    assert(key(atlas::N_DOWN) && key(atlas::N_RIGHT));
    assert(lower.page(app).rows[1]=="Show changes: Off");
    assert(key(atlas::N_DOWN) && key(atlas::N_DOWN) && key(atlas::N_RIGHT));
    assert(lower.page(app).rows[3]=="Opacity: 95%");
    assert(key(atlas::N_OK) && !lower.upper);

    assert(app.writeFile("saves/basementory.txt", R"({"result":"win","game":"og","char":"Isaac"})"));
    app.go("runs");
    assert(key(atlas::N_TABR) && key(atlas::N_RIGHT));
    assert(lower.page(app).rows[5]=="Original");
    assert(key(atlas::N_UP) && key(atlas::N_OK));
    assert(lower.page(app).rows[5]=="All games");
    render();

    app.go("challenges");
    assert(key(atlas::N_OK) && !lower.upper);
    auto initial = lower.page(app);
    assert(initial.rows.size()==5 && initial.note=="Unsaved changes");
    assert(tap(480,139) && lower.page(app).rows[0]!=initial.rows[0]);
    assert(key(atlas::N_LEFT) && lower.page(app).rows==initial.rows);
    assert(key(atlas::N_UP) && key(atlas::N_OK) && lower.upper);
    assert(!key(atlas::N_DOWN));
    assert(key(atlas::LowerAtlas::swapFocus) && key(atlas::N_BACK));
    assert(lower.page(app).key=="challenges");
    assert(key(atlas::N_BACK) && app.lowerBlocked());
    assert(!tap(410,267) && !key(atlas::N_OK));
    auto cancel = [&] {
        atlas::Input in; in.now=now++; in.pad=true; in.nav={atlas::N_BACK};
        app.g.begin(1280,720,1);
        assert(app.frame(in));
        app.g.end();
        assert(!app.lowerBlocked());
    };
    cancel();
    assert(app.current=="challenges" && lower.page(app).note=="Unsaved changes");

    app.go("mods");
    openMod("Presets");
    assert(key(atlas::N_DOWN) && key(atlas::N_OK) && app.lowerBlocked());
    cancel();
    assert(lower.page(app).key=="mods/presets");
    assert(key(atlas::N_BACK));
    openMod("Flash Seed");
    assert(lower.page(app).rows[0]=="Enabled: On");
    app.go("genesis");
    assert(lower.page(app).rows.size()==9);
    assert(key(atlas::N_TABR) && key(atlas::N_OK) && lower.upper);
    assert(key(atlas::LowerAtlas::swapFocus));
    app.go("saves");
    assert(lower.page(app).rows.empty());
    auto data=atlas::conv::writeRecomp(atlas::conv::V::obj());
    assert(app.writeFile("saves/one.sol",data) && app.writeFile("saves/two.sol",data));
    app.go("saves");
    assert(lower.page(app).rows.size()==2);
    assert(key(atlas::N_OK) && lower.page(app).rows.size()==8);
    auto& editor=static_cast<atlas::Saves&>(*app.secs.at("saves"));
    assert(key(atlas::N_DOWN) && key(atlas::N_OK) && lower.upper && editor.tab=="chars");
    assert(key(atlas::LowerAtlas::swapFocus));
    editor.dirty=true;
    assert(key(atlas::N_TABR) && key(atlas::N_DOWN) && key(atlas::N_OK));
    assert(app.lowerBlocked() && editor.loaded && editor.dirty);
    cancel();
    assert(editor.loaded && editor.dirty);
    for(auto f:{"one.sol","two.sol","basementory.txt"}) std::filesystem::remove(std::string("saves/")+f);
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
    {
        auto direct=env;
        direct.directTool="runs";
        atlas::App tool(direct);
        atlas::LowerAtlas lower;
        assert(tool.secs.size()==1 && tool.secs.count("runs"));
        assert(lower.page(tool).rows.empty());
        tool.go("runs");
        assert(tool.current=="runs" && tool.openT<0);
        for(auto id:{"mods","challenges","genesis","saves"}){
            tool.go(id);
            assert(tool.current=="runs");
        }
        auto empty=lower.page(tool);
        assert(empty.title=="Run History" && empty.rows.size()==1 && empty.action=="Back");
        empty.choose(0,0);
        assert(tool.current.empty());
        const std::string file="saves/basementory.txt";
        atlas::App fixture(env);
        std::string record=R"({"result":"win","game":"og","char":"Isaac"})";
        assert(fixture.writeFile(file,record));
        tool.go("runs");
        auto page=lower.page(tool);
        assert(page.rows.size()>=8 && page.rows[3]=="Filters");
        for(int i=0;i<5;i++) {page.choose(i,0); assert(tool.current=="runs");}
        for(int i=0;i<6;i++){
            atlas::Input input; input.now=i+1; input.nav={i<3?atlas::N_TABR:atlas::N_TABL};
            tool.g.begin(1280,720,1);
            assert(tool.frame(input));
            tool.g.end();
        }
        std::string actual;
        assert(!tool.writeFile(file,"") && fixture.readFile(file,actual) && actual==record);
        assert(std::filesystem::remove(file));
    }
    testLower(env);
    // On POSIX a directory can open successfully and fail on the first read.
    assert(!fl::platformCopyFile("saves","failed-migration"));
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
    editor.ver="wotl"; editor.loaded=true; editor.props=atlas::conv::V::obj();
    const std::string mainPath=std::string("saves/")+atlas::conv::recompFile(editor.ver);
    auto characters=editor.modsHere();
    assert(characters.size()==2);
    for (auto m:characters) {
        std::string side="saves/"+editor.modFile(*m);
        assert(app.writeFile(side,"old mod"));
        editor.setMod(*m,(*m)["keys"][(size_t)0][(size_t)0].str(),true);
    }
    assert(app.writeFile(mainPath,"old main"));
    for(auto m:characters) {
        auto tmp="saves/"+editor.modFile(*m)+".tmp";
        assert(app.writeFile(tmp,"pending"));
        assert(!editor.saveRecomp(app) && editor.dirty && editor.pendingMods());
        assert(app.readFile(tmp,data) && data=="pending");
        assert(app.readFile(mainPath,data) && data=="old main");
        for(auto other:characters) assert(app.readFile("saves/"+editor.modFile(*other),data) && data=="old mod");
        std::filesystem::remove(tmp);
    }
#ifdef __linux__
    assert(!ds_group::recover("absent-volume/"));
    auto previous="saves/"+editor.modFile(*characters[0])+".bak";
    assert(app.writeFile(previous,"previous backup"));
    denyDirSync=true;
    assert(!editor.saveRecomp(app) && editor.dirty && editor.pendingMods());
    denyDirSync=false;
    assert(app.readFile(previous,data) && data=="previous backup");
    assert(app.readFile(mainPath,data) && data=="old main");
    assert(!std::filesystem::exists("saves/.ds-group"));
    // Kill the writer without unwinding at each rename. Verify that the entire
    // previous generation remains recoverable, even for files not yet replaced.
    for(int cut=1;cut<=3;++cut) {
        pid_t pid=fork();
        assert(pid>=0);
        if(pid==0) {
            fl::stopAfter=cut;
            editor.saveRecomp(app);
            _exit(1);
        }
        int status=0;
        assert(waitpid(pid,&status,0)==pid && WIFEXITED(status) && WEXITSTATUS(status)==76);
        assert(std::filesystem::exists("saves/.ds-group"));
        if(cut==1) {
            // A blocked recovery write must leave the journal for a later retry.
            assert(std::filesystem::create_directory("saves/.ds-group-writing"));
            assert(!ds_group::recover(env.savesDir));
            assert(std::filesystem::exists("saves/.ds-group"));
            assert(std::filesystem::remove("saves/.ds-group-writing"));
        }
        if(cut==2) {
            // Model a full volume without filling the host. Interrupt a second
            // recovery after restoring one of the two changed paths.
            for(int attempt=0;attempt<2;++attempt) {
                pid=fork();
                assert(pid>=0);
                if(pid==0) {
                    signal(SIGXFSZ,SIG_IGN);
                    struct rlimit limit{3,3};
                    if(setrlimit(RLIMIT_FSIZE,&limit)) _exit(2);
                    _exit(ds_group::recover(env.savesDir)?1:0);
                }
                assert(waitpid(pid,&status,0)==pid && WIFEXITED(status) && WEXITSTATUS(status)==0);
                assert(std::filesystem::exists("saves/.ds-group"));
                assert(!std::filesystem::exists("saves/.ds-group-writing"));
                if(!attempt) assert(app.writeFile("saves/"+editor.modFile(*characters[0]),"old mod"));
            }
        }
        assert(ds_group::recover(env.savesDir));
        assert(ds_group::recover(env.savesDir)); // restart after recovery
        assert(!std::filesystem::exists("saves/.ds-group"));
        int changed=0;
        for(const auto& path : {std::string("saves/")+editor.modFile(*characters[0]),
                                std::string("saves/")+editor.modFile(*characters[1]),mainPath}) {
            std::string backup;
            assert(app.readFile(path+".bak",backup) && backup==(path==mainPath?"old main":"old mod"));
            assert(app.readFile(path,data));
            changed+=data!=backup;
            // Reset the completed edit for the next test.
            assert(app.writeFile(path,backup));
            std::filesystem::remove(path+".ds-stage");
        }
        assert(changed==(cut==3?3:0));
        printf("PASS: interrupted Atlas save after rename %d recovered as a group\n",cut);
    }
    // A newly created sidecar has no backup. Reject a corrupt journal, a
    // competing edit and a game write before rolling back the new file.
    const auto name=editor.modFile(*characters[0]);
    std::string sidePath="saves/"+name;
    assert(app.writeFile(sidePath,"new side"));
    assert(ds_group::prepare("saves/",{{name,"","new side",false},
        {atlas::conv::recompFile(editor.ver),"old main","new main",true}}));
    std::string journal;
    assert(app.readFile("saves/.ds-group",journal));
    assert(app.writeFile("saves/.ds-group",journal.substr(0,journal.size()-1)));
    assert(!ds_group::recover("saves/"));
    assert(app.writeFile("saves/.ds-group",journal));
    assert(app.writeFile(mainPath,"external change"));
    assert(!ds_group::recover("saves/"));
    assert(app.readFile(mainPath,data) && data=="external change");
    assert(app.writeFile(mainPath,"old main"));
    assert(app.writeFile(mainPath+".tmp","pending"));
    assert(!ds_group::recover("saves/"));
    assert(app.readFile(sidePath,data) && data=="new side");
    std::filesystem::remove(mainPath+".tmp");
    assert(ds_group::recover("saves/") && !std::filesystem::exists(sidePath));
    assert(app.writeFile(sidePath,"old mod"));
#endif
    // Interrupted staging and late failures at every position in the group.
    assert(app.writeFile(mainPath+".ds-stage","orphan"));
    assert(app.writeFile(mainPath+".ds-stage-1.tmp","partial"));
    for(auto m:characters){
        fl::failTarget="saves/"+editor.modFile(*m);
        assert(!editor.saveRecomp(app) && editor.dirty && editor.pendingMods());
        assert(app.readFile(mainPath,data) && data=="old main");
        for(auto other:characters)assert(app.readFile("saves/"+editor.modFile(*other),data) && data=="old mod");
    }
    fl::failTarget=mainPath;
    assert(!editor.saveRecomp(app) && editor.dirty && editor.pendingMods());
    fl::failTarget.clear();
    assert(app.readFile(mainPath,data) && data=="old main");
    for(auto m:characters) assert(app.readFile("saves/"+editor.modFile(*m),data) && data=="old mod");
    editor.save(app,true);
    assert(editor.dirty && editor.pendingMods());
    assert(editor.saveRecomp(app) && !editor.dirty && !editor.pendingMods());
    assert(app.readFile(mainPath+".ds-stage",data) && data=="orphan");
    assert(app.readFile(mainPath+".ds-stage-1.tmp",data) && data=="partial");
    assert(!std::filesystem::exists(mainPath+".ds-stage-2"));
    assert(app.readFile(mainPath+".bak",data) && data=="old main");
    for(auto m:characters) {
        std::string side="saves/"+editor.modFile(*m);
        assert(app.readFile(side+".bak",data) && data=="old mod");
        assert(app.readFile(side,data) && data==editor.modText(*m));
    }
    puts("PASS: presets, protected character saves, Flash draft preservation and retry");
    puts("PASS: Atlas pending writes, backup failure and successful replacement");
}
