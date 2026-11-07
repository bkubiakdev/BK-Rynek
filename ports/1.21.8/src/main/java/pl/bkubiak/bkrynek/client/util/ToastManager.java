package pl.bkubiak.bkrynek.client.util;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;
import aethereal.render.Fonts;
import pl.bkubiak.bkrynek.client.gui.RynekUiContext;
import java.util.*;
public final class ToastManager {
 private record Toast(String text,long time){}
 private static final List<Toast> toasts=new ArrayList<>();
 public static void show(String message,int color){show(ColorUtils.translateColorCodes(message),color);}
 public static void show(Text text,int color){MinecraftClient.getInstance().execute(()->{if(toasts.size()>=4)toasts.removeFirst();toasts.add(new Toast(text.getString(),System.currentTimeMillis()));});}
 public static void render(DrawContext context){
  long now=System.currentTimeMillis();toasts.removeIf(t->now-t.time>4500);if(toasts.isEmpty())return;
  var client=MinecraftClient.getInstance();var ui=RynekUiContext.get();var d=ui.begin(context,1,0,0,false);
  try{float y=client.getWindow().getFramebufferHeight()-32;for(int i=toasts.size()-1;i>=0;i--){var t=toasts.get(i);float alpha=Math.min(1,Math.min((now-t.time)/180f,(4500-now+t.time)/250f));float x=client.getWindow().getFramebufferWidth()-338+(1-alpha)*20;y-=56;String text=t.text;while(text.length()>3&&Fonts.INTER_MEDIUM.get().getWidth(text,12)>282)text=text.substring(0,Math.max(0,text.length()-4))+"...";d.fillOutlinedRoundedRect(x,y,310,46,9,1,((int)(alpha*65)<<24)|0x555555,((int)(alpha*240)<<24)|0x0d0d0d);d.text(Fonts.INTER_MEDIUM.get(),text,12,x+14,y+16,((int)(alpha*255)<<24)|0xffffff);}}
  finally{ui.end();}
 }
}
