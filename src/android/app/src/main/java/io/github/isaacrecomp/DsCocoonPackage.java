package io.github.isaacrecomp;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/** Fixed list of installation files, independent of user storage and Steam. */
final class DsCocoonPackage {
    private DsCocoonPackage() {}
    static final String ICON="artwork/Icon.png";
    interface Assets { InputStream open(String file) throws IOException; }

    static void write(OutputStream destination,Assets assets) throws IOException {
        try(ZipOutputStream zip=new ZipOutputStream(destination)){
            add(zip,assets,"isaac.steamappid","steam/The Binding of Isaac.steamappid");
            add(zip,assets,"DS-Plus.yaml","DS-Plus.yaml");
            add(zip,assets,"README.txt","README.txt");
            add(zip,assets,ICON,ICON);
            add(zip,assets,"artwork/Hero.png","artwork/Hero.png");
            add(zip,assets,"artwork/Logo.png","artwork/Logo.png");
        }
    }

    private static void add(ZipOutputStream zip,Assets assets,String source,String target) throws IOException {
        ZipEntry entry=new ZipEntry(target);
        entry.setTime(0);
        zip.putNextEntry(entry);
        try(InputStream in=assets.open(source)){
            byte[] buffer=new byte[4096];
            int size=0;
            for(int n;(n=in.read(buffer))!=-1;){
                zip.write(buffer,0,n);
                size+=n;
            }
            if(size==0)throw new IOException("Empty Cocoon asset");
        }
        zip.closeEntry();
    }
}
