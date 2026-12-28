package io.github.isaacrecomp;

/** Shared geometry for drawing and hit testing in the 640 x 558 presentation. */
final class DsSaveNavigation {
    int selected, count;
    boolean paper;
    private int pressed=-1;
    void reset(int rows){
        paper=false;
        selected=0;
        count=rows;
        pressed=-1;
    }
    void move(int step){
        if(count>0)selected=(selected+step+count)%count;
    }
    int center(int i){if(paper)return 364+(2*i-count+1)*Math.min(31,110/count);return 260+(2*i-count+1)*Math.min(42,170/count);}
    int hit(float x,float y){
        if(x<0 || x>=640 || y<0 || y>=558)return -1;
        if(paper){
            if(x<64 || x>578)return -1;
            float localY=y+(x-320)*.0349f;
            for(int i=0;i<count;i++)if(Math.abs(localY-center(i))<Math.min(31,110/count))return i;
            return -1;
        }
        if(y>=495)return x<190?count:x>450 && count>0?selected:-1;
        if(x<266 || x>618)return -1;
        for(int i=0;i<count;i++)
            if(Math.abs(y-center(i))<Math.min(41,170/count))return i;
        return -1;
    }
    void down(float x,float y){pressed=hit(x,y);}
    int up(float x,float y){
        int was=pressed;
        pressed=-1;
        return was==hit(x,y)?was:-1;
    }
}
