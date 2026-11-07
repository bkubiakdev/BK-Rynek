package pl.bkubiak.bkrynek.client.gui;
public final class MarketFields {
    public static final String[] ITEM_FIELDS={
        "name|Nazwa przedmiotu","material|Identyfikator materiału","maxPrice|Limit kupna", "sellPrice|Cena sprzedaży",
        "requiredCount|Ilość kupna (SUM)","sellCount|Ilość sprzedaży","buyEnabled|Kupowanie","sellEnabled|Sprzedawanie",
        "unitMode|Cena za sztukę", "lore|Wymagane lore (;)","bannedLore|Zakazane lore (;)",
        "enchants|Enchanty (sharpness=5; unbreaking=3)", "excludedEnchants|Zakazane enchanty (binding_curse)", "customModelData|Custom Model Data",
        "ignoreCustomModelData|Ignoruj Model Data", "minDaysLeft|Minimum dni ważności", "dyeColor|Kolor barwnika (RGB int)",
        "headTextureValue|Tekstura główki", "enchantments|Enchanty — mapa JSON", "bannedEnchantsList|Zakazane enchanty — JSON",
        "potionEffects|Efekty mikstury — JSON"
    };
    public static final String[] SETTINGS_FIELDS={
        "openBind|Otwórz panel","quickAddBind|Szybkie dodawanie","scanKey|Start / Stop","marketNextDelayMs|Odświeżanie (ms)","marketConfirmDelayMs|Potwierdzenie (ms)","confirmAttempts|Liczba prób potwierdzenia","marketRestartDelayMs|Restart rynku (ms)",
        "restartMultiplier|Mnożnik restartu", "unitMode|Cena za sztukę", "autoSellEnabled|Automatyczna sprzedaż", "sellInterval|Odstęp sprzedaży (s)","sellTax|Podatek (%)",
        "sellCommand|Komenda sprzedaży {quantity} {price}", "marketCommands|Komendy rynku (oddziel średnikiem)", "marketGuiTitle|Tytuł rynku",
        "ignoreMarketTitle|Ignoruj tytuł", "aggressiveAnarchiaMode|Anarchia", "rapyMode|Rapy", "minestarMode|Minestar",
        "refreshSlot|Slot odświeżania", "confirmSlot|Slot potwierdzenia", "marketNextPageSlot|Następna strona — slot",
        "minestarNextSlot|Minestar następna strona — slot","minestarPrevSlot|Poprzednia strona — slot", "sortingSlot|Slot sortowania", "sortingKeyword|Tekst sortowania",
        "confirmItemName|Nazwa potwierdzenia", "loreRegex|Regex ceny", "loreSellerRegex|Regex sprzedawcy",
        "autoRepair|Automatyczna naprawa", "autoJump|Anti-AFK", "autoReconnect|Reconnect", "reconnectDelayMs|Reconnect (s)",
        "usePremiumAccount|Konto premium", "loginCommand|Lokalna komenda logowania","loginPassword|Lokalne hasło logowania", "showHistory|Historia HUD",
        "highlightMode|Podświetlenie przedmiotów", "highlightColor|Kolor okazji", "highlightColorStack|Kolor limitu",
        "webhookUrl|Webhook Discord (lokalny)","webhookScreenshot|Zrzut ekranu webhook", "debugScreenInfo|Diagnostyka", "domains|Adresy serwerów — JSON",
        "hudAlwaysDisplay|HUD także po zatrzymaniu", "hudBought|HUD: kupiono", "hudSold|HUD: sprzedano", "hudListed|HUD: wystawiono",
        "hudProfit|HUD: zysk", "hudWallet|HUD: saldo", "hudStatus|HUD: status", "hudHistoryLimit|HUD: liczba ostatnich zakupów", "hudX|HUD: pozycja X", "hudY|HUD: pozycja Y"
    };
}
