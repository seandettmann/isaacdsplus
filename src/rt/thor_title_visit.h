#pragma once
#include <atomic>
namespace isaac_ds {
// Published by the renderer. The logic thread retains the upper selection.
inline std::atomic<bool> lowerTitleFocus{false};
// Menu subpages use the same root frame. Keep the selected photo through
// loading and display changes until the first playable snapshot arrives.
struct TitleVisit {
    bool showing = false;
    int menuGeneration = -1;
    int photo = -1;
    int sentGeneration = -1;

    void update(bool menu, bool gameplay) {
        if (gameplay) *this = TitleVisit{};
        else if (menu) showing = true;
    }
    bool menuDue(int generation, int height) const {
        return showing && height>0 && photo>=0 && photo<8 &&
               sentGeneration==generation && menuGeneration!=generation;
    }
    bool due(int generation, int height) const {
        return showing && height > 0 && generation != sentGeneration;
    }
};
}
