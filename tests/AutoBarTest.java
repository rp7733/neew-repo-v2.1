package com.dyna.autoscroll;
import java.util.Random;
public class AutoBarTest {
    static final int W=240,H=360,Y=315,L=12,R=228;
    static int[] frame(double p,int fill,int empty,boolean visible,int seed){int[] a=new int[W*H];Random r=new Random(seed);for(int i=0;i<a.length;i++){int v=r.nextInt(140);a[i]=0xff000000|v<<16|((v+35)%150)<<8|((v+71)%150);}
        // Static, high-contrast competing line (should not lock).
        for(int x=L;x<R;x++)a[20*W+x]=x<100?0xffffffff:0xff666666;
        if(visible)for(int y=Y;y<Y+2;y++)for(int x=L;x<R;x++)a[y*W+x]=x<L+(int)((R-L)*p)?fill:empty;
        return a;}
    static double step(AutoBar a,double p,int fill,int empty,boolean visible,int seed){return a.update(frame(p,fill,empty,visible,seed),W,H,0,0,W,H,0,40,90,100);}
    static void check(boolean b,String m){if(!b)throw new AssertionError(m);}
    static void run(int f,int e){AutoBar a=new AutoBar();LoopDetector loop=new LoopDetector();int i=0;double v=0;for(double p:new double[]{.20,.30,.40})v=step(a,p,f,e,true,i++);check(Double.isFinite(v)&&Math.abs(v-.40)<.035,"acquire");check(a.locked.y>=Y&&a.locked.y<=Y+1,"correct row");boolean triggered=false;for(double p:new double[]{.40,.52,.65,.78,.90,.97,.03,.10}){v=step(a,p,f,e,true,i++);triggered|=loop.update(v);}check(triggered,"loop detected");for(int j=0;j<4;j++)v=step(a,0,f,e,false,i++);check(a.locked==null&&!Double.isFinite(v),"hidden bar unlock");}
    public static void main(String[] args){run(0xffffffff,0xff666666);run(0xffff0000,0xff888888);AutoBar a=new AutoBar();for(int i=0;i<8;i++)check(!Double.isFinite(step(a,.45,0xffffffff,0xff666666,true,i)),"static bar rejected");System.out.println("AutoBar tests passed: white/gray, red/gray, loop, hidden bar, static bar");}
}
