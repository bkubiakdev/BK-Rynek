package pl.bkubiak.bkrynek.client.mixin;

import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.network.packet.s2c.play.GameMessageS2CPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.bkubiak.bkrynek.client.util.SearchAutomationController;

@Mixin(ClientPlayNetworkHandler.class)
public abstract class MinestarMessageMixin {
    @Inject(method = "onGameMessage", at = @At("HEAD"))
    private void bkrynek$minestarMessage(GameMessageS2CPacket packet, CallbackInfo ci) {
        SearchAutomationController.onServerPacket(packet, this);
    }
}
