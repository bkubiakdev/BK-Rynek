package pl.bkubiak.bkrynek.client.market;
import net.minecraft.item.ItemStack;
import net.minecraft.component.DataComponentTypes;
import pl.bkubiak.bkrynek.core.scan.*;
import pl.bkubiak.bkrynek.core.config.PriceEntry;
import java.util.*;
public final class ItemExtractor {
    public static ItemDetails details(ItemStack stack,boolean selling){
        Map<String,Integer> enchantments=new HashMap<>();
        for(var component:List.of(DataComponentTypes.ENCHANTMENTS,DataComponentTypes.STORED_ENCHANTMENTS)){
            var enchants=stack.get(component);if(enchants!=null)for(var e:enchants.getEnchantmentEntries())e.getKey().getKey().ifPresent(key->enchantments.put(key.getValue().getPath(),e.getIntValue()));
        }
        var dye=stack.get(DataComponentTypes.DYED_COLOR);
        String texture=null;var profile=stack.get(DataComponentTypes.PROFILE);
        if(profile!=null){var values=profile.gameProfile().getProperties().get("textures");if(!values.isEmpty())texture=values.iterator().next().value();}
        List<PriceEntry.PotionRequirement> potions=new ArrayList<>();var potion=stack.get(DataComponentTypes.POTION_CONTENTS);
        if(potion!=null)for(var effect:potion.getEffects()){
            PriceEntry.PotionRequirement value=new PriceEntry.PotionRequirement();value.effectId=effect.getEffectType().getKey().map(k->k.getValue().getPath()).orElse("");value.amplifier=effect.getAmplifier();value.duration=effect.getDuration();potions.add(value);
        }
        return new ItemDetails(selling,null,dye==null?null:dye.rgb(),texture,enchantments,potions);
    }
    public static ScanInput enrich(ScanInput input,ItemStack stack){input.details=details(stack,false);return input;}
}
