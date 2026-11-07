package aethereal.render;
import aethereal.util.DrawEngine;
import aethereal.net.InputInterceptor;
import aethereal.model.LayoutScaleContext;
import aethereal.model.PixelPoint;

import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;
import org.joml.Vector4f;
import org.joml.Vector4i;

public final class DrawCtx {
    public final InputInterceptor window;
    public final ScreenResolution resolution;
    public final MatrixStack matrixStack;
    public final PixelPoint mousePosition;

    public final DrawEngine drawEngine;

    public final ColorStack colorStack;

    public final PixelPoint lastKnownMousePosition;

    public final Theme theme;
    public final LayoutScaleContext layoutContext;

    public DrawCtx(InputInterceptor class631Var, ScreenResolution class710Var, MatrixStack matrixStack, PixelPoint class708Var, DrawEngine class154Var, ColorStack class115Var, PixelPoint class708Var2, Theme class760Var, LayoutScaleContext class698Var) {
        this.window = class631Var;
        this.resolution = class710Var;
        this.matrixStack = matrixStack;
        this.mousePosition = class708Var;
        this.drawEngine = class154Var;
        this.colorStack = class115Var;
        this.lastKnownMousePosition = class708Var2;
        this.theme = class760Var;
        this.layoutContext = class698Var;
    }

    public void fillRoundedRect(float f, float f2, float f3, float f4, Vector4f vector4f, int i) {
        Vector4f vector4fMethod001 = clampRadii(f3, f4, vector4f);
        this.drawEngine.roundedRectangle(this.matrixStack.peek().getPositionMatrix(), this.layoutContext.toPhysical(f), this.layoutContext.toPhysical(f2), this.layoutContext.toPhysical(f3), this.layoutContext.toPhysical(f4), this.layoutContext.toPhysical(vector4fMethod001.x), this.layoutContext.toPhysical(vector4fMethod001.y), this.layoutContext.toPhysical(vector4fMethod001.z), this.layoutContext.toPhysical(vector4fMethod001.w), i);
    }

    public void fillRoundedRect(float f, float f2, float f3, float f4, float f5, int i) {
        float fMethod002 = clampRadius(f3, f4, f5);
        this.drawEngine.roundedRectangle(this.matrixStack.peek().getPositionMatrix(), this.layoutContext.toPhysical(f), this.layoutContext.toPhysical(f2), this.layoutContext.toPhysical(f3), this.layoutContext.toPhysical(f4), this.layoutContext.toPhysical(fMethod002), this.layoutContext.toPhysical(fMethod002), this.layoutContext.toPhysical(fMethod002), this.layoutContext.toPhysical(fMethod002), i);
    }

    public void fillOutlinedRoundedRect(float f, float f2, float f3, float f4, float f5, float f6, int i, int i2) {
        this.drawEngine.roundedRectangle(this.matrixStack.peek().getPositionMatrix(), this.layoutContext.toPhysical(f), this.layoutContext.toPhysical(f2), this.layoutContext.toPhysical(f3), this.layoutContext.toPhysical(f4), this.layoutContext.toPhysical(clampRadius(f3, f4, f5)), f6, i, i2);
    }

    public void circle(float f, float f2, float f3, int i) {
        this.drawEngine.circle(this.matrixStack.peek().getPositionMatrix(), this.layoutContext.toPhysical(f), this.layoutContext.toPhysical(f2), this.layoutContext.toPhysical(f3), i);
    }

    public void outlineCircle(float f, float f2, float f3, float f4, int i, int i2) {
        this.drawEngine.circle(this.matrixStack.peek().getPositionMatrix(), this.layoutContext.toPhysical(f), this.layoutContext.toPhysical(f2), this.layoutContext.toPhysical(f3), f4, i, i2);
    }

    public void fillRect(float f, float f2, float f3, float f4, int i) {
        this.drawEngine.rectangle(this.matrixStack.peek().getPositionMatrix(), this.layoutContext.toPhysical(f), this.layoutContext.toPhysical(f2), this.layoutContext.toPhysical(f3), this.layoutContext.toPhysical(f4), i);
    }

    public void text(MsdfFont class161Var, String str, int i, float f, float f2, int i2) {
        float fScaleFactor = this.layoutContext.scaleFactor();
        drawEngine().msdfFont(matrixStack().peek().getPositionMatrix(), class161Var, str, this.layoutContext.toPhysical(f), this.layoutContext.toPhysical(f2), Math.max(1, i * fScaleFactor), 0.05f * fScaleFactor, i2);
    }

    public float textWidthPhysical(MsdfFont class161Var, String str, int i) {
        float fScaleFactor = this.layoutContext.scaleFactor();
        return class161Var.getWidth(str, Math.max(1, i * fScaleFactor)) / fScaleFactor;
    }

    public float clampRadius(float f, float f2, float f3) {
        if (f3 <= 0.0f) {
            return 0.0f;
        }
        return Math.min(f3, 0.5f * Math.min(f, f2));
    }

    public Vector4f clampRadii(float f, float f2, Vector4f vector4f) {
        float fMin = 0.5f * Math.min(f, f2);
        return new Vector4f(Math.min(Math.max(vector4f.x, 0.0f), fMin), Math.min(Math.max(vector4f.y, 0.0f), fMin), Math.min(Math.max(vector4f.z, 0.0f), fMin), Math.min(Math.max(vector4f.w, 0.0f), fMin));
    }

    public PixelPoint logicalMousePosition() {
        return this.layoutContext.toLogical(this.mousePosition);
    }

        @Override
    public final String toString() {
        return getClass().getSimpleName() + "[" + "window=" + this.window + ", " + "resolution=" + this.resolution + ", " + "matrixStack=" + this.matrixStack + ", " + "mousePosition=" + this.mousePosition + ", " + "drawEngine=" + this.drawEngine + ", " + "colorStack=" + this.colorStack + ", " + "lastKnownMousePosition=" + this.lastKnownMousePosition + ", " + "theme=" + this.theme + ", " + "layoutContext=" + this.layoutContext + "]";
    }
    @Override
    public final int hashCode() {
        return java.util.Objects.hash(this.window, this.resolution, this.matrixStack, this.mousePosition, this.drawEngine, this.colorStack, this.lastKnownMousePosition, this.theme, this.layoutContext);
    }
    @Override
    public final boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof DrawCtx)) return false;
        DrawCtx o = (DrawCtx) obj;
        return java.util.Objects.equals(this.window, o.window) && java.util.Objects.equals(this.resolution, o.resolution) && java.util.Objects.equals(this.matrixStack, o.matrixStack) && java.util.Objects.equals(this.mousePosition, o.mousePosition) && java.util.Objects.equals(this.drawEngine, o.drawEngine) && java.util.Objects.equals(this.colorStack, o.colorStack) && java.util.Objects.equals(this.lastKnownMousePosition, o.lastKnownMousePosition) && java.util.Objects.equals(this.theme, o.theme) && java.util.Objects.equals(this.layoutContext, o.layoutContext);
    }
public InputInterceptor window() {
        return this.window;
    }

    public ScreenResolution resolution() {
        return this.resolution;
    }

    public MatrixStack matrixStack() {
        return this.matrixStack;
    }

    public PixelPoint mousePosition() {
        return this.mousePosition;
    }

    public DrawEngine drawEngine() {
        return this.drawEngine;
    }

    public ColorStack colorStack() {
        return this.colorStack;
    }

    public PixelPoint lastKnownMousePosition() {
        return this.lastKnownMousePosition;
    }

    public Theme theme() {
        return this.theme;
    }

    public LayoutScaleContext layoutContext() {
        return this.layoutContext;
    }
}
