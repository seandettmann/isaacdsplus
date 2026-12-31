#pragma once
#include <cstddef>
#include <cstdint>
namespace isaac_ds {
// glReadPixels writes bottom-up RGBA bytes into the Android output array.
// Convert to opaque ARGB while swapping rows, with no second full-frame buffer.
inline void rgbaToArgbFlippedInPlace(uint32_t* pixels, int w, int h) {
    auto opaque = [](uint32_t pixel) {
        const auto* p = reinterpret_cast<const unsigned char*>(&pixel);
        return 0xff000000u | (uint32_t(p[0]) << 16) | (uint32_t(p[1]) << 8) | p[2];
    };
    for (int y = 0; y < h / 2; ++y) {
        auto* top = pixels + static_cast<std::size_t>(y) * w;
        auto* bottom = pixels + static_cast<std::size_t>(h - 1 - y) * w;
        for (int x = 0; x < w; ++x) {
            const uint32_t saved = top[x];
            top[x] = opaque(bottom[x]);
            bottom[x] = opaque(saved);
        }
    }
    if (h % 2) {
        auto* middle = pixels + static_cast<std::size_t>(h / 2) * w;
        for (int x = 0; x < w; ++x) middle[x] = opaque(middle[x]);
    }
}
}
