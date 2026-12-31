package io.github.isaacrecomp;

import java.io.*;
import java.util.Arrays;

/** Short-lived credential pair. Only the encrypted envelope goes to disk. */
final class DsSteamLogin {
    final String username, refresh;

    DsSteamLogin(String username,String refresh) throws IOException {
        if(username==null || username.isEmpty() || username.length()>256 ||
                refresh==null || refresh.isEmpty() || refresh.length()>DsTokenEnvelope.MAX_TOKEN)
            throw new IOException("Invalid Steam session");
        this.username=username;
        this.refresh=refresh;
    }
    byte[] encode() throws IOException {
        ByteArrayOutputStream buffer=new ByteArrayOutputStream();
        try(DataOutputStream out=new DataOutputStream(buffer)){
            out.writeUTF(username);
            out.writeUTF(refresh);
        }
        if(buffer.size()>DsTokenEnvelope.MAX_TOKEN)throw new IOException("Oversized session");
        return buffer.toByteArray();
    }
    static DsSteamLogin decode(byte[] bytes) throws IOException {
        try(DataInputStream in=new DataInputStream(new ByteArrayInputStream(bytes))){
            DsSteamLogin login=new DsSteamLogin(in.readUTF(),in.readUTF());
            if(in.read()!=-1)throw new IOException("Unexpected session data");
            return login;
        }finally{Arrays.fill(bytes,(byte)0);}
    }
}
