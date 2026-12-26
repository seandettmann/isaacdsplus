package io.github.isaacrecomp;

import java.io.*;
import java.util.Locale;

/** Import user-selected files into the shared LAQ directory under the active root. */
final class DsSoundtrack {
    private static final long LIMIT=512L*1024*1024;
    private static File directory(File parent,String name) throws IOException {
        File dir=new File(parent,name);
        if(!dir.getCanonicalFile().equals(dir) || (!dir.isDirectory() && !dir.mkdir()))
            throw new IOException("Unavailable soundtrack directory");
        return dir;
    }
    private static boolean header(String name,byte[] b) {
        String ext=name.toLowerCase(Locale.ROOT);
        String h=new String(b,java.nio.charset.StandardCharsets.ISO_8859_1);
        if(ext.endsWith(".flac"))return h.startsWith("fLaC");
        if(ext.endsWith(".ogg"))return h.startsWith("OggS");
        if(ext.endsWith(".wav"))return h.startsWith("RIFF") && h.startsWith("WAVE",8);
        return ext.endsWith(".mp3") && (h.startsWith("ID3") || ((b[0]&255)==255 && (b[1]&224)==224));
    }
    // Check container boundaries and codec markers before accepting a file.
    // Playback and full decoding remain upstream LAQ's responsibility.
    private static boolean plausible(File file,String name) throws IOException {
        String ext=name.toLowerCase(Locale.ROOT);
        try(RandomAccessFile f=new RandomAccessFile(file,"r")){
            long size=f.length();
            if(ext.endsWith(".wav")){
                f.seek(4);
                long end=8L+Integer.toUnsignedLong(Integer.reverseBytes(f.readInt()));
                if(end>size)return false;
                f.seek(12);
                boolean format=false;
                while(f.getFilePointer()+8<=end){
                    int id=f.readInt();
                    long n=Integer.toUnsignedLong(Integer.reverseBytes(f.readInt()));
                    long next=f.getFilePointer()+n;
                    if(next>end)return false;
                    if(id==0x666d7420 && n>=16){
                        f.skipBytes(2);
                        format=Short.reverseBytes(f.readShort())>0 && Integer.reverseBytes(f.readInt())>0;
                    }
                    if(id==0x64617461)return format && n>0;
                    f.seek(next+(n&1));
                }
                return false;
            }
            if(ext.endsWith(".ogg")){
                f.seek(4);
                if(f.readUnsignedByte()!=0)return false;
                f.seek(26);
                int segments=f.readUnsignedByte(), payload=0;
                for(int i=0;i<segments;i++)payload+=f.readUnsignedByte();
                return payload>=30 && f.getFilePointer()+payload<size &&
                        f.readUnsignedByte()==1 && f.readInt()==0x766f7262 && f.readUnsignedShort()==0x6973;
            }
            if(ext.endsWith(".flac")){
                f.seek(4);
                boolean last=false,first=true;
                while(!last){
                    int h=f.readInt(),n=h&0xffffff;
                    if(first && (h&0x7fffffff)!=34)return false;
                    first=false; last=h<0;
                    if(f.getFilePointer()+n>=size)return false;
                    f.seek(f.getFilePointer()+n);
                }
                return f.readUnsignedByte()==255 && (f.readUnsignedByte()&254)==248;
            }
            // Skip a bounded syncsafe ID3v2 tag, then require an MPEG Layer III frame.
            if((f.readInt()>>>8)==0x494433){
                f.seek(5);
                int flags=f.readUnsignedByte(), n=0;
                for(int i=0;i<4;i++){
                    int b=f.readUnsignedByte();
                    if(b>=128)return false;
                    n=(n<<7)|b;
                }
                f.seek(10L+n+((flags&16)!=0?10:0));
            } else f.seek(0);
            int h=f.readInt(), rate=(h>>>10)&3, bitrate=(h>>>12)&15;
            return (h&0xffe60000)==0xffe20000 && ((h>>>19)&3)!=1 &&
                    rate!=3 && bitrate!=15 && size-f.getFilePointer()>=20;
        }
    }
    static synchronized boolean copy(File root,String name,InputStream stream) throws IOException {
        if(stream==null || name==null || name.startsWith(".") || name.contains("/") ||
                name.contains("\\") || name.matches("(?s).*\\p{Cntrl}.*"))throw new IOException("Invalid track");
        DataInputStream in=new DataInputStream(stream);
        byte[] first=new byte[12];
        in.readFully(first);
        if(!header(name,first))throw new IOException("Unsupported track");
        File dir=directory(directory(root,"mods"),"LAQ");
        File dest=new File(dir,name);
        if(dest.exists())return false;
        if(!dest.getCanonicalFile().equals(dest))throw new IOException("Invalid destination");
        File part=File.createTempFile(".ds-track-",".part",dir);
        try {
            long size=first.length;
            try(FileOutputStream out=new FileOutputStream(part)){
                out.write(first);
                byte[] block=new byte[65536];
                for(int n;(n=in.read(block))!=-1;){
                    size+=n;
                    if(n==0 || size>LIMIT || Thread.currentThread().isInterrupted() ||
                            part.getUsableSpace()<n+1024*1024L)
                        throw new IOException("Track incomplete or too large");
                    out.write(block,0,n);
                }
                out.getFD().sync();
            }
            if(size==first.length || size!=part.length() || !plausible(part,name))throw new IOException("Incomplete track");
            if(dest.exists())return false;
            if(!part.renameTo(dest))throw new IOException("Cannot install track");
            return true;
        } finally { part.delete(); }
    }
}
