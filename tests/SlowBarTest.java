package com.dyna.autoscroll;
public class SlowBarTest {
    static final int W=240,H=120;
    static int[] frame(int left,int length,int fill,int thick,boolean transparent){
        int[] a=new int[W*H];java.util.Arrays.fill(a,0xff182b3d);
        for(int y=H-16;y<H-16+thick;y++)for(int x=left;x<left+length;x++)a[y*W+x]=x<left+fill?0xffffffff:transparent?0xff182b3d:0xff777777;
        return a;
    }
    static void run(int left,int length,int thick,int repeats,boolean transparent){
        AutoBar a=new AutoBar();double p=Double.NaN;int initial=Math.max(8,length/4);
        for(int k=0;k<4;k++)for(int j=0;j<repeats;j++)p=a.update(frame(left,length,initial+k,thick,transparent),W,H,0,0,W,H,0,0,0,0);
        if(!Double.isFinite(p)||Math.abs(p-(initial+3.0)/length)>.04)throw new AssertionError("acquire length="+length+" thickness="+thick+" p="+p);
        LoopDetector loop=new LoopDetector();boolean swiped=false;
        for(double f:new double[]{.45,.60,.75,.90,.97,.08,.12}){p=a.update(frame(left,length,(int)(f*length),thick,transparent),W,H,0,0,W,H,0,0,0,0);swiped|=loop.update(p);}
        if(!swiped)throw new AssertionError("loop length="+length+" transparent="+transparent);
        System.out.println("PASS length="+length+" thickness="+thick+" repeated frames="+repeats+" transparent="+transparent);
    }
    public static void main(String[] args){run(12,216,1,18,false);run(80,65,1,10,false);run(12,216,8,3,false);run(5,230,1,15,true);}
}
