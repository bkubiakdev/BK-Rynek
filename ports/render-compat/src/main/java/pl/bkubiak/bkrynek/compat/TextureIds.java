package pl.bkubiak.bkrynek.compat;
import net.minecraft.client.texture.*;
public final class TextureIds {
 public static int id(AbstractTexture texture){return ((GlTexture)texture.getGlTexture()).getGlId();}
}
