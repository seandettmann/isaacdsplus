package io.github.isaacrecomp;

import android.content.Context;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.AtomicFile;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.security.KeyStore;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;

/** Unwired storage adapter for a future authorized Steam client. No passwords or API keys. */
final class DsSteamTokenVault {
    private static final String ALIAS="dsplus.steam.refresh.v1";
    private final AtomicFile file;
    DsSteamTokenVault(Context c){file=new AtomicFile(new File(c.getNoBackupFilesDir(),"steam-session-v1.enc"));}
    private static KeyStore store() throws Exception {KeyStore s=KeyStore.getInstance("AndroidKeyStore");s.load(null);return s;}
    private static SecretKey key(boolean create) throws Exception {
        KeyStore s=store();if(s.containsAlias(ALIAS))return (SecretKey)s.getKey(ALIAS,null);
        if(!create)throw new java.security.GeneralSecurityException("Session key unavailable");
        KeyGenerator g=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");
        g.init(new KeyGenParameterSpec.Builder(ALIAS,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT)
            .setKeySize(256).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setRandomizedEncryptionRequired(true).build());return g.generateKey();
    }
    // Single session; callers must establish identity through the provider first.
    synchronized void save(String account,byte[] token) throws Exception {
        byte[] data=DsTokenEnvelope.seal(key(true),account,token);FileOutputStream out=null;
        try{out=file.startWrite();out.write(data);file.finishWrite(out);out=null;}finally{if(out!=null)file.failWrite(out);}
    }
    synchronized byte[] load(String account) throws Exception {
        try(FileInputStream in=file.openRead();ByteArrayOutputStream out=new ByteArrayOutputStream()){
            byte[] buf=new byte[1024];int n;while((n=in.read(buf))!=-1){if(n>DsTokenEnvelope.MAX_ENVELOPE-out.size())throw new IOException("Session file too large");out.write(buf,0,n);}
            return DsTokenEnvelope.open(key(false),account,out.toByteArray());
        }
    }
    synchronized void clear() throws Exception {store().deleteEntry(ALIAS);file.delete();}
}
