package io.github.isaacrecomp;

/** One presentation. Only the UI thread moves focus. The renderer reports the
 * upper selection and reads ownership to suppress the duplicate arrow. */
final class DsTitleFocus {
    volatile boolean options;
    private volatile boolean note,open;
    private boolean drainStick;
    private final DsMenuAxis axis=new DsMenuAxis();

    boolean lower(){return note || open;}
    boolean note(){return note && !open;}
    void panel(boolean value){open=value;}
    void reset(){options=note=open=drainStick=false;axis.step(0,0);}

    boolean direction(int step){
        if(open)return true;
        if(note){
            if(step<0)note=false;
            return true;
        }
        if(step>0 && options){
            note=true;
            return true;
        }
        return false;
    }

    int step(float hat,float x,float y){
        // SDL activates at 16000/32767. Claim a slow Down before SDL sees it.
        if(hat==0 && Math.abs(x)>Math.abs(y))y=0;
        if(options && !lower() && y>.47f)y=1;
        return axis.step(hat,y);
    }

    // Consume the whole deflection that returned to Options. Otherwise SDL
    // sees the still-held stick as a second Up on the next motion sample.
    boolean motion(int step,boolean neutral){
        if(neutral)drainStick=false;
        if(drainStick)return true;
        boolean wasNote=note();
        boolean taken=direction(step);
        if(wasNote && !note())drainStick=true;
        return taken;
    }
}
