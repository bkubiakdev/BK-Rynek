package pl.bkubiak.bkrynek.system.util;
public final class MathUtil {
 public static int getIntByFloatInt2(float alpha,int color) {return (color & 0xffffff) | Math.round((color>>>24)*Math.clamp(alpha,0,1))<<24;}
}
