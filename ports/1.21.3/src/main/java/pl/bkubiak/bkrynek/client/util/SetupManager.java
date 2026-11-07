package pl.bkubiak.bkrynek.client.util;

import net.minecraft.client.MinecraftClient;
import net.minecraft.screen.slot.Slot;
import pl.bkubiak.bkrynek.client.BkRynekClient;
import pl.bkubiak.bkrynek.client.command.ClientCommandRegistration;
import pl.bkubiak.bkrynek.core.config.ServerEntry;
import pl.bkubiak.bkrynek.core.util.Messages;

public class SetupManager {
    public enum SetupState {
        INACTIVE,
        SETTING_REFRESH,
        SETTING_CONFIRM,
        SETTING_NEXT_PAGE
    }

    private static SetupState currentState = SetupState.INACTIVE;

    public static void startSetup() {
        currentState = SetupState.SETTING_REFRESH;
    }

    public static boolean isActive() {
        return currentState != SetupState.INACTIVE;
    }

    public static String getSetupInstruction() {
        switch (currentState) {
            case SETTING_REFRESH:
                return Messages.get("setup.step1");
            case SETTING_CONFIRM:
                return Messages.get("setup.step2");
            case SETTING_NEXT_PAGE:
                return Messages.get("setup.step3");
            default:
                return "";
        }
    }

    public static void handleSlotSelect(Slot slot) {
        if (!isActive())
            return;

        String address = BkRynekClient.getServerAddress();
        ServerEntry entry = BkRynekClient.findServerEntry(address);

        if (entry == null) {
            sendFeedback(Messages.get("setup.error.no_config"));
            currentState = SetupState.INACTIVE;
            return;
        }

        int slotId = slot.id;

        switch (currentState) {
            case SETTING_REFRESH:
                entry.refreshSlot = slotId;
                sendFeedback(Messages.get("setup.ok.refresh", "slot", String.valueOf(slotId)));
                currentState = SetupState.SETTING_CONFIRM;
                break;
            case SETTING_CONFIRM:
                entry.confirmSlot = slotId;
                sendFeedback(Messages.get("setup.ok.confirm", "slot", String.valueOf(slotId)));
                currentState = SetupState.SETTING_NEXT_PAGE;
                break;
            case SETTING_NEXT_PAGE:
                entry.marketNextPageSlot = slotId;
                sendFeedback(Messages.get("setup.ok.next_page", "slot", String.valueOf(slotId)));
                sendFeedback(Messages.get("setup.complete"));
                currentState = SetupState.INACTIVE;
                ClientCommandRegistration.syncMemoryToConfig();
                break;
            default:
                break;
        }
    }

    public static void showInfo() {
        String address = BkRynekClient.getServerAddress();
        ServerEntry entry = BkRynekClient.findServerEntry(address);

        if (entry == null) {
            sendFeedback(Messages.get("setup.error.no_config"));
            return;
        }

        String notSet = Messages.get("setup.info.not_set");
        sendFeedback(Messages.get("setup.info.title", "address", address));
        sendFeedback(Messages.get("setup.info.refresh", "value",
                entry.refreshSlot != null ? String.valueOf(entry.refreshSlot) : notSet));
        sendFeedback(Messages.get("setup.info.confirm", "value",
                entry.confirmSlot != null ? String.valueOf(entry.confirmSlot) : notSet));
        sendFeedback(Messages.get("setup.info.next", "value",
                entry.marketNextPageSlot != null ? String.valueOf(entry.marketNextPageSlot) : notSet));
    }

    private static void sendFeedback(String message) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player != null) {
            String prefix = Messages.get("setup.prefix");
            client.player.sendMessage(ColorUtils.translateColorCodes(prefix + message), false);
        }
    }

    public static void stopSetup() {
        if (isActive()) {
            currentState = SetupState.INACTIVE;
            sendFeedback(Messages.get("setup.cancelled"));
        }
    }
}
