package android.content;
public class Context{
 public final SharedPreferences p=new SharedPreferences();
 public final android.content.pm.PackageManager pm=new android.content.pm.PackageManager();
 public SharedPreferences getSharedPreferences(String name,int mode){return p;}
 public String getPackageName(){return "test";}
 public android.content.pm.PackageManager getPackageManager(){return pm;}
}
