package pl.bkubiak.bkrynek.client.market;
import java.util.*;
import net.minecraft.item.*;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;
import pl.bkubiak.bkrynek.client.market.clean.*;
public final class MarketEngineChecks {
 private static int checks;
 private static void check(boolean result,String name){if(!result)throw new AssertionError(name);checks++;}
 private static AutoMarketScanner.ScanResult scan(PriceEntry rule,boolean sum,int count,String... lore){
  ItemStack stack=new ItemStack(Items.DIAMOND,count);stack.set(DataComponentTypes.CUSTOM_NAME,Text.literal("Diamond"));
  stack.set(DataComponentTypes.LORE,new LoreComponent(Arrays.stream(lore).map(Text::literal).map(t->(Text)t).toList()));
  SimpleInventory inv=new SimpleInventory(1);inv.setStack(0,stack);
  var scanner=new AutoMarketScanner();scanner.setLoreRegex("Cena: ([0-9.,]+)");
  return scanner.evaluateSlot(new Slot(inv,0,0,0),Map.of("diamond",List.of(rule)),sum);
 }
 public static void run(){
  PriceEntry p=new PriceEntry();p.setMaterial("minecraft:diamond");p.setName("Diamond");p.setMaxPrice(100);p.setBuyEnabled(true);p.setMinBuyCount(1);
  check(scan(p,true,1,"Cena: 90").cheap,"total below limit");
  check(!scan(p,true,1,"Cena: 101").cheap,"total above limit");
  check(scan(p,false,2,"Cena: 180").cheap,"unit divides stack price");
  check(!scan(p,true,2,"Cena: 180").cheap,"sum retains stack price");
  p.setBuyEnabled(false);check(!scan(p,false,1,"Cena: 1").matched,"disabled buying");p.setBuyEnabled(true);
  p.setBannedLore("otrucie");check(!scan(p,true,1,"Cena: 90","Otrucie przeciwnika I").matched,"literal banned lore");p.setBannedLore("");
  p.setLore("Specjalny");check(!scan(p,true,1,"Cena: 90").matched,"required lore missing");check(scan(p,true,1,"Cena: 90","Specjalny").cheap,"required lore present");p.setLore("");
  p.setMinBuyCount(3);check(!scan(p,true,2,"Cena: 90").cheap,"sum minimum count");p.setMinBuyCount(1);
  check(!scan(p,true,1,"Brak ceny").matched,"missing price");
  p.setName("");p.setSellEnabled(true);check(new AutoMarketScanner().matchesForSell(new ItemStack(Items.DIAMOND),p),"sell material");
  check(!new AutoMarketScanner().matchesForSell(new ItemStack(Items.EMERALD),p),"sell rejects wrong material");
  var sell=new AutoSellController();var controller=new AutoMarketController(sell);controller.start();controller.cancel();check(!controller.isActive()&&!controller.isBuyingItem(),"stop resets automation");controller.shutdown();
  var lookup=net.minecraft.registry.BuiltinRegistries.createWrapperLookup();
  var sharpness=lookup.getOrThrow(net.minecraft.registry.RegistryKeys.ENCHANTMENT).getOrThrow(net.minecraft.enchantment.Enchantments.SHARPNESS);
  var sword=new ItemStack(Items.DIAMOND_SWORD);sword.addEnchantment(sharpness,4);
  sword.set(DataComponentTypes.TOOLTIP_DISPLAY,new net.minecraft.component.type.TooltipDisplayComponent(true,new java.util.LinkedHashSet<>()));
  PriceEntry swordRule=new PriceEntry("","minecraft:diamond_sword");swordRule.setSellEnabled(true);swordRule.setEnchantments(Map.of("minecraft:sharpness",3));
  var scanner=new AutoMarketScanner();check(!scanner.matchesForSell(sword,swordRule),"selling enchant level is exact");
  swordRule.setEnchantments(Map.of("minecraft:sharpness",4));check(scanner.matchesForSell(sword,swordRule),"selling exact enchant matches");
  swordRule.setBannedEnchantsList(List.of("minecraft:sharpness"));check(!scanner.matchesForSell(sword,swordRule),"banned enchant");
  var potion=new ItemStack(Items.POTION);potion.set(DataComponentTypes.POTION_CONTENTS,new net.minecraft.component.type.PotionContentsComponent(net.minecraft.potion.Potions.STRENGTH));
  PriceEntry potionRule=new PriceEntry("","minecraft:potion");potionRule.setSellEnabled(true);potionRule.setPotionEffects(List.of(new PriceEntry.PotionEffectEntry("strength",0,3600)));
  check(scanner.matchesForSell(potion,potionRule),"potion exact effect");potionRule.setPotionEffects(List.of(new PriceEntry.PotionEffectEntry("strength",1,1800)));
  check(!scanner.matchesForSell(potion,potionRule),"potion rejects different strength and duration");
  System.out.println("CLEAN_ENGINE_CHECKS passed="+checks);
 }
}
