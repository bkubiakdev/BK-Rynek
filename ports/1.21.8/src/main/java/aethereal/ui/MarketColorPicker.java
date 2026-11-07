package aethereal.ui;

import aethereal.model.*;
import aethereal.render.*;
import aethereal.ui.setting.TextFieldSettingElement;
import pl.bkubiak.bkrynek.system.render.ShapeShader;
import org.joml.Matrix4f;
import java.awt.Color;

public final class MarketColorPicker {
    public final TextFieldSettingElement hex;
    private float hue,saturation,brightness,x,y;
    private int alpha,drag;
    private boolean valid=true;
    public MarketColorPicker(String initial) {
        int argb=parse(initial); alpha=argb>>>24;
        setRgb(argb);
        hex=new TextFieldSettingElement(Translation.clearText("Kolor HEX"),null,Translation.clearText("#RRGGBB"),false,7,false,()->rgbHex());
        hex.fullWidth=true;
        hex.onChange(value->{try{if(!value.matches("#[0-9a-fA-F]{6}"))throw new IllegalArgumentException();setRgb(parse(value));valid=true;}catch(Exception e){valid=false;}});
    }
    private static int parse(String value){String v=value.replace("#","");return (int)Long.parseLong(v,16)|(v.length()==6?0xff000000:0);}
    private void setRgb(int value){float[] hsv=Color.RGBtoHSB(value>>16&255,value>>8&255,value&255,null);hue=hsv[0];saturation=hsv[1];brightness=hsv[2];}
    private int rgb(){return Color.HSBtoRGB(hue,saturation,brightness);}
    private String rgbHex(){return String.format(java.util.Locale.ROOT,"#%06X",rgb()&0xffffff);}
    public String value(){if(!valid)throw new IllegalArgumentException("Wpisz kolor w formacie #RRGGBB");return String.format(java.util.Locale.ROOT,"#%08X",alpha<<24|rgb()&0xffffff);}
    public void draw(DrawCtx d,float x,float y){
        this.x=x;this.y=y;float scale=d.layoutContext().scaleFactor();var m=new Matrix4f();float a=d.colorStack().alphaMultiplier();
        ShapeShader.onFloatMatrix4fFloatFloatFloatFloatFloatInt(a,m,160*scale,7*scale,x*scale,372*scale,y*scale,Color.HSBtoRGB(hue,1,1));
        ShapeShader.onFloatFloatMatrix4fFloatFloatFloatFloat(16*scale,(y+188)*scale,m,6*scale,x*scale,372*scale,a);
        d.circle(x+saturation*372,y+(1-brightness)*160,6,d.colorStack().computeColor(0xff111111));
        d.circle(x+saturation*372,y+(1-brightness)*160,4,d.colorStack().computeColor(0xffffffff));
        d.fillOutlinedRoundedRect(x+hue*372-3,y+185,6,22,3,1,d.colorStack().computeColor(0xffffffff),d.colorStack().computeColor(0xff111111));
        d.text(Fonts.INTER_MEDIUM.get(),"Barwa",13,x,y+168,d.colorStack().computeColor(0xffbbbbbb));
        hex.setPosition(x,y+222);hex.draw(d,300,1);hex.layout(d.layoutContext());hex.animation(pl.bkubiak.bkrynek.client.gui.RynekUiContext.get().timing);
        d.fillRoundedRect(x+320,y+252,52,36,6,d.colorStack().computeColor(rgb()));
        if(!valid)d.text(Fonts.INTER_MEDIUM.get(),"Wpisz # i 6 cyfr szesnastkowych",12,x,y+295,d.colorStack().computeColor(0xffdddddd));
    }
    public boolean handleInput(InputEventContext e){
        float mx=e.logicalMousePosition().x(),my=e.logicalMousePosition().y();
        if(e.inputEvent() instanceof MouseButtonInput mouse&&mouse.button()==0){
            if(mouse.action().release()){boolean consumed=drag!=0;drag=0;return consumed;}
            if(mouse.action().press()){
                if(e.inArea(x,y,372,160))drag=1;else if(e.inArea(x,y+182,372,28))drag=2;
                if(drag!=0){hex.inputField.focused(false);update(mx,my);return true;}
            }
        }
        if(e.inputEvent() instanceof CursorMoveInput&&drag!=0){update(mx,my);return true;}
        return hex.handleInput(e,false);
    }
    private void update(float mx,float my){
        if(drag==1){saturation=Math.clamp((mx-x)/372,0,1);brightness=1-Math.clamp((my-y)/160,0,1);}else hue=Math.clamp((mx-x)/372,0,1);
        valid=true;hex.inputField.clearText();hex.inputField.append(rgbHex());hex.inputField.cursorIndex=7;valid=true;
    }
}
