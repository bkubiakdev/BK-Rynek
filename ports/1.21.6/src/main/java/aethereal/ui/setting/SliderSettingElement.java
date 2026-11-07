package aethereal.ui.setting;
import aethereal.render.AnimatedFloat;
import aethereal.render.ColorStack;
import aethereal.model.CursorMoveInput;
import aethereal.render.DrawCtx;
import aethereal.math.Easings;
import aethereal.event.EventCallback;
import pl.bkubiak.bkrynek.client.gui.RynekUiContext;
import aethereal.render.Fonts;
import aethereal.render.HighlightAnimation;
import aethereal.event.InputEvent;
import aethereal.model.InputEventContext;
import aethereal.event.LanguageChangeEvent;
import aethereal.model.LayoutScaleContext;
import aethereal.util.MathUtil;
import aethereal.ui.ModuleFrame;
import aethereal.type.MouseButtonAction;
import aethereal.model.MouseButtonInput;
import aethereal.render.MsdfFont;
import aethereal.type.SettingUnit;
import aethereal.util.StringUtil;
import aethereal.render.ThemePalette;
import aethereal.render.ToggleAnimator;
import aethereal.model.Translation;
import aethereal.util.WeightedEngine;
import aethereal.model.WidgetBounds;

import java.util.function.Consumer;
import java.util.function.Supplier;
import org.joml.Vector4f;

public class SliderSettingElement extends ModuleFrame {
    public static final float p = 3.0f;
    public static final float q = 12.0f;
    public static final int titleFontSize = 15;
    public static final int descFontSize = 13;
    public static final float r = 3.0f;
    public static final float s = 7.0f;
    public static final float t = 1.5f;
    public static final float u = 2.0f;
    public final Translation name;
    public final Translation description;
    public final SettingUnit unit;
    public final float v;
    public final float z;
    public final float A;
    public float currentValue;
    public Supplier<Float> valueSupplier;

    public Supplier<Boolean> visibleCondition;
    public Consumer<Float> changeConsumer;
    public float B;
    public final MsdfFont titleFont = Fonts.INTER_MEDIUM.get();
    public final MsdfFont descFont = Fonts.INTER_MEDIUM.get();
    public final AnimatedFloat valueAnimation = new AnimatedFloat(140, Easings.LINEAR);
    public final HighlightAnimation highlightAnimation = new HighlightAnimation(300, Easings.EASE_IN_OUT_CUBIC);
    public String wrappedDescription = null;
    public boolean dragging = false;
    public final WidgetBounds trackBounds = new WidgetBounds(0.0f, 0.0f, 0.0f, 0.0f);
    public final WidgetBounds interactionBounds = new WidgetBounds(0.0f, 0.0f, 0.0f, 0.0f);
    public final ToggleAnimator hoverAnimator = new ToggleAnimator(200, Easings.EASE_IN_OUT_CUBIC);
    public boolean descriptionDirty = true;
    public float lastLayoutWidth = -1.0f;
    public String lastDescription = null;
    public float descriptionHeight = 0.0f;
    public final EventCallback<LanguageChangeEvent> languageChangeCallback = class226Var -> {
        this.descriptionDirty = true;
        this.lastLayoutWidth = -1.0f;
        this.lastDescription = null;
    };

    public SliderSettingElement(Translation class254Var, Translation class254Var2, SettingUnit class614Var, float f, float f2, float f3) {
        this.name = class254Var;
        this.description = class254Var2;
        this.unit = class614Var;
        this.v = f;
        this.z = f2;
        this.A = f3;
    }

    @Override
    public void highlight() {
        this.highlightAnimation.trigger();
    }

    @Override
    public void clearHighlight() {
        this.highlightAnimation.clearHighlight();
    }

    @Override
    public void draw(DrawCtx class699Var, float f, float f2) {
        updateDescription(f);
        var colors=class699Var.colorStack();
        String value=(currentValue%1==0?String.valueOf((int)currentValue):String.format(java.util.Locale.ROOT,"%.2f",currentValue));
        String suffix=unit.format(currentValue);if(!suffix.isBlank())value+=" "+suffix;
        float badge=Math.max(34,titleFont.getWidth(value,14)+18);
        String label=name.effective();
        while(label.length()>3&&titleFont.getWidth(label,titleFontSize)>f-badge-20)label=label.substring(0,label.length()-4)+"...";
        class699Var.text(titleFont,label,titleFontSize,x(),y()+3,colors.computeColor(0xffdddddd));
        class699Var.fillRoundedRect(x()+f-badge,y(),badge,24,6,colors.computeColor(0xff0c0c0c));
        class699Var.text(titleFont,value,14,x()+f-badge+(badge-titleFont.getWidth(value,14))/2,y()+4,colors.computeColor(0xffeeeeee));
        float trackY=y()+titleFont.getHeight(titleFontSize)+22;
        if(wrappedDescription!=null){class699Var.text(descFont,wrappedDescription,descFontSize,x(),y()+26,colors.computeColor(0xff999999));trackY+=descriptionHeight+8;}
        trackBounds.withPosition(x()+8,trackY).withSize(Math.max(1,f-16),4);
        interactionBounds.withPosition(x(),trackY-12).withSize(f,28);
        float fraction=MathUtil.clamp((valueAnimation.animatedValue()-z)/(v-z),0,1);
        float thumbX=trackBounds.x()+fraction*trackBounds.width(),thumbY=trackY+2;
        class699Var.fillRoundedRect(trackBounds.x(),trackY,trackBounds.width(),4,2,colors.computeColor(0xff242424));
        class699Var.fillRoundedRect(trackBounds.x(),trackY,trackBounds.width()*fraction,4,2,colors.computeColor(0xffdedede));
        class699Var.circle(thumbX,thumbY,6+hoverAnimator.smoothAnimation(),colors.computeColor(0xffeeeeee));
    }

