package io.github.isaacrecomp;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** One character per recovery document. No game save, achievement or Cloud writes. */
final class DsModRecovery {
    enum Character {
        GONE("The Gone","thegone","the_gone negative_isaac void_shard black_mirror nothing"),
        BUMBA("Bumba","bumba","bumba moms_contact bumba_friend piggy_bomb penny_shot");
        final String title, id;
        final Set<String> keys=new HashSet<>();
        Character(String title,String id,String fields) {
            this.title=title; this.id=id;
            String[] names=fields.split(" ");
            Collections.addAll(keys,names);
            for(int i=2;i<names.length;i++)keys.add("collected_"+names[i]);
        }
        String filename(int edition) throws IOException {
            require(edition>=0 && edition<DsProgress.TAGS.length && (edition!=0 || this!=BUMBA));
            return id+"_"+DsProgress.TAGS[edition]+".txt";
        }
        int count(byte[] bytes) throws IOException {
            require(bytes.length<=LIMIT);
            Set<String> remaining=new HashSet<>(keys);
            int count=0;
            for(String line:new String(bytes,StandardCharsets.US_ASCII).split("\n")){
                require(line.length()<254);
                if(line.startsWith(";") || line.isEmpty() || line.equals("\r"))continue;
                require(line.matches("[a-z_]+ *= *[01] *\\r?"));
                require(remaining.remove(line.substring(0,line.indexOf('=')).trim()));
                if(line.trim().endsWith("1"))count++;
            }
            require(remaining.isEmpty());
            return count;
        }
    }
    private static final int LIMIT=4096;
    private static void require(boolean ok) throws IOException {
        if(!ok)throw new IOException("Invalid character recovery or changed storage");
    }
    private static File target(File root,Character c,int edition) throws IOException {
        File dir=new File(root,"saves");
        DsProgress.requireStable(dir);
        require(dir.getCanonicalFile().equals(dir) && dir.isDirectory());
        File f=new File(dir,c.filename(edition));
        require(f.getCanonicalFile().equals(f) && !new File(f+".tmp").exists());
        return f;
    }
    static DsPortableSave export(File root,Character c,int edition,boolean backup) throws IOException {
        File f=target(root,c,edition);
        File source=backup?new File(f+".bak"):f;
        require(source.getCanonicalFile().equals(source) && source.isFile());
        byte[] bytes=DsProgress.read(source,LIMIT);
        c.count(bytes);
        return new DsPortableSave(f.getName(),bytes);
    }
    final Character character;
    final int edition, before, after;
    private final File file;
    private final byte[] previous, incoming;
    private final long epoch;
    static DsModRecovery preview(File root,int edition,String name,byte[] bytes) throws IOException {
        require(bytes.length<=LIMIT);
        for(Character c:Character.values()){
            if(edition==0 && c==Character.BUMBA)continue;
            if(new DsPortableSave(c.filename(edition),bytes).name.equals(DsPortableSave.canonical(name)))
                return new DsModRecovery(root,edition,c,bytes);
        }
        throw new IOException("Wrong edition or changed recovery");
    }
    private DsModRecovery(File root,int edition,Character c,byte[] bytes) throws IOException {
        epoch=DsRestore.idleEpoch();
        this.edition=edition; character=c;
        incoming=bytes.clone(); after=c.count(incoming);
        file=target(root,c,edition);
        previous=file.exists()?DsProgress.read(file,LIMIT):null;
        before=previous==null?-1:c.count(previous);
        require(!Arrays.equals(previous,incoming));
    }
    void commit(File root) throws IOException {
        synchronized(DsRestore.class){
            require(DsRestore.idleEpoch()==epoch && file.equals(target(root,character,edition)));
            require(Arrays.equals(previous,file.exists()?DsProgress.read(file,LIMIT):null));
            File dir=file.getParentFile(), replacement=DsRestore.stage(dir,incoming);
            try {
                if(previous!=null){
                    File backup=new File(file+".bak");
                    require(backup.getCanonicalFile().equals(backup) && !new File(backup+".tmp").exists());
                    File temp=DsRestore.stage(dir,previous);
                    try { require(temp.renameTo(backup)); } finally { temp.delete(); }
                }
                require(replacement.renameTo(file));
            } finally { replacement.delete(); }
        }
    }
}
