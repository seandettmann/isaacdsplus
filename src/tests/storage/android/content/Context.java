package android.content;
import java.io.File;
public class Context {
    public File home;
    public File[] dirs;
    public File getFilesDir(){return home;}
    public File[] getExternalFilesDirs(String kind){return dirs;}
    public int checkSelfPermission(String p){return 0;}
}
