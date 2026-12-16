package io.github.isaacrecomp;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Comparator;
public final class DsSaveInventoryTest {
    static void ok(boolean b){if(!b)throw new AssertionError();}
    static byte[] save(String flags){return ("ISAACSO1o1:4:locka"+flags.length()+":"+flags).getBytes(StandardCharsets.US_ASCII);}
    static void refused(Path root,DsSaveInventory.Entry e)throws Exception{
        try{DsSaveInventory.snapshot(root.toFile(),e);throw new AssertionError("stale or invalid export allowed");}catch(IOException expected){}
    }
    public static void main(String[] args)throws Exception{
        Path root=Files.createTempDirectory("ds-inventory");
        try{
            for(int edition=0;edition<3;edition++){
                Path active=root.resolve(DsSaveInventory.filename(edition,0));
                Path first=root.resolve(DsSaveInventory.filename(edition,1));
                Path second=root.resolve(DsSaveInventory.filename(edition,2));
                Files.write(active,save("tft"));Files.write(first,save("ttf"));Files.write(second,new byte[]{0});
                DsSaveInventory.Entry[] rows=DsSaveInventory.inspect(root.toFile(),edition);
                ok(rows.length==4&&rows[0].status==DsSaveInventory.Status.PARSEABLE&&rows[1].status==DsSaveInventory.Status.PARSEABLE);
                ok(rows[2].status==DsSaveInventory.Status.INVALID&&rows[3].status==DsSaveInventory.Status.MISSING);
                ok(rows[0].bytes==Files.size(active)&&rows[0].sha256.equals(DsSaveInventory.hash(save("tft"))));
                ok(DsSaveInventory.isRecoveryName(DsSaveInventory.exportName(rows[1])));
                byte[] snap=DsSaveInventory.snapshot(root.toFile(),rows[1]);
                ok(DsSaveInventory.matches(new java.io.ByteArrayInputStream(snap),rows[1]));
                ok(!DsSaveInventory.matches(new java.io.ByteArrayInputStream(save("fft")),rows[1]));
                ok(!DsSaveInventory.matches(new java.io.ByteArrayInputStream(Arrays.copyOf(snap,snap.length-1)),rows[1]));
                ok(!DsSaveInventory.matches(new java.io.ByteArrayInputStream(Arrays.copyOf(snap,snap.length+1)),rows[1]));
                Files.write(first,save("fft")); // backup rotated after selection
                refused(root,rows[1]);ok(Arrays.equals(snap,save("ttf")));refused(root,rows[2]);
                ok(Arrays.equals(Files.readAllBytes(active),save("tft")));
                Files.delete(first);refused(root,rows[1]);
            }
            Path sub=Files.createDirectory(root.resolve("saves"));
            ok(DsSaveInventory.inspect(root.toFile(),0)[0].status==DsSaveInventory.Status.MISSING);
            Path active=sub.resolve(DsSaveInventory.filename(0,0));Files.write(active,save("fff"));
            DsSaveInventory.Entry e=DsSaveInventory.inspect(root.toFile(),0)[0];
            ok(Arrays.equals(DsSaveInventory.snapshot(root.toFile(),e),save("fff")));
            try(java.io.RandomAccessFile big=new java.io.RandomAccessFile(active.toFile(),"rw")){big.setLength(DsProgress.MAX_SAVE+1L);}
            ok(DsSaveInventory.inspect(root.toFile(),0)[0].status==DsSaveInventory.Status.UNAVAILABLE);refused(root,e);
            for(String name:new String[]{null,"", ".recovery", "../save.recovery", "a\\b.recovery", "isaac_save.sol", "isaac_save.sol.ds-bak1", "x.recovery.tmp"})ok(!DsSaveInventory.isRecoveryName(name));
            ok(DsSaveInventory.isRecoveryName("save (1).recovery"));
            try{DsSaveInventory.filename(3,0);throw new AssertionError();}catch(IllegalArgumentException expected){}
            try{DsSaveInventory.filename(0,-1);throw new AssertionError();}catch(IllegalArgumentException expected){}
            ok(DsSaveInventory.hash(new byte[0]).equals("e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855"));
        }finally{try(java.util.stream.Stream<Path> p=Files.walk(root)){for(Path f:(Iterable<Path>)p.sorted(Comparator.reverseOrder())::iterator)Files.delete(f);}}
        System.out.println("PASS: three-edition save inventory, legacy/current paths, malformed/oversize files, immutable export selection, changed or deleted backup rejection, SHA-256 export readback, and recovery filename guards");
    }
}
