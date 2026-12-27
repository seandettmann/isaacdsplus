package io.github.isaacrecomp;

/** The native frame token carries -(photo + 1). Match TitleArt.render's fit and rotation. */
final class DsPhotoLayout {
    static final String[][] PAGES={
        {"Save Management","Display and Map","Mods & Extras","Cocoon Integration","Switch Edition"},
        {"Mods","Run History","Custom Challenges","Practice","Save Editor"},
        {"Save Editor","Edits can sync","To Steam","Back","Open Editor"}
    };
    // Tool codes cross JNI. Keep in sync with ds_extras.h.
    static final int SWITCH=2, SAVES=3, DISPLAY=4, COCOON=5, TOOL=10;
    static final class Menu {
        int page, selected=1;
        int first(){return page==2 ? 4 : 1;}
        void moveBy(int step){
            selected=first()-1+move(selected-first()+1,step,PAGES[page].length-first()+1);
        }
        boolean back(){
            if(page==0)return false;
            selected=page==2 ? 5 : 3;
            page--;
            return true;
        }
        int choose(int row){
            if(row<first() || row>PAGES[page].length)return 0;
            if(page==0){
                if(row==1)return SAVES;
                if(row==2)return DISPLAY;
                if(row==4)return COCOON;
                if(row==5)return SWITCH;
                page=1;
                selected=1;
            }else if(page==1){
                if(row<5)return TOOL+row-1;
                page=2;
                selected=4;
            }else if(row==4)back();
            else return TOOL+4;
            return 0;
        }
    }
    // The setup sheet has no X or ampersand. Reserve their drawn widths.
    static int advance(char c){
        return c=='X'?34:c=='&'?41:DsMenuArt.letteringWidth(String.valueOf(c));
    }
    static int width(String text){
        int width=0;
        for(int i=0;i<text.length();i++){
            int n=advance(text.charAt(i));
            if(n<=0)throw new IllegalArgumentException(text);
            width+=n;
        }
        return width;
    }
    // Shape width, height, rotation and eight clockwise points along the foreground photo's ink.
    private static final float[][] FRAMES={
        {243,260,-7, 28,29,125,32,224,34,222,117,222,197,124,193,24,190,22,110},
        {260,255,7, 25,61,111,42,196,20,214,92,232,162,145,183,59,202,40,131},
        {248,260,-5, 70,26,150,51,229,74,210,142,191,207,111,184,31,158,50,91},
        {248,260,5, 32,36,120,39,207,41,206,113,204,186,117,183,28,179,29,107},
        {248,260,-5, 70,26,150,51,229,74,210,142,191,207,111,184,31,158,50,91},
        {248,260,6, 45,43,127,46,212,48,209,117,210,187,125,184,41,181,40,111},
        {260,259,-1, 24,67,106,47,187,28,204,96,220,163,137,183,56,200,39,134},
        {260,259,4, 66,35,149,43,232,57,220,126,215,194,133,183,49,172,57,102},
        // No matching art in the loaded edition.
        {240,240,0, 30,40,120,40,210,40,210,120,210,200,120,200,30,200,30,120}
    };
    final float[] edge=new float[16];
    final float cx,cy,angle,width,height,fit;
    DsPhotoLayout(int index,int w,int h){
        float[] f=FRAMES[index];
        fit=Math.min(w/9610f,h/8370f);
        float scale=fit*(index==0?4960:5510)/f[0];
        double a=Math.toRadians(f[2]);
        for(int i=0;i<16;i+=2){
            float x=(f[i+3]-f[0]/2)*scale,y=(f[i+4]-f[1]/2)*scale;
            edge[i]=w*.5f+(float)(x*Math.cos(a)-y*Math.sin(a));
            edge[i+1]=h*.5f+(float)(y*Math.cos(a)+x*Math.sin(a));
        }
        cx=(edge[0]+edge[4]+edge[8]+edge[12])/4;
        cy=(edge[1]+edge[5]+edge[9]+edge[13])/4;
        angle=(float)Math.toDegrees(Math.atan2(edge[5]-edge[1]+edge[9]-edge[13],edge[4]-edge[0]+edge[8]-edge[12]));
        width=.94f*Math.min(distance(0,4),distance(12,8));
        height=.90f*Math.min(distance(0,12),distance(4,8));
    }
    private float distance(int a,int b){
        return (float)Math.hypot(edge[a]-edge[b],edge[a+1]-edge[b+1]);
    }
    static float fade(float t){
        float v=Math.max(0,Math.min(1,t));
        return v*v*(3-2*v);
    }
    static int move(int selected,int step,int count){
        return 1+Math.floorMod(selected-1+step,count);
    }
}
