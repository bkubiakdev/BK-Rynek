package aethereal.ui;

import aethereal.model.*;
import aethereal.render.*;
import aethereal.util.WeightedEngine;

public final class ConfigCard extends AbstractWidget {
    public final ClickableBehavior clickable=new ClickableBehavior();
    private final ToggleAnimator select=new ToggleAnimator(150,aethereal.math.Easings.EASE_IN_OUT_CUBIC);
    public String name,description;
    public boolean selected,showFolder=true;
    public ConfigCard(String name,String description,Runnable action){this.name=name;this.description=description;clickable.clickCallback(action);}
    public void layout(LayoutScaleContext l){clickable.setDimensions(x(),y(),width(),height());}
    public void animation(WeightedEngine e){select.state(selected);select.animate(e);clickable.animate(e);}
    public boolean handleInput(InputEventContext e,boolean blocked){return clickable.handleInput(e,blocked);}
    public void render(DrawCtx d){
        var c=d.colorStack();float t=Math.max(select.smoothAnimation(),clickable.hoverAnimation().smoothAnimation()*.5f);
        d.fillRoundedRect(x(),y(),width(),height(),11,c.computeColor(c.interpolate(0xff0c0c0c,0xff202020,t)));
        if(selected)d.fillRoundedRect(x()+1,y()+18,3,height()-36,1.5f,c.computeColor(0xffeeeeee));
        d.fillRoundedRect(x()+12,y()+14,36,36,9,c.computeColor(0xff101010,255));
        if(showFolder)pl.bkubiak.bkrynek.system.render.UiIcons.draw(d,"folder_fill",x()+22,y()+24,16,c.computeColor(0xffdddddd,255));
        d.text(Fonts.INTER_MEDIUM.get(),fit(description,width()-76,10),10,x()+60,y()+15,c.computeColor(0xff999999,255));
        d.text(Fonts.INTER_SEMIBOLD.get(),fit(name,width()-76,13),13,x()+60,y()+32,c.computeColor(0xffeeeeee,255));
    }
    private String fit(String text,float width,int size){while(text.length()>3&&Fonts.INTER_MEDIUM.get().getWidth(text,size)>width)text=text.substring(0,Math.max(0,text.length()-4))+"...";return text;}
}
