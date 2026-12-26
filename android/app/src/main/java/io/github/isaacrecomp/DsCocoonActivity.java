package io.github.isaacrecomp;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Toast;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;

/** Private, user-initiated export. Only the system picker grants a destination. */
public final class DsCocoonActivity extends Activity {
    private static final int CREATE=1;
    private boolean picking,writing;

    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        picking=state!=null && state.getBoolean("picking");
        if(!picking)prompt();
    }

    private void prompt(){
        new AlertDialog.Builder(this).setTitle("Cocoon integration")
                .setMessage("Save the ZIP for The Binding of Isaac (2011) to Downloads.\n\n"
                        + "In Files, open the ZIP. Long-press a file inside it. Choose ⋮ → Select all, then ⋮ → Extract to or Copy to → Downloads.\n\n"
                        + "Open the extracted README.txt to set up Isaac DS+. Add the game to Home and scrape it before choosing artwork.")
                .setPositiveButton("Export ZIP",(dialog,which)->{
                    picking=true;
                    try{
                        startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT)
                                .addCategory(Intent.CATEGORY_OPENABLE).setType("application/zip")
                                .putExtra(Intent.EXTRA_TITLE,"Isaac-DS-Plus-Cocoon.zip"),CREATE);
                    }catch(RuntimeException unavailable){
                        picking=false;
                        done("No document picker available.");
                    }
                })
                .setNegativeButton("Back",(d,w)->finish())
                .setOnCancelListener(d->finish()).show();
    }

    @Override protected void onSaveInstanceState(Bundle state){
        super.onSaveInstanceState(state);
        state.putBoolean("picking",picking);
    }

    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request!=CREATE || !picking)return;
        picking=false;
        if(result!=RESULT_OK){finish();return;}
        Uri uri=data==null?null:data.getData();
        if(uri==null || !"content".equals(uri.getScheme())){
            done("Choose a document provider to save the ZIP.");return;
        }
        writing=true;
        new Thread(()->{
            try{
                ByteArrayOutputStream buffer=new ByteArrayOutputStream();
                DsCocoonPackage.write(buffer,name->DsCocoonPackage.ICON.equals(name)
                        ?getResources().openRawResource(R.drawable.ds_isaac_oled)
                        :getAssets().open("cocoon/"+name));
                try(OutputStream out=getContentResolver().openOutputStream(uri,"wt")){
                    if(out==null)throw new IOException();
                    buffer.writeTo(out);
                }
                runOnUiThread(()->done("Cocoon ZIP exported. Extract it and open README.txt."));
            }catch(IOException|RuntimeException e){
                runOnUiThread(()->done("Export failed. Ignore any incomplete ZIP and retry."));
            }
        },"Cocoon export").start();
    }

    @Override public void onBackPressed(){if(!writing)super.onBackPressed();}

    private void done(String message){
        if(isDestroyed() || isFinishing())return;
        Toast.makeText(this,message,Toast.LENGTH_LONG).show();
        finish();
    }
}