    @Override
    public void layout(LayoutScaleContext class698Var) {
    }

    @Override
    public boolean handleInput(InputEventContext class688Var, boolean z) {
        if (super.handleInput(class688Var, z)) {
            return true;
        }
        if (z) {
            return false;
        }
        InputEvent class691VarInputEvent = class688Var.inputEvent();
        if (!(class691VarInputEvent instanceof MouseButtonInput)) {
            if (!(class688Var.inputEvent() instanceof CursorMoveInput)) {
                return false;
            }
            if (this.dragging) {
                float fMethod001 = roundToStep(positionToValue(this.z, this.v, this.trackBounds.x(), this.trackBounds.width(), class688Var.logicalMousePosition().x()), this.A);
                if (fMethod001 != this.currentValue) {
                    this.currentValue = fMethod001;
                    if (this.changeConsumer != null) {
                        this.changeConsumer.accept(Float.valueOf(this.currentValue));
                    }
                }
            }
            boolean z2 = class688Var.inArea(this.interactionBounds.x(), this.interactionBounds.y(), this.interactionBounds.width(), this.interactionBounds.height()) || this.dragging;
            this.hoverAnimator.state(z2);
            return z2;
        }
        MouseButtonInput class693Var = (MouseButtonInput) class691VarInputEvent;
        if (class693Var.button() != 0) {
            return false;
        }
        MouseButtonAction class706VarAction = class693Var.action();
        if (!class706VarAction.press() || !class688Var.inArea(this.interactionBounds.x(), this.interactionBounds.y(), this.interactionBounds.width(), this.interactionBounds.height())) {
            if (!class706VarAction.release() || !this.dragging) {
                return false;
            }
            this.dragging = false;
            return true;
        }
        this.dragging = true;
        float fMethod002 = roundToStep(positionToValue(this.z, this.v, this.trackBounds.x(), this.trackBounds.width(), class688Var.logicalMousePosition().x()), this.A);
        if (fMethod002 == this.currentValue) {
            return true;
        }
        this.currentValue = fMethod002;
        if (this.changeConsumer == null) {
            return true;
        }
        this.changeConsumer.accept(Float.valueOf(this.currentValue));
        return true;
    }

    @Override
    public void animation(WeightedEngine class141Var) {
        if (this.valueSupplier != null) {
            Float f = this.valueSupplier.get();
            if (Math.abs(f.floatValue() - this.B) > 1.0E-6f) {
                this.currentValue = f.floatValue();
                this.B = f.floatValue();
            }
        }
        if (this.visibleCondition != null) {
            visible(this.visibleCondition.get().booleanValue());
        }
        this.highlightAnimation.animate(class141Var);
        this.valueAnimation.destination(this.currentValue);
        this.valueAnimation.animate(class141Var);
        this.hoverAnimator.animate(class141Var);
        super.animation(class141Var);
    }

    @Override
    public void handleClose() {
        this.dragging = false;
        super.handleClose();
    }

    @Override
    public float height() {return titleFont.getHeight(titleFontSize)+40+(wrappedDescription==null?0:descriptionHeight+8);}

    public void updateDescription(float f) {
        if (this.description == null || this.description.effective() == null || this.description.effective().equals("null")) {
            this.wrappedDescription = null;
            this.descriptionHeight = 0.0f;
            this.descriptionDirty = false;
            this.lastLayoutWidth = f;
            this.lastDescription = null;
            return;
        }
        String strEffective = this.description.effective();
        if (this.descriptionDirty || f != this.lastLayoutWidth || strEffective == null || !strEffective.equals(this.lastDescription)) {
            if (strEffective == null) {
                strEffective = "";
            }
            this.wrappedDescription = StringUtil.formatTextToFitWidth(strEffective, f, this.descFont, descFontSize);
            this.descriptionHeight = this.descFont.getHeightWithLineBreaks(this.wrappedDescription, descFontSize);
            this.lastLayoutWidth = f;
            this.lastDescription = strEffective;
            this.descriptionDirty = false;
        }
    }

    public float positionToValue(float f, float f2, float f3, float f4, double d) {
        return (Math.clamp((float) ((d - ((double) f3)) / ((double) f4)), 0.0f, 1.0f) * (f2 - f)) + f;
    }

    public float roundToStep(float f, float f2) {
        return MathUtil.clamp(Math.round(f / f2) * f2, this.z, this.v);
    }

    public Translation name() {
        return this.name;
    }

    public SliderSettingElement currentValueSupplier(Supplier<Float> supplier) {
        this.valueSupplier = supplier;
        return this;
    }

    public SliderSettingElement visibleSupplier(Supplier<Boolean> supplier) {
        this.visibleCondition = supplier;
        return this;
    }

    public SliderSettingElement onValueChanged(Consumer<Float> consumer) {
        this.changeConsumer = consumer;
        return this;
    }
}
