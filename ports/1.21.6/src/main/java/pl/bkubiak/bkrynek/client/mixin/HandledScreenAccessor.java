package pl.bkubiak.bkrynek.client.mixin;

import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.screen.ScreenHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(HandledScreen.class)
public interface HandledScreenAccessor {
    @Accessor("x") int bkrynek$getX();
    @Accessor("y") int bkrynek$getY();
    @Accessor("backgroundWidth") int bkrynek$getBackgroundWidth();
    @Accessor("backgroundHeight") int bkrynek$getBackgroundHeight();
    @Accessor("handler")
    ScreenHandler getHandler();
}
