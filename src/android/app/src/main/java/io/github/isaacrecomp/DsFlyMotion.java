package io.github.isaacrecomp;

/** One 9.6 second loop in a 480-unit square, independent of setup state. */
final class DsFlyMotion {
    private int frame;
    float x, y, angle, wings;

    DsFlyMotion() { sample(); }

    void advance() {
        frame = (frame + 1) % 96;
        sample();
    }

    private void sample() {
        double t = frame * Math.PI / 48;
        x = (float) (85 * Math.sin(t) + 12 * Math.sin(4 * t));
        y = (float) (43 * Math.sin(2 * t + .7) + 6 * Math.cos(7 * t));
        angle = (float) (17 * Math.cos(t) + 6 * Math.sin(5 * t));
        wings = frame % 2 == 0 ? 1f : .85f;
    }
}
