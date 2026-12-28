package io.github.isaacrecomp;

public final class DsSaveNavigationTest {
    private static void check(boolean ok){if(!ok)throw new AssertionError();}
    public static void main(String[] args){
        DsSaveNavigation nav=new DsSaveNavigation();
        for(int rows=1;rows<=5;rows++){
            nav.reset(rows);
            nav.move(-1);
            check(nav.selected==rows-1);
            nav.move(1);
            check(nav.selected==0);
            for(int i=0;i<rows;i++){
                int y=nav.center(i);
                nav.down(300,y);
                check(nav.up(550,y)==i);
                nav.down(300,y);
                check(nav.up(100,y)==-1);
                check(nav.hit(550,530)==nav.selected);
                nav.move(1);
            }
            check(nav.hit(70,530)==rows);
            check(nav.hit(200,100)==-1);
            nav.down(450,nav.center(0));
            nav.reset(2);
            check(nav.up(450,nav.center(0))==-1);
            nav.down(450,nav.center(0));
            check(nav.up(450,nav.center(1))==-1);
        }
        for(int n=1;n<=5;n++){
            nav.reset(n);nav.paper=true;
            for(int i=0;i<n;i++){
                int y=nav.center(i);
                check(y>240 && y<472);
                for(int x:new int[]{110,320,530})
                    check(nav.hit(x,y-(x-320)*.0349f)==i);
                nav.down(330,y);check(nav.up(40,y)==-1);
            }
            check(nav.hit(200,200)==-1);
        }
        nav.reset(0);
        nav.move(1);
        check(nav.hit(550,530)==-1);
        System.out.println("PASS: save menu focus, touch bounds, cancellation and page changes");
    }
}
