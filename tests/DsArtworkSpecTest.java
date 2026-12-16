package io.github.isaacrecomp;
public class DsArtworkSpecTest {
    static void put(byte[] b,int p,int n){for(int i=0;i<4;i++)b[p+i]=(byte)(n>>>(24-i*8));}
    public static void main(String[] a){byte[] b=new byte[33];put(b,0,0x89504e47);put(b,4,0x0d0a1a0a);put(b,8,13);put(b,12,0x49484452);put(b,16,64);put(b,20,64);if(!DsArtworkSpec.acceptable(b))throw new AssertionError();for(int n:new int[]{0,-1,257,Integer.MAX_VALUE}){put(b,16,n);if(DsArtworkSpec.acceptable(b))throw new AssertionError(n);}put(b,16,256);if(!DsArtworkSpec.acceptable(b))throw new AssertionError();if(DsArtworkSpec.acceptable(new byte[DsArtworkSpec.MAX_BYTES+1])||DsArtworkSpec.acceptable(new byte[32]))throw new AssertionError();for(String id:new String[]{"../Cain","a/b","a\\b","","foo.png"})if(DsArtworkSpec.validId(id))throw new AssertionError(id);if(!DsArtworkSpec.validId("The_D6"))throw new AssertionError();System.out.println("PASS: bounded PNG signature/dimensions and exact-ID filename constraints");}
}
