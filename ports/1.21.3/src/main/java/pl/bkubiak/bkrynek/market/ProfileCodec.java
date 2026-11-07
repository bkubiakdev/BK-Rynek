package pl.bkubiak.bkrynek.market;

import com.google.gson.*;
import pl.bkubiak.bkrynek.core.config.*;
import java.util.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.io.IOException;

public final class ProfileCodec {
    public static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    public static final int MAX_BYTES = 2 * 1024 * 1024;
    private static final String PREFIX = "modules.settings.auto_market.";
    private static final Map<String,String> FIELDS = new LinkedHashMap<>();
    static {
        FIELDS.put("open_bind","openBind"); FIELDS.put("quick_add_bind","quickAddBind"); FIELDS.put("scan_key","scanKey");
        FIELDS.put("refresh_rate","marketNextDelayMs"); FIELDS.put("confirm_delay","marketConfirmDelayMs");
        FIELDS.put("restart_delay","marketRestartDelayMs"); FIELDS.put("sell_interval","sellInterval");
        FIELDS.put("sell_tax","sellTax"); FIELDS.put("sell_command","sellCommand");
        FIELDS.put("reconnect_delay","reconnectDelayMs"); FIELDS.put("auto_reconnect","autoReconnect");
        FIELDS.put("auto_repair","autoRepair"); FIELDS.put("auto_jump","autoJump"); FIELDS.put("show_history","showHistory");
        FIELDS.put("auto_sell","autoSellEnabled"); FIELDS.put("aggressive_mode","aggressiveAnarchiaMode");
        FIELDS.put("custom_title","marketGuiTitle"); FIELDS.put("ignore_market_title","ignoreMarketTitle");
        FIELDS.put("lore_regex","loreRegex"); FIELDS.put("lore_seller_regex","loreSellerRegex");
        FIELDS.put("confirm_item_name","confirmItemName"); FIELDS.put("sorting_keyword","sortingKeyword");
        FIELDS.put("confirm_slot","confirmSlot"); FIELDS.put("sorting_slot","sortingSlot");
        FIELDS.put("refresh_slot","refreshSlot"); FIELDS.put("next_page_slot","marketNextPageSlot");
        FIELDS.put("rapy_mode","rapyMode"); FIELDS.put("minestar_mode","minestarMode");
        FIELDS.put("minestar_next_slot","minestarNextSlot"); FIELDS.put("minestar_prev_slot","minestarPrevSlot");
        FIELDS.put("highlight_mode","highlightMode"); FIELDS.put("debug_screen_info","debugScreenInfo");
        FIELDS.put("webhook_screenshot","webhookScreenshot");
    }
    public static ServerEntry defaults(String name) {
        ServerEntry p = new ServerEntry(); p.profileName = name;
        p.marketNextDelayMs=77; p.marketConfirmDelayMs=173; p.marketRestartDelayMs=1500;
        p.highlightColor="#CC80FF00";p.highlightColorStack="#C8FF0000";p.reconnectDelayMs=5; p.autoSellEnabled=false; p.unitMode=true;
        p.marketCommands.add("/ah");p.autoRepair=true;p.confirmSlot=10;p.refreshSlot=51;p.marketNextPageSlot=53;p.minestarPrevSlot=52;
        p.usePremiumAccount=false;p.loginCommand="/login {password}";p.marketGuiTitle="";p.loreSellerRegex="";p.confirmItemName="";
        p.loreRegex="(?i).*(?:Koszt|Cena|Price).*?(?:\\$\\s*)?([\\d\\s.,]+(?:mld|[kmbt])?)\\s*\\$?.*";
        return p;
    }
    public static ServerEntry decode(String text) {
        if (text == null || text.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES) throw new IllegalArgumentException("Config przekracza 2 MiB");
        JsonObject root = JsonParser.parseString(text).getAsJsonObject();
        ServerEntry p;
        if (root.has("settings")) {
            p = defaults(root.has("name") ? root.get("name").getAsString() : "Import");
            JsonObject settings = qualifiedSettings(root.getAsJsonObject("settings"));
            JsonObject fields = GSON.toJsonTree(p).getAsJsonObject();
            for (var mapping : FIELDS.entrySet()) {
                JsonElement value = settings.get(PREFIX+mapping.getKey());
                if (value == null) value = settings.get(mapping.getKey());
                if (value != null) {
                    if (value.isJsonObject() && value.getAsJsonObject().has("value")) {
                        JsonObject slider = value.getAsJsonObject();
                        if(mapping.getKey().equals("confirm_delay") && slider.has("multiplier")) fields.add("confirmAttempts",slider.get("multiplier"));
                        if(mapping.getKey().equals("restart_delay")&&slider.has("multiplier"))fields.add("restartMultiplier",slider.get("multiplier"));
                        value = slider.get("value");
                    }
                    fields.add(mapping.getValue(), value);
                }
            }
            p = GSON.fromJson(fields, ServerEntry.class);
            if (root.has("server") && !root.get("server").getAsString().equals("Nieznany")) p.domains.add(root.get("server").getAsString());
            if(settings.has(PREFIX+"cheap_color"))p.highlightColor=readColor(settings.getAsJsonObject(PREFIX+"cheap_color"));
            if(settings.has(PREFIX+"expensive_color"))p.highlightColorStack=readColor(settings.getAsJsonObject(PREFIX+"expensive_color"));
            p.cleanSettings = publicSettings(settings);p.profileEnvelope=root.deepCopy();p.profileEnvelope.remove("settings");
            if(settings.has(PREFIX+"login_command"))p.loginCommand=settings.get(PREFIX+"login_command").getAsString();
            if(settings.has(PREFIX+"webhook_url"))p.webhookUrl=settings.get(PREFIX+"webhook_url").getAsString();
            if(settings.has(PREFIX+"login_password"))p.loginPassword=settings.get(PREFIX+"login_password").getAsString();
            if(settings.has(PREFIX+"account_type"))p.usePremiumAccount=!settings.get(PREFIX+"account_type").getAsString().toLowerCase(java.util.Locale.ROOT).contains("non");
            JsonElement mode = settings.get(PREFIX+"unit_mode_global");
            if (mode != null) p.unitMode = mode.getAsString().equalsIgnoreCase("Unit");
            JsonElement command = settings.get(PREFIX+"market_command");
            if (command != null) p.marketCommands = new ArrayList<>(List.of(command.getAsString()));
            JsonElement items = settings.get(PREFIX+"item_registry");
            if (items == null) items = settings.get("item_registry");
            if (items == null || !items.isJsonArray()) throw new IllegalArgumentException("Brak listy AutoMarket");
            for (JsonElement item : items.getAsJsonArray()) {
                JsonObject obj = item.getAsJsonObject().deepCopy();
                if (obj.has("minBuyCount")) obj.add("requiredCount", obj.get("minBuyCount"));
                if (obj.has("minSellCount")) obj.add("sellCount", obj.get("minSellCount"));
                if (!obj.has("buyEnabled") && obj.has("buy")) obj.add("buyEnabled", obj.get("buy"));
                if (!obj.has("sellEnabled") && obj.has("sell")) obj.add("sellEnabled", obj.get("sell"));
                if (!obj.has("unitMode")) obj.addProperty("unitMode", false);
                p.prices.add(GSON.fromJson(obj, PriceEntry.class));
            }
        } else if (root.has("prices") && root.has("profileName")) {
            p = GSON.fromJson(root, ServerEntry.class);
            p.loginCommand="";
        } else throw new IllegalArgumentException("Oczekiwano profilu BK-Rynek lub AutoMarket BKClient");
        validate(p); return p;
    }
    public static void validate(ServerEntry p) {
        if (p == null || p.profileName == null || p.profileName.isBlank() || p.profileName.length()>80 || p.profileName.matches(".*[\\\\/].*")) throw new IllegalArgumentException("Nieprawidłowa nazwa profilu");
        if((Boolean.TRUE.equals(p.aggressiveAnarchiaMode)?1:0)+(Boolean.TRUE.equals(p.rapyMode)?1:0)+(Boolean.TRUE.equals(p.minestarMode)?1:0)>1)throw new IllegalArgumentException("Wybierz jeden tryb rynku");
        if(!Set.of("None","Border","Fill").contains(p.highlightMode))throw new IllegalArgumentException("Podświetlenie: None, Border lub Fill");
        if (p.prices == null || p.prices.size()>10000) throw new IllegalArgumentException("Nieprawidłowa lista przedmiotów");
        if (p.loreRegex == null || java.util.regex.Pattern.compile(p.loreRegex).matcher("").groupCount()<1) throw new IllegalArgumentException("Regex ceny musi zawierać grupę (cena)");
        if (p.loreSellerRegex != null && !p.loreSellerRegex.isBlank()) java.util.regex.Pattern.compile(p.loreSellerRegex);
        for (Integer delay : Arrays.asList(p.marketNextDelayMs,p.marketConfirmDelayMs,p.marketRestartDelayMs,p.reconnectDelayMs))
            if (delay != null && (delay<0 || delay>30000)) throw new IllegalArgumentException("Opóźnienie poza zakresem");
        for (Integer slot : Arrays.asList(p.refreshSlot,p.confirmSlot,p.marketNextPageSlot,p.sortingSlot,p.minestarPrevSlot,p.minestarNextSlot))
            if (slot != null && (slot < -1 || slot>89)) throw new IllegalArgumentException("Slot poza zakresem");
        if (p.sellInterval == null || !Double.isFinite(p.sellInterval) || p.sellInterval<0.1 || p.sellInterval>5 || p.sellTax==null || !Double.isFinite(p.sellTax) || p.sellTax<0 || p.sellTax>25) throw new IllegalArgumentException("Nieprawidłowe ustawienia sprzedaży");
        if(p.restartMultiplier==null||p.restartMultiplier<1||p.restartMultiplier>5)throw new IllegalArgumentException("Mnożnik restartu musi mieścić się w 1-5");
        if(p.confirmAttempts==null||p.confirmAttempts<1||p.confirmAttempts>5)throw new IllegalArgumentException("Liczba prób musi mieścić się w 1–5");
        for(String color:List.of(Objects.toString(p.highlightColor,""),Objects.toString(p.highlightColorStack,"")))if(!color.matches("#[0-9a-fA-F]{6}([0-9a-fA-F]{2})?"))throw new IllegalArgumentException("Kolor musi mieć format #RRGGBB lub #AARRGGBB");
        if(p.domains==null||p.domains.stream().anyMatch(Objects::isNull)||p.marketCommands==null||p.marketCommands.stream().anyMatch(c->c==null||c.isBlank()||c.indexOf('\n')>=0||c.indexOf('\r')>=0))throw new IllegalArgumentException("Nieprawidłowa lista adresów lub komend rynku");
        for (PriceEntry item : p.prices) {
            if (item==null || ((item.material==null || item.material.isBlank()) && (item.name==null || item.name.isBlank())) || (item.material!=null && !item.material.isBlank() && !item.material.matches("(?:[a-z0-9_.-]+:)?[a-z0-9_./-]+"))) throw new IllegalArgumentException("Nieprawidłowy materiał");
            if(item.enchantments!=null&&item.enchantments.entrySet().stream().anyMatch(e->e.getKey()==null||e.getKey().isBlank()||e.getValue()==null||e.getValue()<0))throw new IllegalArgumentException("Nieprawidłowa mapa enchantów");
            if(item.bannedEnchantsList!=null&&item.bannedEnchantsList.stream().anyMatch(e->e==null||e.isBlank()))throw new IllegalArgumentException("Nieprawidłowa lista zakazanych enchantów");
            if(item.potionEffects!=null&&item.potionEffects.stream().anyMatch(e->e==null||e.effectId==null||e.effectId.isBlank()||e.amplifier<0||e.duration<0))throw new IllegalArgumentException("Nieprawidłowy efekt mikstury");
            if (!Double.isFinite(item.maxPrice)||item.maxPrice<0||!Double.isFinite(item.sellPrice)||item.sellPrice<0) throw new IllegalArgumentException("Nieprawidłowa cena");
            if (item.requiredCount==null || item.requiredCount<1 || item.requiredCount>64 || item.sellCount==null || item.sellCount<1 || item.sellCount>64) throw new IllegalArgumentException("Ilość musi mieścić się w 1–64");
        }
    }
    private static String readColor(JsonObject c){
        int rgba=0;for(String key:List.of("a","r","g","b")){int value=c.get(key).getAsInt();if(value<0||value>255)throw new IllegalArgumentException("Kolor poza zakresem");rgba=(rgba<<8)|value;}
        return String.format(java.util.Locale.ROOT,"#%08X",rgba);
    }
    private static JsonObject color(String value){
        long argb=Long.parseLong(value.replace("#",""),16);if(value.replace("#","").length()<=6)argb|=0xff000000L;
        JsonObject c=new JsonObject();c.addProperty("r",(argb>>16)&255);c.addProperty("g",(argb>>8)&255);c.addProperty("b",argb&255);c.addProperty("a",(argb>>24)&255);return c;
    }
    private static JsonObject publicSettings(JsonObject input) {
        JsonObject out = new JsonObject();
        for (var e : input.entrySet()) {
            String key=e.getKey().replace(PREFIX, "");
            if (FIELDS.containsKey(key) || Set.of("item_registry","unit_mode_global","market_command","cheap_color","expensive_color","account_type").contains(key)) out.add(PREFIX+key,e.getValue().deepCopy());
        }
        return out;
    }
    public static String encode(ServerEntry p) { return encode(p, true); }
    private static JsonObject qualifiedSettings(JsonObject input) {
        JsonObject result=input.deepCopy();
        for(var e:input.entrySet())if(!e.getKey().contains(".")&&!result.has(PREFIX+e.getKey()))result.add(PREFIX+e.getKey(),e.getValue().deepCopy());
        return result;
    }
    public static String encodeLocal(ServerEntry p) { return encode(p, false); }
    private static String encode(ServerEntry p, boolean shared) {
        validate(p);
        JsonObject root=new JsonObject();
        if(p.profileEnvelope!=null&&p.profileEnvelope.has("favicon"))root.add("favicon",p.profileEnvelope.get("favicon").deepCopy());
        root.addProperty("name",p.profileName); root.addProperty("date",System.currentTimeMillis()); root.addProperty("server",p.domains == null || p.domains.isEmpty() ? "Nieznany" : p.domains.getFirst());
        JsonObject settings = p.cleanSettings == null ? new JsonObject() : publicSettings(p.cleanSettings);
        JsonObject fields=GSON.toJsonTree(p).getAsJsonObject();
        for (var m : FIELDS.entrySet()) {
            JsonElement value=fields.get(m.getValue());
            if (value==null) continue;
            JsonElement original=settings.get(PREFIX+m.getKey());
            if (original!=null && original.isJsonObject() && original.getAsJsonObject().has("value")) {
                JsonObject slider=original.getAsJsonObject();
                slider.addProperty("value",value.getAsDouble());
                if(m.getKey().equals("confirm_delay"))slider.addProperty("multiplier",p.confirmAttempts);
                if(m.getKey().equals("restart_delay"))slider.addProperty("multiplier",p.restartMultiplier);
            } else if (Set.of("confirm_delay","restart_delay").contains(m.getKey())) {
                JsonObject slider=new JsonObject();slider.add("value",value);slider.addProperty("multiplier",m.getKey().equals("confirm_delay")?p.confirmAttempts:p.restartMultiplier);settings.add(PREFIX+m.getKey(),slider);
            } else settings.add(PREFIX+m.getKey(),value);
        }
        settings.addProperty(PREFIX+"account_type",Boolean.TRUE.equals(p.usePremiumAccount)?"modules.settings.auto_market.account_type.premium":"modules.settings.auto_market.account_type.non_premium");
        if(!shared){
            settings.addProperty(PREFIX+"login_command",p.loginCommand==null?"/login {password}":p.loginCommand);
            settings.addProperty(PREFIX+"login_password",p.loginPassword==null?"":p.loginPassword);
            settings.addProperty(PREFIX+"account_type",Boolean.TRUE.equals(p.usePremiumAccount)?"modules.settings.auto_market.account_type.premium":"modules.settings.auto_market.account_type.non_premium");
            settings.addProperty(PREFIX+"webhook_url",p.webhookUrl==null?"":p.webhookUrl);
        }
        if(shared)root.keySet().removeIf(k->!Set.of("name","date","server","favicon").contains(k));
        settings.add(PREFIX+"cheap_color",color(p.highlightColor));settings.add(PREFIX+"expensive_color",color(p.highlightColorStack));
        settings.addProperty(PREFIX+"unit_mode_global",Boolean.TRUE.equals(p.unitMode)?"Unit":"Sum");
        if (p.marketCommands!=null && !p.marketCommands.isEmpty()) settings.addProperty(PREFIX+"market_command",p.marketCommands.getFirst());
        JsonArray items=new JsonArray();
        for (PriceEntry item:p.prices) {
            JsonObject obj=GSON.toJsonTree(item).getAsJsonObject();
            obj.addProperty("minBuyCount",item.requiredCount); obj.addProperty("minSellCount",item.sellCount);
            obj.addProperty("unitMode",Boolean.TRUE.equals(item.unitMode));
            obj.remove("requiredCount");obj.remove("sellCount");obj.remove("componentCount");
            if (!item.ignoreCustomModelData) obj.remove("ignoreCustomModelData");
            if (item.bannedLore==null || item.bannedLore.isBlank()) obj.remove("bannedLore");
            for(String optional:List.of("enchantments","bannedEnchantsList","potionEffects")) {
                JsonElement v=obj.get(optional); if(v!=null && ((v.isJsonArray()&&v.getAsJsonArray().isEmpty()) || (v.isJsonObject()&&v.getAsJsonObject().size()==0))) obj.remove(optional);
            }
            items.add(obj);
        }
        settings.add(PREFIX+"item_registry",items);root.add("settings",settings);return GSON.toJson(root);
    }
    public static void atomicWrite(Path path,String text) throws IOException {
        Files.createDirectories(path.toAbsolutePath().getParent());
        if (Files.exists(path)) Files.copy(path,path.resolveSibling(path.getFileName()+".bak"),StandardCopyOption.REPLACE_EXISTING);
        Path temp=Files.createTempFile(path.toAbsolutePath().getParent(),"profile-",".tmp");
        try {
            Files.writeString(temp,text,StandardCharsets.UTF_8);
            try { Files.move(temp,path,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING); }
            catch (AtomicMoveNotSupportedException e) { Files.move(temp,path,StandardCopyOption.REPLACE_EXISTING); }
        } finally { Files.deleteIfExists(temp); }
    }
}
