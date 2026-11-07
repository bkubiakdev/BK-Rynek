package pl.bkubiak.bkrynek.client.market.clean;

import net.minecraft.client.MinecraftClient;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.SlotActionType;
import java.util.List;

public final class AutoSellController {

    private boolean pauseActive = false;
    private long lastPauseMs = 0;
    private long lastInventoryScanMs = 0;
    private boolean marketLimitReached = false;
    private AutoMarketController controller;
    private List<PriceEntry> lastKnownEntries = new java.util.ArrayList<>();

    private String pendingSellCommand = null;
    private long pendingSellDelay = 150;
    private long lastActionMs = 0;
    private int pendingSlotId = -1;
    private String pendingExpectedName = null;

    private enum SplitState { IDLE, OPENING, SPLITTING, VERIFYING, CLOSING }
    private SplitState splitState = SplitState.IDLE;
    private long splitStateMs = 0;
    private int splitSourceIndex = -1;
    private int splitHotbarSlot = -1;
    private int splitKeepCount = 0;
    private String splitItemName = null;
    private double splitSellPrice = 0;
    private boolean splitNeedsRepair = false;

    private String lastListingItemName = "";
    private double lastListingPrice = 0;
    private int lastListingAmount = 0;

    private int sessionListed = 0;
    private int sessionSold = 0;
    private double sessionProfit = 0;

    private static final String DEFAULT_SELL_COMMAND = "wystaw {quantity} {price}";
    private String sellCommandTemplate = DEFAULT_SELL_COMMAND;
    private boolean minestarSellMode = false;
    private boolean minestarConfirmationMode = false;
    private int minestarMarketLimit;
    private boolean autoRepairEnabled = false;
    private String repairCommand = "repair";
    private String webhookUrl = "";
    private long sellIntervalMs = 1000;
    private boolean autoSellEnabled = false;
    private double sellTaxPercent = 2.0;
    private AutoMarketScanner scanner = new AutoMarketScanner();

    private static final long PAUSE_INTERVAL_MS = 10_000;
    private static final long MINESTAR_SPLIT_OPEN_DELAY_MS = 350;

    public AutoSellController() {
    }


    public void setSellCommandTemplate(String template) {
        this.sellCommandTemplate = template;
    }

    private String effectiveSellCommandTemplate() {
        String template = sellCommandTemplate == null ? "" : sellCommandTemplate.trim();
        if (template.isEmpty()) {
            return DEFAULT_SELL_COMMAND;
        }
        return template;
    }

    public void setMinestarSellMode(boolean enabled) {
        this.minestarSellMode = enabled;
    }

    public void setMinestarConfirmationMode(boolean enabled) {
        this.minestarConfirmationMode = enabled;
    }

    public void setAutoSellEnabled(boolean enabled) {
        this.autoSellEnabled = enabled;
    }

    public boolean isAutoSellEnabled() {
        return autoSellEnabled;
    }

    public void setAutoRepairEnabled(boolean enabled) {
        this.autoRepairEnabled = enabled;
    }

    public void setRepairCommand(String cmd) {
        this.repairCommand = cmd;
    }

    public void setWebhookUrl(String v) {
        this.webhookUrl = v;
    }

    public void setSellIntervalMs(long ms) {
        this.sellIntervalMs = ms;
    }

    public void setSellTaxPercent(double percent) {
        this.sellTaxPercent = Math.max(0.0, Math.min(100.0, percent));
    }

    public void setController(AutoMarketController controller) {
        this.controller = controller;
    }

    public void setScanner(AutoMarketScanner scanner) {
        this.scanner = scanner;
    }


    public boolean isPauseActive() {
        return pauseActive;
    }

    public boolean isMarketLimitReached() {
        return marketLimitReached;
    }

    public String getPendingSellCommand() {
        return pendingSellCommand;
    }

    public int getSessionListed() {
        if (minestarConfirmationMode) return AutoMarketHistoryManager.getInstance().getListedCount();
        return sessionListed;
    }

    public int getSessionSold() {
        if (minestarConfirmationMode) return AutoMarketHistoryManager.getInstance().getSoldCount();
        return sessionSold;
    }

