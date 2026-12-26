package io.github.isaacrecomp;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.BitSet;
import java.util.HashSet;

/** Offline, read-only display of native save flags. Not a Steam unlock verifier. */
final class DsProgress {
    static final int MAX_SAVE = 16 * 1024 * 1024;
    static final String[] TAGS = {"og", "wotl", "eternal"};
    static final String[] TITLES = {"Original Isaac", "Wrath of the Lamb", "Eternal Edition"};
    static final String[] FILES = {"isaac_og_save.sol", "isaac_save.sol", "isaac_eternal_save.sol"};
    private DsProgress() {}
    // Match Android main.cpp: if saves/ exists, prefer it. Never silently
    // substitute a legacy file when a current edition save is absent.
    static File saveDirectory(File root) {
        File sub=new File(root,"saves");return sub.exists()?sub:root;
    }
    static void requireStable(File dir) throws IOException {
        if(new File(dir,".ds-group").exists())
            throw new IOException("Open DS+ to finish recovering the interrupted Atlas save.");
    }
    static byte[] read(File file, int limit) throws IOException {
        try (FileInputStream in = new FileInputStream(file); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buf = new byte[8192]; int n;
            while ((n = in.read(buf)) != -1) {
                if (n > limit - out.size()) throw new IOException("File exceeds read limit");
                out.write(buf, 0, n);
            }
            return out.toByteArray();
        }
    }
    static BitSet saved(byte[] bytes, int slots) {
        if (bytes.length > MAX_SAVE || slots < 1 || slots > 114) throw bad();
        Reader r = new Reader(bytes);
        for (byte b : "ISAACSO1".getBytes(StandardCharsets.US_ASCII)) if (r.get() != b) throw bad();
        if (r.get() != 'o') throw bad();
        int count = r.size(); if(count>4096)throw bad(); BitSet flags = null;
        HashSet<String> keys = new HashSet<>();
        for (int i=0; i<count; ++i) {
            String key=r.text();
            if (!keys.add(key)) throw bad();
            if (!key.equals("lock")) { r.skip(1); continue; }
            if (r.get() != 'a') throw bad();
            int n=r.size(); flags=new BitSet(slots);
            for (int j=0; j<n; ++j) {
                if (j >= slots) { r.skip(2); continue; }
                int tag=r.get();
                if (tag=='t') flags.set(j);
                else if (tag=='n') {
                    double x=r.number(); if (x==1) flags.set(j); else if (x!=0) throw bad();
                } else if (tag!='f' && tag!='u' && tag!='z') throw bad();
            }
        }
        if (flags==null || r.p!=bytes.length) throw bad();
        return flags;
    }
    static BitSet ledger(byte[] bytes, String edition, int slots) {
        if (slots<1 || slots>114) throw bad();
        String text=new String(bytes,StandardCharsets.US_ASCII), prefix="DSCAND1\n"+edition+"\n";
        if (!text.startsWith(prefix) || text.length()!=prefix.length()+115 || !text.endsWith("\n")) throw bad();
        BitSet b=new BitSet(slots);
        for(int i=0;i<114;i++) {
            char c=text.charAt(prefix.length()+113-i);
            if(c=='1' && i<slots)b.set(i); else if(c!='0')throw bad();
        }
        return b;
    }
    static int namedCount(String[] ids, BitSet flags) {
        int n=0; for(int i=0;i<ids.length;i++)if(ids[i]!=null&&flags.get(i))n++; return n;
    }
    private static IllegalArgumentException bad() {return new IllegalArgumentException("Invalid native save or candidate ledger");}
    static final class Reader {
        final byte[] b; int p;
        Reader(byte[] b){this.b=b;}
        int get(){if(p>=b.length)throw bad();return b[p++]&255;}
        int size(){long n=0;int digits=0,c;while((c=get())!=':'){
            if(c<'0'||c>'9'||++digits>12)throw bad(); n=n*10+c-'0';
            if(n>b.length)throw bad();
        }if(digits==0||n>b.length-p)throw bad();return (int)n;}
        String text(){int n=size();String s=new String(b,p,n,StandardCharsets.UTF_8);p+=n;return s;}
        double number(){int start=p;while(get()!=';')if(p-start>40)throw bad();
            if(p-start<2)throw bad();String s=new String(b,start,p-start-1,StandardCharsets.US_ASCII);
            if(s.equals("inf")||s.equals("-inf"))return s.charAt(0)=='-'?Double.NEGATIVE_INFINITY:Double.POSITIVE_INFINITY;
            if(s.equals("nan"))return Double.NaN;
            try{return Double.parseDouble(s);}catch(NumberFormatException e){throw bad();}}
        void skip(int depth){if(depth>40)throw bad();switch(get()){
            case 't':case 'f':case 'u':case 'z':return;
            case 'n':number();return;
            case 's':{int n=size();p+=n;return;}
            case 'a':{int n=size();for(int i=0;i<n;i++)skip(depth+1);return;}
            case 'o':{int n=size();for(int i=0;i<n;i++){int len=size();p+=len;skip(depth+1);}return;}
            default:throw bad();
        }}
    }
}
