package pl.bkubiak.bkrynek.client.mixin;

import pl.bkubiak.bkrynek.client.BkRynekClient;
import pl.bkubiak.bkrynek.client.keybinding.ToggleScanner;
import pl.bkubiak.bkrynek.client.util.AlarmSoundPlayer;
import pl.bkubiak.bkrynek.client.util.LobbyAutomationController;
import pl.bkubiak.bkrynek.client.util.SearchAutomationController;

import pl.bkubiak.bkrynek.core.config.PriceEntry;
import pl.bkubiak.bkrynek.core.manager.ClientPriceListManager;
import pl.bkubiak.bkrynek.core.scan.ScanEvaluator;
import pl.bkubiak.bkrynek.core.scan.ScanInput;
import pl.bkubiak.bkrynek.core.scan.ScanResult;
import pl.bkubiak.bkrynek.core.util.ColorStripUtils;
import pl.bkubiak.bkrynek.client.util.ColorUtils;
import pl.bkubiak.bkrynek.client.gui.widgets.LegacySlotHighlight;
import org.lwjgl.glfw.GLFW;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.screen.ingame.ScreenHandlerProvider;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.CustomModelDataComponent;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.registry.Registries;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;

@Mixin(HandledScreen.class)
public abstract class HandledScreenMixin {

	@Shadow
	protected int x;
	@Shadow
	protected int y;

	@Shadow
	protected Slot focusedSlot;

	private int lastMatchedCount = 0;
	private ItemStack[] lastStacks;
	private ScanResult[] lastResults;
	private int lastScreenSyncIdCache = -1;
	private long lastPriceListVersion = -1;

	@Inject(method = "render", at = @At("TAIL"))
	private void onRender(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
		ScreenHandler handler = ((ScreenHandlerProvider<?>) this).getScreenHandler();
		List<Slot> slots = ((ScreenHandlerAccessor) handler).getSlots();
		Text title = ((HandledScreen) (Object) this).getTitle();
		LobbyAutomationController.onScreenRender(title, handler, slots);
		SearchAutomationController.onScreenRender(title, handler, slots);

		if (SearchAutomationController.isInsideConfirmScreen()) {
			return;
		}


		int matchedCount = 0;
		for (Slot slot : slots) {
			if (processSlot(context, slot)) {
				matchedCount++;
			}
		}

		if (ToggleScanner.scanningEnabled && BkRynekClient.serversConfig != null && BkRynekClient.serversConfig.soundsEnabled) {
			if (matchedCount != lastMatchedCount && matchedCount > 0) {
				AlarmSoundPlayer.playForMatchCount(
						BkRynekClient.serversConfig,
						ClientPriceListManager.getActiveProfile(),
						matchedCount);
			}
		}
		lastMatchedCount = matchedCount;
	}

	@Inject(method = "removed", at = @At("TAIL"))
	private void onRemoved(CallbackInfo ci) {
		SearchAutomationController.onScreenClosed();
	}

	@Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
	private void onKeyPressed(net.minecraft.client.input.KeyInput input, CallbackInfoReturnable<Boolean> cir) { int keyCode=input.key(),scanCode=input.scancode(),modifiers=input.modifiers();
		var profile=pl.bkubiak.bkrynek.client.BkRynekClient.findServerEntryByProfile(pl.bkubiak.bkrynek.core.manager.ClientPriceListManager.getActiveProfile());
        if ((keyCode == GLFW.GLFW_KEY_A && (modifiers & GLFW.GLFW_MOD_CONTROL) != 0) || (profile!=null&&profile.quickAddBind!=null&&keyCode==profile.quickAddBind)) {
			if (focusedSlot != null && focusedSlot.hasStack()) {
				ItemStack stack = focusedSlot.getStack();

				MinecraftClient client = MinecraftClient.getInstance();
                client.setScreen(new pl.bkubiak.bkrynek.client.gui.QuickAddScreen((Screen)(Object)this,stack));
				cir.setReturnValue(true);
			}
		} else if (keyCode == GLFW.GLFW_KEY_S && (modifiers & GLFW.GLFW_MOD_CONTROL) != 0) {
			if (pl.bkubiak.bkrynek.client.util.SetupManager.isActive()) {
				if (focusedSlot != null) {
					pl.bkubiak.bkrynek.client.util.SetupManager.handleSlotSelect(focusedSlot);
				} else {
					MinecraftClient.getInstance().player.sendMessage(
							ColorUtils.translateColorCodes(
									"&8[&2B&aK &fRynek&8] &cNajeźdź kursor na przedmiot przed naciśnięciem Ctrl+S!"),
							false);
				}
				cir.setReturnValue(true);
			}
		}
	}

