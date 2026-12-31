#include "thor_pixels.h"
#include <cassert>
#include <cstring>
#include <iostream>
#include <random>
#include <vector>

static void check(int w, int h, std::mt19937& rng) {
    std::vector<unsigned char> rgba(w * h * 4);
    for (auto& c : rgba) c = rng();
    constexpr uint32_t guard = 0x12345678;
    std::vector<uint32_t> buffer(w * h + 2, guard);
    uint32_t* argb = buffer.data() + 1;
    std::memcpy(argb, rgba.data(), rgba.size());
    isaac_ds::rgbaToArgbFlippedInPlace(argb, w, h);
    assert(buffer.front() == guard && buffer.back() == guard);
    for (int y = 0; y < h; ++y) {
        for (int x = 0; x < w; ++x) {
            auto i = ((h - 1 - y) * w + x) * 4;
            assert(argb[y * w + x] == (0xff000000u | (uint32_t(rgba[i]) << 16) |
                                      (uint32_t(rgba[i + 1]) << 8) | rgba[i + 2]));
        }
    }
}

int main() {
    std::mt19937 rng(13);
    for (int k = 0; k < 1000; ++k) {
        int w = 1 + rng() % 90, h = 1 + rng() % 90;
        check(w, h, rng);
    }
    for (int h : {1, 2, 240, 557, 959, 960}) check(640, h, rng);
    std::cout << "PASS: in-place RGBA flip, opaque ARGB and guard words across 1,006 frames\n";
}
