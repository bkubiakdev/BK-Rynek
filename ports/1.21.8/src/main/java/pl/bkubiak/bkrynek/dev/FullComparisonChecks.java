package pl.bkubiak.bkrynek.dev;
import pl.bkubiak.bkrynek.client.market.clean.*;
import pl.bkubiak.bkrynek.market.ProfileCodec;
import net.minecraft.item.*;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;
import java.util.*;
public final class FullComparisonChecks {
 static int count;static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);count++;}
 static void put(Object o,String key,Object value)throws Exception{var f=o.getClass().getDeclaredField(key);f.setAccessible(true);f.set(o,value);}
 public static void run()throws Exception{
  var actual=new AutoMarketScanner();var reference=new FullScanner();actual.setLoreRegex("Cena: ([0-9.,]+)");reference.setLoreRegex("Cena: ([0-9.,]+)");
  for(boolean sum:new boolean[]{true,false})for(boolean unit:new boolean[]{true,false})for(int n:new int[]{1,2,16,64})for(double price:new double[]{1,90,100,101,1600,6401}){
   var rule=new PriceEntry("Diamond","minecraft:diamond");rule.setMaxPrice(100);rule.setUnitMode(unit);rule.setMinBuyCount(2);
   var stack=new ItemStack(Items.DIAMOND,n);stack.set(DataComponentTypes.CUSTOM_NAME,Text.literal("Diamond"));stack.set(DataComponentTypes.LORE,new LoreComponent(List.of(Text.literal("Cena: "+price))));
   var inv=new SimpleInventory(1);inv.setStack(0,stack);var slot=new Slot(inv,0,0,0);var map=Map.of("diamond",List.of(rule));
   var a=actual.evaluateSlot(slot,map,sum);var b=reference.evaluateSlot(slot,map,sum);
   check(a.matched==b.matched&&a.cheap==b.cheap&&Double.compare(a.foundPrice,b.foundPrice)==0,"Full price/count/unit mismatch");
  }
  var source=new FullItemListSetting();var entry=new PriceEntry("Żółty diament","minecraft:diamond");entry.setMaxPrice(152.75);entry.setSellPrice(201.5);entry.setMinBuyCount(3);entry.setMinSellCount(4);entry.setLore("Specjalny;Wartość");entry.setBannedLore("Otrucie");entry.setEnchantments(Map.of("minecraft:sharpness",4));entry.setBannedEnchantsList(List.of("minecraft:binding_curse"));entry.setCustomModelData(11);entry.setIgnoreCustomModelData(true);entry.setPotionEffects(List.of(new PriceEntry.PotionEffectEntry("strength",1,3600)));source.getValue().add(entry);
  var envelope=com.google.gson.JsonParser.parseString(ProfileCodec.encode(ProfileCodec.defaults("Full fixture"))).getAsJsonObject();envelope.getAsJsonObject("settings").add("modules.settings.auto_market.item_registry",source.save());
  var imported=ProfileCodec.decode(envelope.toString());var reexport=com.google.gson.JsonParser.parseString(ProfileCodec.encode(imported)).getAsJsonObject().getAsJsonObject("settings").get("modules.settings.auto_market.item_registry");
  var fullReads=new FullItemListSetting();fullReads.load(reexport);check(source.save().equals(fullReads.save()),"Full -> Rynek -> Full item wire round trip");
  var sell=new AutoSellController();var buy=new AutoMarketController(sell);buy.start();put(buy,"purchasePending",true);put(buy,"lastMatchedItemName","Diamond");put(buy,"lastMatchedPriceDouble",90d);put(buy,"lastMatchedPrice","90");put(buy,"lastMatchedAmount",1);put(buy,"lastMatchedItemStack",new ItemStack(Items.DIAMOND));
  buy.onChatMessage(Text.literal("§aKupiłeś przedmiot za 90$"),true);check(buy.getSnipeHistory().size()==1,"Purchase confirmation history");buy.onChatMessage(Text.literal("§aKupiłeś przedmiot za 90$"),true);check(buy.getSnipeHistory().size()==1,"Duplicate confirmation ignored");
  buy.cancel();buy.onChatMessage(Text.literal("§aKupiłeś przedmiot za 90$"),true);check(!buy.isActive()&&buy.getSnipeHistory().size()==1,"Stop ignores late confirmation");buy.shutdown();
  int before=sell.getSessionSold();sell.onChatMessage("twoj przedmiot zostal kupiony za 120$");check(sell.getSessionSold()==before+1,"Minestar sale signal");sell.onChatMessage("przedmiot already sold");check(sell.getSessionSold()==before+1,"Failure is not a sale");
  System.out.println("FULL_COMPARISON_CHECKS passed="+count);
 }
}
