package io.github.isaacrecomp;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.util.*;
import java.util.zip.*;
import static io.github.isaacrecomp.DsRestoreTest.*;

public class DsCloudSaveTest {
    // Synthetic slots 1, 4 and 64. Independent fixed vector for both widths.
    static final String FLAGS="8368483363880248035428074003133807600214336760522433686332640368683366830848736388004803532807400313380760021433666032240368683264836848336488084873538807450313280740021138676052143366603224036868326408368483363880048035328074003133807600214336760522433686332640368683366830848736388004803532807400313380760021433666032240368683264836848336388084873538807450313280740021138676052143366603224036868326";
    static final String FIELDS=",0,true,0,2,3,4,5,6,7,8,9,0'1'0,0'3,0'1,0,10,11";
    static String fields(int edition) {
        return edition==0 ? FIELDS.substring(0,FIELDS.indexOf(",10,11")) : FIELDS;
    }
    static byte[] ascii(String s){return s.getBytes(StandardCharsets.US_ASCII);}
    // Synthetic outputs of the pinned aloc routines in an isolated host simulation.
    // The final slots distinguish the 200-digit Wrath limit from Eternal.
    static void writerVectors() throws Exception {
        String[] samples={
            "83684833638802480354280740031538076002143367605224336863326403686833668308497363880048035328074003133807600214336660322403686832648368483364880848735388074503132807400211386760521433666032240368683264,0,true,0,38,6,2,4,75,50,12,17,0'1'0'1,4'1'3,1'2,0'2",
            "83684833638802480354280740031538076002143367605224336863326403686833668308497363880048035328074003133807600214336660322403686832648368483364880848735388074503132807420211386760521433666032240368683267,0,true,0,38,6,2,4,75,50,12,17,0'1'0'1,4'1'3,1'2,0'2,34,8",
            "8368483363880248035428074003153807600214336760522433686332640368683366830849736388004803532807400313380760021433666032240368683264836848336488084873538807450313280742021138676052143366603224036868326703368486363880048035328074003133807602214336760522433686332640368683366830848736388004803532807400313380760021433666032240368683264836848336388084873538807450313280740021138676052143366603224036868326,0,true,0,38,6,2,4,75,50,12,17,0'1'0'1,4'1'3,1'2,0'2,34,8"
        };
        for(int e=0;e<samples.length;e++){
            byte[] raw=ascii(samples[e]);
            byte[] local=DsCloudSave.verifiedImport(raw,e);
            BitSet expected=new BitSet();
            for(int slot:new int[]{1,4,9,32,64})expected.set(slot);
            if(e>0){expected.set(77);expected.set(94);}
            if(e==2){expected.set(95);expected.set(98);expected.set(113);}
            check(expected.equals(DsProgress.saved(local,DsCatalog.IDS[e].length)));
            String record=new String(local,StandardCharsets.US_ASCII);
            check(record.contains("4:winsn38;") && record.contains("4:colsa4:n0;n1;n0;n1;"));
            check(record.contains("3:roxn34;4:icern8;")==(e!=0));
            check(Arrays.equals(raw,DsCloudSave.verifiedExport(local,e)));
        }
        System.out.println("PASS: three simulated game writer vectors and unlock boundaries");
    }
    static void exportChecks() throws Exception {
        String nativeSave=new String(DsCloudSave.convert(ascii(FLAGS+FIELDS),2),StandardCharsets.US_ASCII);
        String changed=nativeSave.replace("4:winsn2;","4:winsn25;")
                .replace("4:colsa3:n0;n1;n0;","4:colsa3:utf");
        String serial=new String(DsCloudSave.exportSerial(ascii(changed),2,400),StandardCharsets.US_ASCII);
        check(serial.equals(FLAGS+FIELDS.replace(",2,",",25,")));
        // Additional local data stays local, even when nested.
        String extra=nativeSave.replace("o20:","o21:5:locala1:o1:1:xt");
        check(Arrays.equals(DsCloudSave.exportSerial(ascii(extra),2,400),ascii(FLAGS+FIELDS)));
        for(String bad:new String[]{nativeSave+"x",nativeSave.substring(0,nativeSave.length()-1),
                nativeSave.replace("4:wins","4:xxxx"),nativeSave.replace("4:winsn2;","4:winsn-1;"),
                nativeSave.replace("4:winsn2;","4:winsn1.5;"),nativeSave.replace("4:winsn2;","4:winsninf;"),
                nativeSave.replace("4:colsa3:n0;n1;n0;","4:colsa1500:"+"t".repeat(1500))})
            reject(()->DsCloudSave.exportSerial(ascii(bad),2,400));
        byte[] legacy=DsCloudSave.convert(ascii(FLAGS.substring(0,200)+FIELDS),2);
        reject(()->DsCloudSave.exportSerial(legacy,2,400));
        reject(()->DsCloudSave.exportSerial(ascii(nativeSave),2,300));
        reject(()->DsCloudSave.exportSerial(ascii(nativeSave),-1,400));
        for(int edition=0;edition<3;edition++) {
            int slots=DsCatalog.IDS[edition].length;
            String initial=new String(DsCloudSave.convert(ascii(FLAGS+fields(edition)),edition),StandardCharsets.US_ASCII);
            int start=initial.indexOf("4:locka"+slots+":")+("4:locka"+slots+":").length();
            for(int i=0;i<slots;i++){
                String one=initial.substring(0,start)+"f".repeat(i)+"t"+"f".repeat(slots-i-1)+initial.substring(start+slots);
                byte[] save=ascii(one);
                final int selected=edition;
                if(i==0) {
                    reject(()->DsCloudSave.verifiedExport(save,selected));
                    continue;
                }
                if (edition==1 && i>=95) reject(()->DsCloudSave.verifiedExport(save,selected));
                else check(DsProgress.saved(DsCloudSave.verifiedImport(
                        DsCloudSave.verifiedExport(save,edition),edition),slots).get(i));
                byte[] full=DsCloudSave.exportSerial(save,edition,400);
                BitSet flags=DsProgress.saved(DsCloudSave.convert(full,edition),slots);
                check(flags.cardinality()==1 && flags.get(i));
                if(i>=95) reject(()->DsCloudSave.exportSerial(save,selected,200));
                else check(DsProgress.saved(DsCloudSave.convert(DsCloudSave.exportSerial(save,edition,200),edition),slots).equals(flags));
            }
        }
        System.out.println("PASS: offline export, exact round trips, every unlock slot, malformed and lossy export rejection");
    }
    public static void main(String[] args) throws Exception {
        check(DsDisplaySettings.defaultMode(true)==2 && DsDisplaySettings.defaultMode(false)==0);
        for(String key:new String[]{"serial.txt","./serial.txt","%GameInstall%serial.txt",
                "%GameInstall%/serial.txt","%GameInstall%./serial.txt","%GameInstall%/./serial.txt","%GameInstall%\\SERIAL.TXT"}){
            check(key.equals(DsCloudSave.path("",key)));
            for(int split=0;split<key.length();split++)
                check(key.equals(DsCloudSave.path(key.substring(0,split),key.substring(split))));
        }
        for(String bad:new String[]{"%GameInstall%/../serial.txt","/serial.txt","%GameInstall%//serial.txt",
                "other/serial.txt","serial.txt.bak","https://example.com/serial.txt"})
            check(DsCloudSave.path("",bad)==null);
        check(DsCloudSave.path("","../serial.txt")==null && DsCloudSave.path("","so.sol")==null);
        File root=new File(args[0]);
        check(new File(root,"saves").mkdirs());
        for(int edition=0;edition<3;edition++) {
            for(int width:new int[]{200,400}){
                byte[] save=DsCloudSave.convert(ascii(FLAGS.substring(0,width)+fields(edition)),edition);
                byte[] before=save.clone();
                byte[] exported=DsCloudSave.exportSerial(save,edition,width);
                check(Arrays.equals(exported,ascii(FLAGS.substring(0,width)+fields(edition))));
                check(Arrays.equals(before,save));
                check(Arrays.equals(save,DsCloudSave.convert(exported,edition)));
                BitSet bits=DsProgress.saved(save,DsCatalog.IDS[edition].length);
                check(bits.cardinality()==3 && bits.get(1) && bits.get(4) && bits.get(64));
                String text=new String(save,StandardCharsets.US_ASCII);
                check(text.contains("4:winsn2;") && text.contains("4:colsa3:n0;n1;n0;"));
                check(text.contains("6:lockora3:n64;n4;n1;"));
                DsRestore plan=new DsRestore(root,edition,save);
                File target=new File(root,"saves/"+DsProgress.FILES[edition]);
                check(!target.exists() && plan.gained==3);
                if(width==400){plan.commit(root);check(Arrays.equals(save,Files.readAllBytes(target.toPath())));}
            }
        }
        for(String bad:new String[]{"",FLAGS,FLAGS+FIELDS+",",FLAGS+FIELDS.replace("0'1","-1"),
                "X"+FLAGS.substring(1)+FIELDS,FLAGS+FIELDS+"x",FLAGS+FIELDS.replace("0,true","1,true")})
            reject(()->DsCloudSave.convert(ascii(bad),1));
        writerVectors();
        exportChecks();
        for(int e=0;e<3;e++){
            final int edition=e;
            int digits=e==2 ? 400 : 200;
            String source=FLAGS.substring(0,digits)+fields(e);
            for(int slot=230;slot<=235;slot++) {
                String extra="0'".repeat(slot)+"1";
                byte[] polluted=DsCloudSave.convert(ascii(source.replace("0'1'0",extra)),e);
                reject(()->DsCloudSave.verifiedExport(polluted,edition));
            }
            String variant=source.replace(",0,true,0,",",false,1,false,");
            byte[] imported=DsCloudSave.verifiedImport(ascii(variant+"\r\n"),e);
            check(Arrays.equals(ascii(source),DsCloudSave.verifiedExport(imported,e)));
            check(Arrays.equals(imported,DsCloudSave.verifiedImport(ascii(source+"\n"),e)));
            for(int j=0;j<3;j++) if(e!=j){
                final int wrong=j;
                reject(()->DsCloudSave.verifiedImport(ascii(source),wrong));
            }
            reject(()->DsCloudSave.verifiedImport(ascii(source+","),edition));
            reject(()->DsCloudSave.verifiedImport(ascii(source.replace(",2,3,",",02,3,")),edition));
            reject(()->DsCloudSave.verifiedImport(ascii(source.substring(0,source.lastIndexOf(','))),edition));
        }
        System.out.println("PASS: edition-specific Steam layouts, normalized spelling, wrong-edition and lossy conversion rejection");
        byte[] raw=ascii(FLAGS+FIELDS);
        byte[] hash=MessageDigest.getInstance("SHA-1").digest(raw);
        ByteArrayOutputStream out=new ByteArrayOutputStream();
        try(ZipOutputStream zip=new ZipOutputStream(out)){
            zip.putNextEntry(new ZipEntry("file"));zip.write(raw);
        }
        for(byte[] wire:new byte[][]{raw,out.toByteArray()}){
            check(Arrays.equals(raw,DsCloudSave.verify(new ByteArrayInputStream(wire),wire.length,raw.length,hash)));
            reject(()->DsCloudSave.verify(new ByteArrayInputStream(wire),wire.length,raw.length,new byte[20]));
            reject(()->DsCloudSave.verify(new ByteArrayInputStream(wire),wire.length,3001,hash));
            reject(()->DsCloudSave.verify(new ByteArrayInputStream(wire),wire.length-1,raw.length,hash));
        }
        System.out.println("PASS: Cloud transfer, conversion, preview, edition isolation and Thor defaults");
    }
}
