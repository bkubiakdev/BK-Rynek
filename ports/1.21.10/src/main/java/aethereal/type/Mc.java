package aethereal.type;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.Window;
public enum Mc {
 INSTANCE;
 public MinecraftClient getMinecraft(){return MinecraftClient.getInstance();}
 public Window getWindow(){return getMinecraft().getWindow();}
}
