package pl.bkubiak.bkrynek.client.mixin;

import net.minecraft.client.input.KeyboardInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.bkubiak.bkrynek.client.util.LobbyAutomationController;

@Mixin(KeyboardInput.class)
public class KeyboardInputMixin {

    @Inject(method = "tick", at = @At("TAIL"))
    private void bkrynek$injectForwardMovement(CallbackInfo ci) {
        if(pl.bkubiak.bkrynek.client.util.AfkController.shouldJump())((net.minecraft.client.input.Input)(Object)this).jumping=true;
        if (LobbyAutomationController.shouldForceForward()) {
            net.minecraft.client.input.Input self = (net.minecraft.client.input.Input) (Object) this;
            self.pressingForward = true;
            self.movementForward = 1.0f;
        }
    }
}
