package android.os;
import java.io.File;
public class Environment {
    public static File storage;
    public static boolean granted=true;
    public static boolean isExternalStorageManager(){return granted;}
    public static File getExternalStorageDirectory(){return storage;}
}
