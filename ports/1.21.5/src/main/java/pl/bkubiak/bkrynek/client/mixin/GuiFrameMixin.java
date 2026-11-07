package pl.bkubiak.bkrynek.client.mixin;
@org.spongepowered.asm.mixin.Mixin(net.minecraft.client.render.GameRenderer.class)
public abstract class GuiFrameMixin {
 @org.spongepowered.asm.mixin.injection.Inject(method="render",at=@org.spongepowered.asm.mixin.injection.At("HEAD"))
 private void bkFrame(org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci){pl.bkubiak.bkrynek.compat.GuiSurface.frame();}
}