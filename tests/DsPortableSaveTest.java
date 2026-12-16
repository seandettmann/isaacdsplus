package io.github.isaacrecomp;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import static io.github.isaacrecomp.DsRestoreTest.*;

public class DsPortableSaveTest {
    private static byte[] ascii(String value) {return value.getBytes(StandardCharsets.US_ASCII);}
    private static DsSaveInventory.Entry entry(byte[] raw,int edition) {
        return new DsSaveInventory.Entry(edition,0,DsSaveInventory.Status.PARSEABLE,
                raw.length,0,0,DsSaveInventory.hash(raw));
    }
    public static void main(String[] args) throws Exception {
        for(int i=0;i<3;i++) {
            final int e=i,wrong=(i+1)%3;
            byte[] serial=ascii(DsCloudSaveTest.FLAGS.substring(0,e==2?400:200)+DsCloudSaveTest.fields(e));
            byte[] nativeSave=DsPortableSave.decode("%GameInstall%serial.txt",serial,e);
            check(Arrays.equals(nativeSave,DsPortableSave.decode("serial.txt",serial,e)));
            reject(()->DsPortableSave.decode("serial.txt",serial,wrong));
            for(var format:DsPortableSave.Format.values()){
                var file=new DsPortableSave(entry(nativeSave,e),nativeSave,format);
                check(!file.name.equals(file.target));
                String duplicate=file.name.substring(0,file.name.lastIndexOf('.'))+" (1)"+file.name.substring(file.name.lastIndexOf('.'));
                check(Arrays.equals(DsPortableSave.decode(duplicate,file.bytes,e),DsPortableSave.decode(file.name,file.bytes,e)));
                check(file.matches(new ByteArrayInputStream(file.bytes)));
                byte[] corrupt=file.bytes.clone();
                corrupt[corrupt.length-1]^=1;
                check(!file.matches(new ByteArrayInputStream(corrupt)));
                reject(()->DsPortableSave.decode(file.name,corrupt,e));
                reject(()->DsPortableSave.decode(file.name,file.bytes,wrong));
                byte[] restored=DsPortableSave.decode(file.name,file.bytes,e);
                check(Arrays.equals(serial,DsCloudSave.verifiedExport(restored,e)));
                if(format==DsPortableSave.Format.NATIVE || format==DsPortableSave.Format.RECOVERY)
                    check(Arrays.equals(nativeSave,restored));
                if(format==DsPortableSave.Format.FLASH)
                    check(Arrays.equals(restored,DsPortableSave.decode("so.sol",file.bytes,e)));
            }
        }
        // Native lockers start as 200 undefined entries; a partial expansion
        // import has a shorter unknown tail and must still fail closed.
        String s=new String(DsCloudSave.verifiedImport(ascii(DsCloudSaveTest.FLAGS+DsCloudSaveTest.FIELDS),2),
                StandardCharsets.US_ASCII);
        String sparse=s.replaceFirst("4:locka114:[ft]{114}","4:locka200:"+"u".repeat(200))
                .replace("o20:","o18:").replace("4:frogf4:leftt","");
        byte[] result=DsCloudSave.verifiedExport(ascii(sparse),2);
        check(DsProgress.saved(DsCloudSave.verifiedImport(result,2),114).isEmpty());
        check(new String(result,StandardCharsets.US_ASCII).substring(400).startsWith(",0,0,0,"));
        reject(()->DsCloudSave.verifiedExport(ascii(sparse.replaceFirst("a200:u","a200:z")),2));
        reject(()->DsCloudSave.verifiedExport(ascii(s.replaceFirst("a114:f","a114:u")),2));
        check(DsProgress.saved(ascii(sparse),114).equals(
                DsProgress.saved(DsFlashSave.convert(DsFlashWriter.export(ascii(sparse),2)),114)));
        System.out.println("PASS: four portable formats, three editions, integrity and sparse-locker cases");
    }
}
