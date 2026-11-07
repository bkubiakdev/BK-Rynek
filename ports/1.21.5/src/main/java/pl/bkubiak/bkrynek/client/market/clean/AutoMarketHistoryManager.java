package pl.bkubiak.bkrynek.client.market.clean;

import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.GameMessageS2CPacket;
import java.util.ArrayList;
import java.util.List;

public class AutoMarketHistoryManager {

    private static AutoMarketHistoryManager instance = new AutoMarketHistoryManager();

    private int boughtCount = 0;
    private int soldCount = 0;
    private int listedCount = 0;
    private double totalProfit = 0;
    private double totalSpent = 0, totalRevenue = 0;
    private double walletBalance = -1;
    private long startTime;
    private final List<HistoryEntry> history = new java.util.concurrent.CopyOnWriteArrayList<>();

    public record HistoryEntry(String name, double price, int count, net.minecraft.item.ItemStack stack,
            String wallet) {
    }

    public static String formatPrice(double value) {
        double absVal = Math.abs(value);
        String suffix = "";
        double displayVal = absVal;
        if (absVal >= 1_000_000_000) {
            displayVal /= 1_000_000_000;
            suffix = "MLD";
        } else if (absVal >= 1_000_000) {
            displayVal /= 1_000_000;
            suffix = "M";
        } else if (absVal >= 1_000) {
            displayVal /= 1_000;
            suffix = "K";
        }
        String formatted = String.format(java.util.Locale.US, "%.2f", displayVal);
        if (formatted.contains(".")) {
            formatted = formatted.replaceAll("0+$", "").replaceAll("\\.$", "");
        }
        return (value < 0 ? "-" : "") + formatted + suffix;
    }

    public static double parsePrice(String raw) {
        if (raw == null || raw.isEmpty())
            return -1;
        String clean = raw.trim().toLowerCase().replace(",", ".");
        clean = clean.replaceAll("[^0-9.kmld]", "");

        double multiplier = 1.0;
        if (clean.endsWith("mld")) {
            multiplier = 1_000_000_000.0;
            clean = clean.substring(0, clean.length() - 3);
        } else if (clean.endsWith("m")) {
            multiplier = 1_000_000.0;
            clean = clean.substring(0, clean.length() - 1);
        } else if (clean.endsWith("k")) {
            multiplier = 1000.0;
            clean = clean.substring(0, clean.length() - 1);
        }

        clean = clean.replaceAll("[^0-9.]", "");
        try {
            return Double.parseDouble(clean) * multiplier;
        } catch (Exception e) {
            return -1;
        }
    }

    public void addSnipeEntry(String name, double price, int count, net.minecraft.item.ItemStack stack,
            String wallet) {
        addSnipeEntry(name, price, count, stack, wallet, true);
    }

    public void addSnipeEntry(String name, double price, int count, net.minecraft.item.ItemStack stack,
            String wallet, boolean accountTransaction) {
        if (accountTransaction) {
            incrementBought();
            addProfit(-price);
        }
        history.add(0, new HistoryEntry(name, price, count, stack.copy(), wallet));
        if (history.size() > 5) {
            history.remove(history.size() - 1);
        }
    }

    private final MinestarPacketRouter minestarPackets = new MinestarPacketRouter();

    public void handleMinestarPacket(Packet<?> packet, Object connection, double tax,
            java.util.function.Consumer<MinestarPacketRouter.Message> consumer) {
        minestarPackets.accept(packet, connection, message -> {
            var event = message.event();
            if (event != null) {
                switch (event.kind()) {
                    case PURCHASE -> { incrementBought(); addProfit(-event.amount()); }
                    case LISTING -> incrementListed();
                    case SALE -> { incrementSold(); decrementListed(); addProfit(event.proceeds(tax)); }
                    case LIMIT -> { }
                }
            }
            consumer.accept(message);
        });
    }

    public void onPacket(Packet<?> p) {
        if (p instanceof GameMessageS2CPacket packet) {
            double balance=ScoreboardUtility.parseBalanceLine(packet.content().getString());
            if(balance>=0)walletBalance=balance;
        }
    }

    public AutoMarketHistoryManager() {
        instance = this;
        this.startTime = System.currentTimeMillis();

    }

    public List<HistoryEntry> getHistory() {
        return history;
    }

    public static AutoMarketHistoryManager getInstance() {
        return instance;
    }

    public int getBoughtCount() {
        return boughtCount;
    }

    public int getSoldCount() {
        return soldCount;
    }

    public int getListedCount() {
        return listedCount;
    }

    public double getTotalProfit() {
        return totalProfit;
    }

    public double getWalletBalance() {
        if(net.minecraft.client.MinecraftClient.getInstance().world==null)return -1;
        double current = ScoreboardUtility.getBalance();
        if (current >= 0) {
            this.walletBalance = current;
        }
        return walletBalance;
    }

    public void setWalletBalance(double walletBalance) {
        this.walletBalance = walletBalance;
    }

    public void addProfit(double amount) {
        if(!Double.isFinite(amount))return;
        this.totalProfit += amount;
        if(amount<0)totalSpent-=amount;else totalRevenue+=amount;
    }

    public double getTotalSpent(){return totalSpent;}
    public double getTotalRevenue(){return totalRevenue;}

    public void incrementBought() {
        this.boughtCount++;
    }

    public void incrementSold() {
        this.soldCount++;
    }

    public void incrementListed() {
        this.listedCount++;
    }

    public void decrementListed() {
        if (this.listedCount > 0)
            this.listedCount--;
    }

    public void resetStats() {
        this.boughtCount = 0;
        this.soldCount = 0;
        this.listedCount = 0;
        this.totalProfit = 0;
        this.totalSpent = 0;this.totalRevenue = 0;
        this.history.clear();
        this.startTime = System.currentTimeMillis();
        MarketNotifications.INSTANCE.addNotificationOther(
            NotificationType.SUCCESS,
            "Auto-Market", Localizator.translate(
                "modules.notifications.auto_market.stats_reset"));
    }

    public long getStartTime() {
        return startTime;
    }
}


