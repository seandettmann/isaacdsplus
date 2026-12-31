package io.github.isaacrecomp;

public class DsFrameBufferTest {
    public static void main(String[] args) {
        DsFrameBuffer pool = new DsFrameBuffer();
        if(pool.take(0)!=null || pool.take(961)!=null)throw new AssertionError();
        int[] first=pool.take(480);
        if(first.length!=640*480 || first==pool.take(480))throw new AssertionError();
        for(int i=0;i<10000;i++){
            pool.release(first);
            if(pool.take(480)!=first)throw new AssertionError();
        }
        pool.release(first);
        pool.clear();
        if(first==pool.take(480))throw new AssertionError();
        pool.release(first);
        if(pool.take(960).length!=640*960)throw new AssertionError();
        System.out.println("PASS: 10,000 frame buffer handoffs, exclusive ownership, detach and resize");
    }
}
