package io.github.isaacrecomp;

import java.util.Random;

/** Low byte holds the unused photos. Bits 8..10 hold the last choice. */
final class DsTitlePhotos {
    static int next(int state, Random random) {
        int remaining = state & 255;
        int choices = remaining;
        if (remaining == 0) {
            remaining = choices = 255;
            if (state != 0) choices &= ~(1 << index(state));
        }
        int skip = random.nextInt(Integer.bitCount(choices));
        while (skip-- > 0) choices &= choices - 1;
        int chosen = Integer.numberOfTrailingZeros(choices);
        // The sentinel distinguishes an exhausted bag ending at zero from first use.
        return 0x800 | (chosen << 8) | (remaining & ~(1 << chosen));
    }

    static int index(int state) { return (state >>> 8) & 7; }
}
