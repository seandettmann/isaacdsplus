// Included inside fl in menuui.cpp on Android. Attach to the sheet, not the
// buttons, so Thor's pause overlay transform also moves the new row.
const char* dsRunLabel(bool& enabled);
void dsRunSelect(const std::string& label);
static DisplayObject* startButton();
static DisplayObject *runLabel = nullptr, *runArrow = nullptr, *runReason = nullptr;
static std::string runText, pressedRun;
static bool runEnabled = false;

// Read outlines from the installed movie. IDs and contour ordering vary by
// edition. Identify words by size and letters by their bounds in Flash twips.
static bool continueLetters(Path& out) {
    struct Glyph { int left, right, top, bottom, x, y, w, h; };
    auto word = [&](double width, double height, std::initializer_list<Glyph> letters) {
        for (auto* ch : g_movie.chars) {
            if (!ch || ch->type != CH_SHAPE) continue;
            auto* s = static_cast<ShapeDef*>(ch);
            auto b = s->bounds;
            if (fabs(b.x1-b.x0-width) > .06 || fabs(b.y1-b.y0-height) > .06) continue;
            Path result;
            int count = 0;
            for (auto& layer : s->layers) for (auto& p : layer.fillPaths) {
                size_t j = 0;
                for (size_t i = 0; i < p.verbs.size();) {
                    size_t first = i, begin = j;
                    do { j += p.verbs[i++] == 2 ? 4 : 2; }
                    while (i < p.verbs.size() && p.verbs[i] != 0);
                    if (j > p.pts.size()) return false;
                    double l = p.pts[begin], r = l, t = p.pts[begin+1], bot = t;
                    for (size_t k = begin; k < j; k += 2) {
                        double x = p.pts[k], y = p.pts[k+1];
                        l = std::min(l,x); r = std::max(r,x);
                        t = std::min(t,y); bot = std::max(bot,y);
                    }
                    for (auto g : letters) {
                        if (fabs(l*20-g.left)>2 || fabs(r*20-g.right)>2 ||
                            fabs(t*20-g.top)>2 || fabs(bot*20-g.bottom)>2) continue;
                        result.verbs.insert(result.verbs.end(),p.verbs.begin()+first,p.verbs.begin()+i);
                        for (size_t k = begin; k < j; k += 2) {
                            result.pts.push_back((g.x+(p.pts[k]*20-g.left)*g.w/(g.right-g.left))*.1f);
                            result.pts.push_back((g.y+(p.pts[k+1]*20-g.top)*g.h/(g.bottom-g.top))*.1f);
                        }
                        ++count;
                    }
                }
            }
            if (count != (int)letters.size()) continue;
            out.verbs.insert(out.verbs.end(),result.verbs.begin(),result.verbs.end());
            out.pts.insert(out.pts.end(),result.pts.begin(),result.pts.end());
            return true;
        }
        return false;
    };
    // Controls (including the O counter), Start, Exit to Main Menu.
    return word(174.1,44.3,{{-50,635,-78,825,0,-15,695,800},
                            {615,1069,330,763,694,245,460,485},
                            {734,964,445,636,815,374,233,214},
                            {1069,1485,317,727,1188,230,435,510}}) &&
           word(119.6,45.45,{{611,1138,233,825,1596,130,530,605}}) &&
           word(247.25,23.35,{{2801,2926,63,401,2155,231,140,510},
                               {4232,4637,46,453,2348,195,461,545},
                               {4649,4945,21,469,2861,185,387,567},
                               {3934,4227,41,449,3302,206,375,535}});
}

