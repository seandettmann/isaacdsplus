package io.github.isaacrecomp;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.charset.CodingErrorAction;
import java.io.ByteArrayOutputStream;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;

/** Optional local Steam schema labels; no trust or authorization for account writes. */
final class DsMetadata {
    static final int MAX_BYTES=200_000;
    static final class Entry {
        final String title,description; final boolean hidden;
        Entry(String t,String d,boolean h){title=t;description=d;hidden=h;}
    }
    private DsMetadata(){}
    // Strict RFC 4648 padded base64; avoids java.util.Base64's API 26 requirement.
    private static byte[] decode(String s,int limit) {
        final String alphabet="ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/";
        if(s.length()%4!=0||s.length()>4*((limit+2)/3))throw new IllegalArgumentException();
        ByteArrayOutputStream out=new ByteArrayOutputStream();
        for(int i=0;i<s.length();i+=4){
            int a=alphabet.indexOf(s.charAt(i)),b=alphabet.indexOf(s.charAt(i+1));
            char c=s.charAt(i+2),d=s.charAt(i+3);
            int x=alphabet.indexOf(c),y=alphabet.indexOf(d);
            if(a<0||b<0||(x<0&&c!='=')||(y<0&&d!='=')||((c=='='||d=='=')&&i+4!=s.length())||
                (c=='='&&(d!='='||(b&15)!=0))||(d=='='&&x>=0&&(x&3)!=0))throw new IllegalArgumentException();
            out.write((a<<2)|(b>>4));
            if(x>=0)out.write((b<<4)|(x>>2));
            if(y>=0)out.write((x<<6)|y);
        }
        if(out.size()>limit)throw new IllegalArgumentException();return out.toByteArray();
    }
    private static String text(String b64,int limit,boolean required) throws Exception {
        byte[] bytes=decode(b64,limit);
        if(bytes.length>limit)throw new IllegalArgumentException();
        String t=StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(bytes)).toString();
        if(required&&t.trim().isEmpty())throw new IllegalArgumentException();
        for(int i=0;i<t.length();i++)if(t.charAt(i)<32||t.charAt(i)==127)throw new IllegalArgumentException();
        return t;
    }
    static Map<String,Entry> parse(byte[] raw) throws Exception {
        if(raw.length>MAX_BYTES)throw new IllegalArgumentException();
        for(byte b:raw)if(b<0||b==0||b==13)throw new IllegalArgumentException();
        String[] lines=new String(raw,StandardCharsets.US_ASCII).split("\n",-1);
        if(lines.length<3||lines.length>101||!lines[0].equals("DSMETA1\t113200")||!lines[lines.length-1].isEmpty())throw new IllegalArgumentException();
        HashSet<String> ids=new HashSet<>(); for(String id:DsCatalog.IDS[2])if(id!=null)ids.add(id);
        Map<String,Entry> entries=new HashMap<>();
        for(int i=1;i<lines.length-1;i++) {
            String[] c=lines[i].split("\t",-1);
            if(c.length!=4||!ids.contains(c[0])||entries.containsKey(c[0])||!(c[1].equals("0")||c[1].equals("1")))throw new IllegalArgumentException();
            entries.put(c[0],new Entry(text(c[2],256,true),text(c[3],1024,false),c[1].equals("1")));
        }
        return entries;
    }
}
