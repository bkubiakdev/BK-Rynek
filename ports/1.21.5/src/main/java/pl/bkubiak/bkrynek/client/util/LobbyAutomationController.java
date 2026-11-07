package pl.bkubiak.bkrynek.client.util;
import net.minecraft.text.Text;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import java.util.List;
public final class LobbyAutomationController {
 private static final pl.bkubiak.bkrynek.client.market.clean.LobbyController CLEAN=new pl.bkubiak.bkrynek.client.market.clean.LobbyController();
 public static boolean isAutoReconnectedContext;
 static {CLEAN.setOnFlowComplete(()->{SearchAutomationController.start(-1);SearchAutomationController.forceMarketOpen();});}
 public static void onAutoReconnectComplete(){CLEAN.onAutoReconnectComplete();isAutoReconnectedContext=CLEAN.isAutoReconnectedContext;}
 public static void startLobbyFlow(){CLEAN.isAutoReconnectedContext=isAutoReconnectedContext;CLEAN.startLobbyFlow();}
 public static void onTick(){CLEAN.isAutoReconnectedContext=isAutoReconnectedContext;CLEAN.onTick();isAutoReconnectedContext=CLEAN.isAutoReconnectedContext;}
 public static void onChatMessage(Text text,boolean overlay){CLEAN.isAutoReconnectedContext=isAutoReconnectedContext;CLEAN.onChatMessage(text,overlay);isAutoReconnectedContext=CLEAN.isAutoReconnectedContext;}
 public static void onScreenRender(Text title,ScreenHandler handler,List<Slot> slots){CLEAN.onScreenRender(title,handler,slots);isAutoReconnectedContext=CLEAN.isAutoReconnectedContext;}
 public static boolean shouldForceForward(){return CLEAN.shouldForceForward();}
 public static void stopAll(){CLEAN.reset();isAutoReconnectedContext=false;}
}
