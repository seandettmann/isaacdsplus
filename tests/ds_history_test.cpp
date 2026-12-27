// Exercise the real recorder with disposable files, without starting the VM.
#include <cassert>
#include <filesystem>
#include <fstream>
#include <unistd.h>
#define __ANDROID__ 1
#include "../rt/mod_basementory.cpp"
namespace fl {
const KnownGame* g_game=nullptr;
std::string g_modsSaveDir;
uint32_t modsRunSerial(){return 1;}
uint32_t continuumResumes(){return 1;}
}
int main(){
    using namespace fl;
    char dir[]="/tmp/ds-history-XXXXXX";
    assert(mkdtemp(dir));
    g_modsSaveDir=std::string(dir)+"/";
    std::ofstream(path())<<R"({"game":"og","result":"win"})"<<"\n";
    s_running=true; s_r.ticks=180; s_r.character=2;
    auto record=basementorySuspend();
    assert(!record.empty() && s_running);
    basementorySuspended();
    finish("menu");
    std::vector<std::string> lines;
    assert(readFile(lines) && lines.size()==1);
    basementoryResume(record);
    assert(s_running && s_r.continued && s_r.ticks==180);
    s_r.dead=true;
    finish("death"); finish("menu");
    assert(readFile(lines) && lines.size()==2);
    assert(lines.front().find("win")!=std::string::npos);
    assert(lines.back().find("continued")!=std::string::npos);
    assert(lines.back().find("death")!=std::string::npos);
    assert(std::filesystem::remove(path()));
    assert(std::filesystem::remove(dir));
}
