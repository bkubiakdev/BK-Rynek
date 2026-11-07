package aethereal.render;
import pl.bkubiak.bkrynek.system.render.SystemFonts;
public final class MsdfFont {
 private final String name;
 public MsdfFont(String name){this.name=name;}
 public String name(){return name;}
 public float getWidth(String text,float size){return SystemFonts.width(name,text,size);}
 public float getHeight(float size){return SystemFonts.atlas(name).getFontMetrics().getValue()*size;}
 public float getHeightWithLineBreaks(String text,int size){return getHeight(size)*text.split("\n",-1).length;}
}
