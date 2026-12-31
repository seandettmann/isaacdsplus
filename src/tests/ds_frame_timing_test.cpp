#include "ds_frame_timing.h"
#include <cassert>
#include <iostream>
#include <limits>

int main() {
    isaac_ds::FrameTiming timing;
    assert(timing.summary().fps == 0);
    for (int i = 0; i <= 300; ++i)
        assert(timing.sample(i * 1000.0 / 60) == (i == 300));
    const auto smooth = timing.summary();
    assert(std::abs(smooth.fps - 60) < 1e-9 && smooth.over20 == 0);
    assert(std::abs(smooth.p99 - 1000.0 / 60) < 1e-9);

    double now = 5000;
    for (int i = 0; i < 300; ++i) {
        now += i < 3 ? 100 : i < 15 ? 35 : i < 16 ? 20 : 16;
        assert(timing.sample(now) == (i == 299));
    }
    const auto slow = timing.summary();
    assert(slow.p95 == 20 && slow.p99 == 35 && slow.maxMs == 100);
    assert(slow.over20 == 15 && std::abs(slow.fps - 300000 / (now - 5000)) < 1e-9);
    timing.reset();
    assert(!timing.sample(10) && timing.summary().fps == 0);
    assert(!timing.sample(2010) && timing.summary().maxMs == 2000);
    assert(!timing.sample(4011) && timing.summary().fps == 0);
    assert(!timing.sample(4031) && timing.summary().fps == 50);
    assert(!timing.sample(10) && timing.summary().fps == 0);
    assert(!timing.sample(20) && timing.summary().fps == 100);
    assert(!timing.sample(20) && timing.summary().fps == 0);
    for (double invalid : {-1.0, std::numeric_limits<double>::infinity(),
                           std::numeric_limits<double>::quiet_NaN()}) {
        assert(!timing.sample(invalid) && timing.summary().fps == 0);
        assert(!timing.sample(10) && timing.summary().fps == 0);
        assert(!timing.sample(20) && timing.summary().fps == 100);
    }
    std::cout << "PASS: frame timing, contiguous windows, jank percentiles and clock resets\n";
}
