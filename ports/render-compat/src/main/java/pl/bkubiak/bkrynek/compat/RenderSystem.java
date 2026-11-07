package pl.bkubiak.bkrynek.compat;
import org.lwjgl.opengl.*;
import org.joml.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.Identifier;
import java.util.*;
public final class RenderSystem {
 private static final Map<ShaderProgramKey,ShaderProgram> shaders=new HashMap<>();
 private static final Matrix4fStack model=new Matrix4fStack(32);
 private static Matrix4f projection=new Matrix4f();
 static ShaderProgram current;
 public static ShaderProgram setShader(ShaderProgramKey key){current=shaders.computeIfAbsent(key,ShaderProgram::new);current.bind();return current;}
 public static void reload(){shaders.values().forEach(ShaderProgram::close);shaders.clear();current=null;BufferRenderer.close();}
 public static void enableBlend(){GL11.glEnable(GL11.GL_BLEND);}public static void disableBlend(){GL11.glDisable(GL11.GL_BLEND);}
 public static void enableCull(){GL11.glEnable(GL11.GL_CULL_FACE);}public static void disableCull(){GL11.glDisable(GL11.GL_CULL_FACE);}
 public static void enableDepthTest(){GL11.glEnable(GL11.GL_DEPTH_TEST);}public static void disableDepthTest(){GL11.glDisable(GL11.GL_DEPTH_TEST);}
 public static void defaultBlendFunc(){GL14.glBlendFuncSeparate(GL11.GL_SRC_ALPHA,GL11.GL_ONE_MINUS_SRC_ALPHA,GL11.GL_ONE,GL11.GL_ONE_MINUS_SRC_ALPHA);}
 public static void blendFuncSeparate(int a,int b,int c,int d){GL14.glBlendFuncSeparate(a,b,c,d);}
 public static void enableScissor(int x,int y,int w,int h){GL11.glEnable(GL11.GL_SCISSOR_TEST);GL11.glScissor(x,y,w,h);}public static void disableScissor(){GL11.glDisable(GL11.GL_SCISSOR_TEST);}
 public static void setShaderTexture(int unit,int texture){GL13.glActiveTexture(GL13.GL_TEXTURE0+unit);GL11.glBindTexture(GL11.GL_TEXTURE_2D,texture);}
 public static void setShaderTexture(int unit,Identifier id){setShaderTexture(unit,TextureIds.id(MinecraftClient.getInstance().getTextureManager().getTexture(id)));}
 public static void setShaderColor(float r,float g,float b,float a){}
 public static Matrix4f getProjectionMatrix(){return projection;}public static ProjectionType getProjectionType(){return ProjectionType.ORTHOGRAPHIC;}
 public static void setProjectionMatrix(Matrix4f m,ProjectionType ignored){projection=new Matrix4f(m);}public static Matrix4fStack getModelViewStack(){return model;}
}
