package io.github.isaacrecomp;

import java.io.*;
import java.nio.file.*;
import java.util.Arrays;

public class DsRestoreTest {
    static void check(boolean ok) { if (!ok) throw new AssertionError(); }
    interface Task { void run() throws Exception; }
    static void reject(Task task) throws Exception {
        try { task.run(); throw new AssertionError("unexpected acceptance"); }
        catch (IOException | IllegalArgumentException expected) {}
    }
    static byte[] flash() throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        DataOutputStream d = new DataOutputStream(out);
        d.writeShort(0xbf); d.writeInt(0); d.writeBytes("TCSO"); d.writeShort(4);
        d.writeInt(0); d.writeUTF("so"); d.writeInt(0);
        d.writeUTF("lock"); d.writeByte(8); d.writeInt(4);
        d.writeUTF("2"); d.writeByte(1); d.writeByte(1);
        d.writeUTF("0"); d.writeByte(1); d.writeByte(0);
        d.writeShort(0); d.writeByte(9); d.writeByte(0);
        d.writeUTF("cols"); d.writeByte(10); d.writeInt(2);
        d.writeByte(0); d.writeDouble(0); d.writeByte(0); d.writeDouble(2); d.writeByte(0);
        d.writeUTF("res"); d.writeByte(6); d.writeByte(0);
        d.writeUTF("qqal"); d.writeByte(2); d.writeUTF("AUTO"); d.writeByte(0);
        d.writeUTF("stats"); d.writeByte(3); d.writeUTF("txt"); d.writeByte(2); d.writeUTF("✓");
        d.writeShort(0); d.writeByte(9); d.writeByte(0);
        byte[] bytes=out.toByteArray();
        java.nio.ByteBuffer.wrap(bytes).putInt(2,bytes.length-6);
        return bytes;
    }
    public static void main(String[] args) throws Exception {
        Path root=Files.createDirectory(Paths.get(args[0]));
        File home=root.toFile();
        Path dir=Files.createDirectory(root.resolve("saves"));
        byte[] input=flash(), result=DsFlashSave.convert(input);
        Files.write(root.resolve("synthetic.flash"),input);
        Files.write(root.resolve("synthetic.native"),result);
        check(new String(result,"UTF-8").equals("ISAACSO1o4:4:locka4:futu4:colsa2:un2;4:qqals6:MEDIUM5:statso1:3:txts3:✓"));
        for(int i=0;i<input.length;i++){
            byte[] cut=Arrays.copyOf(input,i);
            reject(()->DsFlashSave.convert(cut));
        }
        byte[] huge=input.clone();
        java.nio.ByteBuffer.wrap(huge).putInt(31,Integer.MAX_VALUE);
        reject(()->DsFlashSave.convert(huge));
        byte[] old=DsSaveInventoryTest.save("tfft");
        for(int ed=0;ed<3;ed++) {
            int e=ed;
            Path active=dir.resolve(DsProgress.FILES[e]);
            Path tmp=dir.resolve(DsProgress.FILES[e]+".tmp");
            Path ledger=dir.resolve(DsProgress.FILES[e]+".ds-candidates");
            Files.writeString(ledger,"untouched");
            DsRestore first=new DsRestore(home,e,old);
            check(!Files.exists(active));
            first.commit(home);
            reject(()->first.commit(home));
            DsRestore plan=new DsRestore(home,e,DsRestore.fromDocument("so.sol",input,e));
            reject(()->DsRestore.fromDocument(DsProgress.FILES[(e+1)%3],old,e));
            check(DsRestore.fromDocument(DsSaveInventory.exportName(plan.previous),old,e)==old);
            reject(()->DsRestore.fromDocument(DsSaveInventory.exportName(plan.previous),result,e));
            reject(()->plan.commit(dir.toFile()));
            Files.write(tmp,old); reject(()->plan.commit(home)); Files.delete(tmp);
            Files.write(active,DsSaveInventoryTest.save("tttt")); reject(()->plan.commit(home));
            Files.write(active,old);
            Object game=new Object();
            DsRestore.started(game);
            reject(()->plan.commit(home)); reject(()->new DsRestore(home,e,result));
            DsRestore live=DsRestore.preview(home,e,result);
            reject(()->live.commit(home));
            File staged=live.prepare(home);
            check(Arrays.equals(Files.readAllBytes(active),old));
            DsRestore.stopped(game);
            reject(()->live.commit(home));
            reject(()->plan.commit(home));
            Files.write(active,DsSaveInventoryTest.save("tttt"));
            reject(()->DsRestore.resume(home,staged.getName(),home,e,live.location(),live.previous.sha256,live.fingerprint));
            check(!staged.exists());
            Files.write(active,old);
            File tampered=live.prepare(home);
            Files.write(tampered.toPath(),old);
            reject(()->DsRestore.resume(home,tampered.getName(),home,e,live.location(),live.previous.sha256,live.fingerprint));
            File wrong=live.prepare(home);
            reject(()->DsRestore.resume(home,wrong.getName(),home,e,"wrong",live.previous.sha256,live.fingerprint));
            reject(()->DsRestore.resume(home,"../other",home,e,live.location(),live.previous.sha256,live.fingerprint));
            check(Arrays.equals(Files.readAllBytes(active),old));
            File approved=live.prepare(home);
            DsRestore.resume(home,approved.getName(),home,e,live.location(),live.previous.sha256,live.fingerprint).commit(home);
            reject(()->DsRestore.resume(home,approved.getName(),home,e,live.location(),live.previous.sha256,live.fingerprint));
            check(Arrays.equals(Files.readAllBytes(active),result));
            Path undo=DsRestore.undo(home,e).toPath();
            check(Arrays.equals(Files.readAllBytes(undo),old));
            new DsRestore(home,e,Files.readAllBytes(undo)).commit(home);
            check(Arrays.equals(Files.readAllBytes(active),old));
            check(Arrays.equals(Files.readAllBytes(undo),result));
            check(Files.readString(ledger).equals("untouched"));
            Files.write(active,new byte[0]);
            reject(()->new DsRestore(home,e,result));
        }
        System.out.println("PASS: synthetic Flash conversion, preview, conflict, game lifecycle, stale backup, restore and undo across all editions");
    }
}
