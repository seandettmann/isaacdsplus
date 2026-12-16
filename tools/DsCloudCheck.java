package io.github.isaacrecomp;

import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.BitSet;

/** Read-only compatibility check. Never logs payloads, paths or account IDs. */
public final class DsCloudCheck {
    private static byte[] read(String path, int limit) throws IOException {
        File file=new File(path);
        if (!file.isFile()) throw new IOException();
        return DsProgress.read(file,limit);
    }

    public static void main(String[] args) {
        int edition=args.length==0 ? -1 : Arrays.asList(DsProgress.TAGS).indexOf(args[0]);
        if (edition<0 || args.length<2 || args.length>3) {
            System.err.println("Usage: check-cloud.sh og|wotl|eternal serial.txt [DS+ recovery copy]");
            System.exit(2);
        }
        String stage="Steam import";
        try {
            byte[] input=read(args[1], DsCloudSave.LIMIT);
            byte[] local=DsCloudSave.verifiedImport(input,edition);
            stage="Steam round trip";
            byte[] output=DsCloudSave.verifiedExport(local,edition);
            int slots=DsCatalog.IDS[edition].length;
            BitSet incoming=DsProgress.saved(local,slots);
            System.out.println("PASS: "+DsProgress.TITLES[edition]+", "+incoming.cardinality()+
                    " unlock flags. Steam round trip: "+(Arrays.equals(input,output)?"exact":"equivalent after normalization"));
            if(args.length==3){
                stage="DS+ recovery export";
                String name=new File(args[2]).getName();
                for(int i=0;i<DsProgress.FILES.length;i++)
                    if(i!=edition && name.startsWith(DsProgress.FILES[i])) throw new IOException();
                byte[] recovery=read(args[2],DsProgress.MAX_SAVE);
                byte[] candidate=DsCloudSave.verifiedExport(recovery,edition);
                BitSet existing=DsProgress.saved(recovery,slots);
                BitSet gained=(BitSet)incoming.clone();
                gained.andNot(existing);
                existing.andNot(incoming);
                System.out.println("PASS: DS+ export and re-import. Represented fields "+
                        (Arrays.equals(output,candidate)?"match":"differ")+". Import would gain "+
                        gained.cardinality()+" unlock flags and lose "+existing.cardinality()+".");
            }
            System.out.println("Read-only check. No saves or Steam data changed.");
        } catch(IOException | IllegalArgumentException rejected) {
            System.err.println("FAIL: "+stage+". Check the selected edition, file integrity and supported fields.");
            System.exit(1);
        }
    }
}
