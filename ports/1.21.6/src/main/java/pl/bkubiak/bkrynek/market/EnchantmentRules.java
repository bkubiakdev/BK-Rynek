package pl.bkubiak.bkrynek.market;

import java.util.*;
import java.util.regex.*;
import pl.bkubiak.bkrynek.core.config.PriceEntry;

public final class EnchantmentRules {
    private static final Pattern REQUIRED=Pattern.compile("^([a-z0-9_.-]+(?::[a-z0-9_./-]+)?)(?:\\s*=\\s*|\\s+)([0-9]+)$",Pattern.CASE_INSENSITIVE);
    private static String id(String value){
        String id=value.trim().toLowerCase(Locale.ROOT);
        if(!id.matches("(?:[a-z0-9_.-]+:)?[a-z0-9_./-]+"))throw new IllegalArgumentException("Użyj identyfikatora enchantu, np. minecraft:unbreaking");
        return id.contains(":")?id:"minecraft:"+id;
    }
    public static Map<String,Integer> required(String text){
        Map<String,Integer> rules=new LinkedHashMap<>();
        for(String raw:text.split("[;,\\r\\n]+")){
            if(raw.isBlank())continue;
            Matcher m=REQUIRED.matcher(raw.trim());
            if(!m.matches())throw new IllegalArgumentException("Enchanty: sharpness=5; unbreaking=3");
            int level=Integer.parseInt(m.group(2));if(level<1||level>255)throw new IllegalArgumentException("Poziom enchantu: 1–255");
            rules.put(id(m.group(1)),level);
        }
        return rules;
    }
    public static List<String> banned(String text){
        Set<String> rules=new LinkedHashSet<>();for(String raw:text.split("[;,\\r\\n]+"))if(!raw.isBlank())rules.add(id(raw));return new ArrayList<>(rules);
    }
    public static void apply(PriceEntry item,String key,Object value){
        switch(key){
            case "enchants" -> item.enchantments=required(Objects.toString(value,""));
            case "excludedEnchants" -> item.bannedEnchantsList=banned(Objects.toString(value,""));
            case "enchantments" -> { @SuppressWarnings("unchecked") var rules=(Map<String,Integer>)value;item.enchants=format(rules); }
            case "bannedEnchantsList" -> { @SuppressWarnings("unchecked") var rules=(List<String>)value;item.excludedEnchants=rules==null?"":String.join("; ",rules); }
            default -> {}
        }
    }
    public static String format(Map<String,Integer> rules){return rules==null?"":String.join("; ",rules.entrySet().stream().map(e->e.getKey()+"="+e.getValue()).toList());}
}
