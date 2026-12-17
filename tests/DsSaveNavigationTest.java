package io.github.isaacrecomp;

public final class DsSaveNavigationTest {
    private static void check(boolean ok){if(!ok)throw new AssertionError();}
    public static void main(String[] args){
        DsSaveNavigation nav=new DsSaveNavigation();
        for(int rows=1;rows<=4;rows++){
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
        nav.reset(0);
        nav.move(1);
        check(nav.hit(550,530)==-1);
        System.out.println("PASS: save menu focus, touch bounds, cancellation and page changes");
    }
}
