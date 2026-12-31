package io.github.isaacrecomp;
/** Local PNG input constraints, independent of Android's bitmap decoder. */
final class DsArtworkSpec {
    static final int MAX_BYTES=128*1024, MAX_SIDE=256, DISPLAY_SIDE=64;
    static boolean validId(String id){return id!=null&&id.length()<=100&&id.matches("[A-Za-z0-9_-]+");}
    static int u32(byte[] b,int p){return (b[p]&255)<<24|(b[p+1]&255)<<16|(b[p+2]&255)<<8|b[p+3]&255;}
    static boolean acceptable(byte[] b){
        if(b==null||b.length<33||b.length>MAX_BYTES||u32(b,0)!=0x89504e47||u32(b,4)!=0x0d0a1a0a||u32(b,8)!=13||u32(b,12)!=0x49484452)return false;
        int w=u32(b,16),h=u32(b,20);return w>0&&h>0&&w<=MAX_SIDE&&h<=MAX_SIDE;
    }
}
