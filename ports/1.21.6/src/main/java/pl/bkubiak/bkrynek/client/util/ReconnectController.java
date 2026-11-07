package pl.bkubiak.bkrynek.client.util;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.network.ServerInfo;
import pl.bkubiak.bkrynek.client.BkRynekClient;
import pl.bkubiak.bkrynek.core.manager.ClientPriceListManager;
public final class ReconnectController {
 private static final pl.bkubiak.bkrynek.client.market.clean.ReconnectController CLEAN=new pl.bkubiak.bkrynek.client.market.clean.ReconnectController();
 private static boolean configured(){
  if(BkRynekClient.serversConfig==null)return false;
  var p=BkRynekClient.findServerEntryByProfile(ClientPriceListManager.getActiveProfile());
  if(p==null||!Boolean.TRUE.equals(p.autoReconnect))return false;
  CLEAN.setDelaySeconds(p.reconnectDelayMs==null?5:p.reconnectDelayMs);return true;
 }
 public static void globalTick(){CLEAN.globalTick(configured());}
 public static void onDisconnectScreenInit(Screen s){if(configured())CLEAN.onDisconnectScreenInit(s);}
 public static void setLastServer(ServerInfo s){CLEAN.setLastServer(s);}
 public static boolean isPending(){return CLEAN.isPending();}
 public static boolean isCancelled(){return CLEAN.isCancelled();}
 public static boolean isReconnecting(){return CLEAN.isReconnecting();}
 public static void setReconnecting(boolean value){CLEAN.setReconnecting(value);}
 public static int getSecondsUntilReconnect(){return CLEAN.getSecondsUntilReconnect();}
 public static void cancel(){CLEAN.cancel();CLEAN.setReconnecting(false);}
 public static void reset(){CLEAN.reset();}
 public static void reconnect(){CLEAN.reconnect();}
 public static String getLastServerAddress(){return CLEAN.getLastServerAddress();}
}
