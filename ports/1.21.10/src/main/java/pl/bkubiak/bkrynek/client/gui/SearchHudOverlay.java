package pl.bkubiak.bkrynek.client.gui;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import pl.bkubiak.bkrynek.client.BkRynekClient;
import pl.bkubiak.bkrynek.client.market.MarketService;
import pl.bkubiak.bkrynek.client.market.clean.AutoMarketHistoryManager;
import pl.bkubiak.bkrynek.client.util.SearchAutomationController;
import aethereal.render.Fonts;
import java.util.*;
public final class SearchHudOverlay {
 public static void render(DrawContext context){
  var client=MinecraftClient.getInstance();var market=MarketService.shared();var config=BkRynekClient.serversConfig;
  if(client.player==null||config==null||market.profile()==null||!Boolean.TRUE.equals(market.profile().showHistory))return;
  var h=config.hud;if(h==null)h=config.hud=new pl.bkubiak.bkrynek.core.config.HudOptions();
  if(!market.running()&&!h.hudAlwaysDisplay)return;
  var manager=AutoMarketHistoryManager.getInstance();var rows=new ArrayList<String>();
  if(h.hudBought)rows.add("Kupiono: "+manager.getBoughtCount());if(h.hudSold)rows.add("Sprzedano: "+manager.getSoldCount());if(h.hudListed)rows.add("Wystawiono: "+manager.getListedCount());
  if(h.hudWallet)rows.add("Wydano: "+AutoMarketHistoryManager.formatPrice(manager.getTotalSpent())+" $");
  if(h.hudProfit)rows.add("Zysk: "+AutoMarketHistoryManager.formatPrice(manager.getTotalProfit()));
  if(h.hudWallet){double balance=manager.getWalletBalance();rows.add("Saldo: "+(balance<0?"—":AutoMarketHistoryManager.formatPrice(balance)));}
  if(h.hudStatus)rows.add("Status: "+net.minecraft.util.Formatting.strip(SearchAutomationController.getCurrentStatus()));
  var history=manager.getHistory().stream().limit(Math.clamp(h.hudHistoryLimit,0,10)).toList();
  float height=42+rows.size()*20+(history.isEmpty()?0:28+history.size()*25);
  float x=Math.max(8,Math.min(client.getWindow().getFramebufferWidth()-324,h.hudX)),y=Math.max(8,Math.min(client.getWindow().getFramebufferHeight()-height-8,h.hudY));
  var ui=RynekUiContext.get();var d=ui.begin(context,1,0,0,false);
  try{
   d.fillRoundedRect(x,y,316,height,10,0xee080808);d.text(Fonts.INTER_SEMIBOLD.get(),"Rynek / "+market.profile().profileName,13,x+14,y+12,0xffeeeeee);
   float yy=y+36;for(String row:rows){d.text(Fonts.INTER_MEDIUM.get(),row,12,x+14,yy,0xffcccccc);yy+=20;}
   if(!history.isEmpty()){d.text(Fonts.INTER_SEMIBOLD.get(),"Ostatnie zakupy",12,x+14,yy+3,0xffeeeeee);yy+=28;
    for(var e:history){String name=e.name();while(name.length()>2&&Fonts.INTER_MEDIUM.get().getWidth(name,11)>155)name=name.substring(0,name.length()-2)+"…";
     d.text(Fonts.INTER_MEDIUM.get(),name+" ×"+e.count(),11,x+38,yy,0xffbbbbbb);d.text(Fonts.INTER_MEDIUM.get(),AutoMarketHistoryManager.formatPrice(e.price()),11,x+245,yy,0xffeeeeee);yy+=25;}
   }
  }finally{ui.end();}
  float factor=(float)(1/client.getWindow().getScaleFactor()),yy=y+36+rows.size()*20+28;
  for(var e:history){drawItem(context,e.stack(),(x+13)*factor,(yy-3)*factor,factor);yy+=25;}
 }
 private static void drawItem(DrawContext context,net.minecraft.item.ItemStack stack,float x,float y,float factor){
  context.getMatrices().pushMatrix();context.getMatrices().translate(x,y);context.getMatrices().scale(factor,factor);context.drawItem(stack,0,0);context.getMatrices().popMatrix();
 }
}
