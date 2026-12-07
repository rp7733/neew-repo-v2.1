package com.dyna.autoscroll;
import java.util.*;

/** Screen-only detector. Coordinates are in the supplied downsampled image. */
final class AutoBar {
    static final class Bar {
        final int x0,x1,y,fill,empty; final double p,score;
        Bar(int a,int b,int y,int f,int e,double p,double score){x0=a;x1=b;this.y=y;fill=f;empty=e;this.p=p;this.score=score;}
    }
    static final class Run { int a,b,c; Run(int a,int b,int c){this.a=a;this.b=b;this.c=c;} }
    static final class Track { Bar bar; double first; int seen,rises,miss; Track(Bar b){bar=b;first=b.p;seen=1;} }
    final ArrayList<Track> tracks=new ArrayList<>(); Bar locked; int lost;
    void reset(){tracks.clear();locked=null;lost=0;}
    static int lum(int c){return ((c>>16&255)*3+(c>>8&255)*6+(c&255))/10;}
    static int sat(int c){int r=c>>16&255,g=c>>8&255,b=c&255;return Math.max(r,Math.max(g,b))-Math.min(r,Math.min(g,b));}
    static boolean match(Bar a,Bar b,int w){int dx=Math.max(4,w/35);return Math.abs(a.y-b.y)<=3&&Math.abs(a.x0-b.x0)<=dx&&Math.abs(a.x1-b.x1)<=dx&&LoopDetector.distance(a.fill,b.fill)<=38;}
    static ArrayList<Bar> scan(int[] pix,int w,int h,int l,int t,int r,int b,int ol,int ot,int or,int ob){
        ArrayList<Bar> found=new ArrayList<>(); int width=r-l,min=Math.max(25,(int)(width*.34));
        for(int y=t;y<b;y++){
            ArrayList<Run> runs=new ArrayList<>();int x=l;
            while(x<r){int a=x,c=pix[y*w+x];x++;while(x<r&&LoopDetector.distance(c,pix[y*w+x])<=19)x++;runs.add(new Run(a,x,c));}
            for(int i=0;i<runs.size()-1;i++){
                Run f=runs.get(i); if(f.b-f.a<3)continue;
                for(int j=i+1;j<Math.min(i+5,runs.size());j++){
                    Run e=runs.get(j);if(e.a-f.b>Math.max(3,width/45))break;
                    if(e.b-e.a<3||e.b-f.a<min)continue;
                    if(LoopDetector.distance(f.c,e.c)<17 || (lum(f.c)<lum(e.c)+12&&sat(f.c)<sat(e.c)+25))continue;
                    if(y>=ot&&y<ob&&f.a<or&&e.b>ol)continue;
                    double p=(double)(f.b-f.a)/(e.b-f.a);if(p<.035||p>.965)continue;
                    // Reject large flat rectangles: a line normally differs from rows above/below.
                    int midF=(f.a+f.b)/2,midE=(e.a+e.b)/2;
                    int yy1=Math.max(t,y-3),yy2=Math.min(b-1,y+3);
                    boolean above=LoopDetector.distance(pix[yy1*w+midF],f.c)>16||LoopDetector.distance(pix[yy1*w+midE],e.c)>16;
                    boolean below=LoopDetector.distance(pix[yy2*w+midF],f.c)>16||LoopDetector.distance(pix[yy2*w+midE],e.c)>16;
                    if(!above&&!below)continue;
                    double edge=Math.max((double)(y-t)/(b-t),1-(double)(y-t)/(b-t));
                    double score=2.0*(e.b-f.a)/width+edge*.35+(above&&below?.3:0)-.06*(e.a-f.b);
                    found.add(new Bar(f.a,e.b-1,y,f.c,e.c,p,score));
                }
            }
        }
        found.sort((a,c)->Double.compare(c.score,a.score));ArrayList<Bar> unique=new ArrayList<>();
        for(Bar c:found){boolean duplicate=false;for(Bar u:unique)if(match(c,u,w)){duplicate=true;break;}if(!duplicate)unique.add(c);if(unique.size()>=65)break;}
        return unique;
    }
    double measure(int[] pix,int w,int h,Bar a){
        if(a.x0<0||a.x1>=w||a.y<0||a.y>=h)return Double.NaN;
        int[] row=Arrays.copyOfRange(pix,a.y*w+a.x0,a.y*w+a.x1+1);
        return LoopDetector.measure(row,a.fill,a.empty,30);
    }
    double update(int[] pix,int w,int h,int l,int t,int r,int b,int ol,int ot,int or,int ob){
        if(locked!=null){
            if(locked.y>=ot&&locked.y<ob&&locked.x0<or&&locked.x1>=ol){reset();return Double.NaN;}
            double p=measure(pix,w,h,locked);
            if(Double.isFinite(p)){lost=0;return p;}
            if(++lost<4)return Double.NaN;
            reset();
        }
        ArrayList<Bar> candidates=scan(pix,w,h,l,t,r,b,ol,ot,or,ob);
        for(Track a:tracks)a.miss++;
        for(Bar c:candidates){Track best=null;for(Track a:tracks)if(a.miss>0&&match(a.bar,c,w)){if(best==null||Math.abs(a.bar.y-c.y)<Math.abs(best.bar.y-c.y))best=a;}
            if(best==null){tracks.add(new Track(c));continue;}
            double delta=c.p-best.bar.p;
            if(delta<-.06||delta>.42){best.first=c.p;best.rises=0;best.seen=1;}
            else{best.seen++;if(delta>.003)best.rises++;}
            best.bar=c;best.miss=0;
        }
        tracks.removeIf(a->a.miss>2);
        Track best=null;double bestScore=-1;
        for(Track a:tracks)if(a.miss==0&&a.seen>=3&&a.rises>=2&&a.bar.p-a.first>=.012){double s=a.bar.score+Math.min(.4,a.bar.p-a.first);if(s>bestScore){bestScore=s;best=a;}}
        if(best!=null){locked=best.bar;tracks.clear();return measure(pix,w,h,locked);}
        return Double.NaN;
    }
}
