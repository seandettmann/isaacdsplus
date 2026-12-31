package io.github.isaacrecomp;
import java.util.Arrays;
import java.io.IOException;
import javax.crypto.KeyGenerator;

public class DsSteamLoginTest {
    public static void main(String[] args)throws Exception{
        var generator=KeyGenerator.getInstance("AES");
        generator.init(256);
        var key=generator.generateKey();
        String id="10000000000000000";
        var sample=new DsSteamLogin("synthetic-user","synthetic-refresh");
        byte[] encrypted=DsTokenEnvelope.seal(key,id,sample.encode());
        byte[] plain=DsTokenEnvelope.open(key,id,encrypted);
        var login=DsSteamLogin.decode(plain);
        if(!login.username.equals(sample.username)||!login.refresh.equals(sample.refresh)||
                !Arrays.equals(plain,new byte[plain.length]))throw new AssertionError();
        for(byte[] invalid:new byte[][]{new byte[0],new byte[]{1,2,3},Arrays.copyOf(sample.encode(),sample.encode().length+1)}){
            try{DsSteamLogin.decode(invalid);throw new AssertionError();}catch(IOException ok){}
            if(!Arrays.equals(invalid,new byte[invalid.length]))throw new AssertionError();
        }
        System.out.println("PASS: encrypted Steam login payload, malformed input rejection and plaintext byte cleanup");
    }
}