    public double getSessionProfit() {
        if (minestarConfirmationMode) return AutoMarketHistoryManager.getInstance().getTotalProfit();
        return sessionProfit;
    }


    public boolean onTick(List<PriceEntry> entries) {
        this.lastKnownEntries = entries;
        long now = System.currentTimeMillis();
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null)
            return false;

        if (splitState != SplitState.IDLE) {
            tickSplitStateMachine(client, now);
            return true;
        }

        if (pendingSellCommand != null) {
            if (now - lastActionMs > pendingSellDelay) {
                if (client.currentScreen != null) {
                    return true;
                }

                if (pendingSlotId >= 0 && pendingExpectedName != null) {
                    ItemStack currentStack = client.player.getInventory().getStack(pendingSlotId);
                    String currentName = currentStack.isEmpty() ? "" : currentStack.getName().getString();
                    if (!currentName.equals(pendingExpectedName)) {
                        pendingSellCommand = null;
                        pendingSlotId = -1;
                        pendingExpectedName = null;
                        lastInventoryScanMs = 0;
                        return true;
                    }
                    if (pendingSlotId < 9) {
                        client.player.getInventory().setSelectedSlot(pendingSlotId);
                    }
                }

                if (client.player.networkHandler != null) {
                    String cmd = pendingSellCommand;
                    if (cmd.startsWith("/"))
                        cmd = cmd.substring(1);
                    client.player.networkHandler.sendChatCommand(cmd);
                }
                pendingSellCommand = null;
                pendingSlotId = -1;
                pendingExpectedName = null;
                pendingSellDelay = 500;
                lastActionMs = now;
            }
            return true;
        }

        if (pauseActive) {
            if (marketLimitReached) {
                pauseActive = false;
                sendFeedback("&cOsi\u0105gni\u0119to limit wystawionych produkt\u00F3w! Wznawiam kupowanie...");
                if (controller != null) {
                    controller.restartScan(now, 0, true);
                }
                return false;
            }

            long pauseElapsed = now - lastPauseMs;

            if (client.currentScreen != null) {
                if (pauseElapsed > 500 && pauseElapsed % 500 < 50) {
                    client.execute(() -> {
                        if (client.player != null) {
                            client.player.closeHandledScreen();
                            client.setScreen(null);
                        }
                    });
                }
                if (pauseElapsed > 3000) {
                    pauseActive = false;
                    if (controller != null) {
                        controller.restartScan(now);
                    }
                }
                return true;
            }

            if (now >= lastInventoryScanMs && pauseElapsed > sellIntervalMs) {
                scanInventoryAndSell(entries);
            }

            boolean hasMore = hasItemsToSell(entries);
            if ((!hasMore && pendingSellCommand == null && pauseElapsed > sellIntervalMs + 500)
                    || pauseElapsed > 30000) {
                pauseActive = false;
                if (controller != null) {
                    controller.restartScan(now);
                }
            }
            return true;
        }

        if (client.currentScreen == null) {
            if (now >= lastInventoryScanMs + sellIntervalMs) {
                if (!marketLimitReached) {
                    scanInventoryAndSell(entries);
                }
            }
        }

