package io.github.isaacrecomp;

import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.Comparator;

/** Keep exact pre-transfer bytes independently of the game's rotating saves.
 * Publish a verified generation before pruning. Identical retries do not rotate. */
final class DsCloudRecovery {
    private static final int KEEP=4;
    private static void require(boolean ok)throws IOException{
        if(!ok)throw new IOException("Cloud recovery storage unavailable");
    }

    static synchronized void retain(File root,int edition,String scope,byte[] local,byte[] remote)throws IOException{
        require(scope!=null && scope.matches("[a-f0-9]{64}"));
        DsCloudSave.verifiedImport(remote,edition);
        File saves=DsProgress.saveDirectory(root);
        DsProgress.requireStable(saves);
        File dir=new File(saves,".ds-cloud-"+DsProgress.TAGS[edition]+"-"+scope);
        require(dir.equals(dir.getCanonicalFile()) && (dir.isDirectory() || dir.mkdir()));
        if(local!=null){
            DsProgress.saved(local,DsCatalog.IDS[edition].length);
            keep(dir,"local",local);
        }
        keep(dir,"steam",remote);
    }

    static File[] list(File root,int edition,String scope,boolean local)throws IOException{
        require(scope!=null && scope.matches("[a-f0-9]{64}"));
        File saves=DsProgress.saveDirectory(root);
        DsProgress.requireStable(saves);
        File dir=new File(saves,".ds-cloud-"+DsProgress.TAGS[edition]+"-"+scope);
        require(dir.getCanonicalFile().equals(dir));
        if(!dir.exists())return new File[0];
        String side=local?"local":"steam";
        File[] found=dir.listFiles((d,n)->n.matches(side+"-[0-9]{19}-[a-f0-9]{64}"));
        require(found!=null);
        Arrays.sort(found,Comparator.reverseOrder());
        return Arrays.copyOf(found,Math.min(found.length,KEEP));
    }

    static byte[] restore(File root,int edition,String scope,boolean local,File pinned)throws IOException{
        require(Arrays.asList(list(root,edition,scope,local)).contains(pinned));
        byte[] bytes=read(pinned);
        if(!local)return DsCloudSave.verifiedImport(bytes,edition);
        DsProgress.saved(bytes,DsCatalog.IDS[edition].length);
        return bytes;
    }

    static byte[] read(File file)throws IOException{
        require(file.equals(file.getCanonicalFile()) && file.isFile());
        byte[] data=DsProgress.read(file,DsProgress.MAX_SAVE);
        require(file.getName().endsWith("-"+DsSaveInventory.hash(data)));
        return data;
    }

    private static void keep(File dir,String side,byte[] bytes)throws IOException{
        File[] entries=dir.listFiles((d,n)->n.matches(side+"-[0-9]{19}-[a-f0-9]{64}"));
        require(entries!=null);
        Arrays.sort(entries,Comparator.reverseOrder());
        long number=1;
        if(entries.length!=0){
            if(Arrays.equals(read(entries[0]),bytes))return;
            try{number=Long.parseLong(entries[0].getName().split("-")[1])+1;}
            catch(NumberFormatException invalid){throw new IOException("Invalid recovery generation",invalid);}
            require(number>0);
        }
        File next=new File(dir,String.format(java.util.Locale.ROOT,"%s-%019d-%s",side,number,DsSaveInventory.hash(bytes)));
        File temp=DsRestore.stage(dir,bytes);
        try{
            require(!next.exists() && temp.renameTo(next));
            require(Arrays.equals(bytes,read(next)));
        }finally{temp.delete();}
        for(int i=KEEP-1;i<entries.length;i++){
            read(entries[i]);
            require(entries[i].delete());
        }
    }
}
