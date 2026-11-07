package pl.bkubiak.bkrynek.client.util;

import net.minecraft.client.MinecraftClient;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;
import pl.bkubiak.bkrynek.client.BkRynekClient;
import pl.bkubiak.bkrynek.client.market.CleanMarketEngine;
import pl.bkubiak.bkrynek.client.market.clean.*;
import pl.bkubiak.bkrynek.core.config.ServerEntry;
import pl.bkubiak.bkrynek.core.manager.ClientPriceListManager;
import java.util.List;

public final class SearchAutomationController {
 private static final AutoSellController SELL=new AutoSellController();
 private static final AutoMarketController BUY=new AutoMarketController(SELL);
 private static long lastSync;
 private static long generation;
 public static long generation(){return generation;}
 public static void forceMarketOpen(){BUY.forceMarketOpen();}
 public static class SnipeEntry {
  public final String name; public final double price; public final int count; public final long timestamp;
  SnipeEntry(AutoMarketController.SnipeEntry e){name=e.name;price=e.price;count=e.count;timestamp=e.timestamp;}
 }
 private static ServerEntry profile(){return BkRynekClient.findServerEntryByProfile(ClientPriceListManager.getActiveProfile());}
 private static int n(Integer n,int fallback){return n==null?fallback:n;}
 private static boolean yes(Boolean value){return Boolean.TRUE.equals(value);}
 private static void sync(){
  ServerEntry p=profile();if(p==null)return;
  BUY.setEntries(CleanMarketEngine.allEntries());BUY.setSumMode(!yes(p.unitMode));
  BUY.setLoreRegex(p.loreRegex);BUY.setLoreSellerRegex(p.loreSellerRegex);
  BUY.setMarketCommand(p.marketCommands==null||p.marketCommands.isEmpty()?"/ah":p.marketCommands.getFirst());
  boolean special=yes(p.rapyMode)||yes(p.minestarMode);
  BUY.setRapyMode(yes(p.rapyMode));BUY.setMinestarMode(yes(p.minestarMode));BUY.setIgnoreMarketTitle(special||yes(p.ignoreMarketTitle));
  String address=BkRynekClient.getServerAddress().toLowerCase(java.util.Locale.ROOT);
  boolean anarchia=!special&&(address.contains("anarchia.gg")||address.contains("anarchia.pl"));
  BUY.setIsAnarchia(anarchia);BUY.setSortingSlot(anarchia?53:n(p.sortingSlot,-1));BUY.setNextPageSlot(anarchia?51:n(p.marketNextPageSlot,53));
  BUY.setSortingKeyword(anarchia?"nowsze":p.sortingKeyword);BUY.setAggressiveMode(anarchia||yes(p.aggressiveAnarchiaMode));
  BUY.setConfirmDelayMs(n(p.marketConfirmDelayMs,173));BUY.setConfirmAttempts(n(p.confirmAttempts,1));
  BUY.setRefreshDelayMs(n(p.marketNextDelayMs,77));BUY.setRestartDelayMs(n(p.marketRestartDelayMs,1500));
  BUY.setRefreshSlot(n(p.refreshSlot,51));BUY.setConfirmSlot(n(p.confirmSlot,10));BUY.setConfirmItemName(p.confirmItemName);
  BUY.setCustomMarketTitle(p.marketGuiTitle);BUY.setMinestarSlots(n(p.minestarNextSlot,53),n(p.minestarPrevSlot,52));
  BUY.setScannerDebug(yes(p.debugScreenInfo));BUY.debugMode=yes(p.debugScreenInfo);
  String webhook=p.webhookUrl==null||p.webhookUrl.isBlank()?BkRynekClient.serversConfig.discordWebhookUrl:p.webhookUrl;
  BUY.setWebhookUrl(webhook);BUY.setWebhookScreenshot(yes(p.webhookScreenshot));SELL.setWebhookUrl(webhook);
  SELL.setAutoSellEnabled(yes(p.autoSellEnabled));SELL.setAutoRepairEnabled(yes(p.autoRepair));SELL.setRepairCommand(p.repairCommand);
  SELL.setMinestarSellMode(special);SELL.setMinestarConfirmationMode(yes(p.minestarMode));SELL.setSellIntervalMs((long)(p.sellInterval*1000));SELL.setSellTaxPercent(p.sellTax);SELL.setSellCommandTemplate(p.sellCommand);SELL.setScanner(BUY.getScanner());
  lastSync=System.currentTimeMillis();
 }
 public static void refreshSettings(){sync();BUY.notifyRegistryChanged();if(isActive()&&profile()!=null){if(yes(profile().autoJump))AfkController.enable();else AfkController.disable();}}
 public static void start(int pages){sync();BUY.start();var mc=MinecraftClient.getInstance();var p=profile();if(!(mc.currentScreen instanceof net.minecraft.client.gui.screen.ingame.HandledScreen<?>)&&mc.player!=null&&p!=null&&!yes(p.rapyMode)&&!yes(p.minestarMode))BUY.forceMarketOpen();if(p!=null&&yes(p.autoJump))AfkController.enable();pl.bkubiak.bkrynek.client.keybinding.ToggleScanner.scanningEnabled=true;}
 public static void cancel(){generation++;LobbyAutomationController.stopAll();ReconnectController.cancel();BUY.cancel();pl.bkubiak.bkrynek.client.keybinding.ToggleScanner.scanningEnabled=false;AfkController.disable();}
 public static boolean isActive(){return BUY.isActive();}
 public static boolean isInsideConfirmScreen(){return BUY.isInsideConfirmScreen();}
 public static void onScreenRender(Text title,ScreenHandler handler,List<Slot> slots){BUY.onScreenRender(title,handler,slots);}
 public static boolean isMinestarMode(){var p=profile();return p!=null&&yes(p.minestarMode);}
 public static void onServerPacket(net.minecraft.network.packet.Packet<?> packet,Object connection){
  var mc=MinecraftClient.getInstance();
  mc.execute(()->{
   if(connection!=mc.getNetworkHandler()||connection==null||!isMinestarMode())return;
   sync();
   var history=AutoMarketHistoryManager.getInstance();
   history.onPacket(packet);
   history.handleMinestarPacket(packet,connection,profile().sellTax,message->{
    SELL.onMinestarEvent(message.event());
    if(message.chat())BUY.onMinestarChatMessage(message.text(),message.event());
   });
  });
 }
 public static void onChatMessage(Text text,boolean overlay){
  if(isMinestarMode())return;
  if(text==null || pl.bkubiak.bkrynek.client.market.clean.MarketFeedback.isLocal(text.getString()))return;
  AutoMarketHistoryManager.getInstance().onPacket(new net.minecraft.network.packet.s2c.play.GameMessageS2CPacket(text,overlay));
  BUY.onChatMessage(text,overlay);
 }
 public static void onTitleMessage(Text text){if(text==null)return;if(isMinestarMode()){
  var event=MinestarMessages.parse(text.getString());
  if(event!=null&&event.kind()==MinestarMessages.Kind.LIMIT){sync();SELL.onMinestarEvent(event);}return;
 }String clean=ItemStackExtractor.toReadablePlain(text).trim().toLowerCase(java.util.Locale.ROOT);if(clean.isEmpty())return;SELL.onTitleMessage(clean);BUY.onTitleMessage(clean);}
 public static void onTick(){if(BkRynekClient.serversConfig==null)return;if(System.currentTimeMillis()-lastSync>500)sync();BUY.onTick();}
 public static void onScreenClosed(){BUY.onScreenClosed();}
 public static void restartScan(long now,int delay,boolean hard){BUY.restartScan(now,delay,hard);}
 public static void resetSessionStats(){BUY.resetSessionStats();SELL.resetSessionStats();}
 public static void shutdown(){BUY.shutdown();ClientAsyncExecutor.shutdown();}
 public static boolean isItemFailed(int slot){return false;}
 public static void sendFeedback(String message,int color){BUY.sendFeedback(message);}
 public static long getMarketContinuousOpenTime(){return BUY.getMarketContinuousOpenTime();}
 public static int getSessionBought(){return BUY.getSessionBought();}
 public static int getSessionSold(){return AutoMarketHistoryManager.getInstance().getSoldCount();}
 public static int getSessionListed(){return AutoMarketHistoryManager.getInstance().getListedCount();}
 public static double getSessionProfit(){return BUY.getSessionProfit();}
 public static double getCurrentBalance(){return ScoreboardUtility.getBalance();}
 public static long getSessionStartTime(){return BUY.getSessionStartTime();}
 public static String getLastKnownItem(){return BUY.getLastKnownItem();}
 public static String getLastKnownPrice(){return BUY.getLastKnownPrice();}
 public static String getCurrentStatus(){return BUY.getCurrentStatus();}
 public static List<SnipeEntry> getSnipeHistory(){return BUY.getSnipeHistory().stream().map(SnipeEntry::new).toList();}
}
