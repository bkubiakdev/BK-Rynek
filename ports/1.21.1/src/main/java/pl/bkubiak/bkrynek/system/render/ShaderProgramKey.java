package pl.bkubiak.bkrynek.system.render;
import net.minecraft.client.gl.ShaderProgram;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.Identifier;
public record ShaderProgramKey(Identifier id,VertexFormat format,Defines defines) {
 private static final java.util.Map<ShaderProgramKey,ShaderProgram> CACHE=new java.util.HashMap<>();
 public ShaderProgram program(){return CACHE.computeIfAbsent(this,k->{try{return new net.fabricmc.fabric.impl.client.rendering.FabricShaderProgram(MinecraftClient.getInstance().getResourceManager(),Identifier.of(id.getNamespace(),id.getPath().replaceFirst("^core/","")),format);}catch(java.io.IOException e){throw new IllegalStateException(e);}});}
 public static void reload(){CACHE.values().forEach(ShaderProgram::close);CACHE.clear();}
}
