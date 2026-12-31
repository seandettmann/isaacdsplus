package io.github.isaacrecomp;

/** Geometry in the setup menu's 1280 x 720 coordinate system. */
final class DsSteamPage {
    private static final int[] CHOICE_Y={202,317,433,572,646};
    final String heading;
    final String[] details;
    final DsMenuArt.Loop figure;
    final boolean[] checks;
    final Runnable back;

    DsSteamPage(String title,DsMenuArt.Loop loop,Runnable cancel,boolean[] checked,String... lines){
        heading=title;figure=loop;back=cancel;checks=checked;details=lines;
    }
    int center(int i,int rows){
        if(checks!=null)return CHOICE_Y[i];
        return 470+(i-(rows-1)/2)*78-(rows%2==0?39:0);
    }
    void toggle(int i){
        checks[i]=!checks[i];
        if(i==0 && !checks[0])java.util.Arrays.fill(checks,false);
        if(checks[i])checks[0]=true;
    }
}
