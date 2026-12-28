package android.content;
import java.util.*;
public class SharedPreferences{
 private final Map<String,Object> data=new HashMap<>();
 public Map<String,Object> getAll(){return new HashMap<>(data);}
 public boolean contains(String k){return data.containsKey(k);}
 public long getLong(String k,long d){return (long)data.getOrDefault(k,d);}
 public boolean getBoolean(String k,boolean d){return (boolean)data.getOrDefault(k,d);}
 public String getString(String k,String d){return (String)data.getOrDefault(k,d);}
 public boolean fail;
 public Editor edit(){return new Editor();}
 public class Editor{
  Map<String,Object> changes=new HashMap<>();
  public Editor putLong(String k,long v){changes.put(k,v);return this;}
  public Editor putBoolean(String k,boolean v){changes.put(k,v);return this;}
  public Editor putString(String k,String v){changes.put(k,v);return this;}
  public Editor remove(String k){return putString(k,null);}
  public boolean commit(){changes.forEach((k,v)->{if(v==null)data.remove(k);else data.put(k,v);});return !fail;}
  public void apply(){commit();}
 }
}
