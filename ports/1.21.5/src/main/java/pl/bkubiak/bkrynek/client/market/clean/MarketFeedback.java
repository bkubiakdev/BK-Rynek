package pl.bkubiak.bkrynek.client.market.clean;

import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;

public final class MarketFeedback {
    private static final ThreadLocal<Boolean> DISPLAYING = ThreadLocal.withInitial(() -> false);
    private MarketFeedback() { }

    public static boolean isLocal(String text) {
        if (DISPLAYING.get()) return true;
        if (text == null) return false;
        String plain = text.replaceAll("(?i)\u00a7[0-9a-fk-orx]", "").stripLeading();
        return plain.startsWith("[BK Client]") || plain.startsWith("[BK Rynek]");
    }

    public static void show(String message) {
        MinecraftClient client = MinecraftClient.getInstance();
        client.execute(() -> {
            if (client.player == null) return;
            boolean previous = DISPLAYING.get();
            DISPLAYING.set(true);
            try {
                client.inGameHud.getChatHud().addMessage(Text.literal("\u00a78[\u00a72B\u00a7aK \u00a7fClient\u00a78] " + message));
            } finally {
                if (previous) DISPLAYING.set(true); else DISPLAYING.remove();
            }
        });
    }
}
