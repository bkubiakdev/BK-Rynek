package pl.bkubiak.bkrynek.client.market.clean;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.DisconnectedScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.ConnectScreen;
import net.minecraft.client.network.ServerAddress;
import net.minecraft.client.network.ServerInfo;

public final class ReconnectController {

    private String lastServerAddress;
    private ServerInfo lastServerInfo;
    private long reconnectAt = 0;
    private boolean pending = false;
    private boolean reconnecting = false;
    private Screen lastDisconnectScreen = null;
    private boolean cancelled = false;

    private int delaySeconds = 8;

    public ReconnectController() {
    }


    public void setDelaySeconds(int seconds) {
        this.delaySeconds = Math.max(0, seconds);
    }

    public boolean isReconnecting() {
        return reconnecting;
    }

    public void setReconnecting(boolean val) {
        this.reconnecting = val;
    }


    public void globalTick(boolean autoReconnectEnabled) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null)
            return;

        rememberCurrentServer(client);

        if (!autoReconnectEnabled)
            return;

        Screen currentScreen = client.currentScreen;
        if (currentScreen instanceof DisconnectedScreen) {
            onDisconnectScreenInit(currentScreen);
        } else {
            lastDisconnectScreen = null;
        }

        if (pending && (currentScreen instanceof DisconnectedScreen) && !cancelled
                && System.currentTimeMillis() >= reconnectAt) {
            reconnect();
        }
    }

    public void onDisconnectScreenInit(Screen screen) {
        rememberCurrentServer(MinecraftClient.getInstance());
        if (screen != lastDisconnectScreen) {
            lastDisconnectScreen = screen;
            startCountdown();
        }
    }

    private void rememberCurrentServer(MinecraftClient client) {
        if (client == null) return;
        ServerInfo currentEntry = client.getCurrentServerEntry();
        if (currentEntry != null && currentEntry.address != null && !currentEntry.address.isBlank()) {
            lastServerInfo = currentEntry;
            lastServerAddress = currentEntry.address;
        }
    }

    public void setLastServer(ServerInfo info) {
        if (info != null) {
            lastServerInfo = info;
            lastServerAddress = info.address;
        }
    }


    private void startCountdown() {
        if (lastServerAddress == null && lastServerInfo == null) {
            return;
        }
        cancelled = false;
        reconnectAt = System.currentTimeMillis() + (delaySeconds * 1000L);
        pending = true;
    }

    public boolean isPending() {
        return pending;
    }

    public boolean isCancelled() {
        return cancelled;
    }

    public int getSecondsUntilReconnect() {
        long remaining = Math.max(0L, reconnectAt - System.currentTimeMillis());
        return (int) Math.ceil(remaining / 1000.0);
    }


    public void reconnect() {
        pending = false;
        cancelled = false;
        reconnecting = true;
        MinecraftClient client = MinecraftClient.getInstance();

        if (lastServerInfo != null) {
            String addrStr = lastServerAddress != null ? lastServerAddress : lastServerInfo.address;
            ConnectScreen.connect(client.currentScreen, client,
                    ServerAddress.parse(addrStr), lastServerInfo, false, null);
        } else if (lastServerAddress != null) {
            ServerInfo info = new ServerInfo("Auto-Reconnect", lastServerAddress,
                    ServerInfo.ServerType.OTHER);
            ConnectScreen.connect(client.currentScreen, client,
                    ServerAddress.parse(lastServerAddress), info, false, null);
        }
    }

    public void cancel() {
        pending = false;
        cancelled = true;
    }

    public void reset() {
        pending = false;
        cancelled = false;
        reconnecting = false;
        lastDisconnectScreen = null;
    }

    public String getLastServerAddress() {
        return lastServerAddress;
    }
}