    private PriceEntry createPriceEntryFromStack(ItemStack stack) {
        var clean=pl.bkubiak.bkrynek.client.market.clean.ItemStackExtractor.extract(stack);
        var entry=pl.bkubiak.bkrynek.market.ProfileCodec.GSON.fromJson(pl.bkubiak.bkrynek.market.ProfileCodec.GSON.toJson(clean),PriceEntry.class);
        entry.requiredCount=clean.getMinBuyCount();entry.sellCount=clean.getMinSellCount();return entry;
    }
	private boolean processSlot(DrawContext context, Slot slot) {
		ItemStack stack = slot.getStack();
		if (stack.isEmpty() || (ToggleScanner.scanningEnabled && SearchAutomationController.isItemFailed(slot.id)))
			return false;

		long currentVersion = ClientPriceListManager.getVersion();
		boolean cacheInvalid = false;
		if (currentVersion != lastPriceListVersion) {
			lastPriceListVersion = currentVersion;
			cacheInvalid = true;
		}

		ScreenHandler handler = ((ScreenHandlerProvider<?>) this).getScreenHandler();
		if (lastStacks == null || handler.syncId != lastScreenSyncIdCache || cacheInvalid) {
			lastStacks = new ItemStack[handler.slots.size()];
			lastResults = new ScanResult[handler.slots.size()];
			lastScreenSyncIdCache = handler.syncId;
		}

		if (slot.id >= 0 && slot.id < lastStacks.length) {
			ItemStack last = lastStacks[slot.id];
			if (last != null && ItemStack.areEqual(last, stack)) {
				ScanResult cachedResult = lastResults[slot.id];
				if (cachedResult != null) {
					if (cachedResult.highlight) {
						renderMatch(context, slot, cachedResult);
						return true;
					}
					return false;
				}
			}
		}

		Identifier id = Registries.ITEM.getId(stack.getItem());
		String materialId = id.toString();
		String materialNoPrefix = id.getPath();

		List<PriceEntry> allTargets = ClientPriceListManager.getAllProfiles()
				.get(ClientPriceListManager.getActiveProfile());
		boolean possibleMatch = false;
		if (allTargets != null) {
			for (PriceEntry target : allTargets) {
				if (target.material != null && !target.material.isEmpty()) {
					String targetMat = target.material;
					if (targetMat.startsWith("minecraft:")) {
						targetMat = targetMat.substring(10);
					}
					if (materialId.equalsIgnoreCase(target.material) || materialNoPrefix.equalsIgnoreCase(targetMat)) {
						possibleMatch = true;
						break;
					}
				} else {
					possibleMatch = true;
					break;
				}
			}
		}

		if (!possibleMatch) {
			updateCache(slot.id, stack, ScanResult.noHighlight());
			return false;
		}

		String noColorName = ColorUtils.toLegacy(stack.getName());

		List<Text> tooltip = stack.getTooltip(Item.TooltipContext.DEFAULT, null, TooltipType.BASIC);
		List<String> loreLines = new ArrayList<>();
		for (int i = 1; i < tooltip.size(); i++) {
			String noColor = ColorStripUtils.stripAllColorsAndFormats(tooltip.get(i).getString()).trim();
			if (noColor.isEmpty())
				continue;
			loreLines.add(noColor);
		}

		StringBuilder enchantsBuilder = new StringBuilder();
		var enchs = stack.get(DataComponentTypes.ENCHANTMENTS);
		if (enchs == null || enchs.isEmpty()) {
			enchs = stack.get(DataComponentTypes.STORED_ENCHANTMENTS);
		}
		if (enchs != null) {
			for (var entry : enchs.getEnchantmentEntries()) {
				String enchId = entry.getKey().getKey().map(key -> key.getValue().toString()).orElse("unknown");
				String enchName = pl.bkubiak.bkrynek.core.util.EnchantMapper.mapEnchant(enchId, true);

				if (enchName.equals("unknown")) {
					enchName = entry.getKey().value().description().getString();
				} else {
					int lastSpace = enchName.lastIndexOf(' ');
					if (lastSpace != -1) {
						String lastWord = enchName.substring(lastSpace + 1);
						if (lastWord.matches("\\d+")) {
							enchName = enchName.substring(0, lastSpace).trim();
						}
					}
				}

				int level = entry.getIntValue();
				if (enchantsBuilder.length() > 0)
					enchantsBuilder.append(",");
				enchantsBuilder.append(enchName).append(" ").append(level);

			}
		}

		String enchantmentsString = enchantsBuilder.toString();
		if (!enchantmentsString.isEmpty()) {
			loreLines.add(enchantmentsString);
		}

		int stackSize = stack.getCount();
		int componentCount = stack.getComponents().size();
		CustomModelDataComponent cmd = stack.get(DataComponentTypes.CUSTOM_MODEL_DATA);
		Integer customModelData = (cmd != null && !cmd.floats().isEmpty()) ? Math.round(cmd.floats().get(0)) : null;

		ScanInput input = new ScanInput(
				noColorName,
				loreLines,
				materialId,
				enchantmentsString,
				stackSize,
				slot.id,
				componentCount,
				customModelData);

		pl.bkubiak.bkrynek.client.market.ItemExtractor.enrich(input, stack);
		ScanResult result = pl.bkubiak.bkrynek.client.market.CleanMarketEngine.evaluate(slot);
		updateCache(slot.id, stack, result);

		if (result.highlight) {
			renderMatch(context, slot, result);
			return true;
		}

		return false;
	}

