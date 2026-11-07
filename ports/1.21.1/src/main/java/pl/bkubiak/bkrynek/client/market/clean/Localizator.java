package pl.bkubiak.bkrynek.client.market.clean;
public final class Localizator {
private static final java.util.Map<String,String> TEXT=java.util.Map.ofEntries(
java.util.Map.entry("modules.notifications.auto_market.already_sold","Przedmiot zosta\u0142 ju\u017c sprzedany!"),
java.util.Map.entry("modules.notifications.auto_market.bought","Kupiono: %s za %s"),
java.util.Map.entry("modules.notifications.auto_market.buying","Kupowanie: %s za %s"),
java.util.Map.entry("modules.notifications.auto_market.config_cloud_error","B\u0142\u0105d chmury!"),
java.util.Map.entry("modules.notifications.auto_market.config_downloading","Pobieranie..."),
java.util.Map.entry("modules.notifications.auto_market.config_file_missing","B\u0142\u0105d: Plik nie istnieje!"),
java.util.Map.entry("modules.notifications.auto_market.config_imported","Pomy\u015blnie zaimportowano: %s"),
java.util.Map.entry("modules.notifications.auto_market.config_invalid_format","B\u0142\u0119dny format!"),
java.util.Map.entry("modules.notifications.auto_market.config_json_error","B\u0142\u0105d formatu JSON!"),
java.util.Map.entry("modules.notifications.auto_market.config_load_error","B\u0142\u0105d wczytania profilu: %s"),
java.util.Map.entry("modules.notifications.auto_market.config_not_found","Nie znaleziono kodu!"),
java.util.Map.entry("modules.notifications.auto_market.config_private_shared","Prywatny kod skopiowany"),
java.util.Map.entry("modules.notifications.auto_market.config_shared","Kod skopiowany"),
java.util.Map.entry("modules.notifications.auto_market.config_sharing","Udost\u0119pnianie..."),
java.util.Map.entry("modules.notifications.auto_market.failed","B\u0142\u0105d zakupu: %s"),
java.util.Map.entry("modules.notifications.auto_market.force_restart","Wymuszony restart rynku..."),
java.util.Map.entry("modules.notifications.auto_market.inventory_full","EKWIPUNEK PE\u0141NY! Skaner zatrzymany."),
java.util.Map.entry("modules.notifications.auto_market.limit","Osi\u0105gni\u0119to limit rynku!"),
java.util.Map.entry("modules.notifications.auto_market.listed","Wystawiono przedmiot: %s"),
java.util.Map.entry("modules.notifications.auto_market.market_detected","Rynek wykryty"),
java.util.Map.entry("modules.notifications.auto_market.match_found","ZNALEZIONO: %s za %s"),
java.util.Map.entry("modules.notifications.auto_market.no_money","Brak \u015brodk\u00f3w na zakup: %s"),
java.util.Map.entry("modules.notifications.auto_market.restart","Restart skanowania..."),
java.util.Map.entry("modules.notifications.auto_market.scanner_off","Skaner: WYL"),
java.util.Map.entry("modules.notifications.auto_market.scanner_on","Skaner: WL"),
java.util.Map.entry("modules.notifications.auto_market.sold","Przedmiot sprzedany! Zysk: %s"),
java.util.Map.entry("modules.notifications.auto_market.stats_reset","Statystyki zosta\u0142y zresetowane!"),
java.util.Map.entry("modules.notifications.auto_market.stuck_confirm","Zaci\u0119cie na ekranie potwierdzenia. Restart..."));
public static String translate(String key,Object... args){String text=TEXT.getOrDefault(key,key);try{return String.format(text,args);}catch(RuntimeException e){return text;}}
}