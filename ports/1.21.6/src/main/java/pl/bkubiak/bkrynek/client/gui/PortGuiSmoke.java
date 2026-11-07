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
  if(stage==4){c.options.getGuiScale().setValue(3);c.onResolutionChanged();screen.menu().tab(0);}
  if(stage==5){ScreenshotRecorder.saveScreenshot(c.runDirectory,"port-scale3.png",c.getFramebuffer(),1,t->{});reload=c.reloadResources();}
  if(stage==6){if(!reload.isDone())return;reload.join();org.lwjgl.glfw.GLFW.glfwSetWindowSize(c.getWindow().getHandle(),760,480);c.onResolutionChanged();}
  if(stage==7){ScreenshotRecorder.saveScreenshot(c.runDirectory,"port-small.png",c.getFramebuffer(),1,t->{});if(org.lwjgl.opengl.GL11.glGetError()!=0)throw new AssertionError("GL error");System.out.println("BK_PORT_GUI_PASS");c.scheduleStop();}
  stage++;
 }catch(Throwable e){e.printStackTrace();System.out.println("BK_PORT_GUI_FAILED");c.scheduleStop();}});}
}
