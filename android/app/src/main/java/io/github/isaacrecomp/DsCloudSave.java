package io.github.isaacrecomp;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.zip.ZipInputStream;

/** Original app 113200 serial.txt. No local paths or account operations. */
final class DsCloudSave {
    static final int LIMIT = 3000, WIRE_LIMIT = 8192;
    private static final String[] NAMES={"","frog","left","","wins","shits","pill","dde","gams","bomb","deads",
                "rocks","cols","boss","lcomp","mwin","rox","icer"};
    private DsCloudSave() {}
    private static void check(boolean ok) throws IOException {
        if (!ok) throw new IOException("Unsupported Steam save");
    }

    static String path(String prefix, String filename) {
        if(prefix==null || filename==null) return null;
        // Validate a normalized copy only. Steam needs the exact remote key.
        String key=prefix+filename;
        String name=key.replace('\\','/');
        for(String allowed:new String[]{"serial.txt","./serial.txt","%GameInstall%serial.txt",
                "%GameInstall%/serial.txt","%GameInstall%./serial.txt","%GameInstall%/./serial.txt"})
            if(allowed.equalsIgnoreCase(name)) return key;
        return null;
    }

    private static byte[] read(InputStream in, int size) throws IOException {
        byte[] bytes = new byte[size];
        new DataInputStream(in).readFully(bytes);
        check(in.read() == -1);
        return bytes;
    }

