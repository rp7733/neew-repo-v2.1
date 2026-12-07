package com.dyna.autoscroll;
public class LoopDetectorTest {
 static void check(boolean b,String s){if(!b)throw new AssertionError(s);}
 static void sequence(LoopDetector d,double[] a,int expected){d.reset();int n=0;for(double p:a)if(d.update(p))n++;check(n==expected,"expected "+expected+", got "+n);}
 public static void main(String[] args){LoopDetector d=new LoopDetector();
 sequence(d,new double[]{.12,.35,.61,.86,.97,.03,.07},1);
 sequence(d,new double[]{.12,.32,.52,.76,.90,.99},0);
 sequence(d,new double[]{.10,.32,.60,.86,Double.NaN,.02,.04},0);
 sequence(d,new double[]{.10,.32,.60,.86,.04,.94,.95},0);
 sequence(d,new double[]{.10,.32,.60,.86,.01,.10,.3,.55,.85,.01,.08},2);
 sequence(d,new double[]{.96,.03,.06},0);
 int f=0xffdddddd,e=0xff333333;int[] row=new int[100];
 for(int i=0;i<100;i++)row[i]=i<62?f:e;
 check(Math.abs(LoopDetector.measure(row,f,e,25)-.62)<.001,"62% bar");
 java.util.Arrays.fill(row,e);check(LoopDetector.measure(row,f,e,25)==0,"empty bar");
 java.util.Arrays.fill(row,f);check(LoopDetector.measure(row,f,e,25)==1,"full bar");
 java.util.Arrays.fill(row,0xff00ff00);check(Double.isNaN(LoopDetector.measure(row,f,e,25)),"hidden bar invalid");
 System.out.println("10 detector tests passed");
 }
}
