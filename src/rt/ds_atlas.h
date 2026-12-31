#pragma once
#include "atlas/app.h"
#include <algorithm>
#include <cstdlib>

namespace atlas {
// Owned by the SDL loop. The Android UI receives pixels only.
class LowerAtlas {
    Gfx canvas;
    std::map<std::string,int> cursor;
    std::string last;
    static constexpr int rows = 5;
    static int center(int count, int row) { return 267 + (2*row-count+1)*32; }
    static std::string caps(std::string s) {
        for (char& c : s) if (c >= 'a' && c <= 'z') c -= 'a'-'A';
        return s;
    }
    void label(std::string s, float x, float y, float size, float width, int align=1) {
        s = caps(s);
        float w = canvas.textW(HAND_B,size,s);
        if (w > width) size *= width/w;
        canvas.text(HAND_B,size,x,y-size*.7f,s,C::white,align);
    }
    void icon(const std::string& id) {
        const char* d =
            id=="challenges" ? "M42 15L97 10 M53 15L56 55 Q52 70 16 127 Q10 147 32 146 L131 136 Q148 135 134 115 L86 53 L83 13 M42 91 Q52 81 66 90 T106 87 M60 108l6 1 M91 117l4 -2" :
            id=="runs" ? "M9 29Q48 11 75 34Q101 12 142 23L148 129Q107 118 78 143Q45 128 13 139Z M75 34L78 142 M25 51l3 31 M37 49l3 31 M49 47l3 31 M20 74l39 -22 M96 48l4 31 M111 45l3 31" :
            id=="genesis" ? "M12 98Q2 20 17 12Q118 -2 130 12Q149 84 135 97Q70 109 12 98Z M29 29L116 24L120 80L33 84Z M47 42L63 54L49 67 M78 66L99 65 M13 114L137 107L141 137L17 144Z M31 127l8 0 M86 124l38 -2" :
            id=="saves" ? "M12 144L8 14L108 8L140 39L144 138Z M34 13L35 60L108 57L107 9 M36 143L34 89L116 86L118 139 M83 23l1 21" :
            id=="seed" ? "M77 89Q79 44 48 31 M75 64Q80 39 103 27 M70 53Q13 58 13 7Q61 5 70 53Z M82 47Q92 3 138 12Q130 54 82 47Z M81 81C134 84 110 150 59 144C11 136 43 84 81 81Z M45 130Q59 99 106 96" :
            id=="journal" ? "M17 23Q13 9 37 9L125 6L137 119L37 128Q21 129 28 143L139 135L137 119 M17 23L26 143 M43 9L53 126 M77 76C41 50 111 26 110 60Q111 70 97 76L97 86L78 87Z M78 62l5 0 M92 61l5 0" :
            id=="mods" ? "M10 24L49 21C24 -7 95 -6 76 20L120 16L123 58C154 32 161 102 124 82L129 131L80 136C95 102 35 105 54 139L18 142L15 92C47 106 46 46 13 65Z M14 79L56 75C31 39 101 39 80 74L124 71" :
            "M6 32L52 9L98 30L145 8L149 121L101 145L55 124L11 145Z M52 9L55 124 M98 30L101 145 M25 94l6 -12 M43 68l7 -4 M63 70l8 7 M82 89l8 1 M101 86l8 -10 M114 47l20 21 M134 45l-19 25";
        canvas.save(); canvas.translate(32,193);
        canvas.path(d,C::none,C::white,5);
        canvas.line(1,7,-9,0,C::white,5);
        canvas.line(12,0,10,-10,C::white,5);
        canvas.line(143,147,154,154,C::white,5);
        canvas.restore();
    }
public:
    bool upper = false;
    static constexpr int swapFocus = 100;
    LowerPage page(App& a) {
        LowerPage p;
        p.key = p.icon = a.current;
        if (a.current.empty() && !a.env.directTool.empty()) {
            p.title="Run History";
            return p;
        }
        if (a.current.empty()) {
            p.title = "Mods & Extras";
            p.rows = {"Mods","Custom Challenges","Run History","Practice","Save Editor"};
            p.choose = [&a](int i,int dir) {
                static const char* ids[] = {"mods","challenges","runs","genesis","saves"};
                if (!dir) a.go(ids[i]);
                return false;
            };
        } else {
            a.secs.at(a.current)->lowerMenu(a,p);
            if (p.title=="Challenge Lab") p.title="Custom Challenges";
            if (p.title=="Basementory") p.title="Run History";
            if (p.title=="GenesisConsole") p.title="Practice";
        }
        return p;
    }
    // Nonzero taps are 1 + y * 640 + x in the same coordinates as the artwork.
    bool route(App& a, Input& in, int tap) {
        if (a.lowerBlocked() || in.pressed || in.down || in.released) {
            if (in.pressed) upper = true;
            return false;
        }
        if (!tap && in.nav.empty()) return false;
        auto p = page(a);
        int n = (int)p.rows.size(), &i = cursor[p.key];
        i = std::clamp(i,0,std::max(0,n-1));
        int first = i/rows*rows, count = std::min(rows,n-first);
        int k = tap || in.nav.empty() ? -1 : in.nav.front();
        if (tap) {
            if (tap<1 || tap>640*558) return false;
            int x=(tap-1)%640, y=(tap-1)/640;
            if (y>=474) {
                if (x>485 && upper) return false;
                k=x<155 ? N_BACK : x>485 ? N_OK : swapFocus;
            }
            else if (y>=70 && y<106 && x>=180 && n>rows) k=x<410 ? N_TABL : N_TABR;
            else {
                for (int r=0;r<count;r++) if (std::abs(y-center(count,r))<32 && x>=180) {
                    i=first+r;
                    k=p.adjust.count(i) ? (x<410 ? N_LEFT : N_RIGHT) : N_OK;
                }
            }
            if (k<0) return false;
            if (k!=swapFocus) upper=false;
        }
        if (k==swapFocus) { upper=!upper; in.nav.clear(); in.pad=upper; return true; }
        if (upper) return false;
        in.nav.clear(); in.pad=false;
        if (k==N_BACK) {
            if (p.back) p.back();
            else if (a.current.empty()) a.leaving=1;
            else if (!a.secs.at(a.current)->back(a)) a.close();
        } else if (n) {
            if (k==N_UP || k==N_DOWN) i=(i+n+(k==N_DOWN ? 1 : -1))%n;
            else if (k==N_TABL || k==N_TABR) {
                int pages=(n+rows-1)/rows;
                i=std::min(n-1,((i/rows+pages+(k==N_TABR ? 1 : -1))%pages)*rows+i%rows);
            } else if (p.adjust.count(i) && (k==N_LEFT || k==N_RIGHT || (k==N_OK && p.acceptAdjusts)))
                p.adjust.at(i)(k==N_LEFT ? -1 : 1);
            else if (k==N_OK) upper=p.choose(i,0);
        }
        in.pad=upper;
        return true;
    }
    // Render only changed pages. The cursor is animated separately by the view.
    int arrow = -1;
    const uint32_t* draw(App& a,bool force=false) {
        auto p=page(a);
        bool blocked=a.lowerBlocked();
        int n=(int)p.rows.size(), i=std::clamp(cursor[p.key],0,std::max(0,n-1));
        int first=i/rows*rows, count=std::min(rows,n-first);
        std::string sig=p.key+"|"+p.title+"|"+std::to_string(i)+(upper?"U":"L")+(blocked?"!":"")+p.note;
        for (auto& r:p.rows) sig+="\n"+r;
        sig+="|"+p.icon+"|"+(p.adjust.count(i) ? "adjust" : "choose")+"|"+
             (p.actions.count(i) ? p.actions.at(i) : p.action);
        if (!force && sig==last) return nullptr;
        last=sig;
        canvas.begin(640,558,1);
        canvas.fill(Rect(0,0,640,558),hex(0));
        icon(p.icon);
        label(p.title,413,n>rows?45:74,55,426);
        if (n>rows) label("L   "+std::to_string(first/rows+1)+" / "+std::to_string((n+rows-1)/rows)+"   R",413,91,22,260);
        arrow=-1;
        for (int j=0;j<count;j++) {
            auto& row=p.rows[first+j];
            auto tab=row.find('\t');
            int y=center(count,j);
            if (!upper && !blocked && first+j==i) {
                int left=tab==std::string::npos ? 422-(int)std::min(388.f,canvas.textW(HAND_B,35,caps(row)))/2 : 226;
                arrow=y*640+left-23;
            }
            if (tab==std::string::npos) label(row,422,y,35,388);
            else {
                label(row.substr(0,tab),226,y,34,293,0);
                label(row.substr(tab+1),611,y,32,76,2);
            }
        }
        if (!p.note.empty()) label(p.note,417,435,25,412);
        label("B Back",25,518,25,132,0);
        label(blocked?"Use top screen":upper?"X Lower":"X Upper",320,518,23,255);
        if (!upper && !blocked && n) {
            if (p.adjust.count(i)) label("< > Adjust",104,440,21,152);
            auto action = p.actions.count(i) ? p.actions.at(i) : p.action;
            label("A "+action,615,518,25,135,2);
        }
        canvas.end();
        return canvas.pixels();
    }
};
}