    static byte[] verify(InputStream in, int wire, int size, byte[] hash) throws Exception {
        check(size > 0 && size <= LIMIT && wire > 0 && wire <= WIRE_LIMIT);
        byte[] bytes = read(in,wire);
        if (wire != size) {
            try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(bytes))) {
                check(zip.getNextEntry() != null);
                bytes = read(zip,size);
                check(zip.getNextEntry() == null);
            }
        }
        check(MessageDigest.isEqual(hash,MessageDigest.getInstance("SHA-1").digest(bytes)));
        return bytes;
    }

    private static int number(String s) throws IOException {
        check(s.matches("[0-9]{1,9}"));
        return Integer.parseInt(s);
    }

    private static String array(String field) throws IOException {
        String[] values = field.split("'",-1);
        StringBuilder out = new StringBuilder("a").append(values.length).append(':');
        for (String value : values) out.append('n').append(number(value)).append(';');
        return out.toString();
    }

    // Flash stores digits at 2 * slot + 11 over a deterministic check sequence.
    private static int[] checker() {
        int[] base = new int[401];
        for (int i=0, pos=5, step=6; i<1000; i++) {
            pos=(pos+step)%200;
            step=step>=5 ? 2 : step+1;
            base[pos+201]=base[pos]=(base[pos]+i%5)%9;
        }
        return base;
    }

    private static int unlocked(int base, int slot) {
        return (base + slot%4)%9 + 1;
    }

    private static void unlocks(StringBuilder out, String digits, int slots) throws IOException {
        check(digits.length()==200 || digits.length()==400);
        int[] base=checker();
        StringBuilder flags=new StringBuilder("a").append(slots).append(':');
        StringBuilder order=new StringBuilder();
        int count=0;
        for(int i=0;i<digits.length();i++) {
            int value=digits.charAt(i)-'0';
            int slot=(i-11)/2;
            if(i<11 || i%2==0) { check(value==base[i]); continue; }
            int on=unlocked(base[i],slot);
            check(value==base[i] || (value==on && slot<slots));
            if(slot>=slots) continue;
            flags.append(value==on?'t':'f');
            if(value==on) { order.insert(0,"n"+slot+";"); count++; }
        }
        // Older 200-digit files cannot represent the last expansion slots.
        for(int i=(digits.length()-10)/2;i<slots;i++) flags.append('u');
        out.append("4:lock").append(flags).append("5:ulock").append(flags)
           .append("6:lockora").append(count).append(':').append(order);
    }

    // Layouts emitted by the original aloc writers, in DsProgress.TAGS order.
    private static int width(int edition) throws IOException {
        check(edition>=0 && edition<DsCatalog.IDS.length);
        return edition==2 ? 400 : 200;
    }

    private static int fieldCount(int edition) { return edition==0 ? 16 : 18; }

    // Only present a native-edition import for confirmation after verifying
    // the reverse conversion. No files or account state are changed here.
    static byte[] verifiedImport(byte[] raw, int edition) throws IOException {
        int digits=width(edition);
        check(raw!=null && raw.length<=LIMIT && raw.length>digits && raw[digits]==',');
        byte[] save=convert(raw,edition);
        byte[] serial=exportSerial(save,edition,digits);
        check(Arrays.equals(save,convert(serial,edition)));
        // Compare to the input as well: an omitted field could otherwise pass
        // both conversions. The game normalizes boolean spelling and line ends.
        String[] source=fields(raw);
        String[] result=fields(serial);
        for(int i=1;i<=3;i++) source[i]=source[i].equals("true") || source[i].equals("1") ? "true" : "0";
        check(Arrays.equals(source,result));
        return save;
    }

    // A rollback of counters, completion arrays or settings needs review.
    static boolean nonDecreasing(byte[] local,byte[] incoming,int edition) throws IOException {
        String[] a=fields(verifiedExport(local,edition)), b=fields(verifiedExport(incoming,edition));
        for(int i=1;i<a.length;i++){
            if(a[i].equals(b[i]))continue;
            if(i<4)return false;
            String[] before=a[i].split("'",-1), after=b[i].split("'",-1);
            if(before.length>after.length)return false;
            for(int j=0;j<before.length;j++){
                if(before[j].equals(after[j]))continue;
                if(!before[j].matches("[0-9]{1,15}") || !after[j].matches("[0-9]{1,15}") ||
                        Long.parseLong(before[j])>Long.parseLong(after[j]))return false;
            }
        }
        return true;
    }

    static boolean sameProgress(byte[] nativeSave,byte[] steamSave,int edition){
        try{
            return Arrays.equals(verifiedImport(verifiedExport(nativeSave,edition),edition),steamSave);
        }catch(IOException unsupported){return false;}
    }

    static byte[] verifiedExport(byte[] save, int edition) throws IOException {
        int digits=width(edition);
        byte[] serial=exportSerial(save,edition,digits);
        byte[] restored=verifiedImport(serial,edition);
        int slots=DsCatalog.IDS[edition].length;
        check(DsProgress.saved(save,slots).equals(DsProgress.saved(restored,slots)));
        return serial;
    }

    private static String[] fields(byte[] raw) {
        return new String(raw,StandardCharsets.US_ASCII).replaceFirst("\\r?\\n\\z","").split(",",-1);
    }

    static byte[] convert(byte[] raw, int edition) throws IOException {
        check(raw!=null && raw.length<=LIMIT && edition>=0 && edition<DsCatalog.IDS.length);
        String[] f=fields(raw);
        check(f.length==fieldCount(edition) && f[1].equals(f[3]));
        StringBuilder out=new StringBuilder("ISAACSO1o").append(f.length+2).append(":5:cockst");
        unlocks(out,f[0],DsCatalog.IDS[edition].length);
        for(int i=1;i<f.length;i++) {
            if(i==3) continue;
            out.append(NAMES[i].length()).append(':').append(NAMES[i]);
            if(i<=2) {
                check(f[i].matches("true|false|0|1"));
                out.append(f[i].equals("true") || f[i].equals("1") ? 't':'f');
            } else if(i>=12 && i<=15) out.append(array(f[i]));
            else out.append('n').append(number(f[i])).append(';');
        }
        byte[] save=out.toString().getBytes(StandardCharsets.US_ASCII);
        DsProgress.saved(save,DsCatalog.IDS[edition].length);
        return save;
    }

    // Offline candidate only. The caller must supply the original format width.
    // serial.txt has no fields for local settings outside NAMES or unlock history.
    static byte[] exportSerial(byte[] save, int edition, int width) throws IOException {
        check(save!=null && edition>=0 && edition<DsCatalog.IDS.length);
        check(width==200 || width==400);
        int slots=DsCatalog.IDS[edition].length;
        try {
            DsProgress.saved(save,slots); // Validate the complete record, including duplicate keys.
            DsProgress.Reader r=new DsProgress.Reader(save);
            r.p="ISAACSO1o".length();
            int count=r.size();
            String[] fields=new String[fieldCount(edition)];
            // The Flash writer emits zero for unset frog and left preferences.
            fields[1]=fields[2]="0";
            for(int i=0;i<count;i++) {
                String key=r.text();
                if(key.equals("lock")) {
                    fields[0]=encodeFlags(r,slots,width);
                    continue;
                }
                int index=1;
                while(index<fields.length && (index==3 || !NAMES[index].equals(key))) index++;
                if(index==fields.length) {
                    check(edition!=0 || (!key.equals("rox") && !key.equals("icer")));
                    r.skip(1);
                }
                else if(index<=2) fields[index]=bit(r) ? "true" : "0";
                else if(index>=12 && index<=15) fields[index]=encodeArray(r,index==12);
                else fields[index]=Integer.toString(counter(r));
            }
            fields[3]=fields[1];
            for(String value:fields) check(value!=null);
            byte[] serial=String.join(",",fields).getBytes(StandardCharsets.US_ASCII);
            check(serial.length<=LIMIT);
            return serial;
        } catch(IllegalArgumentException malformed) {
            throw new IOException("Invalid DS+ save",malformed);
        }
    }

    private static int counter(DsProgress.Reader r) throws IOException {
        check(r.get()=='n');
        int start=r.p;
        while(r.get()!=';') check(r.p-start<=9);
        return number(new String(r.b,start,r.p-start-1,StandardCharsets.US_ASCII));
    }

    private static boolean bit(DsProgress.Reader r) throws IOException {
        int tag=r.get();
        if(tag=='t' || tag=='f') return tag=='t';
        r.p--;
        int value=counter(r);
        check(value<=1);
        return value==1;
    }

    private static String encodeFlags(DsProgress.Reader r, int slots, int width) throws IOException {
        check(r.get()=='a');
        int count=r.size();
        int represented=Math.min(slots,(width-10)/2);
        check(count>=represented && count<=LIMIT);
        int[] digits=checker();
        for(int slot=0;slot<count;slot++) {
            int tag=r.get();
            if(tag=='u' || tag=='z') {
                // A full native locker uses undefined for untouched slots.
                // A shorter imported record may have an unknown expansion tail.
                check(slot>=represented || (count==200 && tag=='u'));
                continue;
            }
            r.p--;
            if(!bit(r)) continue;
            int pos=2*slot+11;
            check(slot>0 && slot<slots && pos<width); // The game only writes positive slots.
            digits[pos]=unlocked(digits[pos],slot);
        }
        StringBuilder out=new StringBuilder(width);
        for(int i=0;i<width;i++) out.append(digits[i]);
        return out.toString();
    }

    private static String encodeArray(DsProgress.Reader r, boolean collection) throws IOException {
        check(r.get()=='a');
        int count=r.size();
        check(count<=LIMIT);
        if(count==0) return "0";
        StringBuilder out=new StringBuilder();
        for(int i=0;i<count;i++) {
            if(i!=0) out.append('\'');
            int tag=r.get();
            int value;
            if(tag=='t') value=1;
            else if(tag=='u' || tag=='z' || tag=='f') value=0;
            else { r.p--; value=counter(r); }
            // The Gone and Bumba use separate files for these six item IDs.
            // Refuse a polluted collection rather than silently stripping it.
            if(collection && i>=230 && i<=235) check(value==0);
            out.append(value);
            check(out.length()<=LIMIT);
        }
        return out.toString();
    }
}
