package io.github.isaacrecomp;

/** One step per deflection, including slow crossings of the dead zone. */
final class DsMenuAxis {
    private int held;

    int step(float hat, float stick) {
        float y = hat != 0 ? hat : stick;
        if (Math.abs(y) < .35f) held = 0;
        int direction = y > .6f ? 1 : y < -.6f ? -1 : 0;
        if (direction == 0 || direction == held) return 0;
        held = direction;
        return direction;
    }
}
