#pragma once
namespace isaac_ds {
// Menu subpages use the same root frame. Keep the selected photo through
// loading and display changes until the first playable snapshot arrives.
struct TitleVisit {
    bool showing = false, startup = true, interactive = false;
    int menuGeneration = -1;
    int photo = -1;
    int sentGeneration = -1;

    void update(bool menu, bool gameplay) {
        if (gameplay) {
            if (showing || startup) {
                *this = TitleVisit{};
                startup=false;
            }
            return;
        }
        if (startup || menu) showing=true;
        if (menu) interactive=true;
    }
    bool menuDue(int generation, int height) const {
        return interactive && height>0 && photo>=0 && photo<8 &&
               sentGeneration==generation && menuGeneration!=generation;
    }
    bool due(int generation, int height) const {
        return showing && height > 0 && generation != sentGeneration;
    }
};
}
