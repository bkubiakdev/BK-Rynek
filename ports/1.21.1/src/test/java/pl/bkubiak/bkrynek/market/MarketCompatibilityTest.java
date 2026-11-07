package pl.bkubiak.bkrynek.market;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.*;
import pl.bkubiak.bkrynek.core.config.*;
import pl.bkubiak.bkrynek.core.manager.ClientPriceListManager;
import pl.bkubiak.bkrynek.core.scan.*;
import java.nio.file.*;
import java.util.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import com.sun.net.httpserver.HttpServer;
import java.util.concurrent.*;
class MarketCompatibilityTest {
    @Test void cleanLegacyBuySellAliasesAndModernPrecedence(){
        String wire="""
            {"name":"Anarchia_Glowny","settings":{"modules.settings.auto_market.item_registry":[
              {"name":"§6Miecz Żółty +7","material":"minecraft:diamond_sword","buy":false,"sell":true,"minBuyCount":2,"minSellCount":3}
            ]}}
            """;
        var p=ProfileCodec.decode(wire);var item=p.prices.getFirst();
        assertFalse(item.buyEnabled);assertTrue(item.sellEnabled);assertFalse(item.unitMode);
        assertEquals(2,item.requiredCount);assertEquals(3,item.sellCount);
        var exported=JsonParser.parseString(ProfileCodec.encode(p)).getAsJsonObject();
        assertEquals("Anarchia_Glowny",exported.get("name").getAsString());
        var entry=exported.getAsJsonObject("settings").getAsJsonArray("modules.settings.auto_market.item_registry").get(0).getAsJsonObject();
        assertEquals("§6Miecz Żółty +7",entry.get("name").getAsString());
        assertFalse(entry.get("buyEnabled").getAsBoolean());assertTrue(entry.get("sellEnabled").getAsBoolean());
        var modern=JsonParser.parseString(wire).getAsJsonObject();
        var original=modern.getAsJsonObject("settings").getAsJsonArray("modules.settings.auto_market.item_registry").get(0).getAsJsonObject();
        original.addProperty("buyEnabled",true);original.addProperty("sellEnabled",false);
        var result=ProfileCodec.decode(modern.toString()).prices.getFirst();assertTrue(result.buyEnabled);assertFalse(result.sellEnabled);
    }
    @Test void pastedCleanProfileKeepsProfileAndFormattedItemNames()throws Exception{
        var p=profile();p.profileName="Anarchia_Glowny-v3";p.prices.getFirst().name="§6Miecz Żółty +7";
        var config=new ServersConfig();var store=new ProfileStore(directory);
        var imported=store.importNew(ProfileCodec.encode(p),config);
        assertEquals(p.profileName,imported.profileName);assertEquals(p.prices.getFirst().name,imported.prices.getFirst().name);
        assertTrue(Files.exists(store.directory().resolve(p.profileName+".json")));
    }
    @TempDir Path directory;
    private ServerEntry profile(){ServerEntry p=ProfileCodec.defaults("Test");p.loreRegex="Cena: ([0-9.,]+)";PriceEntry item=new PriceEntry();item.material="minecraft:diamond";item.maxPrice=100;item.name="Diamond";p.prices.add(item);return p;}
    private ScanResult scan(ServerEntry p,String...lore){ServersConfig c=new ServersConfig();c.servers.add(p);ClientPriceListManager.fullReloadMemory(c);ClientPriceListManager.setActiveProfile(p.profileName);ScanInput input=new ScanInput("Diamond",List.of(lore),"minecraft:diamond","",1,0,0,null);input.details=new ItemDetails(false,null,null,null,Map.of(),List.of());return ScanEvaluator.evaluate(input,c,false);}
    @Test void bannedLoreUsesRawCaseInsensitiveLiteralAndDoesNotApplyToSales(){
        ServerEntry p=profile();p.prices.getFirst().bannedLore="OTRUCIE; other";assertFalse(scan(p,"Cena: 90","§cOtrucie przeciwnika I").highlight);assertTrue(scan(p,"Cena: 90","Zwykły przedmiot").highlight);
        p.prices.getFirst().sellEnabled=true;assertNotNull(ClientPriceListManager.findMatchingPriceEntry("Diamond",List.of("Otrucie"),"minecraft:diamond","",0,null,new ItemDetails(true,null,null,null,Map.of(),List.of())));
    }
    @Test void disabledBuyingNeverBuysSellOnlyEntry(){ServerEntry p=profile();p.prices.getFirst().buyEnabled=false;p.prices.getFirst().sellEnabled=true;assertFalse(scan(p,"Cena: 1").highlight);}
    @Test void mapsAndPotionsKeepBuyAndSellSemantics(){
        PriceEntry item=profile().prices.getFirst();item.enchantments.put("minecraft:sharpness",3);
        assertTrue(new ItemDetails(false,null,null,null,Map.of("sharpness",4),List.of()).matches(item));
        assertFalse(new ItemDetails(true,null,null,null,Map.of("sharpness",4),List.of()).matches(item));
        item.bannedEnchantsList.add("minecraft:binding_curse");assertFalse(new ItemDetails(false,null,null,null,Map.of("sharpness",3,"binding_curse",1),List.of()).matches(item));
        item.enchantments.clear();item.bannedEnchantsList.clear();PriceEntry.PotionRequirement fx=new PriceEntry.PotionRequirement();fx.effectId="strength";fx.amplifier=1;fx.duration=3600;item.potionEffects.add(fx);
        assertFalse(new ItemDetails(false,null,null,null,Map.of(),List.of()).matches(item));assertTrue(new ItemDetails(false,null,null,null,Map.of(),List.of(fx)).matches(item));
    }
    @Test void cleanEnvelopeAndMultiplierRoundTrip(){
        ServerEntry p=profile();p.domains.add("example.org");p.prices.getFirst().bannedLore="Otrucie";p.prices.getFirst().unitMode=true;
        JsonObject settings=new JsonObject();JsonObject slider=new JsonObject();slider.addProperty("value",173);slider.addProperty("multiplier",3);settings.add("modules.settings.auto_market.confirm_delay",slider);
        settings.addProperty("modules.settings.auto_market.custom_title","Rynek");p.cleanSettings=settings;p.marketConfirmDelayMs=173;p.confirmAttempts=3;p.marketGuiTitle="Rynek";
        String encoded=ProfileCodec.encodeLocal(p);JsonObject root=JsonParser.parseString(encoded).getAsJsonObject();
        assertTrue(root.has("name")&&root.has("date")&&root.has("server")&&root.has("settings"));assertFalse(root.has("servers"));
        JsonObject item=root.getAsJsonObject("settings").getAsJsonArray("modules.settings.auto_market.item_registry").get(0).getAsJsonObject();
        assertTrue(item.has("minBuyCount")&&item.has("minSellCount"));assertFalse(item.has("requiredCount")||item.has("sellCount")||item.has("componentCount"));
        ServerEntry decoded=ProfileCodec.decode(encoded);assertEquals(173,decoded.marketConfirmDelayMs);assertEquals(3,decoded.confirmAttempts);assertEquals("Rynek",decoded.marketGuiTitle);assertEquals("Otrucie",decoded.prices.getFirst().bannedLore);
        assertEquals(slider,JsonParser.parseString(ProfileCodec.encodeLocal(decoded)).getAsJsonObject().getAsJsonObject("settings").get("modules.settings.auto_market.confirm_delay"));
    }
    @Test void exportNeverSharesCredentials(){ServerEntry p=profile();p.loginCommand="/login SECRET";p.loginPassword="SECRET";p.cleanSettings.addProperty("modules.settings.auto_market.webhook_url","SECRET");p.cleanSettings.addProperty("adminToken","SECRET");assertFalse(ProfileCodec.encode(p).contains("SECRET"));assertTrue(ProfileCodec.encodeLocal(p).contains("SECRET"));}
    @Test void migrationPreservesOriginalAndUsesCleanFiles()throws Exception{
        ServersConfig config=new ServersConfig();config.servers.add(profile());Path old=directory.resolve(CoreConfigLoader.getActiveConfigName()+".json");Files.writeString(old,"original");ProfileStore store=new ProfileStore(directory);store.loadInto(config);
        assertEquals("original",Files.readString(old));assertEquals("original",Files.readString(old.resolveSibling(old.getFileName()+".pre-clean.bak")));
        assertTrue(JsonParser.parseString(Files.readString(store.directory().resolve("Test.json"))).getAsJsonObject().has("settings"));
    }
    @Test void corruptImportAndSaveDoNotOverwriteAnything()throws Exception{
        ProfileStore store=new ProfileStore(directory);ServersConfig c=new ServersConfig();c.servers.add(profile());store.save(profile());Path file=store.directory().resolve("Test.json");String before=Files.readString(file);
        assertThrows(RuntimeException.class,()->store.importNew("{bad",c));assertEquals(before,Files.readString(file));assertEquals(1,c.servers.size());
        Files.writeString(file,"broken");assertThrows(RuntimeException.class,()->store.save(profile()));assertEquals("broken",Files.readString(file));
    }
    @Test void importedNameCollisionCreatesNewProfile()throws Exception{ProfileStore store=new ProfileStore(directory);ServersConfig c=new ServersConfig();c.servers.add(profile());store.save(profile());ServerEntry added=store.importNew(ProfileCodec.encode(profile()),c);assertEquals("Test_2",added.profileName);assertEquals(2,c.servers.size());}
    @Test void invalidPricesAndRegexRejected(){ServerEntry p=profile();p.prices.getFirst().maxPrice=Double.NaN;assertThrows(IllegalArgumentException.class,()->ProfileCodec.validate(p));p.prices.getFirst().maxPrice=1;p.loreRegex="[";assertThrows(IllegalArgumentException.class,()->ProfileCodec.validate(p));}
    @Test void cloudWireRoundTripAndBombLimits()throws Exception{
        String json=ProfileCodec.encode(profile());assertEquals(json,CloudClient.decode(CloudClient.encode(json)));assertThrows(Exception.class,()->CloudClient.encode("x".repeat(ProfileCodec.MAX_BYTES+1)));
        var bytes=new java.io.ByteArrayOutputStream();try(var gzip=new java.util.zip.GZIPOutputStream(bytes)){gzip.write(new byte[ProfileCodec.MAX_BYTES+1]);}
        String raw="BKGZ1:"+Base64.getEncoder().encodeToString(bytes.toByteArray()),key="BK-Client-Config-Protection-Key-2026";StringBuilder wire=new StringBuilder();for(int i=0;i<raw.length();i++)wire.append((char)(raw.charAt(i)^key.charAt(i%key.length())));
        assertThrows(java.io.IOException.class,()->CloudClient.decode(wire.toString()));
    }
    @Test void badCodesNeverBecomeUrls(){for(String code:List.of("../admin","https://example.org","BK-","BK-abc/../../xx"))assertThrows(IllegalArgumentException.class,()->CloudClient.parseCode(code));assertEquals("abcdefghijkl",CloudClient.parseCode("BK-abcdefghijkl").key());}
    @Test void cloudHttpSuccessForbiddenAndOversized()throws Exception{
        HttpServer server=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
        byte[] body=CloudClient.encode(ProfileCodec.encode(profile())).getBytes(StandardCharsets.UTF_8);
        server.createContext("/abcdefghijkl",exchange->{exchange.sendResponseHeaders(200,body.length);exchange.getResponseBody().write(body);exchange.close();});
        server.createContext("/forbidden123",exchange->{exchange.sendResponseHeaders(403,-1);exchange.close();});
        server.createContext("/oversized123",exchange->{exchange.sendResponseHeaders(200,ProfileCodec.MAX_BYTES+1);try{exchange.getResponseBody().write(new byte[ProfileCodec.MAX_BYTES+1]);}catch(Exception ignored){}exchange.close();});
        server.start();try{
            CloudClient client=new CloudClient(URI.create("http://127.0.0.1:"+server.getAddress().getPort()+"/"));
            assertNotNull(ProfileCodec.decode(client.download("BK-abcdefghijkl").get(5,TimeUnit.SECONDS)));
            assertThrows(ExecutionException.class,()->client.download("BK-forbidden123").get(5,TimeUnit.SECONDS));
            assertThrows(ExecutionException.class,()->client.download("BK-oversized123").get(5,TimeUnit.SECONDS));
        }finally{server.stop(0);}
    }
    @Test void sellCommandPreservesDecimalPriceAndQuantity(){assertEquals("wystaw 3 12.75",SellPolicy.command("/wystaw {quantity} {price}",3,12.75));assertEquals(98,SellPolicy.afterTax(100,2));assertThrows(IllegalArgumentException.class,()->SellPolicy.command("/wystaw\nother",1,2));}
    @Test void cloudUploadDeletePrivateAndTimeout()throws Exception{
        HttpServer server=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
        java.util.concurrent.atomic.AtomicReference<String> uploaded=new java.util.concurrent.atomic.AtomicReference<>();
        String owner="abcdefghijklmnop1234567890";
        server.createContext("/post",exchange->{uploaded.set(new String(exchange.getRequestBody().readAllBytes(),StandardCharsets.UTF_8));byte[] response=("{\"key\":\"abcdefghijkl\",\"deletionKey\":\""+owner+"\"}").getBytes(StandardCharsets.UTF_8);exchange.sendResponseHeaders(200,response.length);exchange.getResponseBody().write(response);exchange.close();});
        server.createContext("/abcdefghijkl",exchange->{if(owner.equals(exchange.getRequestHeaders().getFirst("Deletion-Key")))exchange.sendResponseHeaders(204,-1);else exchange.sendResponseHeaders(403,-1);exchange.close();});
        server.createContext("/timeout12345",exchange->{try{Thread.sleep(250);}catch(InterruptedException ignored){}exchange.close();});
        server.start();try{
            CloudClient c=new CloudClient(URI.create("http://127.0.0.1:"+server.getAddress().getPort()+"/"),2000);
            var share=c.upload(ProfileCodec.encode(profile())).get(5,TimeUnit.SECONDS);assertEquals("BK-abcdefghijkl",share.code());
            assertNotNull(ProfileCodec.decode(CloudClient.decode(uploaded.get())));c.delete(share.key(),owner).get(5,TimeUnit.SECONDS);
            assertEquals(owner,CloudClient.parseCode(share.code()+owner).credential());
            CloudClient shortTimeout=new CloudClient(URI.create("http://127.0.0.1:"+server.getAddress().getPort()+"/"),80);
            assertThrows(ExecutionException.class,()->shortTimeout.download("BK-timeout12345").get(5,TimeUnit.SECONDS));
            assertThrows(ExecutionException.class,()->c.download("BK-notfound1234").get(5,TimeUnit.SECONDS));
        }finally{server.stop(0);}
    }
    @Test void colorAndAttemptsUseCleanWireShape(){
        var p=profile();p.highlightColor="#CC123456";p.confirmAttempts=4;
        var encoded=JsonParser.parseString(ProfileCodec.encodeLocal(p)).getAsJsonObject();var settings=encoded.getAsJsonObject("settings");
        var color=settings.getAsJsonObject("modules.settings.auto_market.cheap_color");assertEquals(204,color.get("a").getAsInt());assertEquals(18,color.get("r").getAsInt());
        var result=ProfileCodec.decode(encoded.toString());assertEquals(p.highlightColor,result.highlightColor);assertEquals(4,result.confirmAttempts);
    }
}
