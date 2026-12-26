package io.github.isaacrecomp;

import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;

/** Conversions happen on snapshots only. Actual restores still go through DsRestore. */
final class DsPortableSave {
    enum Format {
        RECOVERY("DS+ recovery copy"), NATIVE("IsaacRecomp (.sol)"),
        FLASH("Original Flash (so.sol)"), STEAM("Steam file (serial.txt)");
        final String label;
        Format(String label) { this.label=label; }
    }
    final byte[] bytes;
    final String name, hash, target;
    final Format format;

    // Character documents use their own validated restore path.
    DsPortableSave(String characterFile,byte[] source) {
        bytes=source; target=characterFile; format=Format.RECOVERY;
        hash=DsSaveInventory.hash(bytes);
        name="ds-mod-"+target+"-"+hash.substring(0,12)+".recovery";
    }

    DsPortableSave(DsSaveInventory.Entry entry, byte[] source, Format format) throws IOException {
        this.format=format;
        int edition=entry.edition;
        if (!entry.sha256.equals(DsSaveInventory.hash(source))) throw new IOException("Stale save");
        DsProgress.saved(source,DsCatalog.IDS[edition].length);
        switch(format) {
            case STEAM:
                bytes=DsCloudSave.verifiedExport(source,edition); target="serial.txt"; break;
            case FLASH:
                bytes=DsFlashWriter.export(source,edition); target="so.sol"; break;
            default:
                bytes=source; target=DsProgress.FILES[edition];
        }
        hash=DsSaveInventory.hash(bytes);
        name=format==Format.RECOVERY ? DsSaveInventory.exportName(entry) : portableName(edition,hash,target);
    }

    private static String portableName(int edition,String hash,String target) {
        return "dsplus-"+DsProgress.TAGS[edition]+"-"+hash.substring(0,12)+"-"+target;
    }

    boolean matches(InputStream stream) throws IOException {
        return stream!=null && Arrays.equals(bytes,DsRestore.document(stream));
    }

    // Android document providers may suffix a duplicate before the extension.
    static String canonical(String name) {
        return name==null?null:name.replaceFirst(" \\([0-9]{1,8}\\)(?=\\.(?:recovery|sol|txt)$)","");
    }

    static boolean steam(String name) {
        name=canonical(name);
        return "serial.txt".equalsIgnoreCase(name) || "%GameInstall%serial.txt".equalsIgnoreCase(name)
                || (name!=null && name.startsWith("dsplus-") && name.endsWith("-serial.txt"));
    }

    static byte[] decode(String name,byte[] raw,int edition) throws IOException {
        name=canonical(name);
        if(name==null)throw new IOException("Missing filename");
        if(name.startsWith("dsplus-")){
            String hash=DsSaveInventory.hash(raw);
            if(name.equals(portableName(edition,hash,"serial.txt")))name="serial.txt";
            else if(name.equals(portableName(edition,hash,"so.sol")))name="so.sol";
            else if(name.equals(portableName(edition,hash,DsProgress.FILES[edition])))name=DsProgress.FILES[edition];
            else throw new IOException("Wrong edition or changed export");
        }
        if(steam(name))return DsCloudSave.verifiedImport(raw,edition);
        return DsRestore.fromDocument(name,raw,edition);
    }
}
