package pl.bkubiak.bkrynek.client.gui;

import aethereal.ui.MenuWindow;
import aethereal.model.*;
import aethereal.type.*;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.minecraft.item.ItemStack;
import pl.bkubiak.bkrynek.core.config.PriceEntry;
import pl.bkubiak.bkrynek.client.market.MarketService;
import pl.bkubiak.bkrynek.client.gui.modern.MarketSounds;

public final class BkRynekScreen extends Screen {
    private MenuWindow menu;
    private Screen underlying;
    private final pl.bkubiak.bkrynek.client.market.MarketFacade market;
    private PriceEntry pending;
    private float scale=1;
    private PixelPoint mouse=new PixelPoint(0,0);
    public BkRynekScreen(){this(MarketService.shared());}
    public BkRynekScreen(pl.bkubiak.bkrynek.client.market.MarketFacade market){super(Text.literal("BK-Rynek 3.0.2"));this.market=market;var current=net.minecraft.client.MinecraftClient.getInstance().currentScreen;if(current instanceof net.minecraft.client.gui.screen.ingame.HandledScreen<?>||current instanceof net.minecraft.client.gui.screen.ChatScreen)underlying=current;}
    public static BkRynekScreen editNew(PriceEntry entry){var s=new BkRynekScreen();s.pending=entry;return s;}
    public MenuWindow menu(){return menu;}
    @Override protected void init(){
        if(menu==null){menu=new MenuWindow(market,this::close);if(pending!=null)menu.editNew(pending);MarketSounds.play("open");}
        var w=client.getWindow();scale=Math.min(1.0f,Math.min((w.getFramebufferWidth()-40)/MenuWindow.MENU_WIDTH,(w.getFramebufferHeight()-40)/MenuWindow.MENU_HEIGHT));scale=Math.max(.1f,scale);
        menu.center(new LayoutScaleContext(new aethereal.render.ScreenResolution(w.getFramebufferWidth(),w.getFramebufferHeight()),scale));
    }
    @Override public void render(DrawContext ctx,int mx,int my,float delta){
        if(underlying!=null&&client.player!=null)underlying.render(ctx,mx,my,delta);
        double mcScale=client.getWindow().getScaleFactor();mouse=new PixelPoint(mx*mcScale,my*mcScale);
        var ui=RynekUiContext.get();var draw=ui.begin(ctx,scale,mouse.x(),mouse.y());
        try{menu.render(draw);}finally{ui.end();}
        if(menu.closingFinished()){client.setScreen(underlying);return;}
        float factor=(float)(scale/mcScale);
        ctx.enableScissor((int)Math.floor(menu.itemClipX()*factor),(int)Math.floor(menu.itemClipY()*factor),(int)Math.ceil((menu.itemClipX()+268)*factor),(int)Math.ceil(menu.itemClipBottom()*factor));
        try{for(var icon:menu.itemIcons()){
            Identifier id=icon.material()==null?null:Identifier.tryParse(icon.material().toLowerCase(java.util.Locale.ROOT));
            var item=id==null?net.minecraft.item.Items.PAPER:Registries.ITEM.get(id);if(item==net.minecraft.item.Items.AIR)item=net.minecraft.item.Items.BARRIER;
            ctx.getMatrices().pushMatrix();ctx.getMatrices().scale(factor,factor);ctx.getMatrices().translate(icon.x(),icon.y());ctx.getMatrices().scale(1.75f,1.75f);ctx.drawItem(MarketItemIcons.of(icon.entry()),0,0);ctx.getMatrices().popMatrix();
        }}finally{ctx.disableScissor();}

    }
    private boolean event(aethereal.event.InputEvent event){return menu!=null&&menu.handleInput(new InputEventContext(event,mouse,scale),false);}
    private void mouse(double x,double y){double s=client.getWindow().getScaleFactor();mouse=new PixelPoint(x*s,y*s);}
    @Override public void mouseMoved(double x,double y){mouse(x,y);event(new CursorMoveInput(mouse));}
    @Override public boolean mouseClicked(net.minecraft.client.gui.Click click,boolean doubled){double x=click.x(),y=click.y();int b=click.button();mouse(x,y);return event(new MouseButtonInput(b,new MouseButtonAction(1),new MouseModifiers(click.modifiers())));}
    @Override public boolean mouseReleased(net.minecraft.client.gui.Click click){double x=click.x(),y=click.y();int b=click.button();mouse(x,y);return event(new MouseButtonInput(b,new MouseButtonAction(0),new MouseModifiers(click.modifiers())));}
    @Override public boolean mouseDragged(net.minecraft.client.gui.Click click,double dx,double dy){double x=click.x(),y=click.y();mouseMoved(x,y);return true;}
    @Override public boolean mouseScrolled(double x,double y,double h,double v){mouse(x,y);return event(new ScrollInput(v));}
    @Override public boolean charTyped(net.minecraft.client.input.CharInput input){boolean handled=false;for(char c:Character.toChars(input.codepoint()))handled|=event(new CharInput(c,input.modifiers()));return handled;}
    @Override public boolean keyPressed(net.minecraft.client.input.KeyInput input){int key=input.key(),scan=input.scancode(),modifiers=input.modifiers();if(key==256){if(menu.dismissDialog())return true;close();return true;}return event(new KeyInput(key,scan,new KeyInputAction(1),new KeyModifiers(modifiers)))||super.keyPressed(input);}
    @Override public boolean keyReleased(net.minecraft.client.input.KeyInput input){int key=input.key(),scan=input.scancode(),modifiers=input.modifiers();return event(new KeyInput(key,scan,new KeyInputAction(0),new KeyModifiers(modifiers)));}
    @Override public void removed(){if(menu!=null)menu.flushChanges();}
    @Override public boolean shouldPause(){return false;}
    @Override public void close(){MarketSounds.play("close");if(menu==null)super.close();else menu.closeAnimated();}
    @Override public void renderBackground(DrawContext ctx,int x,int y,float delta){}
}