        return false;
    }


    public boolean shouldTriggerPause(long marketContinuousOpenTime, long lastActionMs) {
        long now = System.currentTimeMillis();
        return !pauseActive && !marketLimitReached
                && (now - marketContinuousOpenTime > 5000)
                && now - lastPauseMs > PAUSE_INTERVAL_MS;
    }

    public void startPause() {
        pauseActive = true;
        lastPauseMs = System.currentTimeMillis();
    }


    private void scanInventoryAndSell(List<PriceEntry> entries) {
        if (marketLimitReached)
            return;

        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null)
            return;

        var inv = client.player.getInventory();
        for (int i = 0; i < 36; i++) {
            ItemStack stack = inv.getStack(i);
            if (stack.isEmpty())
                continue;

            for (PriceEntry entry : entries) {
                if (!entry.isSellEnabled() || entry.getSellPrice() <= 0)
                    continue;
                if (!scanner.matchesForSell(stack, entry))
                    continue;

                int sellQuantity = Math.max(1, entry.getMinSellCount());
                if (stack.getCount() < sellQuantity)
                    continue;

                boolean needsRepair = autoRepairEnabled && stack.isDamageable()
                        && stack.getDamage() > 0;

                lastListingItemName = stack.getName().getString();
                lastListingPrice = entry.getSellPrice();
                lastListingAmount = sellQuantity;

                if (minestarSellMode && stack.getCount() > sellQuantity) {
                    splitState = SplitState.OPENING;
                    splitStateMs = System.currentTimeMillis();
                    splitSourceIndex = i;
                    splitHotbarSlot = i < 9 ? i : 0;
                    splitKeepCount = sellQuantity;
                    splitItemName = stack.getName().getString();
                    splitSellPrice = entry.getSellPrice();
                    splitNeedsRepair = needsRepair;
                    return;
                }

                int hotbarSlot = i < 9 ? i : 0;
                if (i < 9) {
                    client.player.getInventory().setSelectedSlot(i);
                } else {
                    client.player.getInventory().setSelectedSlot(0);
                    if (client.interactionManager != null) {
                        int syncId = client.player.playerScreenHandler.syncId;
                        client.interactionManager.clickSlot(syncId, i, 0,
                                SlotActionType.SWAP, client.player);
                    }
                }

                String template = effectiveSellCommandTemplate();
                String cmd = template
                        .replace("{quantity}", String.valueOf(sellQuantity))
                        .replace("{price}", String.valueOf((int) entry.getSellPrice()));
                if (cmd.startsWith("/"))
                    cmd = cmd.substring(1);

                if (needsRepair) {
                    String repCmd = repairCommand;
                    if (repCmd.startsWith("/"))
                        repCmd = repCmd.substring(1);
                    client.player.networkHandler.sendChatCommand(repCmd);
                    pendingSellCommand = cmd;
                    pendingSellDelay = sellIntervalMs + 300;
                } else {
                    pendingSellCommand = cmd;
                    pendingSellDelay = sellIntervalMs;
                }

                lastActionMs = System.currentTimeMillis();
                lastInventoryScanMs = lastActionMs + sellIntervalMs;
                pendingSlotId = i < 9 ? i : 0;
                pendingExpectedName = stack.getName().getString();

                return;
            }
        }

    }

    private void tickSplitStateMachine(MinecraftClient client, long now) {
        if (client.player == null) { resetSplit(); return; }

        if (now - splitStateMs > 4000 && splitState != SplitState.OPENING) {
            sendFeedback("&cSplit timeout \u2014 anuluj\u0119 sprzeda\u017C tej partii.");
            if (client.currentScreen instanceof net.minecraft.client.gui.screen.ingame.InventoryScreen) {
                client.player.closeHandledScreen();
            }
            resetSplit();
            lastInventoryScanMs = now + sellIntervalMs;
            return;
        }

        switch (splitState) {
            case OPENING -> {
                if (!(client.currentScreen instanceof net.minecraft.client.gui.screen.ingame.InventoryScreen)) {
                    client.setScreen(new net.minecraft.client.gui.screen.ingame.InventoryScreen(client.player));
                    splitStateMs = now;
                } else {
                    if (now - splitStateMs < MINESTAR_SPLIT_OPEN_DELAY_MS) {
                        return;
                    }
                    splitState = SplitState.SPLITTING;
                    splitStateMs = now;
                }
            }
            case SPLITTING -> {
                if (!(client.currentScreen instanceof net.minecraft.client.gui.screen.ingame.InventoryScreen)) {
                    splitState = SplitState.OPENING;
                    splitStateMs = now;
                    return;
                }
                if (!performSplitClicks(client)) {
                    sendFeedback("&cBrak wolnego slotu na split \u2014 pomijam.");
                    client.player.closeHandledScreen();
                    resetSplit();
                    lastInventoryScanMs = now + sellIntervalMs;
                    return;
                }
                splitState = SplitState.VERIFYING;
                splitStateMs = now;
            }
            case VERIFYING -> {
                ItemStack held = client.player.getInventory().getStack(splitHotbarSlot);
                if (!held.isEmpty() && held.getName().getString().equals(splitItemName)
                        && held.getCount() == splitKeepCount) {
                    splitState = SplitState.CLOSING;
                    splitStateMs = now;
                }
            }
            case CLOSING -> {
                if (client.currentScreen instanceof net.minecraft.client.gui.screen.ingame.InventoryScreen) {
                    client.player.closeHandledScreen();
                    return;
                }
                if (splitHotbarSlot < 9) {
                    client.player.getInventory().setSelectedSlot(splitHotbarSlot);
                }

                String cmd = effectiveSellCommandTemplate()
                        .replace("{quantity}", String.valueOf(splitKeepCount))
                        .replace("{price}", String.valueOf((int) splitSellPrice));
                if (cmd.startsWith("/")) cmd = cmd.substring(1);

                if (splitNeedsRepair) {
                    String repCmd = repairCommand.startsWith("/") ? repairCommand.substring(1) : repairCommand;
                    client.player.networkHandler.sendChatCommand(repCmd);
                    pendingSellDelay = sellIntervalMs + 300;
                } else {
                    pendingSellDelay = sellIntervalMs;
                }
                pendingSellCommand = cmd;
                pendingSlotId = splitHotbarSlot;
                pendingExpectedName = splitItemName;
                lastActionMs = now;
                lastInventoryScanMs = now + sellIntervalMs;
                resetSplit();
            }
            default -> resetSplit();
        }
    }

    private boolean performSplitClicks(MinecraftClient client) {
        var inv = client.player.getInventory();
        int syncId = client.player.currentScreenHandler.syncId;

        if (splitSourceIndex >= 9 && splitSourceIndex != splitHotbarSlot) {
            int srcScreen = hotbarToScreenSlot(splitSourceIndex);
            client.interactionManager.clickSlot(syncId, srcScreen, splitHotbarSlot,
                    SlotActionType.SWAP, client.player);
        }

        ItemStack source = inv.getStack(splitHotbarSlot);
        if (source.isEmpty() || source.getCount() <= splitKeepCount)
            return true;

        int emptyInvIndex = -1;
        for (int s = 0; s < 36; s++) {
            if (s == splitHotbarSlot) continue;
            if (inv.getStack(s).isEmpty()) { emptyInvIndex = s; break; }
        }
        if (emptyInvIndex == -1)
            return false;

        int sourceSlot = hotbarToScreenSlot(splitHotbarSlot);
        int emptySlot = hotbarToScreenSlot(emptyInvIndex);

        client.interactionManager.clickSlot(syncId, sourceSlot, 0, SlotActionType.PICKUP, client.player);
        for (int k = 0; k < splitKeepCount; k++) {
            client.interactionManager.clickSlot(syncId, sourceSlot, 1, SlotActionType.PICKUP, client.player);
        }
        client.interactionManager.clickSlot(syncId, emptySlot, 0, SlotActionType.PICKUP, client.player);
        return true;
    }

    private void resetSplit() {
        splitState = SplitState.IDLE;
        splitStateMs = 0;
        splitSourceIndex = -1;
        splitHotbarSlot = -1;
        splitKeepCount = 0;
        splitItemName = null;
        splitSellPrice = 0;
        splitNeedsRepair = false;
    }

    private int hotbarToScreenSlot(int invIndex) {
        return invIndex < 9 ? 36 + invIndex : invIndex;
    }

    public boolean hasItemsToSell(List<PriceEntry> entries) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null)
            return false;

        var inv = client.player.getInventory();
        for (int i = 0; i < 36; i++) {
            ItemStack stack = inv.getStack(i);
            if (stack.isEmpty())
                continue;

            for (PriceEntry entry : entries) {
                if (!entry.isSellEnabled() || entry.getSellPrice() <= 0)
                    continue;
                if (!scanner.matchesForSell(stack, entry))
                    continue;

                int sellQuantity = Math.max(1, entry.getMinSellCount());
                if (stack.getCount() >= sellQuantity)
                    return true;
            }
        }
        return false;
    }


    private boolean isMarketLimitText(String cleanTextLower) {
        String normalized = normalizeSignalText(cleanTextLower);
        if (normalized.contains("limit itemow")
                || normalized.contains("limit produktow")
                || normalized.contains("limit wystawionych")
                || normalized.contains("osiagnales limit")
                || (normalized.contains("osiagn") && normalized.contains("limit"))) {
            return true;
        }
        return cleanTextLower.contains("limit produkt\u00F3w")
                || cleanTextLower.contains("limit wystawionych")
                || cleanTextLower.contains("osi\u0105gn\u0105\u0142e\u015B limit")
                || cleanTextLower.contains("osiagnales limit")
                || cleanTextLower.contains("limit mo\u017Cesz zwi\u0119kszy\u0107")
                || cleanTextLower.contains("limit mozesz zwiekszyc")
                || (cleanTextLower.contains("osiagn") && cleanTextLower.contains("limit"));
    }

    private String normalizeSignalText(String text) {
        String clean = ItemStackExtractor.toReadablePlain(text == null ? "" : text).toLowerCase(java.util.Locale.ROOT);
        clean = java.text.Normalizer.normalize(clean, java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        clean = replacePolishLetters(clean);
        return clean
                .replace('\u0142', 'l')
                .replace('\u0141', 'L')
                .replace('\u0105', 'a')
                .replace('\u0119', 'e')
                .replace('\u00F3', 'o')
                .replace('\u0144', 'n')
                .replace('\u017C', 'z')
                .replace('\u017A', 'z')
                .replace('\u0107', 'c')
                .replace('\u015B', 's');
    }

    private String replacePolishLetters(String text) {
        if (text == null) {
            return "";
        }
        return text
                .replace('\u0142', 'l')
                .replace('\u0141', 'L')
                .replace('\u0105', 'a')
                .replace('\u0104', 'A')
                .replace('\u0107', 'c')
                .replace('\u0106', 'C')
                .replace('\u0119', 'e')
                .replace('\u0118', 'E')
                .replace('\u0144', 'n')
                .replace('\u0143', 'N')
                .replace('\u00f3', 'o')
                .replace('\u00d3', 'O')
                .replace('\u015b', 's')
                .replace('\u015a', 'S')
                .replace('\u017a', 'z')
                .replace('\u0179', 'Z')
                .replace('\u017c', 'z')
                .replace('\u017b', 'Z');
    }

    private void triggerMarketLimit() {
        marketLimitReached = true;
        pendingSellCommand = null;
        if (pauseActive) {
            sendFeedback("&cOsi\u0105gni\u0119to limit wystawionych produkt\u00F3w! Wznawiam kupowanie...");
            if (controller != null) {
                controller.restartScan(System.currentTimeMillis(), 0, true);
            }
        }
    }

    public void onTitleMessage(String cleanTextLower) {
        if (minestarConfirmationMode) return;
        String normalized = normalizeSignalText(cleanTextLower);
        if (isRapyTitleSale(normalized)) {
            onChatMessage(normalized);
            return;
        }
        if (isListingConfirmation(cleanTextLower)) {
            onChatMessage(cleanTextLower);
            return;
        }
        if (!minestarSellMode || marketLimitReached) {
            return;
        }
        if (isMarketLimitText(cleanTextLower)) {
            triggerMarketLimit();
        }
    }

    private boolean isRapyTitleSale(String normalizedText) {
        return normalizedText != null
                && normalizedText.contains("przedmiot zostal kupiony")
                && normalizedText.contains("za");
    }

    private boolean isListingConfirmation(String text) {
        String normalized = normalizeSignalText(text);
        return normalized.contains("wystawiono produkt")
                || normalized.contains("wystawiono przedmiot")
                || normalized.contains("successfully listed")
                || (normalized.contains("pomyslnie wystawiles")
                        && (normalized.contains("item") || normalized.contains("przedmiot") || normalized.contains("produkt")));
    }

    public void onChatMessage(String cleanTextLower) {
        if (minestarConfirmationMode) return;
        if (cleanTextLower.contains("[bk") || cleanTextLower.contains("bk rynek") || cleanTextLower.contains("bk sprzeda\u017C")) {
            return;
        }

        if (isMarketLimitText(cleanTextLower)) {
            triggerMarketLimit();
            return;
        }

        if (isListingConfirmation(cleanTextLower)) {
            if (!hasPendingListingContext()) {
                return;
            }
            sessionListed++;
            AutoMarketHistoryManager.getInstance().incrementListed();

            if (webhookUrl != null && !webhookUrl.isEmpty()) {
                String serverAddr = MinecraftClient.getInstance().getCurrentServerEntry() != null
                        ? MinecraftClient.getInstance().getCurrentServerEntry().address
                        : "local";

                DiscordWebhook.sendListingNotification(
                        webhookUrl, lastListingItemName, String.valueOf((int) lastListingPrice),
                        serverAddr,
                        lastListingAmount);
            }
            clearPendingListingContext();
            return;
        }

        boolean isError = cleanTextLower.contains("prawdopodobnie") || cleanTextLower.contains("usun")
                || cleanTextLower.contains("juz sprzedan" + "e") || cleanTextLower.contains("already sold");

        boolean isMinestarSale = (cleanTextLower.contains("tw\u00F3j przedmiot") || cleanTextLower.contains("twoj przedmiot"))
                && (cleanTextLower.contains("zosta\u0142 kupiony") || cleanTextLower.contains("zostal kupiony"));

        boolean rapyTitleSale = isRapyTitleSale(normalizeSignalText(cleanTextLower));
        if (!isError && (rapyTitleSale
                || cleanTextLower.contains("sprzedany") || (cleanTextLower.contains("bought") && !cleanTextLower.contains("you bought"))
                || cleanTextLower.contains("sold") || cleanTextLower.contains("dodane")
                || cleanTextLower.contains("zarobek") || cleanTextLower.contains("sprzedales")
                || cleanTextLower.contains("sprzedano") || isMinestarSale)) {
            sessionSold++;

            String profit = extractPrice(cleanTextLower);
            double profitValue = 0.0;
            if (!"???".equals(profit)) {
                profitValue = AutoMarketScanner
                        .parsePriceWithSuffix(profit);
                if (profitValue > 0) {
                    sessionProfit += profitValue;
                }
            }
            {
                AutoMarketHistoryManager historyManager = AutoMarketHistoryManager.getInstance();
                if (historyManager != null) {
                    historyManager.incrementSold();
                    historyManager.decrementListed();
                    if (profitValue > 0) {
                        historyManager.addProfit(profitValue);
                    }
                }
            }
            String msg = Localizator.translate("modules.notifications.auto_market.sold", profit);
            sendFeedback("\u00A7a" + msg);

            if (webhookUrl != null && !webhookUrl.isEmpty()) {
                String serverAddr = MinecraftClient.getInstance().getCurrentServerEntry() != null
                        ? MinecraftClient.getInstance().getCurrentServerEntry().address
                        : "local";

                String itemName = findItemNameByPrice(profit);

                DiscordWebhook.sendSaleNotification(
                        webhookUrl, profit,
                        serverAddr, itemName,
                        "---");
            }

            if (marketLimitReached) {
                marketLimitReached = false;
            }
        }
    }

    public void onMinestarEvent(MinestarMessages.Event event) {
        if (!minestarConfirmationMode || event == null) return;
        switch (event.kind()) {
            case PURCHASE -> { }
            case LIMIT -> {
                minestarMarketLimit = event.marketLimit();
                boolean first = !marketLimitReached;
                boolean wasPaused = pauseActive;
                marketLimitReached = true;
                pauseActive = false;
                pendingSellCommand = null;
                pendingSlotId = -1;
                pendingExpectedName = null;
                resetSplit();
                clearPendingListingContext();
                if (first) {
                    sendFeedback("\u00a7cLimit rynku: " + minestarMarketLimit + ". Wznawiam kupowanie.");
                    if (wasPaused && controller != null) {
                        controller.restartScan(System.currentTimeMillis(), 0, true);
                    }
                }
            }
            case LISTING -> {
                if (hasPendingListingContext() && lastListingAmount == event.quantity()
                        && (int) lastListingPrice == event.amount()
                        && webhookUrl != null && !webhookUrl.isEmpty()) {
                    DiscordWebhook.sendListingNotification(webhookUrl, lastListingItemName,
                            event.displayPrice(), minestarServerAddress(), event.quantity());
                }
                clearPendingListingContext();
            }
            case SALE -> {
                marketLimitReached = false;
                String proceeds = AutoMarketHistoryManager.formatPrice(event.proceeds(sellTaxPercent));
                sendFeedback("\u00a7a" + Localizator.translate("modules.notifications.auto_market.sold", proceeds));
                if (webhookUrl != null && !webhookUrl.isEmpty()) {
                    String itemName = null;
                    for (PriceEntry entry : lastKnownEntries) {
                        if (entry.isSellEnabled() && (int) entry.getSellPrice() == event.amount()) {
                            String storedName = entry.getName();
                            itemName = ItemStackExtractor.toReadablePlain(storedName == null ? ""
                                    : storedName.replaceAll("&(?=[0-9A-FK-ORXa-fk-orx])", "\u00a7"));
                            break;
                        }
                    }
                    DiscordWebhook.sendSaleNotification(webhookUrl, proceeds,
                            minestarServerAddress(), itemName, "---");
                }
            }
        }
    }

    private String minestarServerAddress() {
        var server = MinecraftClient.getInstance().getCurrentServerEntry();
        return server == null ? "local" : server.address;
    }

    private boolean hasPendingListingContext() {
        return lastListingAmount > 0
                && lastListingPrice > 0
                && lastListingItemName != null
                && !lastListingItemName.isBlank();
    }

    private void clearPendingListingContext() {
        lastListingItemName = "";
        lastListingPrice = 0;
        lastListingAmount = 0;
    }


    public void reset() {
        pauseActive = false;
        lastPauseMs = 0;
        lastInventoryScanMs = 0;
        marketLimitReached = false;
        pendingSellCommand = null;
        pendingSellDelay = 500;
        lastActionMs = 0;
        resetSplit();
    }

    public void resetSessionStats() {
        sessionListed = 0;
        sessionSold = 0;
        sessionProfit = 0;
    }

    private String findItemNameByPrice(String profitStr) {
        try {
            double profitVal = AutoMarketScanner
                    .parsePriceWithSuffix(profitStr);
            double taxFactor = 1.0 - (sellTaxPercent / 100.0);
            for (PriceEntry entry : lastKnownEntries) {
                if (entry.isSellEnabled() && Math.round(entry.getSellPrice() * taxFactor) == Math.round(profitVal)) {
                    return entry.getName();
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private String extractPrice(String msg) {
        try {
            java.util.regex.Pattern priorityPattern = java.util.regex.Pattern.compile(
                    "(?:dodane|profit|zarobek|otrzymasz|za|sold for)\\s*([\\d\\s.,]+[kKmMldLD]?)\\s*\\$");
            java.util.regex.Matcher priorityMatcher = priorityPattern.matcher(msg);
            if (priorityMatcher.find()) {
                return priorityMatcher.group(1).trim();
            }

            java.util.regex.Pattern minestarPattern = java.util.regex.Pattern.compile(
                    "(?:za)\\s*([0-9][0-9\\s.,]*[kKmMldLD]?)");
            java.util.regex.Matcher minestarMatcher = minestarPattern.matcher(msg);
            if (minestarMatcher.find()) {
                return minestarMatcher.group(1).trim();
            }

            java.util.regex.Pattern pattern = java.util.regex.Pattern.compile("([\\d\\s.,]+[kKmMldLD]?)\\s*\\$");
            java.util.regex.Matcher matcher = pattern.matcher(msg);
            if (matcher.find()) {
                return matcher.group(1).trim();
            }
        } catch (Exception ignored) {
        }
        return "???";
    }

    private void sendFeedback(String msg) {
        MarketFeedback.show(msg);
    }
}


