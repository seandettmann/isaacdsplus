// Run the patched menu code with a small, deterministic display list.
#include <cassert>
#define __ANDROID__ 1
#include "../rt/menuui.cpp"
namespace fl {
VMState vm;
Movie g_movie;
Player g_player;
int g_stageW = 1920, g_stageH = 1080;
static std::vector<ButtonObj*> buttons;
static std::map<DisplayObject*,RectF> bounds;
static std::vector<std::unique_ptr<ShapeObj>> shapes;
static const char* choice = nullptr;
static bool allowed = true;
static std::string selected;
void DisplayObject::trace(Tracer&) {}
void ButtonObj::trace(Tracer&) {}
void MovieClip::trace(Tracer&) {}
void gcAddRoot(GcObj**) {}
void logf(const char*, ...) {}
Str* intern(std::string_view v) { static Str tmp(""); tmp.s = v; return &tmp; }
Str* mkstr(std::string v) { return intern(v); }
Str* targetPath(DisplayObject*) { return intern(""); }
Value getMemK(const Value&,Str*) { return {}; }
void setMemK(const Value&,Str*,const Value&) {}
double toNum(const Value&) { return 0; }
Value callMethodK(Act&,const Value&,Str*,int,Value*) { return {}; }
void keyEvent(int,int,bool) {}
void mouseEvent(double,double,int) {}
void visibleButtons(std::vector<ButtonObj*>& out) { out = buttons; }
ButtonObj* topButtonAt(double,double) { return nullptr; }
Mat worldMatrix(DisplayObject* d) { return d->parent ? worldMatrix(d->parent)*d->m : d->m; }
RectF stageBounds(DisplayObject* d) {
    if (d->kind == OK_BUTTON) {
        auto b = bounds.at(d);
        auto m = d->m;
        return {m.tx+b.x0*m.a,m.ty+b.y0*m.d,m.tx+b.x1*m.a,m.ty+b.y1*m.d};
    }
    auto b = static_cast<ShapeDef*>(static_cast<ShapeObj*>(d)->def)->bounds;
    auto m = worldMatrix(d);
    return {m.tx+b.x0*m.a+b.y1*m.c,m.ty+b.y0*m.d+b.x0*m.b,
            m.tx+b.x1*m.a+b.y0*m.c,m.ty+b.y1*m.d+b.x1*m.b};
}
RectF hitStageBounds(ButtonObj* b) { return bounds.at(b); }
DisplayObject* instantiate(MovieClip* p,uint16_t id,int depth,const PlaceCmd*,bool) {
    shapes.emplace_back(new ShapeObj);
    auto* d = shapes.back().get();
    d->parent=p; d->depth=depth; d->kind=OK_SHAPE; d->def=g_movie.chars.at(id);
    return d;
}
void removeObject(DisplayObject* d) { d->removed=true; }
const ModInfo* modActive(const char*) { return nullptr; }
void continuumTick(const ModInfo&) {}
const char* dsRunLabel(bool& ok) { ok=allowed; return choice; }
void dsRunSelect(const std::string& action) { selected=action; }
}
int main() {
    using namespace fl;
    MovieClip root, outer, inner;
    vm.root=&root; outer.parent=&root; inner.parent=&outer;
    Str men("men"), hud("hud"), pause("paus");
    outer.name=inner.name=&men;
    ButtonDef def;
    def.conds.push_back({0,[](void*){}});
    ButtonObj anchor, other;
    for (auto* b : {&anchor,&other}) {
        b->def=&def; b->kind=OK_BUTTON; b->parent=&inner; buttons.push_back(b);
    }
    bounds[&anchor]={829,476,1081,571};
    bounds[&other]={427,620,694,696};
    updateRunLabel(false);
    assert(!runLabel && ensureFocus(candidates())->d==&anchor);
    // Representative Wrath of the Lamb layout. Exit is beside the sheet,
    // Challenges is below Start and Options is below that row.
    ButtonObj challenges, exitGame;
    for(auto* b : {&challenges,&exitGame}){
        b->def=&def; b->kind=OK_BUTTON; b->parent=&inner; buttons.push_back(b);
    }
    auto checkStack = [&] {
        choice="Continue";
        auto original=stageBounds(&anchor);
        double width=original.x1-original.x0, mid=(original.x0+original.x1)/2;
        updateRunLabel(false);
        auto fitted=anchor.m;
        updateRunLabel(false);
        assert(fitted==anchor.m && fabs(fitted.a-.48)<1e-6);
        auto start=stageBounds(&anchor), label=stageBounds(runLabel);
        assert(label.y1<stageBounds(&challenges).y0);
        assert(fabs((label.x0+label.x1)/2-mid)<.01);
        assert(fabs((label.y0+label.y1-start.y0-start.y1)/2-.191*width)<.01);
        assert(!dsRunMouse(mid,(start.y0+start.y1)/2,1));
        double y=(label.y0+label.y1)/2;
        assert(dsRunMouse(mid,y,1) && dsRunMouse(mid,y,2) && selected=="Continue");
        selected.clear();
        allowed=false; choice="Cannot restore run";
        updateRunLabel(false);
        assert(runReason && !runArrow && stageBounds(runReason).y1<stageBounds(&challenges).y0);
        assert(stageBounds(runLabel).y0>start.y1);
        allowed=true; choice=nullptr;
        updateRunLabel(false);
        assert(!runLabel && !runArrow && anchor.m==Mat{});
        g_focus=&anchor;
    };
    bounds[&anchor]={313,442,471,499};
    bounds[&other]={320,560,420,585};
    bounds[&challenges]={304,511,449,555};
    bounds[&exitGame]={630,210,717,271};
    checkStack();
    padNavEvent(NAV_DOWN);
    assert(g_focus==&challenges);
    g_focusRect=bounds[&challenges]; assert(!dsTitleOptions());
    padNavEvent(NAV_DOWN);
    assert(g_focus==&other);
    g_focusShown=true; g_focusShow=&other; g_focusRect=bounds[&other];
    Snapshot snap;
    menuUiFill(snap);
    assert(snap.thor.titleOptions && snap.focusOn);
    isaac_ds::lowerTitleFocus=true;
    menuUiFill(snap);
    assert(snap.thor.titleOptions && !snap.focusOn && !snap.focusUid && g_focus==&other);
    isaac_ds::lowerTitleFocus=false;
    menuUiFill(snap);
    assert(snap.focusOn && g_focus==&other);
    g_modalBtn=&anchor; assert(!dsTitleOptions()); g_modalBtn=nullptr;
    g_inGame=true; assert(!dsTitleOptions()); g_inGame=false;
    g_focus=&exitGame; g_focusRect=bounds[&exitGame];assert(!dsTitleOptions());
    // Eternal Edition has a wider Start and a tilted middle row.
    bounds[&anchor]={395,569,601,648};
    bounds[&challenges]={346,658,571,707};
    bounds[&other]={405,724,535,760};
    checkStack();
    g_focus=&anchor;
    padNavEvent(NAV_DOWN);
    assert(g_focus==&challenges);
    g_focusRect=bounds[&challenges]; assert(!dsTitleOptions());
    padNavEvent(NAV_DOWN);
    assert(g_focus==&other);
    g_focusRect=bounds[&other];
    menuUiFill(snap);
    assert(snap.thor.titleOptions);
    // The vanilla reference has Stats and Collection either side of center.
    buttons.resize(3);
    bounds[&anchor]={310,471,469,531};
    bounds[&other]={246,531,330,571};
    bounds[&challenges]={422,553,547,591};
    checkStack();
    for(auto* b : buttons){
        g_focus=b; g_focusRect=bounds[b]; assert(!dsTitleOptions());
    }
    buttons.resize(2);
    bounds[&anchor]={829,476,1081,571};
    bounds[&other]={427,620,694,696};
    g_focus=&other;
    g_focusRect=bounds[&other];assert(!dsTitleOptions());
    choice="Continue";
    updateRunLabel(false);
    auto r=stageBounds(runLabel);
    assert(runLabel->parent==&inner && runArrow->parent==&inner);
    assert(r.y0>510 && r.y1<590 && r.x0>694 && r.x1<1280);
    assert(stageBounds(&anchor).y1 < (r.y0+r.y1)/2);
    assert(ensureFocus(candidates())->d==runLabel);
    padNavEvent(NAV_UP); assert(g_focus==&anchor);
    padNavEvent(NAV_DOWN); assert(g_focus==runLabel);
    padNavEvent(NAV_CONFIRM); assert(selected=="Continue");
    selected.clear();
    bounds[&other]={0,0,1920,1080};
    updateRunLabel(false);
    assert(!runLabel && !runArrow && anchor.m==Mat{});
    outer.name=&hud; inner.name=&pause; g_inGame=true;
    choice="Save & Exit";

    for (double k : {0.5,1.0,1.5}) {
        root.m={k,0,0,k,24,18};
        bounds[&other]={322*k,507*k,538*k,557*k};
        bounds[&anchor]={80*k,606*k,533*k,649*k};
        updateRunLabel(false);
        r=stageBounds(runLabel);
        assert(r.y0>649*k && r.y1<716*k && fabs((r.x0+r.x1)/2-306.5*k)<k);
    }
    assert(runLabel->parent==&inner && runArrow->parent==&inner);
    ButtonDef backDef;
    backDef.conds.push_back({19<<9,[](void*){}});
    ButtonObj back;
    back.parent=&inner; back.kind=OK_BUTTON; back.def=&backDef;
    buttons.push_back(&back);
    bounds[&back]={84,747,318,857};
    g_focus=nullptr;
    assert(ensureFocus(candidates())->d==&back);
    padNavEvent(NAV_DOWN); assert(g_focus==&anchor);
    padNavEvent(NAV_DOWN); assert(g_focus==runLabel);
    padNavEvent(NAV_UP); assert(g_focus==&anchor);
    double x=(r.x0+r.x1)/2, y=(r.y0+r.y1)/2;
    assert(dsRunMouse(x,y,1) && dsRunMouse(0,0,2) && selected.empty());
    assert(dsRunMouse(x,y,1) && dsRunMouse(x,y,2) && selected=="Save & Exit");
    selected.clear();
    allowed=false; choice="Clear room first";
    updateRunLabel(false);
    assert(runLabel && runReason && !runArrow);
    for (auto c : candidates()) assert(c.d!=runLabel);
    r=stageBounds(runLabel);
    assert(dsRunMouse(r.x0+1,r.y0+1,1) && dsRunMouse(r.x0+1,r.y0+1,2) && selected.empty());
    updateRunLabel(true);
    assert(!runLabel && !runReason && !runArrow);
    puts("PASS: run menu geometry, controller focus, touch, modal and disabled states");
}
