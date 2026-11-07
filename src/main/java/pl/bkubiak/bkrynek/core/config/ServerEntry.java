package pl.bkubiak.bkrynek.core.config;

import java.nio.file.Path;
import java.util.List;
import java.util.ArrayList;

public class ServerEntry {
    public List<String> domains = new ArrayList<>();
    public String profileName;

    public String loreRegex = "Cena: (\\d+)";
    public String loreSellerRegex;
    public String confirmItemName;
    public String highlightColor = "#80FF00";
    public String highlightColorStack = "#FF8000";
    public String miniAlarmSound = "minecraft:ui.button.click";
    public String miniAlarmSoundStack = "minecraft:entity.player.levelup";

    public List<String> marketCommands = new ArrayList<>();
    public String marketGuiTitle;
    public String marketNextPageName;
    public String marketNextPageMaterial;
    public Integer refreshSlot;
    public Integer confirmSlot;
    public Integer marketNextPageSlot;
    public Integer marketOpenDelayMs;
    public Integer marketNextDelayMs;
    public Integer marketCloseDelayMs;
    public Integer marketConfirmDelayMs;
    public Integer marketActionDelayMs;
    public Integer marketConfirmAttempts = 1;
    public Integer marketOpenAttempts = 1;

    public List<String> successMessages = new ArrayList<>();
    public List<String> errorMessages = new ArrayList<>();
    public Integer scanningInterval = 300;
    public Integer marketRestartDelayMs = 300;
    public Boolean skipConfirmMessage = false;
    public Boolean aggressiveAnarchiaMode = false;
    public Integer sortingSlot = 53;
    public String sortingKeyword = "najnowsz";
    public Boolean autoReconnect = true;
    public Boolean autoStartScanner = true;
    public String loginCommand = "/login {password}";
    public Integer reconnectDelayMs = 8;
    public Boolean usePremiumAccount = true;
    public Boolean autoRepair = false;
    public String repairCommand = "repair";

    public Integer confirmAttempts = 1;
    public Integer restartMultiplier = 1;
    public Integer openBind = -1;
    public Integer quickAddBind = -1;
    public Integer scanKey = -1;
    public String loginPassword = "";
    public String webhookUrl = "";
    public Integer minestarNextSlot = 53;
    public com.google.gson.JsonObject profileEnvelope = new com.google.gson.JsonObject();
    public Boolean autoSellEnabled = true;
    public Double sellInterval = 1.0;
    public Double sellTax = 2.0;
    public String sellCommand = "/wystaw {quantity} {price}";
    public Boolean unitMode = false;
    public Boolean ignoreMarketTitle = false;
    public Boolean autoJump = false;
    public Boolean showHistory = true;
    public Boolean webhookScreenshot = false;
    public Boolean rapyMode = false;
    public Boolean minestarMode = false;
    public Integer minestarPrevSlot = 48;
    public String highlightMode = "Border";
    public Boolean debugScreenInfo = false;
    public com.google.gson.JsonObject cleanSettings = new com.google.gson.JsonObject();

    public List<PriceEntry> prices = new ArrayList<>();

    public transient Path sourceFile;
}
