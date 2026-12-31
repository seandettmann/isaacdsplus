package io.github.isaacrecomp;

/** Source rectangles in ds_setup_ink.png and placement in the 1280 x 720 design. */
final class DsMenuArt {
    static final int FRAME_MS = 230;

    // Two columns in ds_setup_loops.png. Keep row numbers independent of enum order.
    enum Loop {
        WARNING(0), CURLED(1), DRAWING(2), DAZED(3), LIGHT(4);
        static final int SIZE = 512;
        final int row;
        Loop(int row) { this.row = row; }

        static Loop forScene(Scene scene) {
            switch (scene) {
                case CHECK: case CONNECT: case LOGIN: case LICENSE: case CATALOG: case EDITION:
                    return WARNING;
                case HOME: return CURLED;
                case DOWNLOAD: case RECONNECT: case VERIFY: case CLOUD: return DRAWING;
                case START_FAILED: case PAUSED: case STORAGE: return DAZED;
                case UNSUPPORTED: return LIGHT;
                case SCAN: return null;
                default: throw new AssertionError(scene);
            }
        }

        static Loop account(boolean manual) { return manual ? DRAWING : WARNING; }

        // A shared monotonic phase survives scene changes, progress updates and QR challenges.
        static int frame(long uptime) { return (int) ((uptime / FRAME_MS) & 1); }
        static long delay(long uptime) { return FRAME_MS - uptime % FRAME_MS; }
    }
    enum Label {
        STEAM("Sign in with Steam"),
        LOCAL("Use local files"),
        CANCEL("Cancel"),
        RETRY("Try again"),
        DETAILS("Setup details"),
        AGAIN("Check again"),
        ACCESS("Check storage access"),
        CONNECT("Connecting to Steam..."),
        SCAN("Scan with Steam Guard"),
        LOGIN("Signing in..."),
        LICENSE("Checking your game..."),
        DOWNLOAD("Downloading files..."),
        CHECK("Checking local files..."),
        START_FAILED("Steam couldn’t start"),
        PAUSED("Setup paused"),
        STORAGE("Save folder unavailable"),
        UNSUPPORTED("Can’t open DS+"),
        VERIFY("Checking game files..."),
        RECONNECT("Retrying download..."),
        CATALOG("Finding game files...");

        final String text;
        Label(String text) { this.text = text; }
    }

    enum Scene {
        HOME(0, null), EDITION(0, null), CONNECT(2, Label.CONNECT), SCAN(-1, Label.SCAN),
        LOGIN(0, Label.LOGIN), LICENSE(4, Label.LICENSE), CATALOG(4, Label.CATALOG),
        DOWNLOAD(6, Label.DOWNLOAD), RECONNECT(6, Label.RECONNECT),
        CLOUD(6, null), CHECK(8, Label.CHECK), VERIFY(8, Label.VERIFY),
        START_FAILED(10, Label.START_FAILED), PAUSED(10, Label.PAUSED),
        STORAGE(10, Label.STORAGE), UNSUPPORTED(10, Label.UNSUPPORTED);

        final int tile;
        final Label heading;
        Scene(int tile, Label heading) { this.tile = tile; this.heading = heading; }

        int headingY() {
            return this == PAUSED || this == STORAGE || this == UNSUPPORTED ? 350 : 380;
        }

        static Scene forStage(DsSetupTimer.Stage stage) {
            if (stage.beforeCode()) return CONNECT;
            switch (stage) {
                case LOCAL: return CHECK;
                case LOGIN: return LOGIN;
                case CLOUD: return CLOUD;
                case LICENSE: return LICENSE;
                case CATALOG: return CATALOG;
                case SCAN: return SCAN;
                case DOWNLOAD: return DOWNLOAD;
                case VERIFY: return VERIFY;
                default: throw new IllegalArgumentException(stage.name());
            }
        }
    }

    interface Sheet {
        void draw(int sx, int sy, int sw, int sh, int x, int y, int w, int h);
    }

    static void label(Sheet sheet, Label label, int x, int center) {
        int index = label.ordinal();
        sheet.draw(680 + index / 10 * 680, 1380 + index % 10 * 64, 660, 64,
                x, center - 32, 660, 64);
    }

    private static void figure(Sheet sheet, int tile, int x, int y, int w, int h) {
        sheet.draw(tile % 4 * 500, tile / 4 * 460, 500, 460, x, y, w, h);
    }

    static void draw(Sheet sheet, Scene scene, int frame, int selectedY, int seconds, int percent) {
        draw(sheet, scene, frame, selectedY, seconds, percent, true);
    }

    static void draw(Sheet sheet, Scene scene, int frame, int selectedY, int seconds, int percent,
                     boolean legacyFigures) {
        sheet.draw(0, 1380, 660, 312, 625, 62, 550, 260);
        if (legacyFigures && (scene == Scene.HOME || scene == Scene.EDITION)) {
            figure(sheet, frame, 36, 163, 360, 370);
            figure(sheet, 2 + frame, 384, 337, 212, 202);
        } else {
            if (legacyFigures && scene.tile >= 0) figure(sheet, scene.tile + frame, 60, 132, 500, 460);
            if (scene.heading != null) label(sheet, scene.heading, 565, scene.headingY());
        }
        if (selectedY >= 0) sheet.draw(frame * 60, 1700, 60, 60, 614, selectedY - 30, 60, 60);
        if (scene == Scene.SCAN) {
            caption(sheet, 1, 895, 443);
            caption(sheet, 4, 805, 494);
            if (seconds >= 0) number(sheet, seconds / 60 + ":" + (seconds % 60 < 10 ? "0" : "")
                    + seconds % 60, 1084, 494);
        } else if (scene == Scene.CONNECT && seconds >= 0) {
            number(sheet, Integer.toString(seconds), 710, 465);
            caption(sheet, 0, 945, 465);
        } else if (scene == Scene.LICENSE || scene == Scene.CHECK || scene == Scene.VERIFY) {
            caption(sheet, scene == Scene.LICENSE ? 2 : 3, 890, 465);
        } else if (scene == Scene.DOWNLOAD && percent >= 0) {
            // The percent tile overlaps LOGIN. The view draws the mark beside the digits.
            number(sheet, Integer.toString(percent), 1102, 478);
        }
    }

