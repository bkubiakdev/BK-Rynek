package pl.bkubiak.bkrynek.client.market;
import pl.bkubiak.bkrynek.client.BkRynekClient;
import pl.bkubiak.bkrynek.client.market.clean.AutoMarketScanner;
import pl.bkubiak.bkrynek.core.config.PriceEntry;
import pl.bkubiak.bkrynek.core.manager.ClientPriceListManager;
import pl.bkubiak.bkrynek.core.scan.ScanResult;
import pl.bkubiak.bkrynek.market.ProfileCodec;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;
import java.util.*;
public final class CleanMarketEngine {
    private static final AutoMarketScanner SCANNER=new AutoMarketScanner();
    private static long version=Long.MIN_VALUE;
    private static String profile="";
    private static final List<pl.bkubiak.bkrynek.client.market.clean.PriceEntry> ordered=new ArrayList<>();
    private static final Map<String,List<pl.bkubiak.bkrynek.client.market.clean.PriceEntry>> entries=new HashMap<>();
    private static final Map<pl.bkubiak.bkrynek.client.market.clean.PriceEntry,PriceEntry> originals=new IdentityHashMap<>();
    private static void refresh(){
        var p=BkRynekClient.findServerEntryByProfile(ClientPriceListManager.getActiveProfile());
        if(p==null)return;
        SCANNER.setLoreRegex(p.loreRegex);SCANNER.setLoreSellerRegex(p.loreSellerRegex);
        if(version==ClientPriceListManager.getVersion()&&profile.equals(p.profileName))return;
        entries.clear();originals.clear();ordered.clear();profile=p.profileName;version=ClientPriceListManager.getVersion();
        for(PriceEntry item:ClientPriceListManager.getPriceListForProfile(profile)){
            var clean=ProfileCodec.GSON.fromJson(ProfileCodec.GSON.toJson(item),pl.bkubiak.bkrynek.client.market.clean.PriceEntry.class);
            clean.setMinBuyCount(item.requiredCount==null?1:item.requiredCount);clean.setMinSellCount(item.sellCount==null?1:item.sellCount);
            clean.setUnitMode(Boolean.TRUE.equals(item.unitMode));
            if(item.enchantments==null)clean.setEnchantments(new HashMap<>());if(item.bannedEnchantsList==null)clean.setBannedEnchantsList(new ArrayList<>());
            var itemId=net.minecraft.util.Identifier.tryParse(Objects.toString(item.material,""));
            if(itemId!=null&&net.minecraft.registry.Registries.ITEM.get(itemId) instanceof net.minecraft.item.BlockItem)clean.setEnchantments(new HashMap<>());
            ordered.add(clean);originals.put(clean,item);String material=item.material==null||item.material.isBlank()?"*":item.material.replace("minecraft:","").toLowerCase(Locale.ROOT);
            entries.computeIfAbsent(material,k->new ArrayList<>()).add(clean);
        }
    }
    public static synchronized java.util.List<pl.bkubiak.bkrynek.client.market.clean.PriceEntry> allEntries(){refresh();return new ArrayList<>(ordered);}
    public static synchronized ScanResult evaluate(Slot slot){
        refresh();var p=BkRynekClient.findServerEntryByProfile(ClientPriceListManager.getActiveProfile());if(p==null)return ScanResult.noHighlight();
        var result=SCANNER.evaluateSlot(slot,entries,!Boolean.TRUE.equals(p.unitMode));
        if(!result.matched)return ScanResult.noHighlight();
        int color;try{String hex=(result.cheap?p.highlightColor:p.highlightColorStack).replace("#","");color=(int)Long.parseLong(hex,16);if(hex.length()<=6)color|=0xff000000;}catch(Exception e){color=0xff48dbc0;}
        PriceEntry item=originals.get(result.entry);return new ScanResult(true,color,result.foundPrice,item.maxPrice,item);
    }
    public static synchronized PriceEntry selling(ItemStack stack){
        refresh();for(var entry:entries.getOrDefault(net.minecraft.registry.Registries.ITEM.getId(stack.getItem()).getPath(),List.of()))if(SCANNER.matchesForSell(stack,entry))return originals.get(entry);return null;
    }
    public static synchronized List<String> debug(ItemStack stack){refresh();var p=BkRynekClient.findServerEntryByProfile(profile);return SCANNER.debugCompare(stack,entries,p!=null&&Boolean.TRUE.equals(p.unitMode));}
}
