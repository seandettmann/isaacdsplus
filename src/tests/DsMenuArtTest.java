package io.github.isaacrecomp;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import io.github.isaacrecomp.DsMenuArt.Scene;
import io.github.isaacrecomp.DsMenuArt.Loop;
import io.github.isaacrecomp.DsMenuArt.Label;

/** Host-side checks for setup placement, artwork, motion and controller targets. */
public final class DsMenuArtTest {
    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }

    private static void layout(int w, int h, float density) {
        DsMenuArt m = new DsMenuArt();
        for (Scene scene : Scene.values()) {
            int rows = scene == Scene.EDITION ? 4 : scene == Scene.HOME ? 2 : scene == Scene.PAUSED || scene == Scene.START_FAILED ? 3 : 1;
            m.resize(w, h, density, scene, rows);
            check(m.left >= -0.01f && m.top >= -0.01f, "cropped canvas");
            check(m.rowHeight >= Math.round(48 * density), "small target " + w + " " + scene);
            int top = m.firstCenter - m.rowHeight / 2;
            if (scene == Scene.EDITION)
                check(top >= Math.round(m.top + 380 * m.scale * m.headerScale), "edition title overlap");
            if (rows == 3) {
                int required = scene == Scene.PAUSED ? 490 : 424;
                check(top >= Math.round(m.top + required * m.scale * m.headerScale), "message overlap");
            }
            check(top >= 0 && top + rows * m.rowHeight <= h, "offscreen " + w + " " + scene);
        }
    }

    private static void render(BufferedImage ink, Scene scene, int frame, String[] args) throws Exception {
        BufferedImage out = new BufferedImage(1280, 720, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        DsMenuArt.Sheet sheet = (sx, sy, sw, sh, x, y, w, h) -> {
            BufferedImage part = ink.getSubimage(sx, sy, sw, sh);
            boolean seen = false;
            for (int b = 0; b < sh; b++) for (int a = 0; a < sw; a++) {
                if ((part.getRGB(a,b) >>> 24) < 32) continue;
                seen = true;
                int dx = x + a * w / sw, dy = y + b * h / sh;
                check(dx >= 0 && dx < 1280 && dy >= 0 && dy < 720, "clipped ink");
            }
            check(seen, "empty tile");
            g.drawImage(part, x, y, w, h, null);
        };
        int row = scene == Scene.EDITION ? 450 : scene == Scene.HOME ? 430 : scene == Scene.START_FAILED ? 470 : 568;
        DsMenuArt.draw(sheet, scene, frame, row, scene == Scene.CONNECT ? 28 : 102, 42);
        if (scene == Scene.EDITION) {
            check(DsMenuArt.lettering(sheet, "Choose an edition", 894, 353, 1f, true), "heading");
            int y = 450;
            for (String title : new String[]{"The Binding of Isaac", "Wrath of the Lamb", "Eternal Edition", "Cancel"}) {
                check(DsMenuArt.lettering(sheet, title, 686, y, .94f, false), title);
                y += 76;
            }
        } else if (scene == Scene.CLOUD) {
            check(DsMenuArt.lettering(sheet, "Reading Steam Cloud…", 894, 380, 1f, true), "cloud");
        } else DsMenuArt.label(sheet, scene == Scene.HOME ? Label.STEAM :
                scene == Scene.START_FAILED ? Label.RETRY : Label.CANCEL, 654, row);
        if (scene == Scene.HOME) DsMenuArt.label(sheet, Label.LOCAL, 654, row + 104);
        if (scene == Scene.START_FAILED) {
            DsMenuArt.label(sheet, Label.LOCAL, 654, row + 80);
            DsMenuArt.label(sheet, Label.DETAILS, 654, row + 160);
        }
        g.dispose();
        if (args.length > 1) ImageIO.write(out, "png", new File(args[1], scene + "-" + frame + ".png"));
    }

    private static void loops() throws Exception {
        Scene[] screens = {Scene.CHECK, Scene.HOME, null, null, Scene.CONNECT, Scene.SCAN,
                Scene.LOGIN, Scene.LICENSE, Scene.CATALOG, Scene.EDITION, Scene.DOWNLOAD,
                Scene.RECONNECT, Scene.VERIFY, Scene.CLOUD, Scene.PAUSED, Scene.START_FAILED,
                Scene.PAUSED, null, Scene.STORAGE, Scene.STORAGE, Scene.UNSUPPORTED, null, null};
        int[] picks = {17,9,17,17,17,0,17,17,17,17,13,13,13,13,10,10,10,10,10,10,11,10,13};
        int[] pickerByRow = {17,9,13,10,11};
        for (int i = 0; i < screens.length; i++) {
            Loop loop = screens[i] != null ? Loop.forScene(screens[i])
                    : i == 17 || i == 21 ? Loop.DAZED : Loop.account(i == 22);
            check((loop == null ? 0 : pickerByRow[loop.row]) == picks[i], "screen " + (i + 1));
        }
        for (Scene scene : Scene.values()) {
            DsMenuArt.draw((sx, sy, sw, sh, x, y, w, h) -> {
                check(sy >= 1380, "old figure remains " + scene);
            }, scene, 1, 500, 30, 80, false);
        }
        for (long now : new long[]{0, 229, 230, 459, 460, 4294967297L}) {
            long delay = Loop.delay(now);
            check(delay > 0 && delay <= 230 && (now + delay) % 230 == 0, "phase delay");
            check(Loop.frame(now) == Loop.frame(now + delay - 1), "frame restarted");
            check(Loop.frame(now) != Loop.frame(now + delay), "frame stalled");
        }
        File file = new File("android/app/src/main/assets/ds_setup_loops.png");
        if (!file.isFile()) return;
        BufferedImage atlas = ImageIO.read(file);
        int size = Loop.SIZE;
        check(atlas.getWidth() == size * 2 && atlas.getHeight() == size * 5, "loop sheet");
        for (Loop loop : Loop.values()) {
            int changes = 0, first = 0, second = 0;
            for (int y = loop.row * size; y < (loop.row + 1) * size; y++)
                for (int x = 0; x < size; x++) {
                    int a = atlas.getRGB(x, y) & 255, b = atlas.getRGB(x + size, y) & 255;
                    if (a > 128) first++;
                    if (b > 128) second++;
                    if (Math.abs(a - b) > 32) changes++;
                }
            check(first > 500 && second > 500 && changes > 500, "missing motion " + loop);
        }
        System.out.println("PASS: private loop sheet and 10 distinct frame positions");
    }

    public static void main(String[] args) throws Exception {
        loops();
        boolean[] choices={true,true,true};
        DsSteamPage steam=new DsSteamPage("Steam sync",Loop.WARNING,null,choices);
        steam.toggle(0);
        check(!choices[0] && !choices[1] && !choices[2],"forget must disable both");
        steam.toggle(2);
        check(choices[0] && !choices[1] && choices[2],"independent awards");
        steam.toggle(1);steam.toggle(2);
        check(choices[0] && choices[1] && !choices[2],"independent saves");
        for(int i=0;i<5;i++){
            int y=steam.center(i,5);
            check(y>=36 && y<=684 && (i==0 || y-steam.center(i-1,5)>=72),"consent hit regions");
        }
        for(String copy:new String[]{"Steam ID …0123    Eternal Edition","Remember me here",
                "Sync saves both ways","Sync new achievements","Agree and continue","Pending unlocks stay here",
                "Eligible Steam unlocks are permanent","Load on start   Send with Sync now","Close Isaac on PC before Sync now"})
            check(DsMenuArt.letteringWidth(copy)>0,copy);
        for (int p = 0; p <= 100; p++) {
            int[] digits = {0};
            DsMenuArt.draw((sx, sy, sw, sh, x, y, w, h) -> {
                if (sy != 1980) return;
                check(sx >= 0 && sx + sw <= 600, "non-digit in download");
                digits[0]++;
            }, Scene.DOWNLOAD, 0, 568, -1, p);
            check(digits[0] == Integer.toString(p).length(), "download " + p);
        }
        layout(1920,1080,2.5f); layout(1280,720,2); layout(844,390,1);
        layout(2340,1080,3.5f); layout(960,540,2); layout(800,480,1); layout(720,1280,2);
        for (DsSetupTimer.Stage stage : DsSetupTimer.Stage.values()) {
            Scene scene = Scene.forStage(stage);
            check((scene == Scene.SCAN) == (stage == DsSetupTimer.Stage.SCAN), "QR stage");
            check((scene == Scene.CONNECT) == stage.beforeCode(), "connection stage");
        }
        if (args.length == 0) { System.out.println("PASS: layout, setup mappings and timing (legacy sheet absent)"); return; }
        BufferedImage ink = ImageIO.read(new File(args[0]));
        if (ink.getWidth() == 1440) {
            check(ink.getHeight() == 1824, "DS+ sheet size");
            check((ink.getRGB(975,720) & 255) > 0, "missing selection arrow");
        } else {
            check(ink.getWidth() == 2048 && ink.getHeight() == 2048, "setup sheet size");
            for (Scene scene : Scene.values())
                for (int frame = 0; frame < 2; frame++) render(ink, scene, frame, args);
        }
        System.out.println("PASS: setup stages, seven viewport sizes and " + ink.getWidth() + "px sheet");
    }
}
