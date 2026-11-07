package pl.bkubiak.bkrynek.client.gui;

import aethereal.model.*;
import aethereal.type.*;
import aethereal.ui.LabeledIconButton;
import aethereal.ui.setting.TextFieldSettingElement;
import aethereal.render.*;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.item.ItemStack;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.text.Text;
import pl.bkubiak.bkrynek.client.market.MarketFacade;
import pl.bkubiak.bkrynek.client.market.MarketService;
import pl.bkubiak.bkrynek.client.market.clean.ItemStackExtractor;
import pl.bkubiak.bkrynek.client.mixin.HandledScreenAccessor;
import pl.bkubiak.bkrynek.client.gui.modern.MarketSounds;
import pl.bkubiak.bkrynek.core.config.PriceEntry;
import pl.bkubiak.bkrynek.core.config.ServerEntry;
import pl.bkubiak.bkrynek.market.ProfileCodec;
import java.util.*;

public final class QuickAddScreen extends Screen {
    private static final float WIDTH=340,HEIGHT=356;
    private final Screen parentScreen;
    private final ItemStack stack;
    private final PriceEntry entry;
    private final MarketFacade market;
    private final String profileName;
    private final List<String> lore=new ArrayList<>();
    private final TextFieldSettingElement buy,sell;
    private final LabeledIconButton add,cancel;
    private final ToggleAnimator opening=new ToggleAnimator(150,aethereal.math.Easings.EASE_IN_OUT_CUBIC);
    private float scale=1,x,y;
    private PixelPoint mouse=new PixelPoint(0,0);
    private String error="";
    private boolean submitted;

