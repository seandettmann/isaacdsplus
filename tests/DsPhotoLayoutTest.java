package io.github.isaacrecomp;

import java.awt.geom.Path2D;
import java.io.File;
import javax.imageio.ImageIO;

public final class DsPhotoLayoutTest {
    private static void check(boolean ok,String what){
        if(!ok)throw new AssertionError(what);
    }
    public static void main(String[] args)throws Exception{
        for(int h:new int[]{240,557,960,1080}){
            int w=h==1080?1240:640;
            for(int photo=0;photo<=8;photo++){
                DsPhotoLayout p=new DsPhotoLayout(photo,w,h);
                Path2D.Float outline=new Path2D.Float();
                outline.moveTo(p.edge[0],p.edge[1]);
                for(int i=2;i<16;i+=2)outline.lineTo(p.edge[i],p.edge[i+1]);
                outline.closePath();
                check(outline.getBounds2D().getMinX()>0 && outline.getBounds2D().getMaxX()<w
                        && outline.getBounds2D().getMinY()>0 && outline.getBounds2D().getMaxY()<h,"off display");
                double angle=Math.toRadians(p.angle);
                for(int count:new int[]{4,5}){
                    check(DsPhotoLayout.move(1,-1,count)==count && DsPhotoLayout.move(count,1,count)==1,"wrap");
                    for(int i=0;i<count;i++)for(double side:new double[]{-.5,0,.5}){
                        double x=side*p.width,y=((i+.5)/count-.5)*p.height;
                        check(outline.contains(p.cx+x*Math.cos(angle)-y*Math.sin(angle),
                                p.cy+x*Math.sin(angle)+y*Math.cos(angle)),"target "+photo+" row "+i);
                    }
                }
            }
        }
        for(int ms=0;ms<=500;ms++){
            float t=ms/500f;
            float paper=DsPhotoLayout.fade(2*t),words=DsPhotoLayout.fade(2*t-1);
            check((ms<250?words==0:paper==1) && (ms!=500 || words==1),"sequential fade");
        }
        var sheet=args.length==0?null:ImageIO.read(new File(args[0]));
        var menu=new DsPhotoLayout.Menu();
        check(menu.choose(1)==DsPhotoLayout.SAVES && menu.choose(2)==DsPhotoLayout.DISPLAY
                && menu.choose(4)==DsPhotoLayout.COCOON && menu.choose(5)==2,"root actions");
        check(menu.choose(3)==0 && menu.page==1 && menu.selected==1,"open extras");
        for(int row=1;row<5;row++)check(menu.choose(row)==9+row,"tool "+row);
        check(menu.choose(5)==0 && menu.page==2 && menu.selected==4,"warn before editing");
        for(int i=1;i<=3;i++)check(menu.choose(i)==0 && menu.page==2,"warning text");
        menu.moveBy(-1);
        check(menu.selected==5 && menu.choose(menu.selected)==14,"explicit open");
        menu.moveBy(1);
        check(menu.selected==4 && menu.choose(4)==0 && menu.page==1 && menu.selected==5,"cancel");
        check(menu.choose(5)==0 && menu.selected==4 && menu.back() && menu.selected==5,"B cancels");
        check(menu.back() && menu.page==0 && menu.selected==3 && !menu.back(),"parent focus");
        var labels=new java.util.ArrayList<String>(java.util.List.of("Back","More"));
        for(String[] page:DsPhotoLayout.PAGES)java.util.Collections.addAll(labels,page);
        for(String label:labels){
            String text=label.toUpperCase(java.util.Locale.ROOT);
            check(DsPhotoLayout.width(text)>0,label);
            String word=text.replace("&","").replace("X","");
            int width=DsMenuArt.letteringWidth(word);
            check(width>0,word);
            int[] letters={0};
            check(DsMenuArt.lettering((sx,sy,sw,sh,x,y,w,h)->{
                check(x>=0 && x+w<=450 && y>=0 && y+h<=100,word+" clipped");
                if(sheet!=null){
                    int pixels=0;
                    for(int a=sx;a<sx+sw;a++)for(int b=sy;b<sy+sh;b++)
                        if((sheet.getRGB(a,b)>>>24)>128)pixels++;
                    check(pixels>80,word+" empty glyph");
                }
                letters[0]++;
            },word,225,50,Math.min(word.equals("BACK")?1.53f:.96f,448f/width),true),word);
            check(letters[0]==word.replace(" ","").length(),word+" missing glyph");
        }
        System.out.println("Welcome photo geometry, targets, wrap, fades and lettering passed");
    }
}
