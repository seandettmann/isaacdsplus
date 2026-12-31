package io.github.isaacrecomp;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.BitSet;

/** Export data-only AMF0 SharedObjects. Never opens a path or writes a live save. */
final class DsFlashWriter {
    private final ByteArrayOutputStream buffer = new ByteArrayOutputStream();
    private final DataOutputStream out = new DataOutputStream(buffer);
    private final DsProgress.Reader in;
    private int budget = 65536;

    private DsFlashWriter(byte[] nativeSave) {
        in = new DsProgress.Reader(nativeSave);
        in.p = "ISAACSO1o".length();
    }

    private void check(boolean ok) throws IOException {
        if (!ok || buffer.size() > DsFlashSave.LIMIT) throw new IOException("Unsupported Flash export");
    }

    private void key(String name) throws IOException {
        byte[] utf = name.getBytes(StandardCharsets.UTF_8);
        check(utf.length > 0 && utf.length <= 256);
        out.writeShort(utf.length);
        out.write(utf);
    }

    private void object(int depth) throws IOException {
        int n = in.size();
        check(n <= 4096);
        boolean backupFlag = false;
        for (int i=0; i<n; i++) {
            String name = in.text();
            key(name);
            value(name, depth+1);
            if (depth==0) {
                out.writeByte(0);
                backupFlag |= name.equals("cocks");
            }
        }
        if (depth!=0) {
            out.writeShort(0);
            out.writeByte(9);
        } else if (!backupFlag) {
            // As in upstream save_converter.html, prevent serial.txt restoring old stats.
            key("cocks");
            out.writeByte(1);
            out.writeBoolean(true);
            out.writeByte(0);
        }
    }

    private void value(String name, int depth) throws IOException {
        check(depth<=24 && --budget>=0);
        int tag = in.get();
        switch (tag) {
            case 't': case 'f':
                out.writeByte(1); out.writeBoolean(tag=='t'); break;
            case 'u': out.writeByte(6); break;
            case 'z': out.writeByte(5); break;
            case 'n': out.writeByte(0); out.writeDouble(in.number()); break;
            case 's':
                String text = in.text();
                if (depth==1 && name.equals("qqal") && text.equals("MEDIUM")) text="AUTO";
                byte[] utf=text.getBytes(StandardCharsets.UTF_8);
                check(utf.length<=DsFlashSave.LIMIT);
                if (utf.length<=65535) { out.writeByte(2); out.writeShort(utf.length); }
                else { out.writeByte(12); out.writeInt(utf.length); }
                out.write(utf);
                break;
            case 'o': out.writeByte(3); object(depth); break;
            case 'a':
                int n=in.size();
                check(n<=budget);
                budget-=n;
                boolean zero=name.equals("cols") || name.equals("boss") || name.equals("lcomp") || name.equals("mwin");
                out.writeByte(8); out.writeInt(n);
                for(int j=0;j<n;j++){
                    key(Integer.toString(j));
                    int next=in.b[in.p];
                    if(zero && (next=='u' || next=='z' || next=='f')){
                        in.get(); out.writeByte(0); out.writeDouble(0);
                    } else value("",depth+1);
                }
                out.writeShort(0); out.writeByte(9);
                break;
            default: throw new IOException("Unknown native field");
        }
    }

    private byte[] encode() throws IOException {
        out.writeShort(0xbf); out.writeInt(0);
        out.writeBytes("TCSO"); out.writeShort(4); out.writeInt(0);
        key("so"); out.writeInt(0);
        object(0);
        check(in.p==in.b.length);
        byte[] bytes=buffer.toByteArray();
        ByteBuffer.wrap(bytes).putInt(2,bytes.length-6);
        return bytes;
    }

    static byte[] export(byte[] save, int edition) throws IOException {
        int slots=DsCatalog.IDS[edition].length;
        BitSet flags=DsProgress.saved(save,slots);
        byte[] result=new DsFlashWriter(save).encode();
        if(!flags.equals(DsProgress.saved(DsFlashSave.convert(result),slots)))
            throw new IOException("Flash unlock verification failed");
        return result;
    }
}
