package pl.bkubiak.bkrynek.client.mixin;

import net.minecraft.client.input.KeyboardInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.bkubiak.bkrynek.client.util.LobbyAutomationController;
import net.minecraft.util.PlayerInput;

@Mixin(KeyboardInput.class)
public class KeyboardInputMixin {

    @Inject(method = "tick", at = @At(value="FIELD", target="Lnet/minecraft/client/input/KeyboardInput;playerInput:Lnet/minecraft/util/PlayerInput;", opcode=org.objectweb.asm.Opcodes.PUTFIELD, shift=At.Shift.AFTER))
    private void bkrynek$injectForwardMovement(CallbackInfo ci) {
        boolean forward=LobbyAutomationController.shouldForceForward();
        boolean jump=pl.bkubiak.bkrynek.client.util.AfkController.shouldJump();
        if (forward||jump) {
            net.minecraft.client.input.Input self = (net.minecraft.client.input.Input) (Object) this;

            if (self.playerInput != null) {
                self.playerInput = new PlayerInput(
                        forward||self.playerInput.forward(),
                        self.playerInput.backward(),
                        self.playerInput.left(),
                        self.playerInput.right(),
                        jump||self.playerInput.jump(),
                        self.playerInput.sneak(),
                        self.playerInput.sprint());
            } else {
                self.playerInput = new PlayerInput(forward, false, false, false, jump, false, false);
            }
        }
    }
}