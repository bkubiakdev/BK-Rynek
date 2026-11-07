package pl.bkubiak.bkrynek.market;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.*;
import java.nio.file.Path;
import java.util.*;
import pl.bkubiak.bkrynek.core.config.*;

class FullParityRegressionTest {
 @TempDir Path dir;
 static final String P="modules.settings.auto_market.";
 @Test void everyExportedSettingAcceptsFullShortKeySyntax(){
  var p=ProfileCodec.defaults("Żółty");p.unitMode=false;p.marketCommands=new ArrayList<>(List.of("/market"));p.usePremiumAccount=true;p.highlightColor="#CC112233";p.marketNextDelayMs=231;p.loginPassword="LOCAL";p.webhookUrl="LOCAL_URL";
  var root=JsonParser.parseString(ProfileCodec.encodeLocal(p)).getAsJsonObject();var settings=new JsonObject();
  for(var e:root.getAsJsonObject("settings").entrySet())settings.add(e.getKey().replace(P,""),e.getValue());
  root.add("settings",settings);var decoded=ProfileCodec.decode(root.toString());
  assertEquals(JsonParser.parseString(ProfileCodec.encodeLocal(p)).getAsJsonObject().get("settings"),JsonParser.parseString(ProfileCodec.encodeLocal(decoded)).getAsJsonObject().get("settings"));
 }
 @Test void premiumImportKeepsModeButNotSecrets()throws Exception{
  var p=ProfileCodec.defaults("Premium");p.usePremiumAccount=true;p.loginPassword="SECRET_PASS";p.loginCommand="/login SECRET_COMMAND";p.webhookUrl="SECRET_HOOK";
  var imported=new ProfileStore(dir).importNew(ProfileCodec.encodeLocal(p),new ServersConfig());assertTrue(imported.usePremiumAccount);
  String publicJson=ProfileCodec.encode(imported);assertFalse(publicJson.contains("SECRET"));assertEquals("",imported.loginPassword);assertEquals("",imported.webhookUrl);
 }
 @Test void sharedEnvelopeContainsOnlyProfileMetadata(){var p=ProfileCodec.defaults("A");p.profileEnvelope=new JsonObject();p.profileEnvelope.addProperty("favicon","data:image/png;base64,AA==");p.profileEnvelope.addProperty("webhookUrl","SECRET");p.profileEnvelope.addProperty("adminToken","SECRET");String out=ProfileCodec.encode(p);assertFalse(out.contains("SECRET"));assertTrue(out.contains("favicon"));}
 @Test void enchantTextEditsReachScannerFieldsAndRoundTrip(){
  var item=new PriceEntry();item.material="minecraft:diamond_sword";EnchantmentRules.apply(item,"enchants","sharpness=5; minecraft:unbreaking 3");EnchantmentRules.apply(item,"excludedEnchants","mending; vanishing_curse");
  var p=ProfileCodec.defaults("Rules");p.prices.add(item);var copy=ProfileCodec.decode(ProfileCodec.encode(p)).prices.getFirst();
  assertEquals(Map.of("minecraft:sharpness",5,"minecraft:unbreaking",3),copy.enchantments);assertEquals(List.of("minecraft:mending","minecraft:vanishing_curse"),copy.bannedEnchantsList);
 }
 @Test void invalidEnchantEditPreservesExistingRules(){var item=new PriceEntry();EnchantmentRules.apply(item,"enchants","sharpness=5");var before=new HashMap<>(item.enchantments);assertThrows(IllegalArgumentException.class,()->EnchantmentRules.apply(item,"enchants","unbreaking=3; broken"));assertEquals(before,item.enchantments);}
 @Test void emptyEnchantEditClearsRules(){var item=new PriceEntry();EnchantmentRules.apply(item,"enchants","sharpness=5");EnchantmentRules.apply(item,"enchants","");EnchantmentRules.apply(item,"excludedEnchants","");assertTrue(item.enchantments.isEmpty());assertTrue(item.bannedEnchantsList.isEmpty());}
 @Test void shortLocalLoginCommandWinsOverLegacy()throws Exception{
  var store=new ProfileStore(dir);var p=ProfileCodec.defaults("A");p.loginCommand="/login LOCAL_NEW";store.save(p);
  var path=store.directory().resolve("A.json");var root=JsonParser.parseString(java.nio.file.Files.readString(path)).getAsJsonObject();var settings=root.getAsJsonObject("settings");settings.add("login_command",settings.remove(P+"login_command"));java.nio.file.Files.writeString(path,root.toString());
  var config=new ServersConfig();var old=ProfileCodec.defaults("A");old.loginCommand="/login LEGACY";config.servers.add(old);store.loadInto(config);assertEquals("/login LOCAL_NEW",config.servers.getFirst().loginCommand);
 }
 @Test void hudOptionsPersistLocally(){var config=CoreConfigLoader.loadConfig(dir);config.hud.hudAlwaysDisplay=true;config.hud.hudHistoryLimit=7;config.hud.hudWallet=false;config.hud.hudX=123;CoreConfigLoader.saveAllConfigs(config,dir);var loaded=CoreConfigLoader.loadConfig(dir);assertTrue(loaded.hud.hudAlwaysDisplay);assertEquals(7,loaded.hud.hudHistoryLimit);assertFalse(loaded.hud.hudWallet);assertEquals(123,loaded.hud.hudX);}
}
