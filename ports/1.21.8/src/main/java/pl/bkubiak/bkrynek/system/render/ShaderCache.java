package pl.bkubiak.bkrynek.system.render;
import pl.bkubiak.bkrynek.compat.*;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.util.Identifier;
public final class ShaderCache {
 public static ShaderProgramKey getShaderProgramKeyByStringVertexFormatDefines(String name, VertexFormat format, Defines defines) {
  return new ShaderProgramKey(Identifier.of("bkrynek", "core/"+name), format, defines);
 }
}
