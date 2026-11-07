package pl.bkubiak.bkrynek.client.keybinding;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;
import pl.bkubiak.bkrynek.client.BkRynekClient;
import pl.bkubiak.bkrynek.core.manager.ClientPriceListManager;
import pl.bkubiak.bkrynek.client.util.SearchAutomationController;
public final class MarketBindings {
 private static boolean openDown,scanDown,quickDown;
 private static boolean down(MinecraftClient mc,Integer key){return key!=null&&key>=32&&key<=GLFW.GLFW_KEY_LAST&&GLFW.glfwGetKey(mc.getWindow().getHandle(),key)==GLFW.GLFW_PRESS;}
 public static void tick(MinecraftClient mc){
  if(BkRynekClient.serversConfig==null)return;
  var p=BkRynekClient.findServerEntryByProfile(ClientPriceListManager.getActiveProfile());if(p==null)return;
  boolean open=down(mc,p.openBind),scan=down(mc,p.scanKey),quick=down(mc,p.quickAddBind);
  if(quick&&!quickDown&&mc.currentScreen==null&&mc.player!=null&&!mc.player.getMainHandStack().isEmpty())mc.setScreen(new pl.bkubiak.bkrynek.client.gui.QuickAddScreen(null,mc.player.getMainHandStack()));
  if(open&&!openDown&&mc.currentScreen==null)mc.setScreen(new pl.bkubiak.bkrynek.client.gui.BkRynekScreen());
  if(scan&&!scanDown&&mc.player!=null&&(mc.currentScreen==null||mc.currentScreen instanceof net.minecraft.client.gui.screen.ingame.HandledScreen<?>)){
   if(SearchAutomationController.isActive())SearchAutomationController.cancel();else SearchAutomationController.start(-1);
  }
  openDown=open;scanDown=scan;quickDown=quick;
 }
}
