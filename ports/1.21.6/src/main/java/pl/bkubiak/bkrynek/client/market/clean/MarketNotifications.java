package pl.bkubiak.bkrynek.client.market.clean;
public final class MarketNotifications {
 public static final MarketNotifications INSTANCE=new MarketNotifications();
 public void addNotification(NotificationType type,String message){addNotificationOther(type,"AutoMarket",message);}
 public void addNotificationOther(NotificationType type,String title,String message){
  var mc=net.minecraft.client.MinecraftClient.getInstance();mc.execute(()->{if(mc.player!=null)mc.player.sendMessage(net.minecraft.text.Text.literal(title+": "+message),true);});
 }
}
