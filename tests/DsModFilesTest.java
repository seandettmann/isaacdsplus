package io.github.isaacrecomp;
import java.io.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import static io.github.isaacrecomp.DsRestoreTest.*;
import static io.github.isaacrecomp.DsModRecovery.Character.*;

public class DsModFilesTest {
    static byte[] flags(DsModRecovery.Character c,int value){
        StringBuilder s=new StringBuilder("; "+c.title+" (mod)\n");
        for(String k:c.keys)s.append(k).append(" = ").append(value).append("\n");
        return s.toString().getBytes(StandardCharsets.US_ASCII);
    }
    static ByteArrayInputStream audio(String header){
        return new ByteArrayInputStream((header+"01234567890123456789").getBytes(StandardCharsets.US_ASCII));
    }
    static byte[] wave(){
        java.nio.ByteBuffer b=java.nio.ByteBuffer.allocate(46).order(java.nio.ByteOrder.LITTLE_ENDIAN);
        b.putInt(0x46464952).putInt(38).putInt(0x45564157).putInt(0x20746d66).putInt(16);
        b.putShort((short)1).putShort((short)1).putInt(44100).putInt(88200).putShort((short)2).putShort((short)16);
        b.putInt(0x61746164).putInt(2).putShort((short)0);
        return b.array();
    }
    public static void main(String[] args)throws Exception{
        File root=new File(args[0]).getCanonicalFile();
        File dir=new File(root,"saves"); check(dir.mkdirs());
        reject(()->BUMBA.filename(0));
        for(var c:values())for(int e=0;e<3;e++){
            if(e==0 && c==BUMBA)continue;
            final int edition=e;
            Path path=new File(dir,c.filename(e)).toPath();
            byte[] full=flags(c,1),empty=flags(c,0);
            Files.write(path,full);
            File journal=new File(dir,".ds-group");
            check(journal.createNewFile());
            reject(()->DsModRecovery.export(root,c,edition,false));
            reject(()->DsModRecovery.preview(root,edition,path.getFileName().toString(),empty));
            check(journal.delete());
            var doc=DsModRecovery.export(root,c,e,false);
            Files.write(path,empty);
            for(int n=0;n<full.length;n++){
                byte[] partial=Arrays.copyOf(full,n);
                reject(()->DsModRecovery.preview(root,edition,doc.name,partial));
            }
            reject(()->DsModRecovery.preview(root,(edition+1)%3,doc.name,full));
            reject(()->DsModRecovery.preview(root,edition,doc.name,empty));
            reject(()->c.count(Arrays.copyOf(full,12)));
            reject(()->c.count(flags(c,2)));
            reject(()->c.count(flags(c==GONE?BUMBA:GONE,1)));
            var stale=DsModRecovery.preview(root,e,doc.name,full);
            Object game=new Object(); DsRestore.started(game);
            reject(()->stale.commit(root)); DsRestore.stopped(game);
            reject(()->stale.commit(root));
            var plan=DsModRecovery.preview(root,e,doc.name.replace(".recovery"," (1).recovery"),full);
            check(plan.before==0 && plan.after==8);
            Path pending=Paths.get(path+".tmp");
            Files.write(pending,full);
            reject(()->plan.commit(root)); Files.delete(pending);
            Files.write(path,full); reject(()->plan.commit(root)); Files.write(path,empty);
            plan.commit(root);
            check(Arrays.equals(Files.readAllBytes(path),full));
            var backup=DsModRecovery.export(root,c,e,true);
            check(Arrays.equals(backup.bytes,empty));
            DsModRecovery.preview(root,e,backup.name,backup.bytes).commit(root);
            check(Arrays.equals(Files.readAllBytes(path),empty));
            check(!new File(dir,DsProgress.FILES[e]).exists());
        }
        for(String pair:new String[]{"fLaC.flac","RIFF1234WAVE.wav","OggS.ogg","ID3.MP3"}){
            String n="01 track"+pair.substring(pair.indexOf('.'));
            reject(()->DsSoundtrack.copy(root,n,audio(pair)));
        }
        byte[] sound=wave();
        for(int i=0;i<sound.length;i++){
            final int length=i;
            reject(()->DsSoundtrack.copy(root,"cut.wav",new ByteArrayInputStream(sound,0,length)));
        }
        check(DsSoundtrack.copy(root,"01 track.WAV",new ByteArrayInputStream(sound)));
        byte[] alternate=sound.clone(); alternate[45]=1;
        check(!DsSoundtrack.copy(root,"01 track.WAV",new ByteArrayInputStream(alternate)));
        check(Arrays.equals(sound,Files.readAllBytes(new File(root,"mods/LAQ/01 track.WAV").toPath())));
        File blocked=new File(root,"blocked");
        check(blocked.mkdir() && new File(blocked,"mods").createNewFile());
        reject(()->DsSoundtrack.copy(blocked,"ok.wav",new ByteArrayInputStream(sound)));
        Thread.currentThread().interrupt();
        try{ reject(()->DsSoundtrack.copy(root,"stopped.wav",new ByteArrayInputStream(sound))); }
        finally{Thread.interrupted();}
        reject(()->DsSoundtrack.copy(root,"../bad.mp3",audio("ID3")));
        reject(()->DsSoundtrack.copy(root,"bad.wav",audio("junk")));
        reject(()->DsSoundtrack.copy(root,"bad.txt",audio("OggS")));
        reject(()->DsSoundtrack.copy(root,"bad.mp3",new InputStream(){
            int remaining=16;
            public int read()throws IOException{if(remaining--<=0)throw new IOException();return 255;}
        }));
        check(new File(root,"mods/LAQ").list().length==1);
        System.out.println("PASS: character recovery, edition isolation, stale restores, backups and LAQ imports");
    }
}
