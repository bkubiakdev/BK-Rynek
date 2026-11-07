package pl.bkubiak.bkrynek.core.config;

public class PriceEntry {
    public String name;
    public String lore;
    public String bannedLore;
    public Boolean unitMode;
    public boolean ignoreCustomModelData;
    public Integer dyeColor;
    public String headTextureValue;
    public java.util.Map<String, Integer> enchantments = new java.util.LinkedHashMap<>();
    public java.util.List<String> bannedEnchantsList = new java.util.ArrayList<>();
    public java.util.List<PotionRequirement> potionEffects = new java.util.ArrayList<>();
    public static class PotionRequirement {
        public String effectId;
        public int amplifier;
        public int duration;
    }
    public String material;
    public String enchants;
    public double maxPrice = 0;
    public double sellPrice = 0;
    public int componentCount = 0;
    public Integer customModelData;
    public Integer requiredCount = 1;
    public Integer sellCount = 1;
    public Boolean buyEnabled = true;
    public Boolean sellEnabled = false;
    public String excludedEnchants;
    public Integer minDaysLeft;


}
