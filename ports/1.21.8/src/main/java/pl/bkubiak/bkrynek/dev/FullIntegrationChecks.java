package pl.bkubiak.bkrynek.dev;
import net.minecraft.text.Text;
import net.minecraft.component.DataComponentTypes;
import pl.bkubiak.bkrynek.client.market.*;
import pl.bkubiak.bkrynek.client.market.clean.AutoSellController;
import pl.bkubiak.bkrynek.client.util.*;
import pl.bkubiak.bkrynek.client.gui.MarketItemIcons;
import pl.bkubiak.bkrynek.core.config.PriceEntry;
import pl.bkubiak.bkrynek.market.ProfileCodec;
public final class FullIntegrationChecks {
 private static int checks;
 private static void check(boolean value,String name){if(!value)throw new AssertionError(name);checks++;System.out.println("FULL_INTEGRATION "+name);}
 private static Object field(Object target,String name)throws Exception{Class<?> c=target instanceof Class<?> type?type:target.getClass();var f=c.getDeclaredField(name);f.setAccessible(true);return f.get(target instanceof Class<?>?null:target);}
 public static void run()throws Exception{
  checks=0;var market=MarketService.shared();var original=ProfileCodec.decode(ProfileCodec.encodeLocal(market.profile()));
  try{
   market.stop();var p=ProfileCodec.decode(ProfileCodec.encodeLocal(original));p.rapyMode=true;p.minestarMode=false;p.aggressiveAnarchiaMode=false;p.autoJump=false;p.autoSellEnabled=false;market.update(p);
   SearchAutomationController.start(-1);var buy=field(SearchAutomationController.class,"BUY");
   check((boolean)field(buy,"sortingConfirmed"),"Rapy start does not force market open/reset sorting");
   var edited=ProfileCodec.decode(ProfileCodec.encodeLocal(market.profile()));edited.marketNextDelayMs=137;market.update(edited);check(market.running(),"Autosave keeps scanner running");
   check(market.profile().marketNextDelayMs==137,"Running scanner receives changed profile");
   var sell=(AutoSellController)field(SearchAutomationController.class,"SELL");sell.setMinestarSellMode(true);
   SearchAutomationController.onTitleMessage(Text.literal("Osiągnąłeś limit wystawionych przedmiotów"));check(sell.isMarketLimitReached(),"Title packet reaches sell limit handler");
   ReconnectController.setReconnecting(true);market.stop();check(!ReconnectController.isReconnecting()&&!market.running(),"Stop cancels scanner and reconnect continuation");
   var block=new PriceEntry();block.material="minecraft:stone";block.enchantments.put("minecraft:unbreaking",3);var profile=ProfileCodec.decode(ProfileCodec.encodeLocal(market.profile()));profile.prices.clear();profile.prices.add(block);market.update(profile);
   check(CleanMarketEngine.allEntries().getFirst().getEnchantments().isEmpty(),"Block enchant requirements match Full deserializer");
   var icon=new PriceEntry();icon.material="minecraft:leather_helmet";icon.customModelData=42;icon.dyeColor=0x123456;var stack=MarketItemIcons.of(icon);
   check(stack.get(DataComponentTypes.CUSTOM_MODEL_DATA)!=null,"Registry icon retains custom model");check(stack.get(DataComponentTypes.DYED_COLOR)!=null,"Registry icon retains dye");
   icon.material="minecraft:player_head";icon.headTextureValue="eyJ0ZXh0dXJlcyI6e319";check(MarketItemIcons.of(icon).get(DataComponentTypes.PROFILE)!=null,"Registry icon retains head profile");
   var h=pl.bkubiak.bkrynek.client.market.clean.AutoMarketHistoryManager.getInstance();h.resetStats();
   check(pl.bkubiak.bkrynek.client.market.clean.ScoreboardUtility.parseBalanceLine("Portfel: 1 234,50 $")==1234.5,"Wallet parses spaced decimal amounts");
   check(pl.bkubiak.bkrynek.client.market.clean.ScoreboardUtility.parseBalanceLine("Finanse: 2.5M")==2500000,"Wallet parses Rapy suffix");
   check(pl.bkubiak.bkrynek.client.market.clean.ScoreboardUtility.parseBalanceLine("Saldo: 1,2mld")==1200000000,"Wallet parses billion suffix");
   h.onPacket(new net.minecraft.network.packet.s2c.play.GameMessageS2CPacket(Text.literal("Stan konta: 999,50$"),false));check(h.getWalletBalance()==999.5,"Wallet accepts server balance message");
   h.onPacket(new net.minecraft.network.packet.s2c.play.GameMessageS2CPacket(Text.literal("Kupiłeś przedmiot za 90$"),false));check(h.getBoughtCount()==0,"Unconfirmed generic chat does not invent purchases");
   h.addSnipeEntry("Diamond",90,1,net.minecraft.item.Items.DIAMOND.getDefaultStack(),"999.50$");check(h.getBoughtCount()==1&&h.getTotalSpent()==90&&h.getTotalProfit()==-90,"One confirmation updates count spent profit and history");
   check(market.statistics().contains("Kupiono: 1")&&market.finances().contains("Wydano: 90 $"),"History page exposes the same ledger");
   sell.onTitleMessage("przedmiot zostal kupiony za 120$");check(h.getSoldCount()==1&&h.getTotalRevenue()==120&&h.getTotalProfit()==30,"Rapy title updates sale revenue and profit once");
   h.resetStats();check(h.getTotalSpent()==0&&h.getTotalRevenue()==0&&h.getHistory().isEmpty(),"Reset clears entire session ledger");
   System.out.println("FULL_INTEGRATION_PASS checks="+checks);
  }finally{market.stop();market.update(original);SearchAutomationController.resetSessionStats();}
 }
}
