package io.github.isaacrecomp;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import java.io.File;
import java.util.HashMap;
import java.util.Map;
import java.util.BitSet;
/** Read only exact-ID, locally supplied PNG artwork; no remote URLs or background fetch. */
final class DsArtwork {
    static Map<String,Bitmap> load(File root,String[] ids,BitSet saved){
        Map<String,Bitmap> result=new HashMap<>();if(saved==null)return result;
        File dir=new File(root,"ds-achievement-art");
        for(int i=0;i<ids.length;i++){
            String id=ids[i];if(!saved.get(i)||!DsArtworkSpec.validId(id))continue;
            try{
                File path=new File(dir,id+".png");if(!path.isFile()||!path.getCanonicalFile().getParentFile().equals(dir.getCanonicalFile()))continue;
                byte[] bytes=DsProgress.read(path,DsArtworkSpec.MAX_BYTES);if(!DsArtworkSpec.acceptable(bytes))continue;
                BitmapFactory.Options opt=new BitmapFactory.Options();opt.inScaled=false;opt.inPreferredConfig=Bitmap.Config.ARGB_8888;
                int max=Math.max(DsArtworkSpec.u32(bytes,16),DsArtworkSpec.u32(bytes,20));opt.inSampleSize=max>128?4:max>64?2:1;
                Bitmap icon=BitmapFactory.decodeByteArray(bytes,0,bytes.length,opt);
                if(icon!=null&&icon.getWidth()<=DsArtworkSpec.DISPLAY_SIDE&&icon.getHeight()<=DsArtworkSpec.DISPLAY_SIDE)result.put(id,icon);
            }catch(Exception ignored){/* local missing or bad artwork never blocks the viewer */}
        }
        return result;
    }
}
