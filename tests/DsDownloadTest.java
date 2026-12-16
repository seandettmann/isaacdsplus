package io.github.isaacrecomp;

import java.io.*;
import java.util.Arrays;
import java.util.concurrent.*;

public class DsDownloadTest {
    static void check(boolean ok){ if(!ok)throw new AssertionError(); }
    public static void main(String[] args) throws Exception {
        File dir = new File(args[0]);
        dir.mkdirs();
        byte[] id = new byte[20], sample = {1,2,3}, dest = new byte[3];
        try (DsDownloadCache c = new DsDownloadCache(dir,100)) {
            check(!c.read(id,dest)); c.append(id,sample); c.append(id,sample);
        }
        File file=new File(dir,".steam-cdn");
        try(RandomAccessFile f = new RandomAccessFile(file,"rw")){
            f.seek(f.length()-1);f.write(0);
        }
        try (DsDownloadCache c = new DsDownloadCache(dir,100)) {
            check(c.read(id,dest) && Arrays.equals(sample,dest));
            check(!c.read(id,dest)); c.append(id,sample);
        }
        try (DsDownloadCache c = new DsDownloadCache(dir,100)) {
            byte[] other=id.clone();other[2]++;
            check(!c.read(other,dest)); check(c.read(id,dest)); check(c.read(id,dest));
            c.discard(); check(!file.exists());
        }
        int[] calls={0};
        int value=DsDownloadRetry.fetch(()->{
            if(++calls[0]==1)throw new TimeoutException();
            if(calls[0]==2)throw new ExecutionException(new IOException());
            return 42;
        },i->check(i==calls[0]));
        check(value==42 && calls[0]==3);
        calls[0]=0;
        try{ DsDownloadRetry.fetch(()->{calls[0]++;throw new TimeoutException();},i->{});
            throw new AssertionError(); }catch(DsGameInstall.Problem e){check(calls[0]==3);}
        try{ DsDownloadRetry.fetch(()->{throw new DsGameInstall.Problem("denied");},i->{throw new AssertionError();});
            throw new AssertionError(); }catch(DsGameInstall.Problem e){check(e.getMessage().equals("denied"));}
        try{ DsDownloadRetry.fetch(()->{throw new TimeoutException();},i->Thread.currentThread().interrupt());
            throw new AssertionError(); }catch(InterruptedException e){Thread.interrupted();}
        System.out.println("PASS: encrypted chunk reuse, corruption, manifest change, timeout, failover, denial, cancellation and retry cap");
    }
}
