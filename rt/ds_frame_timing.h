#pragma once
#include <algorithm>
#include <array>
#include <cmath>
#include <cstddef>

namespace isaac_ds {
class FrameTiming {
    static constexpr std::size_t capacity = 300;
    std::array<double, capacity> intervals_{};
    std::size_t count_ = 0;
    double previous_ = 0;
    bool started_ = false;

public:
    struct Summary {
        double fps = 0, p95 = 0, p99 = 0, maxMs = 0;
        int over20 = 0;
    };

    void reset() {
        started_ = false;
        count_ = 0;
    }

    // The last timestamp of a completed window starts the next one.
    bool sample(double nowMs) {
        if (!std::isfinite(nowMs) || nowMs < 0) {
            reset();
            return false;
        }
        const double dt = nowMs - previous_;
        previous_ = nowMs;
        if (!started_ || dt <= 0 || dt > 2000) {
            started_ = true;
            count_ = 0;
            return false;
        }
        if (count_ == capacity) count_ = 0;
        intervals_[count_++] = dt;
        return count_ == capacity;
    }

    // Nearest-rank percentiles in milliseconds, also valid for partial windows.
    Summary summary() const {
        Summary result;
        if (!count_) return result;
        auto sorted = intervals_;
        std::sort(sorted.begin(), sorted.begin() + count_);
        double total = 0;
        for (std::size_t i = 0; i < count_; ++i) {
            total += sorted[i];
            if (sorted[i] > 20) ++result.over20;
        }
        result.fps = 1000.0 * count_ / total;
        result.p95 = sorted[(95 * count_ - 1) / 100];
        result.p99 = sorted[(99 * count_ - 1) / 100];
        result.maxMs = sorted[count_ - 1];
        return result;
    }
};
}
