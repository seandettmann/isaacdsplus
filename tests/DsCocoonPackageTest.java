package io.github.isaacrecomp;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;

public class DsCocoonPackageTest {
    public static void main(String[] args) throws Exception {
        Path main=Paths.get("android/app/src/main");
        Path icon=main.resolve("res/drawable-nodpi/ds_isaac_oled.png");
        boolean artwork=Files.isRegularFile(icon);
        if(!artwork && args.length!=0)throw new IOException("Private artwork required for export");
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        DsCocoonPackage.write(bytes,name->{
            if(!artwork && name.startsWith("artwork/"))return new ByteArrayInputStream(new byte[]{1});
            return Files.newInputStream(DsCocoonPackage.ICON.equals(name)
                    ?icon:main.resolve("assets/cocoon").resolve(name));
        });
        Map<String,byte[]> files=new HashMap<>();
        try(ZipInputStream in=new ZipInputStream(new ByteArrayInputStream(bytes.toByteArray()))){
            for(ZipEntry e;(e=in.getNextEntry())!=null;){
                byte[] text=in.readAllBytes();
                if(files.put(e.getName(),text)!=null)throw new AssertionError("Duplicate entry");
            }
        }
        String tag="steam/The Binding of Isaac.steamappid";
        if(!files.keySet().equals(Set.of(tag,"README.txt","DS-Plus.yaml",
                "artwork/Icon.png","artwork/Hero.png","artwork/Logo.png")) ||
                !new String(files.get(tag),StandardCharsets.UTF_8).equals("[steamappid] 113200\n"))throw new AssertionError("Wrong game or contents");
        if(artwork){
            if(!Arrays.equals(files.get("artwork/Icon.png"),Files.readAllBytes(icon)))
                throw new AssertionError("Launcher and Cocoon icons differ");
            checkImage(files,"Icon",320,320);
            checkImage(files,"Hero",1280,720);
            checkImage(files,"Logo",660,312);
        }else System.out.println("Cocoon packaging only (private artwork absent)");
        String yaml=new String(files.get("DS-Plus.yaml"),StandardCharsets.UTF_8);
        if(!yaml.contains("app: io.github.isaacrecomp.thorpreview/io.github.isaacrecomp.DsSetupActivity") ||
                !yaml.contains("files: [steamappid]") || yaml.contains("clear-task") ||
                yaml.contains("defaultPlayer") || yaml.contains("app.gamenative"))
            throw new AssertionError("Unexpected routing");
        try{
            DsCocoonPackage.write(new ByteArrayOutputStream(),name->new ByteArrayInputStream(new byte[0]));
            throw new AssertionError("Empty asset accepted");
        }catch(IOException expected){}
        if(args.length==1)Files.write(Paths.get(args[0]),bytes.toByteArray());
    }

    private static void checkImage(Map<String,byte[]> files,String name,int width,int height)throws IOException{
        var image=javax.imageio.ImageIO.read(new ByteArrayInputStream(files.get("artwork/"+name+".png")));
        if(image==null || image.getWidth()!=width || image.getHeight()!=height)throw new AssertionError(name);
        boolean logo=name.equals("Logo"), ink=false;
        for(int y=0;y<height;y++)for(int x=0;x<width;x++){
            int pixel=image.getRGB(x,y);
            if(logo){
                if((pixel>>>24)>0 && (pixel&0xffffff)!=0xffffff)throw new AssertionError("Logo ink");
                if((pixel>>>24)>200)ink=true;
            }else{
                if((pixel>>>24)!=255)throw new AssertionError("Missing black background");
                if((pixel&0xffffff)!=0){
                    ink=true;
                    if(name.equals("Hero") && x<640)throw new AssertionError("Overlay area");
                    if(name.equals("Icon") && Math.hypot(x-159.5,y-159.5)*108*.54/320>33)
                        throw new AssertionError("Adaptive mask clips icon");
                }
            }
        }
        if(!ink || image.getRGB(0,0)!=(logo?0:0xff000000))throw new AssertionError(name);
    }
}
