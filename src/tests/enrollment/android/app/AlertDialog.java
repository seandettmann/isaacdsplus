package android.app;
import java.util.function.*;
public class AlertDialog{ public static class Builder{
 public Builder setTitle(String s){return this;}public Builder setMessage(String s){return this;}public Builder setView(Object o){return this;}
 public Builder setPositiveButton(String s,BiConsumer<Object,Integer> cb){return this;}
 public Builder setNegativeButton(String s,BiConsumer<Object,Integer> cb){return this;}
 public Builder setNeutralButton(String s,BiConsumer<Object,Integer> cb){return this;}
 public Builder setOnCancelListener(Consumer<Object> cb){return this;}
 public AlertDialog create(){return null;}
}}
