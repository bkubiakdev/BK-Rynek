package aethereal.ui;
import aethereal.render.ColorStack;
import aethereal.render.DrawCtx;
import aethereal.model.InputEventContext;
import aethereal.model.LayoutScaleContext;
import aethereal.render.MsdfFont;
import aethereal.render.ThemePalette;
import aethereal.render.ToggleAnimator;
import aethereal.model.Translation;
import aethereal.util.WeightedEngine;

public class LabeledIconButton extends AbstractWidget {
    public final MsdfFont font;
    public final float cornerRadius;
    public final float paddingX;
    public final float paddingY;
    public final int iconSize;
    public final Translation label;
    public final ClickableBehavior clickBehavior = new ClickableBehavior();
    public final int textSize = 13;
    public String systemIcon="plus";
    public boolean navigation,selected,primary,segment;
    public boolean iconOnly;
    private final pl.bkubiak.bkrynek.client.gui.cloud.CloudMotion active=new pl.bkubiak.bkrynek.client.gui.cloud.CloudMotion(0,.18f);


    public LabeledIconButton(Translation class254Var, Runnable runnable, MsdfFont class161Var, float f, float f2, float f3, int i) {
        this.label = class254Var;
        this.font = class161Var;
        this.cornerRadius = f;
        this.paddingX = f2;
        this.paddingY = f3;
        this.iconSize = i;
        this.clickBehavior.clickCallback(() -> {
            if (runnable != null) {
                runnable.run();
            }
        });
    }

    @Override
    public void render(DrawCtx class699Var) {
        var c=class699Var.colorStack();
        float hover=active.value();
        int bg=primary?c.interpolate(0xffe6e6e6,0xffffffff,hover):c.interpolate(navigation?0x00000000:0xff131313,0xff252525,hover);
        if(!navigation)class699Var.fillRoundedRect(x(),y(),width(),height(),9,c.computeColor(bg));
        int fg=c.computeColor(primary?0xff111111:selected?0xfff5f5f5:0xffb3b3b3);
        float size=navigation?20:16;
        if(!segment)pl.bkubiak.bkrynek.system.render.UiIcons.draw(class699Var,systemIcon,x()+(iconOnly?(width()-size)/2:14),y()+(height()-size)/2,size,fg);
        if(!iconOnly)class699Var.text(font,label.effective(),navigation?15:13,x()+(segment?12:navigation?46:36),y()+(height()-15)/2,fg);
    }

    @Override
    public boolean handleInput(InputEventContext class688Var, boolean z) {
        return this.clickBehavior.handleInput(class688Var, z);
    }

    @Override
    public void layout(LayoutScaleContext class698Var) {
        setSize(navigation?192:iconOnly||label.effective().isEmpty()?36:font.getWidth(label.effective(),13)+(segment?24:48),navigation?44:36);
        clickBehavior.setDimensions(x(),y(),width(),height());
    }

    @Override
    public void animation(WeightedEngine class141Var) {
        this.clickBehavior.animate(class141Var);
        active.target(selected?1:clickBehavior.hoverAnimation().smoothAnimation()*.82f);
        active.update(class141Var.weight());
    }
}
