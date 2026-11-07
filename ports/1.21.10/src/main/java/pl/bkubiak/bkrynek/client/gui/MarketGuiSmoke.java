package pl.bkubiak.bkrynek.client.gui;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.ScreenshotRecorder;
import pl.bkubiak.bkrynek.client.BkRynekClient;
import pl.bkubiak.bkrynek.client.config.ConfigLoader;
import pl.bkubiak.bkrynek.client.market.*;
import pl.bkubiak.bkrynek.core.config.*;
import pl.bkubiak.bkrynek.core.manager.ClientPriceListManager;
import pl.bkubiak.bkrynek.market.*;
import aethereal.ui.*;
import aethereal.ui.setting.*;
import com.sun.net.httpserver.HttpServer;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.CompletableFuture;
public final class MarketGuiSmoke {
 static final java.util.List<String> webhookBodies=new java.util.concurrent.CopyOnWriteArrayList<>();static int quickPixelX,quickPixelY;static float quickPixelScale;
 static int tick,stage,checks,delay,packetWait,marketRound,groupProbe;static BkRynekScreen screen;static MarketService market;static HttpServer server;static String uploaded;static boolean deleted;
 static pl.bkubiak.bkrynek.client.market.clean.AutoSellController sellProbe;static pl.bkubiak.bkrynek.client.market.clean.PriceEntry sellRule;static int sellRound;
 static QuickAddScreen quick;static net.minecraft.client.gui.screen.Screen quickParent;static int quickCount;static double beforePrice;
 static CompletableFuture<Void> reload;static final String KEY="abcdefghijkl",OWNER="abcdefghijklmnop1234567890";
 static Object read(Object o,String key)throws Exception{var f=o.getClass().getDeclaredField(key);f.setAccessible(true);return f.get(o);}
 static Object prop(Object o,String key)throws Exception{var m=o.getClass().getDeclaredMethod(key);m.setAccessible(true);return m.invoke(o);}
 static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);checks++;System.out.println("GUI_CHECK "+message);}
 static void shot(MinecraftClient c,String name){ScreenshotRecorder.saveScreenshot(c.runDirectory,name+".png",c.getFramebuffer(),1,t->System.out.println("BK_GUI_CAPTURE "+name));}
 static void click(float x,float y)throws Exception{double factor=(float)read(screen,"scale")/MinecraftClient.getInstance().getWindow().getScaleFactor();screen.mouseMoved(x*factor,y*factor);mouseClicked(screen,x*factor,y*factor,0);mouseReleased(screen,x*factor,y*factor,0);}
 static void action(String id)throws Exception{var b=(Widget)((Map<?,?>)read(screen.menu(),"buttons")).get(id);if(b==null)throw new AssertionError("No button "+id);System.out.println("GUI_ACTION "+id+" tab="+screen.menu().tab()+" group="+read(screen.menu(),"group")+" visible="+((List<?>)read(screen.menu(),"visibleWidgets")).contains(b));click(b.x()+b.width()/2,b.y()+b.height()/2);System.out.println("GUI_ACTION_DONE "+id+" tab="+screen.menu().tab()+" group="+read(screen.menu(),"group"));}
 static void input(TextFieldSettingElement f,String text)throws Exception{click(f.inputBounds.x()+30,f.inputBounds.y()+10);keyPressed(screen,65,0,2);for(char c:text.toCharArray())charTyped(screen,c,0);check(f.inputField.text().equals(text),"Typing: "+text);}
 static TextFieldSettingElement editor(String key)throws Exception{for(Object row:(List<?>)read(screen.menu(),"rows"))if(key.equals(prop(row,"key")))return (TextFieldSettingElement)prop(row,"input");throw new AssertionError(key);}
 static void cloudServer()throws Exception{
  server=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
  server.createContext("/post",e->{try{uploaded=CloudClient.decode(new String(e.getRequestBody().readAllBytes(),StandardCharsets.UTF_8));byte[] b=("{\"key\":\""+KEY+"\",\"deletionKey\":\""+OWNER+"\"}").getBytes(StandardCharsets.UTF_8);e.sendResponseHeaders(200,b.length);e.getResponseBody().write(b);}finally{e.close();}});
  server.createContext("/"+KEY,e->{try{if(e.getRequestMethod().equals("DELETE")){deleted=OWNER.equals(e.getRequestHeaders().getFirst("Deletion-Key"));e.sendResponseHeaders(deleted?204:403,-1);}else{byte[] b=CloudClient.encode(uploaded).getBytes(StandardCharsets.UTF_8);e.sendResponseHeaders(200,b.length);e.getResponseBody().write(b);}}finally{e.close();}});server.createContext("/webhook",e->{try{webhookBodies.add(new String(e.getRequestBody().readAllBytes(),StandardCharsets.UTF_8));e.sendResponseHeaders(204,-1);}finally{e.close();}});server.start();
 }
 static void openShare()throws Exception{var m=MenuWindow.class.getDeclaredMethod("shareDialog",CloudLibrary.Entry.class);m.setAccessible(true);m.invoke(screen.menu(),market.shares().getFirst());}
 public static void install(){ClientTickEvents.END_CLIENT_TICK.register(c->{if(c.getOverlay()!=null)return;tick++;
  try{
   if(tick==40){MarketEngineChecks.run();pl.bkubiak.bkrynek.dev.FullComparisonChecks.run();cloudServer();setup(c);return;}
   if(sellProbe!=null)sellProbe.onTick(List.of(sellRule));
   if(tick<80||tick%24!=0)return;
   if(market.busy()){if(++delay>30)throw new AssertionError("Cloud timeout");return;}delay=0;
   System.out.println("GUI_STAGE "+stage);
   switch(stage){
    case 0->{check(MenuWindow.MENU_WIDTH>MenuWindow.MENU_HEIGHT,"Wide AutoMarket dashboard");check(screen.menu().itemClipX()==screen.menu().x()+MenuWindow.SIDEBAR_WIDTH+18,"BKClient labeled sidebar");check(org.lwjgl.opengl.GL11.glGetError()==0,"SystemDLC first frame has no GL error");shot(c,"01-items");action("add");}
    case 1->{input(editor("name"),"Żółty diament");input(editor("maxPrice"),"123.75");c.onResolutionChanged();check(editor("name").inputField.text().equals("Żółty diament"),"Draft survives resize");}
    case 2->{shot(c,"02-item-editor");action("saveitem");check(market.items().stream().anyMatch(p->"Żółty diament".equals(p.name)&&p.maxPrice==123.75),"Saved item reaches facade");action("tab1");}
    case 3->{var slider=(SliderSettingElement)((Map<?,?>)read(screen.menu(),"sliders")).get("marketNextDelayMs");click(slider.trackBounds.x()+slider.trackBounds.width(),slider.trackBounds.y());check(slider.currentValue==1000,"Full refresh slider endpoint");keyPressed(screen,257,0,0);check(market.profile().marketNextDelayMs==1000,"Slider saved");shot(c,"03-settings");action("group1Rynek i sloty");}
    case 4->{for(Object row:(List<?>)read(screen.menu(),"rows"))if("rapyMode".equals(prop(row,"key"))){var toggle=(ToggleSwitch)prop(row,"toggle");click(toggle.x()+5,toggle.y()+5);break;}keyPressed(screen,257,0,0);check(market.profile().rapyMode&&market.profile().refreshSlot==1&&market.profile().confirmSlot==11&&!market.profile().minestarMode&&!market.profile().aggressiveAnarchiaMode,"Rapy exclusivity and Full slots");action("tab2");}
    case 5->{shot(c,"04-history");action("tab3");}
    case 6->{shot(c,"05-configs");action("create");}
    case 7->{input((TextFieldSettingElement)read(screen.menu(),"dialogField"),"Nowy Żółty");shot(c,"06-create");action("confirmNowy profil");check(market.profile().profileName.equals("Nowy Żółty"),"Create profile");}
    case 8->{action("rename");}
    case 9->{input((TextFieldSettingElement)read(screen.menu(),"dialogField"),"Żółty finalny");action("confirmZmień nazwę");check(market.profile().profileName.equals("Żółty finalny"),"Rename profile");}
    case 10->{action("export");check(!c.keyboard.getClipboard().contains("LOCAL_TEST_SECRET"),"JSON excludes local secrets");action("share");}
    case 11->{check(c.keyboard.getClipboard().equals("BK-"+KEY),"Share copies only public code: operation="+market.operation()+", uploaded="+(uploaded!=null)+", status="+read(screen.menu(),"status"));check(uploaded!=null&&!uploaded.contains("LOCAL_TEST_SECRET")&&!uploaded.contains(OWNER),"Cloud excludes secrets and owner key");openShare();}
    case 12->{shot(c,"07-cloud-receipt");action("copyowner"+KEY);check(c.keyboard.getClipboard().equals(OWNER),"Explicit owner-key action");keyPressed(screen,256,0,0);check(c.currentScreen==screen&&read(screen.menu(),"dialog").equals(""),"Escape closes only modal");}
    case 13->{if(read(screen.menu(),"dialog").equals("")){action("importcode");return;}input((TextFieldSettingElement)read(screen.menu(),"dialogField"),"BK-"+KEY);action("confirmImport z chmury");}
    case 14->{check(market.profile().profileName.equals("Żółty finalny_2"),"Cloud import resolves name collision");check(market.profile().loginPassword.isEmpty()&&market.profile().webhookUrl.isEmpty(),"Imported secrets remain empty");openShare();}
    case 15->{action("deletecloud"+KEY);}
    case 16->{action("confirmUsunąć własny config z chmury?");}
    case 17->{check(deleted&&market.shares().isEmpty(),"Cloud delete uses local owner key");shot(c,"08-cloud-complete");c.options.getGuiScale().setValue(1);c.onResolutionChanged();}
    case 18->{shot(c,"09-scale1");check(screen.menu().width()==MenuWindow.MENU_WIDTH,"BKClient panel width");c.options.getGuiScale().setValue(3);c.onResolutionChanged();}
    case 19->{shot(c,"10-scale3");org.lwjgl.glfw.GLFW.glfwSetWindowSize(c.getWindow().getHandle(),760,480);}
    case 20->{shot(c,"11-small");check(screen.menu().x()>=0&&screen.menu().y()>=0,"Small window fits");reload=c.reloadResources();}
    case 21->{if(!reload.isDone())return;reload.join();shot(c,"12-resource-reload");org.lwjgl.glfw.GLFW.glfwSetWindowSize(c.getWindow().getHandle(),1280,800);net.minecraft.client.gui.screen.world.CreateWorldScreen.showTestWorld(c,()->{});}
    case 22->{if(c.currentScreen instanceof net.minecraft.client.gui.screen.world.CreateWorldScreen create){create.getWorldCreator().setGameMode(net.minecraft.client.gui.screen.world.WorldCreator.Mode.SURVIVAL);var method=create.getClass().getDeclaredMethod("createLevel");method.setAccessible(true);method.invoke(create);return;}if(c.player==null||c.world==null)return;pl.bkubiak.bkrynek.dev.InputChecks.run();pl.bkubiak.bkrynek.dev.FullIntegrationChecks.run();screen=new BkRynekScreen(market);c.setScreen(screen);screen.menu().tab(3);}
    case 23->{check(((aethereal.render.ToggleAnimator)read(screen.menu(),"opening")).isOne(),"Menu animation completes alongside HUD/toasts");shot(c,"13-over-world");c.setScreen(new net.minecraft.client.gui.screen.ingame.InventoryScreen(c.player));screen=new BkRynekScreen(market);c.setScreen(screen);screen.menu().tab(1);}
    case 24->{check(((aethereal.render.ToggleAnimator)read(screen.menu(),"opening")).isOne(),"Inventory overlay animation completes");shot(c,"14-over-inventory");c.setScreen(new net.minecraft.client.gui.screen.ChatScreen("",false));screen=new BkRynekScreen(market);c.setScreen(screen);screen.menu().tab(0);}
    case 25->{shot(c,"15-over-chat");int gl=org.lwjgl.opengl.GL11.glGetError();check(gl==0,"No OpenGL error after world/inventory/chat");screen.close();}
    case 26->{check(c.currentScreen!=screen,"Close animation completes");market.select("Anarchia - Główny");screen=new BkRynekScreen(market);c.setScreen(screen);screen.menu().tab(0);}
    case 27->{double f=(float)read(screen,"scale")/c.getWindow().getScaleFactor();float x=screen.menu().x(),y=screen.menu().y();screen.mouseScrolled((screen.menu().itemClipX()+100)*f,(y+300)*f,0,-8);check((float)read(screen.menu(),"listScroll")>0,"Item list scrolls");input((TextFieldSettingElement)read(screen.menu(),"search"),"Diament");}
    case 28->{check((float)read(screen.menu(),"maxListScroll")==0&&(float)read(screen.menu(),"listScroll")==0&&!screen.menu().itemIcons().isEmpty(),"Search filters item cards and resets scroll");double f=(float)read(screen,"scale")/c.getWindow().getScaleFactor();float x=screen.menu().x(),y=screen.menu().y();mouseClicked(screen,(x+35)*f,(y+25)*f,0);mouseDragged(screen,(x+65)*f,(y+45)*f,0,30*f,20*f);mouseReleased(screen,(x+65)*f,(y+45)*f,0);check(screen.menu().x()>x&&screen.menu().y()>y,"Header drags window");action("tab1");}
    case 29->{String id=((Map<String,?>)read(screen.menu(),"buttons")).keySet().stream().filter(k->k.startsWith("bindopenBind")).findFirst().orElseThrow();action(id);keyPressed(screen,71,0,0);keyPressed(screen,257,0,0);check(market.profile().openBind==71,"Key capture updates active draft");boolean enabled=pl.bkubiak.bkrynek.client.gui.modern.MarketSounds.enabled();action("sound"+enabled);check(pl.bkubiak.bkrynek.client.gui.modern.MarketSounds.enabled()!=enabled,"Local sound mute toggles");shot(c,"16-controls");market.stop();market.resetHistory();var p=ProfileCodec.defaults(market.profile().profileName);p.webhookUrl="http://127.0.0.1:"+server.getAddress().getPort()+"/webhook";p.autoReconnect=false;p.autoRepair=false;p.sortingSlot=-1;p.marketRestartDelayMs=5000;var rule=new PriceEntry();rule.name="Diamond";rule.material="minecraft:diamond";rule.maxPrice=100;rule.buyEnabled=true;rule.unitMode=true;p.prices.add(rule);market.update(p);c.setScreen(null);pl.bkubiak.bkrynek.dev.LocalMarketProbe.open();}
    case 30->{if(!(c.currentScreen instanceof net.minecraft.client.gui.screen.ingame.HandledScreen<?>)){if(++packetWait>10)throw new AssertionError("Local market screen timeout");return;}market.start();packetWait=0;}
    case 31->{if(market.history().isEmpty()){debugBuy(c);if(++packetWait>15)throw new AssertionError("Local purchase timeout: "+pl.bkubiak.bkrynek.client.util.SearchAutomationController.getCurrentStatus()+" clicks="+pl.bkubiak.bkrynek.dev.LocalMarketProbe.purchases+" confirms="+pl.bkubiak.bkrynek.dev.LocalMarketProbe.confirmations);return;}check(pl.bkubiak.bkrynek.dev.LocalMarketProbe.purchases>=marketRound+1&&pl.bkubiak.bkrynek.dev.LocalMarketProbe.confirmations==marketRound+1,"Actual local buy and confirm packets, mode="+marketRound);check(market.history().size()==1&&market.history().getFirst().price==90,"Server confirmation records one purchase");check(pl.bkubiak.bkrynek.client.market.clean.AutoMarketHistoryManager.getInstance().getBoughtCount()==1&&pl.bkubiak.bkrynek.client.market.clean.AutoMarketHistoryManager.getInstance().getTotalSpent()==90,"Confirmed packet increments spent and count once");check(pl.bkubiak.bkrynek.client.market.clean.ScoreboardUtility.getBalance()==1000-90*(marketRound+1),"Wallet reads server deduction after purchase");market.stop();pl.bkubiak.bkrynek.dev.LocalMarketProbe.open();}
    case 32->{check(!market.running()&&market.history().size()==1&&pl.bkubiak.bkrynek.dev.LocalMarketProbe.confirmations==marketRound+1,"Stop prevents another local purchase, mode="+marketRound);if(marketRound<3){marketRound++;var p=market.profile();p.aggressiveAnarchiaMode=marketRound==1;p.rapyMode=marketRound==2;p.minestarMode=marketRound==3;p.refreshSlot=marketRound==2?1:0;p.confirmSlot=marketRound==2?11:10;pl.bkubiak.bkrynek.dev.LocalMarketProbe.confirmSlot=p.confirmSlot;market.update(p);market.resetHistory();c.player.closeHandledScreen();pl.bkubiak.bkrynek.dev.LocalMarketProbe.open();stage=30;packetWait=0;return;}screen=new BkRynekScreen(market);c.setScreen(screen);screen.menu().tab(2);}
    case 33->{shot(c,"17-confirmed-history");market.stop();c.player.closeHandledScreen();c.setScreen(null);pl.bkubiak.bkrynek.dev.LocalMarketProbe.prepareSale();packetWait=0;}
    case 34->{if(c.player.getInventory().getStack(0).getCount()!=3){if(++packetWait>10)throw new AssertionError("Sale inventory fixture timeout");return;}sellRule=new pl.bkubiak.bkrynek.client.market.clean.PriceEntry("Diamond","minecraft:diamond");sellRule.setSellEnabled(true);sellRule.setSellPrice(150);sellRule.setMinSellCount(2);sellProbe=new pl.bkubiak.bkrynek.client.market.clean.AutoSellController();sellProbe.setAutoSellEnabled(true);sellProbe.setSellIntervalMs(100);sellProbe.setMinestarSellMode(sellRound==1);packetWait=0;}
    case 35->{if(pl.bkubiak.bkrynek.dev.LocalMarketProbe.sales<sellRound+1){if(++packetWait>12)throw new AssertionError("Sale command timeout, split="+sellRound);return;}check(pl.bkubiak.bkrynek.dev.LocalMarketProbe.saleQuantity==2&&pl.bkubiak.bkrynek.dev.LocalMarketProbe.salePrice==150,"Actual sell command quantity and price, split="+sellRound);sellProbe.reset();sellProbe=null;if(sellRound==0){sellRound=1;pl.bkubiak.bkrynek.dev.LocalMarketProbe.prepareSale();stage=34;packetWait=0;return;}}
    case 36->{var webhookSale=new pl.bkubiak.bkrynek.client.market.clean.AutoSellController();webhookSale.setWebhookUrl("http://127.0.0.1:"+server.getAddress().getPort()+"/webhook");webhookSale.onTitleMessage("przedmiot zostal kupiony za 120$");check(pl.bkubiak.bkrynek.dev.LocalMarketProbe.sales==2,"Reset leaves no pending sell");var reconnect=new pl.bkubiak.bkrynek.client.market.clean.ReconnectController();reconnect.setLastServer(new net.minecraft.client.network.ServerInfo("Probe","127.0.0.1:9",net.minecraft.client.network.ServerInfo.ServerType.OTHER));reconnect.setDelaySeconds(5);var disconnected=new net.minecraft.client.gui.screen.TitleScreen();reconnect.onDisconnectScreenInit(disconnected);check(reconnect.isPending()&&reconnect.getSecondsUntilReconnect()<=5,"Reconnect countdown uses seconds");reconnect.cancel();reconnect.onDisconnectScreenInit(disconnected);check(!reconnect.isPending()&&reconnect.isCancelled(),"Cancelled reconnect stays cancelled on same screen");screen=new BkRynekScreen(market);c.setScreen(screen);screen.menu().tab(1);}
    case 37->{action("group1"+new String[]{"Podstawowe","Rynek i sloty","Sprzedaż","Połączenie","Wygląd"}[groupProbe]);}
    case 38->{check(!((List<?>)read(screen.menu(),"rows")).isEmpty(),"Settings group renders rows: "+groupProbe);double f=(float)read(screen,"scale")/c.getWindow().getScaleFactor();screen.mouseScrolled((screen.menu().x()+400)*f,(screen.menu().y()+300)*f,0,-20);}
    case 39->{shot(c,"18-settings-group-"+groupProbe);check(org.lwjgl.opengl.GL11.glGetError()==0,"Scrolled form has no GL error: "+groupProbe);if(++groupProbe<5){stage=37;return;}c.getToastManager().clear();c.getTutorialManager().setStep(net.minecraft.client.tutorial.TutorialStep.NONE);market.select("Rapy - Diamenty");screen=new BkRynekScreen(market);c.setScreen(screen);}
    case 40->{check(!screen.menu().itemIcons().isEmpty(),"Item sprites survive profile switch");shot(c,"19-items-visible");double f=(float)read(screen,"scale")/c.getWindow().getScaleFactor();screen.mouseScrolled((screen.menu().itemClipX()+100)*f,(screen.menu().y()+300)*f,0,-1);}
    case 41->{check(screen.menu().itemIcons().size()>=4,"Partly scrolled rows keep icons");shot(c,"20-items-scrolled");screen.menu().tab(1);}
    case 42->{action("group1Rynek i sloty");}
    case 43->{
        check(Arrays.stream(MarketFields.SETTINGS_FIELDS).anyMatch(t->t.equals("aggressiveAnarchiaMode|Anarchia")),"Anarchia uses Full UI label with existing config key");
        for(Object row:(List<?>)read(screen.menu(),"rows")){var field=(TextFieldSettingElement)prop(row,"input");if(field!=null)check(!field.inputField.text().contains("\n"),"Single-line field: "+prop(row,"key"));}
        input(editor("marketCommands"),"/ah; /market");keyPressed(screen,257,0,0);check(market.profile().marketCommands.equals(List.of("/ah","/market")),"Plain commands saved as compatible list");
    }
    case 44->{
        shot(c,"21-command-input");var field=editor("marketCommands");click(field.inputBounds.x()+30,field.inputBounds.y()+10);keyPressed(screen,65,0,2);
        c.keyboard.setClipboard("/ah\r\n;\t/market");keyPressed(screen,86,0,2);check(field.inputField.text().equals("/ah ; /market"),"Multiline paste normalized to one row");keyPressed(screen,65,0,2);keyPressed(screen,67,0,2);check(c.keyboard.getClipboard().equals("/ah ; /market"),"Copy uses initialized Minecraft clipboard");keyPressed(screen,88,0,2);check(field.inputField.text().isEmpty(),"Cut removes selected text");keyPressed(screen,86,0,2);check(field.inputField.text().equals("/ah ; /market"),"Paste restores cut text");
        keyPressed(screen,257,0,0);check(market.profile().marketCommands.equals(List.of("/ah","/market")),"Pasted commands round-trip");
        input(field,"/"+"a".repeat(160));check(field.inputField.viewportOffset()>0,"Long input scrolls horizontally");keyPressed(screen,268,0,0);check(field.inputField.cursorIndex()==0&&field.inputField.viewportOffset()==0,"Home restores input viewport");
        keyPressed(screen,269,0,0);check(field.inputField.cursorIndex()==161&&field.inputField.viewportOffset()>0,"End follows caret");input(field,"/ah; /market");keyPressed(screen,257,0,0);action("group1Wygląd");
    }
    case 45->{action("colorhighlightColor");}
    case 46->{
        var picker=(MarketColorPicker)read(screen.menu(),"colorPicker");check(picker!=null,"Color swatch opens picker");float px=(float)read(picker,"x"),py=(float)read(picker,"y");
        click(px+186,py+195);click(px+280,py+45);check(!picker.value().equals(market.profile().highlightColor),"Hue and saturation controls select color");
    }
    case 47->{
        shot(c,"22-color-picker");var picker=(MarketColorPicker)read(screen.menu(),"colorPicker");input(picker.hex,"#ZZZZZZ");action("applycolor");check(read(screen.menu(),"colorPicker")!=null,"Invalid HEX keeps picker open");input(picker.hex,"#24C8FA");
    }
    case 48->{action("applycolor");check(read(screen.menu(),"colorPicker")==null,"Valid picker applies");}
    case 49->{
        keyPressed(screen,257,0,0);check(market.profile().highlightColor.endsWith("24C8FA"),"Picker color saved to profile");
        var imported=ProfileCodec.decode(market.exportProfile());check(imported.highlightColor.endsWith("24C8FA"),"Color survives Full profile export and import");shot(c,"23-color-saved");action("colorhighlightColorStack");
    }
    case 50->{var picker=(MarketColorPicker)read(screen.menu(),"colorPicker");input(picker.hex,"#112233");action("cancelcolor");}
    case 51->{keyPressed(screen,257,0,0);check(!market.profile().highlightColorStack.endsWith("112233"),"Cancel leaves other highlight color unchanged");action("colorhighlightColor");}
    case 52->{keyPressed(screen,256,0,0);check(read(screen.menu(),"colorPicker")==null&&c.currentScreen==screen,"Escape closes picker only");check(org.lwjgl.opengl.GL11.glGetError()==0,"Color shaders leave no GL error");market.stop();var p=market.profile();p.highlightMode="Border";p.prices.getFirst().name="Diamond";p.prices.stream().filter(t->"minecraft:emerald".equals(t.material)).forEach(t->t.name="Emerald");p.loreRegex=ProfileCodec.defaults("ref").loreRegex;market.update(p);pl.bkubiak.bkrynek.client.keybinding.ToggleScanner.scanningEnabled=false;c.setScreen(null);pl.bkubiak.bkrynek.dev.LocalMarketProbe.open();}
    case 53->{check(c.currentScreen instanceof net.minecraft.client.gui.screen.ingame.HandledScreen<?>,"Legacy highlight shown on real container");check(!pl.bkubiak.bkrynek.client.keybinding.ToggleScanner.scanningEnabled&&!market.running()&&CleanMarketEngine.evaluate(c.player.currentScreenHandler.getSlot(2)).highlight,"Legacy highlight has an actual matching offer");var cache=(pl.bkubiak.bkrynek.core.scan.ScanResult[])readHandled(c.currentScreen,"lastResults");check(cache!=null&&cache[2]!=null&&cache[2].highlight,"Passive highlight renders with scanning stopped");shot(c,"24-legacy-highlight");check(org.lwjgl.opengl.GL11.glGetError()==0,"Legacy highlight leaves no GL error");quickParent=c.currentScreen;quickCount=market.items().size();}

    case 54->{var handled=(net.minecraft.client.gui.screen.ingame.HandledScreen<?>)quickParent;var focus=net.minecraft.client.gui.screen.ingame.HandledScreen.class.getDeclaredField("focusedSlot");focus.setAccessible(true);focus.set(handled,handled.getScreenHandler().getSlot(2));keyPressed(handled,65,0,2);check(c.currentScreen instanceof QuickAddScreen,"Ctrl+A over offer opens Quick Add");quick=(QuickAddScreen)c.currentScreen;}
    case 55->{quickPixelScale=(float)read(quick,"scale");quickPixelX=Math.round((float)read(quick,"x")*quickPixelScale);quickPixelY=Math.round((float)read(quick,"y")*quickPixelScale);shot(c,"25-quick-add");quickInput("buy","-1");quickInput("sell","12.5");keyPressed(quick,257,0,0);check(c.currentScreen==quick&&market.items().size()==quickCount,"Negative quick-add price leaves profile unchanged");quickInput("buy","90,25");quickInput("sell","125.50");}
    case 56->{keyPressed(quick,257,0,0);check(c.currentScreen==quickParent,"Quick Add returns to original container");check(market.items().size()==quickCount+1,"Quick Add inserts once");var added=market.items().getLast();check(added.maxPrice==90.25&&added.sellPrice==125.5&&added.buyEnabled&&added.sellEnabled,"Quick Add prices and enable flags match Full");check(added.requiredCount==1&&added.sellCount==1&&added.material.endsWith("diamond"),"Quick Add retains extracted material and counts");keyPressed(quick,257,0,0);check(market.items().size()==quickCount+1,"Repeated Add cannot duplicate entry");quick=new QuickAddScreen(quickParent,c.player.currentScreenHandler.getSlot(3).getStack(),market);c.setScreen(quick);}
    case 57->{quickInput("buy","777");keyPressed(quick,256,0,0);check(c.currentScreen==quickParent&&market.items().size()==quickCount+1,"Quick Add Escape cancels without inserting");screen=new BkRynekScreen(market);c.setScreen(screen);}
    case 58->{beforePrice=market.items().getFirst().maxPrice;input(editor("maxPrice"),"432.10");check(market.items().getFirst().maxPrice==beforePrice,"Typing draft is isolated before debounce");}
    case 59->{check(market.items().getFirst().maxPrice==432.10,"Existing item saves after typing without clicking Save");var file=ConfigLoader.profiles().directory().resolve(market.profile().profileName+".json");check(ProfileCodec.decode(java.nio.file.Files.readString(file)).prices.getFirst().maxPrice==432.10,"Autosave persists to profile file");input(editor("maxPrice"),"-");}
    case 60->{check(market.items().getFirst().maxPrice==432.10,"Malformed number cannot mutate active item");input(editor("maxPrice"),"-15");}
    case 61->{check(market.items().getFirst().maxPrice==432.10,"Semantically invalid price cannot autosave");input(editor("maxPrice"),"876.54");screen.close();check(market.items().getFirst().maxPrice==876.54,"Closing flushes valid text immediately");}
    case 62->{screen=new BkRynekScreen(market);c.setScreen(screen);screen.menu().tab(1);}
    case 63->{check(!((Map<?,?>)read(screen.menu(),"buttons")).containsKey("savesettings"),"Settings no longer require Save button");action("group1Rynek i sloty");}
    case 64->{input(editor("marketGuiTitle"),"Automatyczny zapis Żółty");}
    case 65->{check(market.profile().marketGuiTitle.equals("Automatyczny zapis Żółty"),"Settings text saves automatically");shot(c,"26-autosave-settings");action("tab0");}
    case 66->{check(editor("maxPrice").inputField.text().equals("876.54"),"Reopened editor keeps autosaved value");shot(c,"27-autosave-item");check(org.lwjgl.opengl.GL11.glGetError()==0,"Quick Add and autosave leave no GL error");quickCount=market.items().size();quick=new QuickAddScreen(screen,c.player.currentScreenHandler.getSlot(2).getStack(),market);c.setScreen(quick);}

    case 67->{quickInput("buy","49.95");org.lwjgl.glfw.GLFW.glfwSetWindowSize(c.getWindow().getHandle(),760,480);c.onResolutionChanged();}
    case 68->{check(((TextFieldSettingElement)read(quick,"buy")).inputField.text().equals("49.95"),"Quick Add draft survives small-window resize");float px=(float)read(quick,"x"),scale=(float)read(quick,"scale");check(px>=0&&(px+340)*scale<=c.getWindow().getFramebufferWidth(),"Quick Add fits small window");shot(c,"28-quick-add-small");}
    case 69->{var cancel=(Widget)read(quick,"cancel");double factor=(float)read(quick,"scale")/c.getWindow().getScaleFactor();double x=(cancel.x()+10)*factor,y=(cancel.y()+10)*factor;quick.mouseMoved(x,y);mouseClicked(quick,x,y,0);mouseReleased(quick,x,y,0);check(c.currentScreen==screen&&market.items().size()==quickCount,"Quick Add Cancel button preserves registry");org.lwjgl.glfw.GLFW.glfwSetWindowSize(c.getWindow().getHandle(),1280,800);c.onResolutionChanged();}
    case 70->{check(org.lwjgl.opengl.GL11.glGetError()==0,"Quick Add small-window controls leave no GL error");verifyWorldPixels(c);check(webhookBodies.stream().filter(t->t.contains("zakupiono przedmiot")).count()==4,"Exactly one purchase webhook per confirmed purchase");check(webhookBodies.stream().anyMatch(t->t.contains("Przedmiot sprzedany")),"Confirmed sale produces webhook");check(webhookBodies.stream().filter(t->t.contains("zakupiono przedmiot")).allMatch(t->t.contains("Stan konta")&&t.contains("Diamond")&&t.contains("90$")),"Purchase webhook includes item price and wallet");verifyQuickPixels(c);var p=market.profile();p.prices.clear();for(int i=0;i<55;i++){var entry=new PriceEntry();entry.material="minecraft:diamond";entry.name=i==0?"\u00a74Anarchiczne spodnie":i==1?"\u00a7x\u00a7F\u00a7F\u00a70\u00a70\u00a70\u00a70ᴋʟᴜᴄᴢ ᴍɪɴᴇꜱᴛᴀʀ":"Przedmiot "+i;entry.maxPrice=100;p.prices.add(entry);}market.update(p);screen=new BkRynekScreen(market);c.setScreen(screen);}
    case 71->{
        try(var source=MarketGuiSmoke.class.getResourceAsStream("/assets/bkrynek/default_profiles/minestar.json")){
            var reference=ProfileCodec.decode(new String(source.readAllBytes(),java.nio.charset.StandardCharsets.UTF_8));int count=0;
            for(var entry:reference.prices){String plain=MarketDisplayNames.plain(entry.name);check(!plain.isBlank()&&plain.codePoints().allMatch(cp->pl.bkubiak.bkrynek.system.render.SystemFonts.atlas("inter-medium").contains(cp)),"Bundled Minestar name has complete font coverage: "+plain);count++;}
            check(count==55,"All 55 bundled Minestar names checked");
        }
        check(MarketDisplayNames.plain("§lᴘɪᴌᴋᴀ ★11").equals("piłka *11"),"Minestar crossed L and upgrade marker remain readable");
        var cards=(Map<?,?>)read(screen.menu(),"cards");check(((ConfigCard)cards.get("item0")).name.equals("Anarchiczne spodnie"),"Preview removes legacy color without leaking digit");check(((ConfigCard)cards.get("item1")).name.equals("klucz minestar"),"Minestar small caps and hex colors render as readable names");check(editor("name").inputField.text().equals("Anarchiczne spodnie"),"Name editor is readable without changing stored name");check(market.items().getFirst().name.startsWith("\u00a74"),"Preview preserves original matching name");
        var search=(TextFieldSettingElement)read(screen.menu(),"search");click(search.inputBounds.x()+30,search.inputBounds.y()+10);
        menuEvent(new aethereal.model.ScrollInput(-2),screen.menu().itemClipX()+60,screen.menu().itemClipY()+80);check((float)read(screen.menu(),"listScroll")==70,"Wheel scroll works with focused search");
        Object track=((List<?>)read(screen.menu(),"scrollTracks")).getFirst();float x=(float)prop(track,"x"),y=(float)prop(track,"y"),h=(float)prop(track,"height");
        menuEvent(new aethereal.model.MouseButtonInput(0,new aethereal.type.MouseButtonAction(1),new aethereal.model.MouseModifiers(0)),x,y+(h-(float)prop(track,"thumb"))*70/(float)prop(track,"max")+(float)prop(track,"thumb")/2);menuEvent(new aethereal.model.CursorMoveInput(new aethereal.model.PixelPoint(x,y+h)),x,y+h);menuEvent(new aethereal.model.MouseButtonInput(0,new aethereal.type.MouseButtonAction(0),new aethereal.model.MouseModifiers(0)),x,y+h);
        check((float)read(screen.menu(),"listScroll")== (float)read(screen.menu(),"maxListScroll"),"Scrollbar drag reaches last item");
    }
    case 72->{check(screen.menu().itemIcons().stream().anyMatch(i->i.entry().name.equals("Przedmiot 54")),"Last item is actually visible after drag");shot(c,"29-scroll-bottom");menuEvent(new aethereal.model.ScrollInput(1000),screen.menu().itemClipX()+60,screen.menu().itemClipY()+80);check((float)read(screen.menu(),"listScroll")==0,"Wheel returns to first item");input((TextFieldSettingElement)read(screen.menu(),"search"),"klucz minestar");}
    case 73->{check(screen.menu().itemIcons().size()==1,"Search finds Minestar name using ordinary letters");check(ProfileCodec.decode(market.exportProfile()).prices.get(1).name.contains("ᴋʟᴜᴄᴢ"),"Export retains original Minestar glyphs");shot(c,"30-readable-minestar");try(var source=MarketGuiSmoke.class.getResourceAsStream("/assets/bkrynek/default_profiles/minestar.json")){var profile=market.profile();profile.prices=ProfileCodec.decode(new String(source.readAllBytes(),java.nio.charset.StandardCharsets.UTF_8)).prices;market.update(profile);}screen=new BkRynekScreen(market);c.setScreen(screen);}
    case 74->{shot(c,"31-minestar-real-profile");server.stop(0);System.out.println("BK_GUI_TEST_PASS checks="+checks);c.scheduleStop();}


   }
   stage++;
  }catch(Throwable e){if(server!=null)server.stop(0);e.printStackTrace();System.out.println("BK_GUI_FAILED stage="+stage);c.scheduleStop();}
 });}

 static void keyPressed(net.minecraft.client.gui.screen.Screen s,int key,int scan,int mods){s.keyPressed(new net.minecraft.client.input.KeyInput(key,scan,mods));}
 static void charTyped(net.minecraft.client.gui.screen.Screen s,char ch,int mods){s.charTyped(new net.minecraft.client.input.CharInput(ch,mods));}
 static net.minecraft.client.gui.Click event(double x,double y,int b){return new net.minecraft.client.gui.Click(x,y,new net.minecraft.client.input.MouseInput(b,0));}
 static void mouseClicked(net.minecraft.client.gui.screen.Screen s,double x,double y,int b){s.mouseClicked(event(x,y,b),false);}
 static void mouseReleased(net.minecraft.client.gui.screen.Screen s,double x,double y,int b){s.mouseReleased(event(x,y,b));}
 static void mouseDragged(net.minecraft.client.gui.screen.Screen s,double x,double y,int b,double dx,double dy){s.mouseDragged(event(x,y,b),dx,dy);}
 static void menuEvent(aethereal.event.InputEvent event,float x,float y){screen.menu().handleInput(new aethereal.model.InputEventContext(event,new aethereal.model.PixelPoint(x,y),1),false);}
 static Object readHandled(Object o,String key)throws Exception{var f=net.minecraft.client.gui.screen.ingame.HandledScreen.class.getDeclaredField(key);f.setAccessible(true);return f.get(o);}
 static void verifyWorldPixels(MinecraftClient c)throws Exception{for(String name:List.of("13-over-world","19-items-visible","21-command-input")){var file=new java.io.File(c.runDirectory,"screenshots/"+name+".png");var img=javax.imageio.ImageIO.read(file);int rgb=img.getRGB(100,40);int r=(rgb>>16)&255,g=(rgb>>8)&255,b=rgb&255;check(r<35&&g<35&&b<35&&Math.abs(r-g)<3&&Math.abs(g-b)<3,"Opaque GUI panel over world: "+name+" rgb="+Integer.toHexString(rgb));}}
 static void verifyQuickPixels(MinecraftClient c)throws Exception{
  var image=javax.imageio.ImageIO.read(new java.io.File(c.runDirectory,"screenshots/25-quick-add.png"));int colored=0;
  for(int y=quickPixelY+Math.round(8*quickPixelScale);y<quickPixelY+Math.round(80*quickPixelScale);y++)for(int x=quickPixelX+Math.round(62*quickPixelScale);x<Math.min(image.getWidth(),quickPixelX+Math.round(320*quickPixelScale));x++){int rgb=image.getRGB(x,y),red=(rgb>>16)&255,green=(rgb>>8)&255,blue=rgb&255;if(green>red+45&&green>90)colored++;}
  check(colored==0,"Quick Add header has no underlying item pixels: "+colored);
 }
 static void quickInput(String key,String value)throws Exception{var f=(TextFieldSettingElement)read(quick,key);double factor=(float)read(quick,"scale")/MinecraftClient.getInstance().getWindow().getScaleFactor();double x=(f.inputBounds.x()+35)*factor,y=(f.inputBounds.y()+12)*factor;quick.mouseMoved(x,y);mouseClicked(quick,x,y,0);mouseReleased(quick,x,y,0);keyPressed(quick,65,0,2);for(char ch:value.toCharArray())charTyped(quick,ch,0);check(f.inputField.text().equals(value),"Quick Add input "+key+": "+value);}
 static void debugBuy(MinecraftClient c)throws Exception{var f=pl.bkubiak.bkrynek.client.util.SearchAutomationController.class.getDeclaredField("BUY");f.setAccessible(true);var buy=f.get(null);StringBuilder state=new StringBuilder("BUY_STATE screen="+(c.currentScreen==null?"null":c.currentScreen.getTitle().getString())+" sync="+c.player.currentScreenHandler.syncId);for(String key:List.of("buyingItem","isInsideConfirmScreen","isThreadedBuyActive","isThreadedInitialClickActive","purchaseGeneration","screenFirstSeenTime","lastSyncId"))state.append(" ").append(key).append("=").append(read(buy,key));System.out.println(state);}
 static void setup(MinecraftClient client)throws Exception{
        BkRynekClient.serversConfig=new ServersConfig();
        String[] names={"Anarchia - Główny","Rapy - Diamenty","Minestar - Start","Enchanted books","Totemy i perły","Profil testowy"};
        for(String name:names){
            var profile=ProfileCodec.defaults(name);
            profile.loginPassword="LOCAL_TEST_SECRET";profile.webhookUrl="LOCAL_TEST_SECRET";
            for(String material:new String[]{"diamond","netherite_sword","enchanted_book","totem_of_undying","golden_apple","ender_pearl","emerald","beacon","elytra","diamond_block","experience_bottle","netherite_ingot"}){
                PriceEntry item=new PriceEntry();item.material="minecraft:"+material;item.name=switch(material){case "diamond"->"Diament";case "netherite_sword"->"Miecz netherytowy";case "enchanted_book"->"Zaklęta książka";case "totem_of_undying"->"Totem nieśmiertelności";default->material.replace('_',' ');};item.maxPrice=12500;item.sellPrice=18000;item.buyEnabled=true;item.unitMode=true;profile.prices.add(item);
            }
            BkRynekClient.serversConfig.servers.add(profile);
        }
        ClientPriceListManager.fullReloadMemory(BkRynekClient.serversConfig);ClientPriceListManager.setActiveProfile(names[0]);BkRynekClient.serversConfig.defaultProfile=names[0];
        ConfigLoader.saveAllConfigs(BkRynekClient.serversConfig);
        client.options.pauseOnLostFocus=false;client.options.getGuiScale().setValue(2);client.onResolutionChanged();
        market=new MarketService(new CloudClient(URI.create("http://127.0.0.1:"+server.getAddress().getPort()+"/")));screen=new BkRynekScreen(market);client.setScreen(screen);
 }

}
