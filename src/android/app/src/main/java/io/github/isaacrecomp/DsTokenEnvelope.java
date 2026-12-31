package io.github.isaacrecomp;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import java.util.Arrays;

/** Future provider-issued refresh token envelope. No authentication or network operations. */
final class DsTokenEnvelope {
    static final int MAX_TOKEN=8192, MAX_ENVELOPE=1+12+MAX_TOKEN+16;
    private static byte[] aad(String account){
        if(account==null||!account.matches("[0-9]{17}"))throw new IllegalArgumentException("Invalid account scope");
        return ("IsaacDSPlus:Steam:113200:v1:"+account).getBytes(StandardCharsets.US_ASCII);
    }
    static byte[] seal(SecretKey key,String account,byte[] token) throws GeneralSecurityException {
        if(token==null||token.length==0||token.length>MAX_TOKEN)throw new IllegalArgumentException("Invalid token size");
        Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(Cipher.ENCRYPT_MODE,key);
        byte[] iv=cipher.getIV();if(iv==null||iv.length!=12)throw new GeneralSecurityException("Unexpected nonce length");
        cipher.updateAAD(aad(account));byte[] sealed=cipher.doFinal(token);
        byte[] out=new byte[13+sealed.length];out[0]=1;System.arraycopy(iv,0,out,1,12);System.arraycopy(sealed,0,out,13,sealed.length);return out;
    }
    static byte[] open(SecretKey key,String account,byte[] envelope) throws GeneralSecurityException {
        if(envelope==null||envelope.length<30||envelope.length>MAX_ENVELOPE||envelope[0]!=1)throw new GeneralSecurityException("Invalid envelope");
        Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(Cipher.DECRYPT_MODE,key,new GCMParameterSpec(128,Arrays.copyOfRange(envelope,1,13)));
        cipher.updateAAD(aad(account));return cipher.doFinal(envelope,13,envelope.length-13);
    }
}