    public QuickAddScreen(Screen parent,ItemStack source){this(parent,source,MarketService.shared());}
    public QuickAddScreen(Screen parent,ItemStack source,MarketFacade market){
        super(Text.literal("Szybkie dodawanie"));
        if(source==null||source.isEmpty())throw new IllegalArgumentException("Wybierz przedmiot");
        this.parentScreen=parent;this.stack=source.copy();this.market=market;
        profileName=market.profile()==null?null:market.profile().profileName;
        var extracted=ItemStackExtractor.extract(stack);
        entry=ProfileCodec.GSON.fromJson(ProfileCodec.GSON.toJson(extracted),PriceEntry.class);
        entry.requiredCount=extracted.getMinBuyCount();entry.sellCount=extracted.getMinSellCount();
        var component=stack.get(DataComponentTypes.LORE);
        if(component!=null)for(var line:component.lines())if(!ItemStackExtractor.shouldSkipLoreLine(line)&&lore.size()<3)lore.add(ItemStackExtractor.toReadablePlain(line));
        buy=field("Cena kupna",entry.maxPrice);sell=field("Cena sprzedaży",entry.sellPrice);
        add=button("Dodaj do listy","checkmark",this::submit);add.primary=true;
        cancel=button("Anuluj","cross",this::close);opening.state(true);
    }
    private TextFieldSettingElement field(String label,double value){
        var f=new TextFieldSettingElement(Translation.clearText(label),null,Translation.clearText("0.00"),false,32,false,()->Double.toString(value));
        f.fullWidth=true;f.onChange(v->error="");return f;
    }
    private LabeledIconButton button(String label,String icon,Runnable action){var b=new LabeledIconButton(Translation.clearText(label),action,Fonts.INTER_MEDIUM.get(),6,10,8,12);b.systemIcon=icon;return b;}
    private float panelHeight(){return HEIGHT+lore.size()*15;}
    @Override protected void init(){
        if(parentScreen!=null)parentScreen.resize(client,width,height);
        var w=client.getWindow();scale=Math.max(.25f,Math.min(1,Math.min((w.getFramebufferWidth()-24)/WIDTH,(w.getFramebufferHeight()-24)/panelHeight())));
        float availableW=w.getFramebufferWidth()/scale,availableH=w.getFramebufferHeight()/scale;
        x=(availableW-WIDTH)/2;y=(availableH-panelHeight())/2;
        if(parentScreen instanceof HandledScreen<?> handled){
            var a=(HandledScreenAccessor)handled;float ratio=(float)w.getScaleFactor()/scale;
            x=(a.bkrynek$getX()+a.bkrynek$getBackgroundWidth())*ratio+12;
            y=(a.bkrynek$getY()+a.bkrynek$getBackgroundHeight()/2f)*ratio-panelHeight()/2;
            x=Math.clamp(x,12,Math.max(12,availableW-WIDTH-12));y=Math.clamp(y,12,Math.max(12,availableH-panelHeight()-12));
        }
    }
    private String fit(String text,int size,float width){var f=Fonts.INTER_MEDIUM.get();while(text.length()>3&&f.getWidth(text,size)>width)text=text.substring(0,text.length()-4)+"...";return text;}
    @Override public void render(DrawContext ctx,int mx,int my,float delta){
        if(parentScreen!=null&&client.player!=null)parentScreen.render(ctx,-1,-1,delta);
        double mcScale=client.getWindow().getScaleFactor();mouse=new PixelPoint(mx*mcScale,my*mcScale);
        var ui=RynekUiContext.get();var d=ui.begin(ctx,scale,mouse.x(),mouse.y());
        try{
            opening.animate(ui.timing);var c=d.colorStack();c.push();c.alpha(opening.smoothAnimation());
            d.fillRect(0,0,client.getWindow().getFramebufferWidth()/scale,client.getWindow().getFramebufferHeight()/scale,c.computeColor(0,90));
            d.fillRoundedRect(x,y,WIDTH,panelHeight(),12,c.computeColor(0xff080808));
            d.text(Fonts.INTER_SEMIBOLD.get(),"Szybkie dodawanie",17,x+64,y+21,c.computeColor(0xffeeeeee));
            d.text(Fonts.INTER_MEDIUM.get(),fit(MarketDisplayNames.plain(pl.bkubiak.bkrynek.client.market.clean.ItemStackExtractor.toLegacy(stack.getName())),14,WIDTH-88),14,x+64,y+48,c.computeColor(0xffcccccc));
            d.text(Fonts.INTER_MEDIUM.get(),fit("Profil: "+Objects.toString(profileName,"brak"),11,WIDTH-40),11,x+20,y+80,c.computeColor(0xff888888));
            for(int i=0;i<lore.size();i++)d.text(Fonts.INTER_MEDIUM.get(),fit(lore.get(i),11,WIDTH-40),11,x+20,y+101+i*15,c.computeColor(0xff999999));
            drawField(d,buy,x+20,y+112+lore.size()*15);drawField(d,sell,x+20,y+192+lore.size()*15);
            if(!error.isEmpty())d.text(Fonts.INTER_MEDIUM.get(),fit(error,11,WIDTH-40),11,x+20,y+267+lore.size()*15,c.computeColor(0xffeeeeee));
            add.setPosition(x+20,y+304+lore.size()*15);cancel.setPosition(x+235,y+304+lore.size()*15);
            for(var b:List.of(add,cancel)){b.layout(d.layoutContext());b.animation(ui.timing);b.render(d);}c.pop();
        }finally{ui.end();}
        float factor=(float)(scale/mcScale);ctx.getMatrices().pushMatrix();ctx.getMatrices().scale(factor,factor);ctx.getMatrices().translate(x+20,y+26);ctx.getMatrices().scale(2,2);ctx.drawItem(stack,0,0);ctx.getMatrices().popMatrix();
    }
    private void drawField(DrawCtx d,TextFieldSettingElement f,float x,float y){f.setPosition(x,y);f.draw(d,WIDTH-40,1);f.layout(d.layoutContext());f.animation(RynekUiContext.get().timing);}
    private static double price(TextFieldSettingElement field){String value=field.inputField.text().trim().replace(',','.');double result=Double.parseDouble(value);if(!Double.isFinite(result)||result<0)throw new IllegalArgumentException();return result;}
    private void submit(){
        if(submitted)return;
        try{
            if(profileName==null||market.profile()==null||!profileName.equals(market.profile().profileName))throw new IllegalStateException("Najpierw wybierz aktywny profil");
            try{entry.maxPrice=price(buy);entry.sellPrice=price(sell);}catch(Exception e){throw new IllegalArgumentException("Podaj poprawne ceny, minimum 0");}
            entry.buyEnabled=true;entry.sellEnabled=entry.sellPrice>0;
            var candidate=ProfileCodec.GSON.fromJson(ProfileCodec.GSON.toJson(market.profile()),ServerEntry.class);
            candidate.prices.add(entry);market.update(candidate);submitted=true;
            if(parentScreen instanceof BkRynekScreen panel)panel.menu().refreshProfile();
            MarketSounds.tick();close();
        }catch(Exception e){error=Objects.toString(e.getMessage(),"Nie udało się dodać przedmiotu");}
    }
    private boolean event(aethereal.event.InputEvent event){var input=new InputEventContext(event,mouse,scale);boolean used=buy.handleInput(input,false);used|=sell.handleInput(input,used);used|=add.handleInput(input,used);used|=cancel.handleInput(input,used);return used;}
    private void mouse(double x,double y){double s=client.getWindow().getScaleFactor();mouse=new PixelPoint(x*s,y*s);}
    @Override public void mouseMoved(double x,double y){mouse(x,y);event(new CursorMoveInput(mouse));}
    @Override public boolean mouseClicked(net.minecraft.client.gui.Click click,boolean doubled){double x=click.x(),y=click.y();int button=click.button();mouse(x,y);return event(new MouseButtonInput(button,new MouseButtonAction(1),new MouseModifiers(click.modifiers())));}
    @Override public boolean mouseReleased(net.minecraft.client.gui.Click click){double x=click.x(),y=click.y();int button=click.button();mouse(x,y);return event(new MouseButtonInput(button,new MouseButtonAction(0),new MouseModifiers(click.modifiers())));}
    @Override public boolean mouseDragged(net.minecraft.client.gui.Click click,double dx,double dy){double x=click.x(),y=click.y();mouseMoved(x,y);return true;}
    @Override public boolean charTyped(net.minecraft.client.input.CharInput input){boolean handled=false;for(char c:Character.toChars(input.codepoint()))handled|=event(new CharInput(c,input.modifiers()));return handled;}
    @Override public boolean keyPressed(net.minecraft.client.input.KeyInput input){int key=input.key(),scan=input.scancode(),modifiers=input.modifiers();if(key==256){close();return true;}if(key==257){submit();return true;}return event(new KeyInput(key,scan,new KeyInputAction(1),new KeyModifiers(modifiers)));}
    @Override public boolean shouldPause(){return false;}
    @Override public void renderBackground(DrawContext ctx,int x,int y,float delta){}
    @Override public void close(){client.setScreen(parentScreen);}
}
