package io.github.isaacrecomp;
import java.io.File;
import java.nio.file.Files;
import android.content.Context;
import android.os.Environment;

public class DsStorageTest {
    static void unavailable(Context c) {
        try { DsStorage.resolveRootDir(c,true); throw new AssertionError("unexpected fallback"); }
        catch (DsStorage.Unavailable expected) {}
    }
    static void expect(Context c, File dir) {
        if (!dir.equals(DsStorage.resolveRootDir(c,true))) throw new AssertionError();
    }
    public static void main(String[] args) throws Exception {
        File base = new File(args[0]);
        Environment.storage = new File(base,"phone");
        Context c = new Context();
        c.home = new File(base, "private");
        File sd = new File(base,"sd/IsaacFlash");
        File save = new File(sd,"saves/isaac_eternal_save.sol");
        Files.createDirectories(save.toPath().getParent());
        Files.writeString(save.toPath(),"synthetic");
        File[] present = { new File(base,"sd/Android/data/test/files") };
        c.dirs=present;
        DsStorage.prepareSteamRoot(c);
        Files.createFile(DsStorage.steamFile(c).toPath());
        expect(c,sd);
        File removed = new File(base,"offline");
        Files.move(sd.toPath(),removed.toPath());
        c.dirs=new File[0];
        unavailable(c);
        File phone=new File(Environment.storage,"IsaacFlash");
        if (phone.exists() || sd.exists()) throw new AssertionError();
        Files.createDirectories(phone.toPath());
        unavailable(c);
        Files.move(removed.toPath(),sd.toPath());
        c.dirs=present;
        Environment.granted=false;
        unavailable(c);
        Environment.granted=true;
        expect(c,sd);
        if(!Files.readString(save.toPath()).equals("synthetic"))throw new AssertionError();
        Files.writeString(new File(c.home,"save-root.v1").toPath(),"broken");
        unavailable(c);
        c.home=new File(base,"legacy");
        Files.createDirectories(DsStorage.steamRoot(c).toPath());
        Files.createFile(new File(DsStorage.steamRoot(c),".shared-saves").toPath());
        Files.createFile(DsStorage.steamFile(c).toPath());
        expect(c,sd);
        c.home=new File(base,"fresh");
        Environment.granted=false;
        DsStorage.prepareSteamRoot(c);
        Files.createFile(DsStorage.steamFile(c).toPath());
        expect(c,DsStorage.steamRoot(c));
        Environment.granted=true;
        expect(c,DsStorage.steamRoot(c));
        c.home=new File(base,"custom");
        c.home.mkdirs();
        Files.writeString(new File(phone,"datadir.txt").toPath(),removed.getAbsolutePath());
        unavailable(c);
        System.out.println("PASS: SD removal, reconnect, permission loss, legacy, private and missing custom roots");
    }
}
