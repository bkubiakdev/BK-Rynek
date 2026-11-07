package pl.bkubiak.bkrynek.client.keybinding;

import pl.bkubiak.bkrynek.client.util.SearchAutomationController;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import org.lwjgl.glfw.GLFW;

public class ToggleAutomation {
    public static KeyBinding toggleAutomationKey;

    public static void init() {
        toggleAutomationKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "Włączenie/Wyłączenie bota",
                GLFW.GLFW_KEY_H,
                MarketKeyCategory.VALUE));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (toggleAutomationKey.wasPressed()) {
                long window = client.getWindow().getHandle();
                boolean ctrlPressed = GLFW.glfwGetKey(window, GLFW.GLFW_KEY_LEFT_CONTROL) == GLFW.GLFW_PRESS ||
                        GLFW.glfwGetKey(window, GLFW.GLFW_KEY_RIGHT_CONTROL) == GLFW.GLFW_PRESS;

                if (!ctrlPressed) {
                    continue;
                }

                if (SearchAutomationController.isActive()) {
                    SearchAutomationController.cancel();
                    SearchAutomationController.sendFeedback(
                            pl.bkubiak.bkrynek.core.util.Messages.get("command.automation.toggle.off"), 0xFF5555);
                } else {
                    SearchAutomationController.start(3);  
                    SearchAutomationController.sendFeedback(
                            pl.bkubiak.bkrynek.core.util.Messages.get("command.automation.toggle.on"), 0x55FF55);
                }
            }
        });
    }
}
