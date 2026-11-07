package pl.bkubiak.bkrynek.system.render;
import net.minecraft.client.gl.*;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.util.Identifier;
public final class ShaderCache {
 public static ShaderProgramKey getShaderProgramKeyByStringVertexFormatDefines(String name, VertexFormat format, Defines defines) {
  return new ShaderProgramKey(Identifier.of("bkrynek", "core/"+name), format, defines);
 }
}
