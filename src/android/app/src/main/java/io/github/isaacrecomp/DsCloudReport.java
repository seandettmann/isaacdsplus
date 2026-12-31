package io.github.isaacrecomp;

/** One attempt. Only fixed descriptions and aggregate counts may leave this class. */
final class DsCloudReport {
    enum Step {
        CONNECT("Steam connection failed"), LOGIN("Steam sign-in failed. Try signing in again."),
        LICENSE("Game ownership check failed"), LIST("Could not read Steam’s file list"),
        PARTIAL("Steam returned a partial list"), EMPTY("Steam returned an empty file list"),
        INACTIVE("No active Cloud files"), FOLDER("Unknown Steam folder index"),
        NAME("No recognized serial.txt name"), LOCATION("serial.txt in an unsupported folder"),
        MULTIPLE("Multiple matching saves"), METADATA("Invalid save size or checksum metadata"),
        REQUEST("Could not request the save"), CHANGED("Save changed or download metadata was unsafe"),
        TRANSFER("Download failed"), VERIFY("Save transfer or checksum verification failed"),
        EDITION("Save incompatible with selected edition or invalid"),
        STORAGE("Save storage unavailable"), VERIFIED("Download and edition verified"),
        UPLOAD("Upload unverified. Check Steam before switching devices."),
        CANCELLED("Check cancelled");
        final String description;
        Step(String description){this.description=description;}
    }

    volatile Step step=Step.CONNECT;
    private volatile int files=-1,active,http;
    private boolean otherFolder;

    void listed(int count,boolean partial){
        files=count;
        if(partial)step=Step.PARTIAL;
    }

    String candidate(String prefix,String filename){
        active++;
        String key=DsCloudSave.path(prefix,filename);
        if(key==null && filename!=null){
            String name=filename.replace('\\','/');
            if("serial.txt".equalsIgnoreCase(name.substring(name.lastIndexOf('/')+1)))otherFolder=true;
        }
        return key;
    }

    boolean ambiguous(){if(otherFolder)step=Step.LOCATION;return otherFolder;}

    void missing(){
        step=files==0?Step.EMPTY:active==0?Step.INACTIVE:otherFolder?Step.LOCATION:Step.NAME;
    }

    void response(int code){
        if(code>=100 && code<=599 && code!=200)http=code;
    }

    String describe(boolean timeout){
        Step at=step;
        String text=timeout?"Timed out • "+at.description:at.description;
        if(http!=0)text+=" (HTTP "+http+")";
        if(files>0 && at!=Step.PARTIAL && at!=Step.VERIFIED)
            text+=" • "+files+" listed, "+active+" active checked";
        return text;
    }
}
