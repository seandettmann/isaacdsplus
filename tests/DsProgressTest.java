package io.github.isaacrecomp;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.BitSet;
import java.util.Arrays;
import java.util.Random;
public final class DsProgressTest {
    static byte[] bytes(String s){return s.getBytes(StandardCharsets.UTF_8);}
    static void ok(boolean b){if(!b)throw new AssertionError();}
    static void bad(Runnable r){try{r.run();}catch(IllegalArgumentException e){return;}throw new AssertionError("invalid input accepted");}
    public static void main(String[] a)throws Exception{
        int[] counts={52,84,99};for(int i=0;i<3;i++){
            BitSet all=new BitSet();all.set(0,114);ok(DsProgress.namedCount(DsCatalog.IDS[i],all)==counts[i]);
        }
        String raw="ISAACSO1o2:4:locka6:ftn1;fzu1:xo1:3:keya2:s3:foo n0;".replace("foo ","foo");
        BitSet flags=DsProgress.saved(bytes(raw),65);ok(flags.cardinality()==2&&flags.get(1)&&flags.get(2));
        for(String invalid:new String[]{raw+"x",raw.substring(0,raw.length()-1),"ISAACSO1o1:4:locka1:s4:true","ISAACSO1o1:4:locka1:n2;","ISAACSO1o2:4:locka1:t4:locka1:f","ISAACSO1o1:1:xt","ISAACSO1o1:4:locka999999999999:t"})bad(()->DsProgress.saved(bytes(invalid),65));
        for(int i=0;i<raw.length();i++){ final byte[] truncated=Arrays.copyOf(bytes(raw),i);bad(()->DsProgress.saved(truncated,65)); }
        Random rng=new Random(113200);
        for(int k=0;k<1000;k++){
            StringBuilder l=new StringBuilder("DSCAND1\neternal\n");BitSet expected=new BitSet();
            for(int i=113;i>=0;i--){boolean bit=rng.nextBoolean();l.append(bit?'1':'0');if(bit)expected.set(i);}l.append('\n');
            ok(DsProgress.ledger(bytes(l.toString()),"eternal",114).equals(expected));
            StringBuilder s=new StringBuilder("ISAACSO1o1:4:locka114:");for(int i=0;i<114;i++)s.append(expected.get(i)?"t":"f");
            ok(DsProgress.saved(bytes(s.toString()),114).equals(expected));
        }
        String led="DSCAND1\nog\n"+"0".repeat(114)+"\n";ok(DsProgress.ledger(bytes(led),"og",65).isEmpty());
        bad(()->DsProgress.ledger(bytes(led.replace("og","wotl")),"og",65));
        bad(()->DsProgress.ledger(bytes(led.replaceFirst("0","1")),"og",65));
        Path tmp=Files.createTempDirectory("ds-progress-test");try{
            ok(DsProgress.saveDirectory(tmp.toFile()).equals(tmp.toFile()));Path saves=Files.createDirectory(tmp.resolve("saves"));
            ok(DsProgress.saveDirectory(tmp.toFile()).equals(saves.toFile()));Files.delete(saves);
            Path file=tmp.resolve("save");Files.write(file,bytes(raw));ok(Arrays.equals(DsProgress.read(file.toFile(),1000),bytes(raw)));
            try{DsProgress.read(file.toFile(),3);throw new AssertionError();}catch(java.io.IOException expected){}Files.delete(file);
        }finally{Files.delete(tmp);}
        System.out.println("PASS: Java save and candidate reader, catalog counts, bounded file reads, legacy/current path selection, truncations and 1000 randomized round trips");
    }
}
