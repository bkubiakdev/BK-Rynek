package pl.bkubiak.bkrynek.client;

import pl.bkubiak.bkrynek.client.command.ClientCommandRegistration;
import pl.bkubiak.bkrynek.client.config.ConfigLoader;
import pl.bkubiak.bkrynek.client.keybinding.ToggleScanner;
import pl.bkubiak.bkrynek.client.keybinding.ToggleAutomation;
import pl.bkubiak.bkrynek.core.config.PriceEntry;
import pl.bkubiak.bkrynek.core.config.ServerEntry;
import pl.bkubiak.bkrynek.core.config.ServersConfig;
import pl.bkubiak.bkrynek.core.manager.ClientPriceListManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import pl.bkubiak.bkrynek.client.util.ColorUtils;
import pl.bkubiak.bkrynek.core.util.Messages;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import pl.bkubiak.bkrynek.client.util.AfkController;

import java.util.Map;

public class BkRynekClient implements ClientModInitializer {
	public static ServersConfig serversConfig;
	public static boolean isSumMode = true;
	public static boolean isSniperMode = true;
	private static boolean welcomeShown = false;

	@Override
	public void onInitializeClient() {
		System.out.println("[BK-Rynek] Initializing Client Mod...");
		pl.bkubiak.bkrynek.client.util.StartupLinks.register();
		net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {pl.bkubiak.bkrynek.client.util.SearchAutomationController.shutdown();pl.bkubiak.bkrynek.client.gui.RynekUiContext.shutdown();});
		ToggleScanner.init();
		ToggleAutomation.init();

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			pl.bkubiak.bkrynek.client.keybinding.MarketBindings.tick(client);
			AfkController.onTick(client);
			pl.bkubiak.bkrynek.client.util.SearchAutomationController.onTick();
			pl.bkubiak.bkrynek.client.util.ReconnectController.globalTick();

