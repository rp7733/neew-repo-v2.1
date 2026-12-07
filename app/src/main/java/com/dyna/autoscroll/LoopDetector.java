package com.dyna.autoscroll;

/** Pure Java, independent of Android. Invalid measurements are never treated as zero. */
final class LoopDetector {
    private double prev = -1, peak = 0, riseAnchor = -1;
    private int rises, low;
    void reset() { prev = -1; peak = 0; riseAnchor = -1; rises = low = 0; }
    boolean update(double p) {
        if (!Double.isFinite(p) || p < 0 || p > 1) { reset(); return false; }
        if (peak >= .82 && rises >= 2 && p <= .22) {
            if (++low >= 2) { reset(); return true; }
            return false;
        }
        low = 0;
        if (prev >= 0 && p < prev - .20) reset();
        if (riseAnchor < 0) riseAnchor=p;
        if (p >= riseAnchor + .004) { rises++; riseAnchor=p; }
        peak = Math.max(peak, p); prev = p;
        return false;
    }
    static int distance(int a, int b) {
        return (Math.abs((a>>16&255)-(b>>16&255)) + Math.abs((a>>8&255)-(b>>8&255)) + Math.abs((a&255)-(b&255)))/3;
    }
    static int medianColor(int[] pixels, int start, int end) {
        int n=end-start; int[] r=new int[n],g=new int[n],b=new int[n];
        for(int i=0;i<n;i++){int c=pixels[start+i];r[i]=c>>16&255;g[i]=c>>8&255;b[i]=c&255;}
        java.util.Arrays.sort(r);java.util.Arrays.sort(g);java.util.Arrays.sort(b);
        return 0xff000000 | r[n/2]<<16 | g[n/2]<<8 | b[n/2];
    }
    static double measure(int[] row, int filled, int empty, int tolerance) {
        if(row.length<12 || distance(filled,empty)<10) return Double.NaN;
        // Find the boundary that best explains a filled prefix and an empty suffix.
        int n=row.length; int[] f=new int[n],e=new int[n]; int suffix=0;
        for(int i=0;i<n;i++) {int df=distance(row[i],filled),de=distance(row[i],empty);
            f[i]=(df<=tolerance && df<=de)?1:0; e[i]=(de<=tolerance && de<df)?1:0; suffix+=e[i];}
        int best=suffix,cut=0,score=suffix;
        for(int i=0;i<n;i++){score+=f[i]-e[i];if(score>best){best=score;cut=i+1;}}
        return best>=n*.83 ? (double)cut/n : Double.NaN;
    }
}