	private void updateCache(int id, ItemStack stack, ScanResult result) {
		if (lastStacks != null && id >= 0 && id < lastStacks.length) {
			lastStacks[id] = stack.copy();
			lastResults[id] = result;
		}
	}

	private void renderMatch(DrawContext context, Slot slot, ScanResult result) {
		int realX = this.x + slot.x;
		int realY = this.y + slot.y;

		int baseColor = result.color;

		int borderColor = (0xCC << 24) | (baseColor & 0x00FFFFFF);
		int fillColor = (0x35 << 24) | (baseColor & 0x00FFFFFF);

		var profile = BkRynekClient.findServerEntryByProfile(ClientPriceListManager.getActiveProfile());
        String mode = profile == null ? "Border" : profile.highlightMode;
        if ("None".equalsIgnoreCase(mode)) return;
        LegacySlotHighlight.drawRoundedRect(context, realX, realY, 16, 16, 3, fillColor);
		LegacySlotHighlight.drawRoundedRectOutline(context, realX, realY, 16, 16, 3, borderColor);
	}

	private boolean isEnchantmentLine(String lower) {
		return lower.startsWith("protection") ||
				lower.startsWith("fire protection") ||
				lower.startsWith("blast protection") ||
				lower.startsWith("projectile protection") ||
				lower.startsWith("feather falling") ||
				lower.startsWith("respiration") ||
				lower.startsWith("aqua affinity") ||
				lower.startsWith("depth strider") ||
				lower.startsWith("frost walker") ||
				lower.startsWith("soul speed") ||
				lower.startsWith("swift sneak") ||
				lower.startsWith("thorns") ||
				lower.startsWith("sharpness") ||
				lower.startsWith("smite") ||
				lower.startsWith("bane of arthropods") ||
				lower.startsWith("fire aspect") ||
				lower.startsWith("knockback") ||
				lower.startsWith("looting") ||
				lower.startsWith("sweeping edge") ||
				lower.startsWith("efficiency") ||
				lower.startsWith("silk touch") ||
				lower.startsWith("unbreaking") ||
				lower.startsWith("fortune") ||
				lower.startsWith("power") ||
				lower.startsWith("punch") ||
				lower.startsWith("flame") ||
				lower.startsWith("infinity") ||
				lower.startsWith("luck of the sea") ||
				lower.startsWith("lure") ||
				lower.startsWith("multishot") ||
				lower.startsWith("piercing") ||
				lower.startsWith("quick charge") ||
				lower.startsWith("channeling") ||
				lower.startsWith("impaling") ||
				lower.startsWith("loyalty") ||
				lower.startsWith("riptide") ||
				lower.startsWith("mending") ||
				lower.startsWith("curse of binding") ||
				lower.startsWith("curse of vanishing") ||
				lower.startsWith("density") ||
				lower.startsWith("breach") ||
				lower.startsWith("wind burst");
	}

}
