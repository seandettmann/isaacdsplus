#pragma once
namespace isaac_ds {
// Menu subpages use the same root frame. Keep the selected photo through
// loading and display changes until the first playable snapshot arrives.
struct TitleVisit {
    bool showing = false;
    int photo = -1;
    int sentGeneration = -1;

    void update(bool menu, bool gameplay) {
        if (gameplay) *this = TitleVisit{};
        else if (menu) showing = true;
    }
    bool due(int generation, int height) const {
        return showing && height > 0 && generation != sentGeneration;
    }
};
}
