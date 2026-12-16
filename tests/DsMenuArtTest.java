package io.github.isaacrecomp;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import io.github.isaacrecomp.DsMenuArt.Scene;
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
        int row = scene == Scene.HOME ? 430 : scene == Scene.START_FAILED ? 470 : 568;
        DsMenuArt.draw(sheet, scene, frame, row, scene == Scene.CONNECT ? 28 : 102, 42);
        DsMenuArt.label(sheet, scene == Scene.HOME ? Label.STEAM :
                scene == Scene.START_FAILED ? Label.RETRY : Label.CANCEL, 654, row);
        if (scene == Scene.HOME) DsMenuArt.label(sheet, Label.LOCAL, 654, row + 104);
        if (scene == Scene.START_FAILED) {
            DsMenuArt.label(sheet, Label.LOCAL, 654, row + 80);
            DsMenuArt.label(sheet, Label.DETAILS, 654, row + 160);
        }
        g.dispose();
        if (args.length > 1) ImageIO.write(out, "png", new File(args[1], scene + "-" + frame + ".png"));
    }

    public static void main(String[] args) throws Exception {
        layout(1920,1080,2.5f); layout(1280,720,2); layout(844,390,1);
        layout(2340,1080,3.5f); layout(960,540,2); layout(800,480,1); layout(720,1280,2);
        for (DsSetupTimer.Stage stage : DsSetupTimer.Stage.values()) {
            Scene scene = Scene.forStage(stage);
            check((scene == Scene.SCAN) == (stage == DsSetupTimer.Stage.SCAN), "QR stage");
            check((scene == Scene.CONNECT) == stage.beforeCode(), "connection stage");
        }
        if (args.length == 0) { System.out.println("PASS: layout only (private sheet absent)"); return; }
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
