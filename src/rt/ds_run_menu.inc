// Included inside fl in menuui.cpp on Android. Attach to the sheet, not the
// buttons, so Thor's pause overlay transform also moves the new row.
const char* dsRunLabel(bool& enabled);
void dsRunSelect(const std::string& label);
static DisplayObject* startButton();
static DisplayObject *runLabel = nullptr, *runArrow = nullptr, *runReason = nullptr;
static std::string runText, pressedRun;
static bool runEnabled = false;

// Original marker strokes. The two menus have different ink and cap heights.
// The standard handText alphabet lacks an ampersand.
static uint16_t runInk(bool title, bool arrow) {
    const char* key = arrow ? "ds:arrow" : title ? "ds:continue" : "ds:save";
    auto found = g_synth.find(key);
    if (found != g_synth.end()) return found->second;
    Path path;
    auto move = [&](float x, float y) { path.verbs.push_back(0); path.pts.insert(path.pts.end(), {x,y}); };
    auto line = [&](float x, float y) { path.verbs.push_back(1); path.pts.insert(path.pts.end(), {x,y}); };
    auto arc = [&](float u, float v, float x, float y) {
        path.verbs.push_back(2); path.pts.insert(path.pts.end(), {u,v,x,y});
    };
    auto* shape = new ShapeDef();
    shape->type = CH_SHAPE;
    LineStyle pen;
    pen.noClose = true;
    if (arrow) {
        pen.width = 8; pen.argb = 0xff423b36;
        move(-49,0); line(0,0); move(-21,-15); line(0,0); line(-21,17);
        shape->bounds = {-53,-19,4,21};
    } else if (title) {
        pen.width = 11.4f; pen.argb = 0x99333333;
        move(58,19); arc(52,1,29,9); arc(6,16,6,40); arc(5,68,30,71); arc(48,73,59,58);
        move(86,23); arc(65,28,73,55); arc(80,76,100,65); arc(116,53,102,30); arc(96,21,86,23);
        move(128,73); line(124,23); arc(141,42,158,62); line(155,18);
        move(173,18); arc(193,13,215,16); move(194,20); line(191,75);
        move(228,31); line(232,74);
        move(249,79); line(245,28); line(278,66); line(277,23);
        move(296,29); arc(297,74,313,74); arc(331,74,329,30);
        move(374,30); line(347,31); line(349,80); line(380,76); move(349,55); line(367,53);
        shape->bounds = {0,0,386,86};
    } else {
        pen.width = 8.6f; pen.argb = 0x5a000000;
        move(25,11); arc(13,-1,5,13); arc(4,19,18,21); arc(30,24,24,32); arc(13,40,4,29);
        move(36,34); line(46,6); line(56,34); move(39,25); line(53,25);
        move(62,7); arc(67,29,74,35); line(85,5);
        auto e = [&](float x) {
            move(x+18,6); line(x,8); line(x,34); line(x+19,33); move(x,21); line(x+12,20);
        };
        e(95);
        move(163,34); arc(128,10,143,6); arc(162,5,139,24); arc(129,35,143,36); arc(153,37,161,17);
        e(184);
        move(210,15); line(228,34); move(228,15); line(209,34);
        move(240,17); line(241,36); move(248,10); line(273,12); move(260,12); line(264,35);
        shape->bounds = {-1,0,278,42};
    }
    shape->layers.emplace_back();
    shape->layers.back().lines.push_back(pen);
    shape->layers.back().linePaths.push_back(std::move(path));
    return g_synth[key] = addChar(shape);
}

static void clearRunInk() {
    for (auto* slot : {&runLabel, &runArrow, &runReason}) {
        auto* d = *slot;
        if (d && !d->removed && d->parent) removeObject(d);
        *slot = nullptr;
    }
}

// Exit to Main Menu is the widest printed button directly on hud.paus.
// Ignore the screen-sized Back hit area and inventory icons inside clips.
static RectF runAnchor(bool title, MovieClip*& owner) {
    auto* sheet = optionsSheet();
    if (sheet && sheet->cur > 1 && (title || sheet->cur != 2)) return {};
    auto* start = title ? startButton() : nullptr;
    if (title && !start) return {};
    RectF anchor;
    std::vector<ButtonObj*> buttons;
    visibleButtons(buttons);
    for (auto* b : buttons) {
        if (!b->enabled || b->removed) continue;
        if (title) {
            if (area(hitStageBounds(b)) >= 0.8 * g_stageW * g_stageH) return {};
            if (b != start) continue;
        } else {
            auto* p = b->parent;
            if (!p || !p->name || p->name->s != "paus" || !p->parent ||
                !p->parent->name || p->parent->name->s != "hud") continue;
        }
        RectF r = stageBounds(b);
        if (!r.valid()) r = hitStageBounds(b);
        double w = r.x1-r.x0;
        if (!r.valid() || (!title && w < 5*(r.y1-r.y0))) continue;
        if (w > anchor.x1-anchor.x0) { anchor = r; owner = b->parent; }
    }
    return anchor;
}

