package io.github.isaacrecomp;
import java.util.Arrays;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
public class DsTokenEnvelopeTest {
    interface Trial{void run() throws Exception;}
    static void reject(Trial t)throws Exception{try{t.run();throw new AssertionError("unexpected acceptance");}catch(java.security.GeneralSecurityException|IllegalArgumentException expected){}}
    public static void main(String[] args)throws Exception{KeyGenerator g=KeyGenerator.getInstance("AES");g.init(256);SecretKey key=g.generateKey(),other=g.generateKey();String a="76561198000000001",b="76561198000000002";
        java.util.Random random=new java.util.Random(13);for(int i=0;i<100;i++){byte[] plain=new byte[1+random.nextInt(8192)];random.nextBytes(plain);byte[] enc=DsTokenEnvelope.seal(key,a,plain);if(!Arrays.equals(plain,DsTokenEnvelope.open(key,a,enc))||Arrays.equals(enc,DsTokenEnvelope.seal(key,a,plain)))throw new AssertionError();reject(()->DsTokenEnvelope.open(key,b,enc));reject(()->DsTokenEnvelope.open(other,a,enc));enc[enc.length-1]^=1;reject(()->DsTokenEnvelope.open(key,a,enc));}
        reject(()->DsTokenEnvelope.seal(key,a,new byte[0]));reject(()->DsTokenEnvelope.seal(key,a,new byte[8193]));reject(()->DsTokenEnvelope.open(key,a,new byte[29]));reject(()->DsTokenEnvelope.seal(key,"wrong",new byte[1]));System.out.println("PASS: 100 encrypted token envelope round trips, random nonces, account binding, tampering, wrong key and bounds");}
}