			if (client.currentScreen instanceof net.minecraft.client.gui.screen.DisconnectedScreen) {
				if (pl.bkubiak.bkrynek.client.util.ReconnectController.isPending()
						&& !pl.bkubiak.bkrynek.client.util.ReconnectController.isCancelled()) {
					int seconds = pl.bkubiak.bkrynek.client.util.ReconnectController.getSecondsUntilReconnect();
					for (var btn : net.fabricmc.fabric.api.client.screen.v1.Screens.getButtons(client.currentScreen)) {
						if (btn.getMessage() != null && btn.getMessage().getString().contains("STOP Auto-Reconnect")) {
							btn.setMessage(net.minecraft.text.Text.literal("STOP Auto-Reconnect (" + seconds + "s)"));
						}
					}
				}
			}
		});

		ClientTickEvents.START_CLIENT_TICK.register(client -> {
			pl.bkubiak.bkrynek.client.util.LobbyAutomationController.onTick();
		});

		serversConfig = ConfigLoader.loadConfig();
        net.fabricmc.fabric.api.resource.ResourceManagerHelper.get(net.minecraft.resource.ResourceType.CLIENT_RESOURCES).registerReloadListener(new net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener(){
            public net.minecraft.util.Identifier getFabricId(){return net.minecraft.util.Identifier.of("bkrynek","gui");}
            public void reload(net.minecraft.resource.ResourceManager resources){MinecraftClient.getInstance().execute(pl.bkubiak.bkrynek.client.gui.RynekUiContext::reload);}
        });
        if (net.fabricmc.loader.api.FabricLoader.getInstance().isDevelopmentEnvironment() && Boolean.getBoolean("bkrynek.parity")) try{Class.forName("pl.bkubiak.bkrynek.client.gui.MarketGuiSmoke").getMethod("install").invoke(null);}catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
        if (net.fabricmc.loader.api.FabricLoader.getInstance().isDevelopmentEnvironment() && Boolean.getBoolean("bkrynek.guiSmoke"))
            try{Class.forName("pl.bkubiak.bkrynek.client.gui.PortGuiSmoke").getMethod("install").invoke(null);}catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
		Messages.load(serversConfig.language);

		ClientPriceListManager.fullReloadMemory(serversConfig);
		updateProfileFromConnection();
                pl.bkubiak.bkrynek.client.market.clean.AutoMarketHistoryManager.getInstance().setWalletBalance(-1);

		ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
			client.execute(() -> {
                if(!welcomeShown&&client.player!=null){pl.bkubiak.bkrynek.client.util.ToastManager.show("BK-Rynek 3.0.2 - /bkr gui",0xffffff);welcomeShown=true;}

				net.minecraft.client.network.ServerInfo info = client.getCurrentServerEntry();
				if (info != null) {
					pl.bkubiak.bkrynek.client.util.ReconnectController.setLastServer(info);
				}

				updateProfileFromConnection();
                pl.bkubiak.bkrynek.client.market.clean.AutoMarketHistoryManager.getInstance().setWalletBalance(-1);

				String address = getServerAddress();
				ServerEntry connectedProfile = findServerEntry(address);
				final ServerEntry entry = connectedProfile != null ? connectedProfile : findServerEntryByProfile(ClientPriceListManager.getActiveProfile());
				if (entry != null) {
					if (Boolean.FALSE.equals(entry.usePremiumAccount) && entry.loginCommand != null
							&& !entry.loginCommand.isEmpty()) {
						if (client.player != null) {
							var loginPlayer=client.player;
                                long loginGeneration=pl.bkubiak.bkrynek.client.util.SearchAutomationController.generation();
                                pl.bkubiak.bkrynek.client.market.clean.ClientAsyncExecutor.execute(() -> {
								try {
									Thread.sleep(5000);
									client.execute(() -> {
										if (client.player == loginPlayer && loginGeneration==pl.bkubiak.bkrynek.client.util.SearchAutomationController.generation()) {
											client.player.networkHandler
													.sendChatCommand(entry.loginCommand.replace("{password}",entry.loginPassword==null?"":entry.loginPassword).replaceFirst("^/", ""));
											if (pl.bkubiak.bkrynek.client.util.ReconnectController.isReconnecting()) {
												pl.bkubiak.bkrynek.client.util.LobbyAutomationController.isAutoReconnectedContext = true;
												pl.bkubiak.bkrynek.client.util.LobbyAutomationController
														.onAutoReconnectComplete();
												pl.bkubiak.bkrynek.client.util.ReconnectController
														.setReconnecting(false);
											} else {
												pl.bkubiak.bkrynek.client.util.LobbyAutomationController.isAutoReconnectedContext = false;
											}
										}
									});
								} catch (InterruptedException ignored) {
								}
							});
						}
					} else {
						if (pl.bkubiak.bkrynek.client.util.ReconnectController.isReconnecting()) {
							pl.bkubiak.bkrynek.client.util.LobbyAutomationController.isAutoReconnectedContext = true;
							pl.bkubiak.bkrynek.client.util.LobbyAutomationController.onAutoReconnectComplete();
							pl.bkubiak.bkrynek.client.util.ReconnectController.setReconnecting(false);
						} else {
							pl.bkubiak.bkrynek.client.util.LobbyAutomationController.isAutoReconnectedContext = false;
						}
					}
				}
			});
		});

		ClientCommandRegistration.registerCommands();

		net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (message == null || pl.bkubiak.bkrynek.client.market.clean.MarketFeedback.isLocal(message.getString())) return;
			pl.bkubiak.bkrynek.client.util.LobbyAutomationController.onChatMessage(message, overlay);
			pl.bkubiak.bkrynek.client.util.SearchAutomationController.onChatMessage(message, overlay);
		});

		net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback.EVENT.register((drawContext, tickDelta) -> {
			if (pl.bkubiak.bkrynek.client.util.SetupManager.isActive()) {
				String setupText = pl.bkubiak.bkrynek.client.util.SetupManager.getSetupInstruction();
				net.minecraft.text.Text renderedSetup = ColorUtils.translateColorCodes(setupText);
				int width = MinecraftClient.getInstance().getWindow().getScaledWidth();
				int height = MinecraftClient.getInstance().getWindow().getScaledHeight();
				int textWidth = MinecraftClient.getInstance().textRenderer.getWidth(renderedSetup);

				drawContext.drawTextWithShadow(
						MinecraftClient.getInstance().textRenderer,
						renderedSetup,
						width / 2 - textWidth / 2,
						height - 70,
						0xFFFFFF);
			}

			pl.bkubiak.bkrynek.client.util.ToastManager.render(drawContext);
			pl.bkubiak.bkrynek.client.gui.SearchHudOverlay.render(drawContext);
		});

		net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AFTER_INIT
				.register((client, screen, scaledWidth, scaledHeight) -> {
					if (screen instanceof net.minecraft.client.gui.screen.DisconnectedScreen) {
						pl.bkubiak.bkrynek.client.util.ReconnectController.onDisconnectScreenInit(screen);

						if (pl.bkubiak.bkrynek.client.util.ReconnectController.isPending()
								&& !pl.bkubiak.bkrynek.client.util.ReconnectController.isCancelled()) {

							boolean buttonExists = net.fabricmc.fabric.api.client.screen.v1.Screens.getButtons(screen)
									.stream()
									.anyMatch(b -> b.getMessage() != null
											&& b.getMessage().getString().contains("STOP Auto-Reconnect"));

							if (!buttonExists) {
								net.fabricmc.fabric.api.client.screen.v1.Screens.getButtons(screen)
										.add(net.minecraft.client.gui.widget.ButtonWidget.builder(
												net.minecraft.text.Text.literal("STOP Auto-Reconnect"),
												button -> {
													pl.bkubiak.bkrynek.client.util.ReconnectController.cancel();
													button.setMessage(net.minecraft.text.Text.literal("Anulowano"));
													button.active = false;
												})
												.dimensions(scaledWidth / 2 - 100, scaledHeight - 30, 200, 20)
												.build());
							}
						}
					}
				});
	}

	public static void reloadFromConfig(ServersConfig newConfig) {
		pl.bkubiak.bkrynek.client.util.SearchAutomationController.cancel();
		serversConfig = newConfig;
		ClientPriceListManager.fullReloadMemory(newConfig);
		Messages.load(newConfig.language);
		updateProfileFromConnection();
                pl.bkubiak.bkrynek.client.market.clean.AutoMarketHistoryManager.getInstance().setWalletBalance(-1);
	}

	public static void updateProfileFromConnection() {
		if (serversConfig == null)
			return;
		String address = getServerAddress();
		ServerEntry entry = findServerEntry(address);
		if (entry != null) {
			ClientPriceListManager.setActiveProfile(entry.profileName);
			MinecraftClient client = MinecraftClient.getInstance();
			if (client.player != null) {
				String msg = Messages.format("command.profile.change", Map.of("profile", entry.profileName));
				client.player.sendMessage(ColorUtils.translateColorCodes(msg), false);
			}
		} else {
			ClientPriceListManager.setActiveProfile(serversConfig.defaultProfile);
			MinecraftClient client = MinecraftClient.getInstance();
			if (client.player != null) {
				String msg = Messages.format("command.profile.change", Map.of("profile", serversConfig.defaultProfile));
				client.player.sendMessage(ColorUtils.translateColorCodes(msg), false);
			}
		}
	}

	public static String getServerAddress() {
		if (MinecraftClient.getInstance().getCurrentServerEntry() != null) {
			return MinecraftClient.getInstance().getCurrentServerEntry().address;
		}
		return "singleplayer";
	}

	public static ServerEntry findServerEntryByProfile(String profileName) {
		if (serversConfig == null || serversConfig.servers == null)
			return null;
		for (ServerEntry entry : serversConfig.servers) {
			if (profileName.equals(entry.profileName))
				return entry;
		}
		return null;
	}

	public static ServerEntry findServerEntry(String address) {
		for (ServerEntry entry : serversConfig.servers) {
			for (String domain : entry.domains) {
				if (address.equalsIgnoreCase(domain) ||
						address.toLowerCase().endsWith("." + domain.toLowerCase())) {
					return entry;
				}
			}
		}
		return null;
	}
}