static void updateRunLabel(bool gameplay) {
    static bool rooted = false;
    if (!rooted) {
        for (auto* slot : {&runLabel, &runArrow, &runReason}) gcAddRoot((GcObj**)slot);
        rooted = true;
    }
    if (!modActive("continuum")) {
        static const ModInfo nativeRun;
        continuumTick(nativeRun);
    }
    bool enabled = false;
    const char* text = dsRunLabel(enabled);
    bool title = !g_inGame;
    MovieClip* owner = nullptr;
    auto r = text && !gameplay && !g_uiOpen ? runAnchor(title, owner) : RectF{};
    Mat inv;
    if (!r.valid() || !owner || !worldMatrix(owner).invert(inv)) { clearRunInk(); return; }
    // Scale from the printed width, since rotation and button hit padding
    // can inflate the short dimension of Exit to Main Menu considerably.
    double k = (r.x1-r.x0)/(title ? 252 : 453);
    double cx = (r.x0+r.x1)/2, cy = (r.y0+r.y1)/2 + k*(title ? 112 : 63);
    double w = title ? 386 : 278, h = title ? 86 : 42;
    static float reasonWidth = 0;
    if (!runLabel || runLabel->removed || runLabel->parent != owner || (runArrow && runArrow->removed) ||
        (runReason && runReason->removed) ||
        runText != text || runEnabled != enabled) {
        clearRunInk();
        runText = text;
        runEnabled = enabled;
        runLabel = put(owner, runInk(title,false), DEPTH_BIAS+999998, 0,0,"__dsRun");
        if (!runLabel) return;
        if (enabled) {
            runArrow = put(owner, runInk(title,true), DEPTH_BIAS+999997, 0,0);
            if (title) g_focus = nullptr; // resolve the initial selection after the menu settles
        } else {
            runLabel->cx.am = 0.65f;
            runReason = put(owner, handText(text, 22, 0x99333333, &reasonWidth), DEPTH_BIAS+999997, 0,0);
        }
    }
    double scale = k, left = cx-w*k/2;
    if (runReason) {
        scale = k*(title ? 470 : 453)/(w+24+reasonWidth);
        left = cx-(w+24+reasonWidth)*scale/2;
        runReason->m = inv * Mat{scale,0,0,scale,left+(w+24)*scale,cy-11*scale};
    }
    runLabel->m = inv * Mat{scale,0,0,scale,left,cy-h*scale/2};
    if (runArrow) {
        double a = k*(title ? 0.90 : 0.78);
        runArrow->m = inv * Mat{a,0,0,a,left-18*k,cy};
        runArrow->visible = false; // shown only by the settled focus pass
    }
}
// Consume the entire gesture so a full-screen Flash back button cannot also fire.
bool dsRunMouse(double x, double y, int type) {
    if (type == 0) return false;
    bool hit = false;
    if (runLabel && !runLabel->removed && !g_uiOpen) {
        auto r = stageBounds(runLabel);
        if (runReason && !runReason->removed) r.x1 = stageBounds(runReason).x1;
        double pad = std::min(g_stageH / 90.0, (r.y1-r.y0)*0.22);
        hit = r.valid() && x >= r.x0-pad && x <= r.x1+pad && y >= r.y0-pad && y <= r.y1+pad;
    }
    if (type == 1) {
        pressedRun = hit ? runText : "";
        return hit;
    }
    if (pressedRun.empty()) return false;
    if (hit && runEnabled && pressedRun == runText) dsRunSelect(runText);
    pressedRun.clear();
    return true;
}

// Options is the top-row button to the right of Start on the main parchment.
// Flash button IDs differ by edition. Exclude sheets and other menu pages.
static bool dsTitleOptions() {
    if (g_inGame || g_uiOpen || g_modalBtn || !g_focus || g_focus->removed ||
        g_focus->kind != OK_BUTTON) return false;
    auto* sheet = optionsSheet();
    if (sheet && sheet->cur > 1) return false;
    auto* start = startButton();
    if (!start || start == g_focus || start->parent != g_focus->parent) return false;
    auto r = stageBounds(start);
    if (!r.valid()) r = hitStageBounds(static_cast<ButtonObj*>(start));
    return r.valid() && g_focusRect.x0 > r.x1 && g_focusRect.y0 < r.y1 && g_focusRect.y1 > r.y0;
}
