package aethereal.util;
public final class MathUtil {
 public static int clamp(int v,int lo,int hi){return Math.max(lo,Math.min(hi,v));}
 public static float clamp(float v,float lo,float hi){return Math.max(lo,Math.min(hi,v));}
 public static double clamp(double v,double lo,double hi){return Math.max(lo,Math.min(hi,v));}
 public static int interpolate(int a,int b,float t){return Math.round(a+(b-a)*t);}
 public static float rad(float v){return (float)Math.toRadians(v);}
 public static float fastPow(float v,float p){return (float)Math.pow(v,p);}
}
