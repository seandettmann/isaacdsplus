package io.github.isaacrecomp;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.BitSet;

/** Read-only backup inventory. A selected export is pinned to the bytes inspected,
 * not to a rotating backup slot. A parseable save is not proof of game validity. */
final class DsSaveInventory {
    static final int SLOTS = 4; // active, backup 1, backup 2, backup 3
    enum Status { PARSEABLE, MISSING, UNAVAILABLE, INVALID }
    static final class Entry {
        final int edition, slot, bytes, namedFlags;
        final Status status;
        final long modified;
        final String sha256;
        Entry(int edition,int slot,Status status,int bytes,int namedFlags,long modified,String sha256) {
            this.edition=edition;this.slot=slot;this.status=status;this.bytes=bytes;
            this.namedFlags=namedFlags;this.modified=modified;this.sha256=sha256;
        }
    }
    private DsSaveInventory() {}
    static String filename(int edition,int slot) {
        if(edition<0 || edition>=DsProgress.FILES.length || slot<0 || slot>=SLOTS)
            throw new IllegalArgumentException("Invalid save selection");
        return DsProgress.FILES[edition]+(slot==0?"":".ds-bak"+slot);
    }
    static String exportName(Entry e) {
        return filename(e.edition,e.slot)+"-"+e.sha256.substring(0,12)+".recovery";
    }
    static Entry[] inspect(File root,int edition) {
        Entry[] result=new Entry[SLOTS];
        for(int slot=0;slot<SLOTS;slot++)result[slot]=inspectOne(root,edition,slot);
        return result;
    }
    static Entry inspectOne(File root,int edition,int slot) {
        File f=new File(DsProgress.saveDirectory(root),filename(edition,slot));
        try {
            DsProgress.requireStable(f.getParentFile());
            long before=f.lastModified();
            byte[] data=DsProgress.read(f,DsProgress.MAX_SAVE);
            BitSet flags=DsProgress.saved(data,DsCatalog.IDS[edition].length);
            // If rotation happened during the read, do not show a misleading date.
            long after=f.lastModified();
            return new Entry(edition,slot,Status.PARSEABLE,data.length,
                    DsProgress.namedCount(DsCatalog.IDS[edition],flags),before==after?before:0,hash(data));
        } catch(FileNotFoundException e) {
            return error(edition,slot,f.exists()?Status.UNAVAILABLE:Status.MISSING);
        } catch(IOException | SecurityException e) {
            return error(edition,slot,Status.UNAVAILABLE);
        } catch(IllegalArgumentException e) {
            return error(edition,slot,Status.INVALID);
        }
    }
    private static Entry error(int edition,int slot,Status status) {
        return new Entry(edition,slot,status,0,0,0,"");
    }
    static byte[] snapshot(File root,Entry selected) throws IOException {
        DsProgress.requireStable(DsProgress.saveDirectory(root));
        if(selected.status!=Status.PARSEABLE)throw new IOException("Save is not exportable");
        byte[] data=DsProgress.read(new File(DsProgress.saveDirectory(root),filename(selected.edition,selected.slot)),DsProgress.MAX_SAVE);
        if(data.length!=selected.bytes || !hash(data).equals(selected.sha256))
            throw new IOException("Save changed. Refresh and select again.");
        try { DsProgress.saved(data,DsCatalog.IDS[selected.edition].length); }
        catch(IllegalArgumentException e){throw new IOException("Save is no longer parseable",e);}
        return data;
    }
    private static MessageDigest digest() {
        try{return MessageDigest.getInstance("SHA-256");}
        catch(NoSuchAlgorithmException e){throw new IllegalStateException(e);}
    }
    private static String hex(byte[] digest) {
        StringBuilder hex=new StringBuilder(64);
        for(byte b:digest){int n=b&255;hex.append(Character.forDigit(n>>>4,16)).append(Character.forDigit(n&15,16));}
        return hex.toString();
    }
    static String hash(byte[] bytes) {return hex(digest().digest(bytes));}
    // Verify the exported document without trusting provider size metadata.
    static boolean matches(InputStream in,Entry entry)throws IOException {
        if(entry.status!=Status.PARSEABLE || in==null)return false;
        MessageDigest md=digest();byte[] buf=new byte[8192];int total=0,n;
        while((n=in.read(buf))!=-1){
            if(n==0 || n>entry.bytes-total)return false;
            total+=n;md.update(buf,0,n);
        }
        return total==entry.bytes && hex(md.digest()).equals(entry.sha256);
    }
    static boolean isRecoveryName(String name) {
        return name!=null && name.endsWith(".recovery") && name.length()>9 &&
                name.indexOf('/')<0 && name.indexOf('\\')<0 && name.indexOf('\0')<0;
    }
}