static DisplayObject* stackedStart = nullptr;
static Mat originalStart, fittedStart;
static void restoreStart() {
    // Never overwrite an intervening Flash timeline change.
    if (stackedStart && !stackedStart->removed && stackedStart->m == fittedStart)
        stackedStart->m = originalStart;
    stackedStart = nullptr;
}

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
        Path letters;
        if (continueLetters(letters)) {
            shape->bounds = {0,0,368,84};
            shape->layers.emplace_back();
            auto& layer = shape->layers.back();
            FillStyle ink;
            ink.argb = 0x99333333;
            layer.fills.push_back(ink);
            layer.fillPaths.push_back(std::move(letters));
            return g_synth[key] = addChar(shape);
        }
        // Unknown artwork revision. Keep the marker fallback selectable.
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
        gcAddRoot((GcObj**)&stackedStart);
        rooted = true;
    }
    restoreStart();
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
    double k = (r.x1-r.x0)/453;
    double cx = (r.x0+r.x1)/2, cy = (r.y0+r.y1)/2 + k*(title ? 0 : 63);
    constexpr double w = 278, h = 42; // Save & Exit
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
    if (title) {
        auto* start = startButton();
        if (!start || start->parent != owner) { clearRunInk(); return; }
        // A1 uses the original Start width as its unit. Resize the actual
        // button so focus, hit testing and the Flash rollover stay together.
        double unit = r.x1-r.x0;
        stackedStart = start;
        originalStart = start->m;
        start->m = fittedStart = inv * Mat{.48,0,0,.48,.52*cx,.52*cy-.096*unit} * worldMatrix(start);
        auto box = static_cast<ShapeDef*>(static_cast<ShapeObj*>(runLabel)->def)->bounds;
        cy += .095*unit;
        if (runReason) {
            // Keep a failed restore message inside the same second row.
            double width = box.x1 + 24 + reasonWidth*2;
            double scale = unit*.94/width;
            double left = cx-width*scale/2;
            runLabel->m = inv * Mat{scale,0,0,scale,left,cy-box.y1*scale/2};
            runReason->m = inv * Mat{2*scale,0,0,2*scale,left+(box.x1+24)*scale,cy-22*scale};
            return;
        }
        double scale = unit*.74/(box.x1-box.x0);
        double a = scale*.996194698, b = scale*.087155743; // five degrees
        runLabel->m = inv * Mat{a,b,-b,a,cx,cy} * Mat{1,0,0,1,-box.x1/2,-box.y1/2};
        if (runArrow) {
            double size = unit*.002;
            runArrow->m = inv * Mat{size,0,0,size,cx-.4042*unit,cy-.0392*unit};
            runArrow->visible = false;
        }
        return;
    }
    double scale = k, left = cx-w*k/2;
    if (runReason) {
        scale = k*453/(w+24+reasonWidth);
        left = cx-(w+24+reasonWidth)*scale/2;
        runReason->m = inv * Mat{scale,0,0,scale,left+(w+24)*scale,cy-11*scale};
    }
    runLabel->m = inv * Mat{scale,0,0,scale,left,cy-h*scale/2};
    if (runArrow) {
        double a = k*.78;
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
        if (stackedStart) { r.y0 = stageBounds(stackedStart).y1; pad = 0; }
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

// On the expansion sheets Options is the last centered row below Start.
// Flash button IDs differ by edition. Exclude sheets and other menu pages.
static bool dsTitleOptions() {
    if (g_inGame || g_uiOpen || g_modalBtn || !g_focus || g_focus->removed ||
        g_focus->kind != OK_BUTTON) return false;
    auto* sheet = optionsSheet();
    if (sheet && sheet->cur > 1) return false;
    auto* start = startButton();
    if (!start || start == g_focus || start->parent != g_focus->parent) return false;
    auto r = stageBounds(start);
    if (start == stackedStart && runLabel) {
        auto label = stageBounds(runLabel);
        r.x0 = label.x0; r.x1 = label.x1; r.y1 = label.y1;
    }
    if (!r.valid()) r = hitStageBounds(static_cast<ButtonObj*>(start));
    if (!r.valid() || !g_focusRect.valid() || g_focusRect.y0 < r.y1) return false;
    const double x = (g_focusRect.x0 + g_focusRect.x1) / 2;
    if (x < r.x0 || x > r.x1) return false;
    // Challenges can also be centered. Require the intervening menu row
    // and reject it while another centered row remains below it.
    bool middle = false;
    std::vector<ButtonObj*> buttons;
    visibleButtons(buttons);
    for (auto* b : buttons) {
        if (b == start || b == g_focus || b->parent != start->parent || !b->enabled || b->removed) continue;
        auto box = stageBounds(b);
        if (!box.valid()) box = hitStageBounds(b);
        if (!box.valid()) continue;
        double bx = (box.x0 + box.x1) / 2, by = (box.y0 + box.y1) / 2;
        if (bx < r.x0 || bx > r.x1 || by > g_stageH) continue;
        if (by > (g_focusRect.y0 + g_focusRect.y1) / 2) return false;
        if (by > r.y1) middle = true;
    }
    return middle;
}
