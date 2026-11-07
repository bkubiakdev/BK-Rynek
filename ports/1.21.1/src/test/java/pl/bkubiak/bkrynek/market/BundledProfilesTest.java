package pl.bkubiak.bkrynek.market;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import pl.bkubiak.bkrynek.core.config.*;
import java.nio.file.*;
import static org.junit.jupiter.api.Assertions.*;
class BundledProfilesTest {
 @TempDir Path dir;
 @Test void freshInstallContainsBothDownloadedProfiles()throws Exception {
  var config=CoreConfigLoader.createDefaultConfig();assertEquals("Anarchia",config.defaultProfile);assertEquals(2,config.servers.size());
  var a=config.servers.get(0);var m=config.servers.get(1);assertEquals(54,a.prices.size());assertEquals(55,m.prices.size());assertTrue(a.domains.contains("anarchia.gg"));assertTrue(m.domains.contains("minestar.gg"));assertFalse(a.minestarMode);assertTrue(m.minestarMode);assertEquals(24,m.confirmSlot);assertEquals(46,m.minestarNextSlot);
  var store=new ProfileStore(dir);store.loadInto(config);assertFalse(BundledProfiles.install(store,config));assertEquals(2,config.servers.size());
 }
 @Test void updateImportsOnceAndPreservesUserProfiles()throws Exception {
  var config=new ServersConfig();var user=ProfileCodec.defaults("Anarchia");user.prices.add(new PriceEntry());user.prices.getFirst().material="minecraft:stone";config.servers.add(user);config.defaultProfile="Anarchia";
  var store=new ProfileStore(dir);store.save(user);String original=Files.readString(store.directory().resolve("Anarchia.json"));
  assertTrue(BundledProfiles.install(store,config));assertEquals(3,config.servers.size());assertEquals("Anarchia_2",config.servers.get(1).profileName);assertEquals(original,Files.readString(store.directory().resolve("Anarchia.json")));assertEquals("Anarchia",config.defaultProfile);
  var imported=config.servers.get(1);imported.prices.getFirst().maxPrice=123.45;store.save(imported);store.remove("MineStar");config.servers.removeIf(p->p.profileName.equals("MineStar"));
  assertFalse(BundledProfiles.install(store,config));assertEquals(2,config.servers.size());assertEquals(123.45,imported.prices.getFirst().maxPrice);assertFalse(Files.exists(store.directory().resolve("MineStar.json")));
 }
 @Test void interruptedInstallationReusesAlreadySavedProfile()throws Exception {
  var config=new ServersConfig();var store=new ProfileStore(dir);var original=CoreConfigLoader.createDefaultConfig().servers.getFirst();original.profileName="Moj import";store.save(original);config.servers.add(original);
  assertTrue(BundledProfiles.install(store,config));assertEquals(2,config.servers.size());assertEquals("Moj import",Files.readString(dir.resolve("bundled_profiles/BK-AO0nxQDOD0wy.installed")).trim());
 }
}
