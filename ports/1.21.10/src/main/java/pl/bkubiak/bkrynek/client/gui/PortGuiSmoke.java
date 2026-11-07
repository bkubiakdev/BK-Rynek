package pl.bkubiak.bkrynek.client.gui;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.ScreenshotRecorder;
import pl.bkubiak.bkrynek.client.BkRynekClient;
import pl.bkubiak.bkrynek.core.config.*;
import pl.bkubiak.bkrynek.core.manager.ClientPriceListManager;
import pl.bkubiak.bkrynek.market.ProfileCodec;
public final class PortGuiSmoke {
 static int tick,stage;static BkRynekScreen screen;static java.util.concurrent.CompletableFuture<Void> reload;
 public static void install(){ClientTickEvents.END_CLIENT_TICK.register(c->{if(c.getOverlay()!=null)return;try{
  if(++tick==40){var config=new ServersConfig();var profile=ProfileCodec.defaults("Test_Żółty");for(String id:new String[]{"diamond","netherite_sword","enchanted_book","totem_of_undying"}){var item=new PriceEntry();item.name="Żółty "+id;item.material="minecraft:"+id;item.maxPrice=125.75;profile.prices.add(item);}config.servers.add(profile);config.defaultProfile=profile.profileName;BkRynekClient.serversConfig=config;ClientPriceListManager.fullReloadMemory(config);ClientPriceListManager.setActiveProfile(profile.profileName);c.options.getGuiScale().setValue(2);c.onResolutionChanged();screen=new BkRynekScreen();c.setScreen(screen);}
  if(tick<80||tick%30!=0)return;
  if(stage<4){ScreenshotRecorder.saveScreenshot(c.runDirectory,"port-"+stage+".png",c.getFramebuffer(),1,t->{});if(stage<3)screen.menu().tab(stage+1);}
  if(stage==4){double gx=(screen.menu().x()+100)/c.getWindow().getScaleFactor(),gy=(screen.menu().y()+196)/c.getWindow().getScaleFactor();screen.mouseMoved(gx,gy);var click=new net.minecraft.client.gui.Click(gx,gy,new net.minecraft.client.input.MouseInput(0,0));screen.mouseClicked(click,false);screen.mouseReleased(click);if(screen.menu().tab()!=1)throw new AssertionError("Mouse navigation failed");c.options.getGuiScale().setValue(3);c.onResolutionChanged();screen.menu().tab(0);}
  if(stage==5){ScreenshotRecorder.saveScreenshot(c.runDirectory,"port-scale3.png",c.getFramebuffer(),1,t->{});reload=c.reloadResources();}
  if(stage==6){if(!reload.isDone())return;reload.join();org.lwjgl.glfw.GLFW.glfwSetWindowSize(c.getWindow().getHandle(),760,480);c.onResolutionChanged();}
  if(stage==7){ScreenshotRecorder.saveScreenshot(c.runDirectory,"port-small.png",c.getFramebuffer(),1,t->{});if(org.lwjgl.opengl.GL11.glGetError()!=0)throw new AssertionError("GL error");c.setScreen(new QuickAddScreen(screen,new net.minecraft.item.ItemStack(net.minecraft.item.Items.EMERALD)));}
  if(stage==8){ScreenshotRecorder.saveScreenshot(c.runDirectory,"port-quickadd.png",c.getFramebuffer(),1,t->{});c.currentScreen.keyPressed(new net.minecraft.client.input.KeyInput(257,0,0));if(c.currentScreen!=screen)throw new AssertionError("Quick-add Enter failed");var profile=pl.bkubiak.bkrynek.client.market.MarketService.shared().profile();if(profile.prices.size()!=5)throw new AssertionError("Quick-add did not save");System.out.println("BK_PORT_GUI_PASS input=mouse,key quickadd=save");c.scheduleStop();}
  stage++;
 }catch(Throwable e){e.printStackTrace();System.out.println("BK_PORT_GUI_FAILED");c.scheduleStop();}});}
}
