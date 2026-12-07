package com.dyna.autoscroll;
import java.util.*;

/** Screen-only detector, with separate measured-track and inferred-track candidates. */
final class AutoBar {
    static final class Bar {
        final int x0,x1,y,fill,empty; final double p,score; final boolean inferred;
        Bar(int a,int b,int y,int f,int e,double p,double score,boolean inferred){x0=a;x1=b;this.y=y;fill=f;empty=e;this.p=p;this.score=score;this.inferred=inferred;}
        int length(){return x1-x0+1;}
    }
    static final class Run { int a,b,c; Run(int a,int b,int c){this.a=a;this.b=b;this.c=c;} }
    static final class Track {
        Bar bar; double first,high; int seen=1,rises,miss;
        Track(Bar b){bar=b;first=high=b.p;}
        void observe(Bar b){double d=b.p-bar.p, px=1.0/b.length();
            if(d < -Math.max(.065,3*px) || d>.65){first=high=b.p;seen=1;rises=0;}
            else {seen++; if(b.p>=high+px*.65){high=b.p;rises++;}}
            bar=b;miss=0;
        }
    }
    final ArrayList<Track> tracks=new ArrayList<>(); Bar locked; int lost, candidateCount; double bestMovement;
    void reset(){tracks.clear();locked=null;lost=0;candidateCount=0;bestMovement=0;}
    static int lum(int c){return ((c>>16&255)*3+(c>>8&255)*6+(c&255))/10;}
    static int sat(int c){int r=c>>16&255,g=c>>8&255,b=c&255;return Math.max(r,Math.max(g,b))-Math.min(r,Math.min(g,b));}
    static boolean match(Bar a,Bar b,int w){int dx=Math.max(2,Math.min(8,Math.min(a.length(),b.length())/16));return a.inferred==b.inferred&&Math.abs(a.y-b.y)<=3&&Math.abs(a.x0-b.x0)<=dx&&Math.abs(a.x1-b.x1)<=dx&&LoopDetector.distance(a.fill,b.fill)<=40;}
    static boolean overlay(int y,int x0,int x1,int ol,int ot,int or,int ob){return y>=ot&&y<ob&&x0<or&&x1>=ol;}
    static boolean contrast(int[] pix,int w,int x,int y,int t,int b,int c,int dist,int direction){int yy=y+direction*dist;return yy>=t&&yy<b&&LoopDetector.distance(pix[yy*w+x],c)>12;}
    static int edges(int[] pix,int w,int a,int z,int y,int t,int b,int c){int x=(a+z-1)/2;int flags=0;for(int d:new int[]{1,3,6,12}){if(contrast(pix,w,x,y,t,b,c,d,-1))flags|=1;if(contrast(pix,w,x,y,t,b,c,d,1))flags|=2;}return flags;}
    static void offer(PriorityQueue<Bar> q,Bar v){if(q.size()<650)q.add(v);else if(v.score>q.peek().score){q.poll();q.add(v);}}
    static ArrayList<Bar> scan(int[] pix,int w,int h,int l,int t,int r,int b,int ol,int ot,int or,int ob){
        PriorityQueue<Bar> found=new PriorityQueue<>(Comparator.comparingDouble(v->v.score));int width=r-l,min=Math.max(12,width/25);
        for(int y=t;y<b;y++){
            ArrayList<Run> runs=new ArrayList<>();int x=l;
            while(x<r){int a=x,c=pix[y*w+x];x++;while(x<r&&LoopDetector.distance(c,pix[y*w+x])<=20)x++;runs.add(new Run(a,x,c));}
            double edge=Math.max((double)(y-t)/(b-t),1-(double)(y-t)/(b-t));
            for(int i=0;i<runs.size();i++){
                Run f=runs.get(i);int fl=f.b-f.a;if(fl<2)continue;
                int fEdge=edges(pix,w,f.a,f.b,y,t,b,f.c);if(fEdge==0)continue;
                for(int j=i+1;j<Math.min(i+4,runs.size());j++){
                    Run e=runs.get(j);if(e.a-f.b>Math.max(2,width/90))break;
                    int len=e.b-f.a;if(e.b-e.a<2||len<min)continue;
                    if(LoopDetector.distance(f.c,e.c)<13)continue;
                    int eEdge=edges(pix,w,e.a,e.b,y,t,b,e.c);if((fEdge&eEdge)==0)continue;
                    if(overlay(y,f.a,e.b-1,ol,ot,or,ob))continue;
                    double p=(double)fl/len;if(p<=0||p>=1)continue;
                    double score=1.1+Math.sqrt((double)len/width)*1.4+edge*.65+(fEdge==3&&eEdge==3?.3:0)-.11*(e.a-f.b);
                    if(lum(f.c)>lum(e.c)+8||sat(f.c)>sat(e.c)+15)score+=.2;
                    offer(found,new Bar(f.a,e.b-1,y,f.c,e.c,p,score,false));
                }
                // A transparent empty track has no visible right boundary. Only consider
                // an edge-anchored, thin, contrasting fill, with an inferred symmetric end.
                int margin=f.a-l,end=r-margin,len=end-f.a;
                if(edge>=.68&&margin<=width*.18&&fl>=Math.max(5,width/65)&&fl<len-2&&fEdge==3&&len>=min&&
                    (lum(f.c)>=150||sat(f.c)>=95)&&!overlay(y,f.a,end-1,ol,ot,or,ob)){
                    double score=.75+edge*.6+Math.sqrt((double)fl/width)*.65;
                    offer(found,new Bar(f.a,end-1,y,f.c,0,(double)fl/len,score,true));
                }
            }
        }
        ArrayList<Bar> ordered=new ArrayList<>(found);ordered.sort((a,c)->Double.compare(c.score,a.score));ArrayList<Bar> unique=new ArrayList<>();
        // Keep some space for short and transparent candidates rather than only full-width bars.
        int shortN=0,longN=0,inferredN=0;
        for(Bar c:ordered){boolean sh=c.length()<width*.35;if(c.inferred?inferredN>=55:sh?shortN>=75:longN>=100)continue;boolean duplicate=false;for(Bar u:unique)if(match(c,u,w)){duplicate=true;break;}if(!duplicate){unique.add(c);if(c.inferred)inferredN++;else if(sh)shortN++;else longN++;}}
        return unique;
    }
    double measure(int[] pix,int w,int h,Bar a){
        if(a.x0<0||a.x1>=w||a.y<0||a.y>=h)return Double.NaN;
        int n=a.length();
        if(a.inferred){
            int f=0,gap=0;for(int x=a.x0;x<=a.x1;x++){if(LoopDetector.distance(pix[a.y*w+x],a.fill)<=26){f=x-a.x0+1;gap=0;}else if(++gap>=2)break;}
            // No visible fill is indistinguishable from a hidden line: do not report zero.
            if(f<2||edges(pix,w,a.x0,a.x0+f,a.y,0,h,a.fill)!=3)return Double.NaN;
            return (double)f/n;
        }
        return LoopDetector.measure(Arrays.copyOfRange(pix,a.y*w+a.x0,a.y*w+a.x1+1),a.fill,a.empty,27);
    }
    double update(int[] pix,int w,int h,int l,int t,int r,int b,int ol,int ot,int or,int ob){
        if(locked!=null){if(overlay(locked.y,locked.x0,locked.x1,ol,ot,or,ob)){reset();return Double.NaN;}
            double p=measure(pix,w,h,locked);if(Double.isFinite(p)){lost=0;return p;}if(++lost<4)return Double.NaN;reset();}
        ArrayList<Bar> candidates=scan(pix,w,h,l,t,r,b,ol,ot,or,ob);candidateCount=candidates.size();bestMovement=0;
        for(Track a:tracks)a.miss++;
        for(Bar c:candidates){Track best=null;for(Track a:tracks)if(a.miss>0&&match(a.bar,c,w)){if(best==null||Math.abs(a.bar.y-c.y)<Math.abs(best.bar.y-c.y))best=a;}
            if(best==null){tracks.add(new Track(c));continue;}best.observe(c);}
        tracks.removeIf(a->a.miss>5);
        Track best=null;double bestScore=-1;
        for(Track a:tracks)if(a.miss==0){double moved=(a.high-a.first)*a.bar.length();bestMovement=Math.max(bestMovement,moved);
            // Count cumulative pixel movement, not per-frame percentage. Stationary samples
            // do not expire a visible candidate, so multi-minute clips remain eligible.
            if(a.seen>=3&&a.rises>=2&&moved>=1.8){double s=a.bar.score+Math.min(.8,moved/8);if(s>bestScore){bestScore=s;best=a;}}}
        if(best!=null){locked=best.bar;tracks.clear();return measure(pix,w,h,locked);}
        return Double.NaN;
    }
}
