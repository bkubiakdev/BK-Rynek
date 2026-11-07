package pl.bkubiak.bkrynek.client.gui;

import aethereal.render.*;
import aethereal.util.*;
import aethereal.model.*;
import aethereal.net.InputInterceptor;
import aethereal.type.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import org.lwjgl.opengl.GL33;
import java.time.Instant;
import java.util.*;

public final class RynekUiContext {
    public static final org.slf4j.Logger LOGGER=org.slf4j.LoggerFactory.getLogger("BK-Rynek/GUI");
    private static RynekUiContext instance;
    public final DrawEngine engine; private pl.bkubiak.bkrynek.compat.GuiSurface surface; private DrawContext minecraftContext;
    public final InputInterceptor input=new InputInterceptor();
    public final AnimationStack2 animations=new AnimationStack2();

    public final Theme theme;
    private long lastFrame=System.nanoTime();
    public WeightedEngine timing;
    public LayoutScaleContext layout;
    public DrawCtx draw;

    public static RynekUiContext get(){if(instance==null)instance=new RynekUiContext();return instance;}
    private RynekUiContext(){
        engine=new DrawEngine();
        ThemePalette palette=new ThemePalette(ThemePalette.white,ThemePalette.white,ThemePalette.white,ColorValue.fromHex("0c0c0c"),tones(true,false),tones(true,false),tones(false,true),tones(false,false));
        theme=new Theme("bk-black","BK-Rynek","local",ConfigOrigin.values()[0],ThemeMode.DARK,palette,Instant.EPOCH,Instant.EPOCH);

    }
    private static ColorToneScale tones(boolean text,boolean outline){
        Map<Integer,ColorValue> values=new HashMap<>();
        for(int tone:new int[]{0,50,100,200,300,400,500,600,700,800,900,950,1000}){
            int v=text?Math.max(90,255-tone/6):outline?Math.max(24,76-tone/16):Math.max(4,20-tone/75);
            values.put(tone,ColorValue.fromRGBA(v,v,v,255));
        }
        return new ColorToneScale(values);
    }
    public DrawCtx begin(DrawContext minecraft,float scale,double mx,double my){
        return begin(minecraft,scale,mx,my,true);
    }
    public DrawCtx begin(DrawContext minecraft,float scale,double mx,double my,boolean backgroundBlur){
        minecraft.draw();
        long now=System.nanoTime();timing=new WeightedEngine(Math.min(.05f,(now-lastFrame)/1e9f),animations);if(backgroundBlur)lastFrame=now;animations.begin();
        var window=MinecraftClient.getInstance().getWindow();
        layout=new LayoutScaleContext(new ScreenResolution(window.getFramebufferWidth(),window.getFramebufferHeight()),scale);
        minecraftContext=minecraft;surface=pl.bkubiak.bkrynek.compat.GuiSurface.begin();engine.begin();
        draw=new DrawCtx(input,layout.screenResolution(),new MatrixStack(),new PixelPoint(mx,my),engine,engine.colorStack,new PixelPoint(mx,my),theme,layout);
        return draw;
    }
    public void end(){
        engine.end();var id=surface.end();var window=MinecraftClient.getInstance().getWindow();
        minecraftContext.drawTexture(net.minecraft.client.render.RenderLayer::getGuiTexturedOverlay,id,0,0,0,window.getFramebufferHeight(),window.getScaledWidth(),window.getScaledHeight(),window.getFramebufferWidth(),-window.getFramebufferHeight(),window.getFramebufferWidth(),window.getFramebufferHeight());
        minecraftContext.draw();input.interceptKeyboard(false);
    }
    public void clip(float x,float y,float w,float h){engine.beginScissor(layout.toPhysical(x),layout.toPhysical(y),layout.toPhysical(w),layout.toPhysical(h));}
    public void unclip(){engine.endScissor();}
    public static void shutdown(){reload();instance=null;}
    public static void reload(){pl.bkubiak.bkrynek.compat.RenderSystem.reload();pl.bkubiak.bkrynek.system.render.SystemFonts.reload();pl.bkubiak.bkrynek.system.render.SvgShader.reload();}
}
