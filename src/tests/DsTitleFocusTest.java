package io.github.isaacrecomp;

public final class DsTitleFocusTest {
    static void check(boolean value){if(!value)throw new AssertionError();}
    public static void main(String[] args){
        DsTitleFocus f=new DsTitleFocus();
        check(!f.direction(1) && !f.lower());
        f.options=true;
        check(!f.direction(-1));
        check(f.direction(1) && f.note());
        f.panel(true);check(!f.note() && f.lower());
        check(f.direction(-1) && f.lower());
        f.panel(false);check(f.note());
        check(f.direction(-1) && !f.lower());
        check(f.step(0,.9f,.7f)==0);
        check(f.step(0,0,.4f)==0);
        int down=f.step(0,0,.48f);
        check(down==1 && f.motion(down,false) && f.note());
        check(f.step(0,0,.98f)==0);
        check(f.motion(f.step(0,0,0),true));
        check(f.motion(f.step(0,0,-1),false) && !f.lower());
        check(f.motion(f.step(0,0,-.8f),false));
        check(!f.motion(f.step(0,0,0),true));
        check(f.motion(f.step(1,0,0),false) && f.note());
        f.reset();
        check(!f.lower() && !f.direction(1));
        f.panel(true);f.panel(false);check(!f.lower());
        System.out.println("PASS: Options, note, panel, stick threshold, neutral, hat and reset");
    }
}
