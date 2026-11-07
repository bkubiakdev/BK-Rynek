package pl.bkubiak.bkrynek.core.scan;
import pl.bkubiak.bkrynek.core.config.PriceEntry;
import java.util.*;
public record ItemDetails(boolean selling, Integer daysLeft, Integer dyeColor, String headTexture,
                          Map<String,Integer> enchantments,List<PriceEntry.PotionRequirement> potions) {
    private static String id(String value){return value.toLowerCase(Locale.ROOT).replace("minecraft:","");}
    public boolean matches(PriceEntry p){
        if(p.dyeColor!=null&&!p.dyeColor.equals(dyeColor))return false;
        if(p.headTextureValue!=null&&!p.headTextureValue.isBlank()&&!p.headTextureValue.equals(headTexture))return false;
        if(p.enchantments!=null)for(var required:p.enchantments.entrySet()){
            int level=enchantments.getOrDefault(id(required.getKey()),0);
            if(selling?level!=required.getValue():level<required.getValue())return false;
        }
        if(p.bannedEnchantsList!=null)for(String banned:p.bannedEnchantsList)if(enchantments.getOrDefault(id(banned),0)>0)return false;
        if(p.potionEffects!=null)for(var required:p.potionEffects){
            if(required.effectId==null)continue;
            if(potions.stream().noneMatch(actual->id(actual.effectId).equals(id(required.effectId))&&actual.amplifier==required.amplifier&&(required.duration<=0||actual.duration==required.duration)))return false;
        }
        return true;
    }
}
