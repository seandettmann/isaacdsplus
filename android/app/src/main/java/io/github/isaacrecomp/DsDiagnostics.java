package io.github.isaacrecomp;

import java.util.regex.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/** Strict allowlist: never returns raw log lines or paths. */
final class DsDiagnostics {
    static final int MAX_LOG=1024*1024;
    private static final Pattern STATUS=Pattern.compile("IsaacDS: display (detached|not-playing|mirror|incompatible|render-failed|awaiting-ack|split) generation=([0-9]{1,9}) height=([0-9]{1,5}) room=([01]) hud=([01]) map=([012]) touch=([01])");
    private static final Pattern PERF=Pattern.compile("IsaacDS: lower frames=([0-9]{1,5}) mean=([0-9]{1,5}\\.[0-9]{1,5})ms max=([0-9]{1,5}\\.[0-9]{1,5})ms target=([0-9]{1,2}\\.[0-9]{1,5})Hz");
    private static final Pattern BUSY=Pattern.compile("IsaacDS: lower busy-skipped=([0-9]{1,5})");
    static String summarize(byte[] data) throws IOException {
        if(data.length>MAX_LOG)throw new IOException("Log too large");
        String status="none",map="unknown";int height=0,transitions=0;long frames=0,busy=0;double weighted=0,peak=0,low=31,high=0;
        try(BufferedReader r=new BufferedReader(new StringReader(new String(data,StandardCharsets.UTF_8)))){
            String line;while((line=r.readLine())!=null){
                Matcher s=STATUS.matcher(line);if(s.matches()) {status=s.group(1);height=Integer.parseInt(s.group(3));map=new String[]{"unavailable","hidden","visible"}[Integer.parseInt(s.group(6))];transitions++;continue;}
                Matcher b=BUSY.matcher(line);if(b.matches()){int n=Integer.parseInt(b.group(1));if(n<=10000)busy+=n;continue;}
                Matcher p=PERF.matcher(line);if(!p.matches())continue;
                int n=Integer.parseInt(p.group(1));double mean=Double.parseDouble(p.group(2)),max=Double.parseDouble(p.group(3)),rate=Double.parseDouble(p.group(4));
                if(n<1||n>10000||mean>max||max>60000||rate<5||rate>30)continue;
                frames+=n;weighted+=n*mean;peak=Math.max(peak,max);low=Math.min(low,rate);high=Math.max(high,rate);
            }
        }
        return "Display status: "+status+"\nDisplay height: "+height+"\nMap: "+map+"\nStatus records: "+transitions+"\nMeasured lower frames: "+frames+"\nBusy frames skipped: "+busy+"\n"+(frames==0?"No valid timing samples.":String.format(Locale.ROOT,"Mean readback/submit: %.2f ms\nPeak: %.2f ms\nTarget cap range: %.1f–%.1f Hz",weighted/frames,peak,low,high));
    }
    static byte[] tail(File f) throws IOException {
        try(RandomAccessFile in=new RandomAccessFile(f,"r")){long size=in.length();int n=(int)Math.min(size,MAX_LOG);in.seek(size-n);byte[] b=new byte[n];in.readFully(b);if(size>n){int i=0;while(i<n&&b[i]!='\n')i++;return java.util.Arrays.copyOfRange(b,Math.min(n,i+1),n);}return b;}
    }
}