    // Trimmed letters from the pinned setup labels (x, label row, width).
    // Preserve the 64px line box so the hand-drawn baselines stay intact.
    private static final String LETTERS = "ABCDEFGHILMNORSTUW…KPVY";
    private static final int[][] GLYPHS = {
        {754,2,21}, {1906,15,21}, {715,2,35}, {920,4,36}, {863,2,32},
        {1009,1,44}, {767,0,28}, {1024,0,25}, {754,0,10}, {899,2,21},
        {1205,0,36}, {798,0,39}, {865,1,36}, {754,3,38}, {713,0,39},
        {713,3,37}, {714,1,29}, {923,0,47}, {1944,11,34},
        {859,5,28}, {866,4,37}, {1455,5,23}, {795,3,30}
    };

    static int letteringWidth(String text) {
        int width = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = Character.toUpperCase(text.charAt(i));
            int index = LETTERS.indexOf(c);
            if(c>='0' && c<='9'){width+=36;continue;}
            if (index < 0 && c != ' ') return -1;
            width += index < 0 ? 14 : GLYPHS[index][2] + 4;
        }
        return width;
    }

    static boolean lettering(Sheet sheet, String text, int x, int y, float scale, boolean centered) {
        int width=letteringWidth(text);
        if(width<0)return false;
        scale = Math.min(scale, (centered ? 605f : 554f) / Math.max(1, width));
        float left = centered ? x - width * scale / 2 : x;
        int half = Math.round(32 * scale);
        for (int i = 0; i < text.length(); i++) {
            int index = LETTERS.indexOf(Character.toUpperCase(text.charAt(i)));
            char ch=text.charAt(i);
            if(ch>='0' && ch<='9'){
                int side=Math.round(44*scale);
                sheet.draw((ch-'0')*60,1980,60,60,Math.round(left-5*scale),y-side/2,side,side);
                left+=36*scale;
                continue;
            }
            if (index < 0) { left += 14 * scale; continue; }
            int[] glyph = GLYPHS[index];
            sheet.draw(glyph[0], 1380 + glyph[1] % 10 * 64, glyph[2], 64,
                    Math.round(left), y - half, Math.round(glyph[2] * scale), half * 2);
            left += (glyph[2] + 4) * scale;
        }
        return true;
    }

    private static void caption(Sheet sheet, int row, int x, int y) {
        // Trim the transparent margins around the captions moved off centre.
        int width = row == 0 || row == 4 ? 420 : 660;
        sheet.draw(330 - width / 2, 1760 + row * 44, width, 44, x - width / 2, y - 22, width, 44);
    }

    private static void number(Sheet sheet, String value, int x, int y) {
        int left = x - value.length() * 16;
        for (int i = 0; i < value.length(); i++) {
            int glyph = "0123456789:".indexOf(value.charAt(i));
            sheet.draw(glyph * 60, 1980, 60, 60, left + i * 32 - 5, y - 21, 42, 42);
        }
    }

    float scale, left, top, headerScale;
    int rowHeight, firstCenter;
    void resize(int width, int height, float density, Scene scene, int rows) {
        scale = Math.min(width / 1280f, height / 720f);
        left = (width - 1280 * scale) / 2;
        top = (height - 720 * scale) / 2;
        if (scene == Scene.EDITION) {
            int wanted = Math.max(Math.round(76 * scale), Math.round(48 * density));
            rowHeight = Math.min(wanted, (height - Math.round(top + 200 * scale)) / Math.max(1, rows));
            firstCenter = height - Math.round(top) - rows * rowHeight + rowHeight / 2;
            if (firstCenter - rowHeight / 2 < top + 380 * scale)
                firstCenter = height - rows * rowHeight + rowHeight / 2;
            headerScale = Math.min(1f, (firstCenter - rowHeight / 2 - top) / (390 * scale));
            return;
        }
        int center = scene == Scene.HOME ? 430 : scene == Scene.PAUSED ? 515 : rows > 1 ? 470 : 568;
        firstCenter = Math.round(top + center * scale);
        int wanted = Math.max(Math.round((rows == 3 ? 80 : 104) * scale), Math.round(48 * density));
        rowHeight = Math.min(wanted, (height - firstCenter) * 2 / Math.max(1, 2 * rows - 1));
        if (rows == 3 && rowHeight < 48 * density) {
            int space = height - Math.round(top + 300 * scale);
            rowHeight = Math.min(wanted, space / rows);
            firstCenter = height - rowHeight * rows + rowHeight / 2;
        }
        // Reserve a separate message band above touch targets, even on dense displays.
        int firstTop = firstCenter - rowHeight / 2;
        int reserved = scene == Scene.PAUSED ? 490 : 424;
        headerScale = rows >= 2 && scene != Scene.HOME && scale > 0
                ? Math.min(1f, (firstTop - top) / (reserved * scale)) : 1f;
    }
}
