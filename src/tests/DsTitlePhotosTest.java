package io.github.isaacrecomp;

import java.util.Random;

public final class DsTitlePhotosTest {
    public static void main(String[] args) {
        int state = 0, last = -1;
        for (int cycle = 0; cycle < 1000; cycle++) {
            int seen = 0;
            for (int i = 0; i < 8; i++) {
                // Recreate the generator as on a cold launch. Only state persists.
                state = DsTitlePhotos.next(state, new Random(cycle*8L+i));
                int id = DsTitlePhotos.index(state);
                if (id == last || (seen & (1 << id)) != 0) throw new AssertionError();
                seen |= 1 << id;
                last = id;
            }
            if (seen != 255) throw new AssertionError();
        }
    }
}
