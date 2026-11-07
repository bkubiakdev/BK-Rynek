package aethereal.util;

import aethereal.render.ColorStack;
import aethereal.render.MsdfFont;
import aethereal.model.ScissorBounds;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.math.MatrixStack;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.systems.VertexSorter;
import org.joml.Matrix4f;
import pl.bkubiak.bkrynek.system.render.*;
import pl.bkubiak.bkrynek.system.gui.widget.ScissorStack;

public final class DrawEngine {
 public final ColorStack colorStack=new ColorStack();
 private final ScissorBounds lastBounds=new ScissorBounds();
 private Matrix4f projection;
 private VertexSorter projectionType;
 private int clips;
 private boolean depth,cull,blend;
 public void begin(){
  var window=MinecraftClient.getInstance().getWindow();
  projection=new Matrix4f(RenderSystem.getProjectionMatrix());projectionType=RenderSystem.getVertexSorting();
  depth=org.lwjgl.opengl.GL11.glIsEnabled(org.lwjgl.opengl.GL11.GL_DEPTH_TEST);
  cull=org.lwjgl.opengl.GL11.glIsEnabled(org.lwjgl.opengl.GL11.GL_CULL_FACE);
  blend=org.lwjgl.opengl.GL11.glIsEnabled(org.lwjgl.opengl.GL11.GL_BLEND);
  RenderSystem.getModelViewStack().pushMatrix();RenderSystem.getModelViewStack().identity();RenderSystem.applyModelViewMatrix();
  RenderSystem.setProjectionMatrix(new Matrix4f().setOrtho(0,window.getFramebufferWidth(),window.getFramebufferHeight(),0,-1000,1000),VertexSorter.BY_Z);
  RenderSystem.disableDepthTest();RenderSystem.disableCull();RenderSystem.defaultBlendFunc();
  colorStack.begin();ScissorStack.update2();
 }
 public void end(){
  TextShader.update2();while(clips>0)endScissor();
  RenderSystem.getModelViewStack().popMatrix();RenderSystem.applyModelViewMatrix();RenderSystem.setProjectionMatrix(projection,projectionType);
  if(depth)RenderSystem.enableDepthTest();else RenderSystem.disableDepthTest();
  if(cull)RenderSystem.enableCull();else RenderSystem.disableCull();
  RenderSystem.defaultBlendFunc();if(blend)RenderSystem.enableBlend();else RenderSystem.disableBlend();
  RenderSystem.setShaderColor(1,1,1,1);
 }
 public void beginScissor(float x,float y,float w,float h){ScissorStack.onFloatFloatFloatFloat(w,h,y,x);clips++;}
 public void endScissor(){if(clips>0){ScissorStack.update();clips--;}}
 public int bindTexture(int id){return id;}
 public ColorStack colorStack(){return colorStack;}
 public ScissorBounds lastBounds(){return lastBounds;}
 public float transformX(MatrixStack m,float x){return x+m.peek().getPositionMatrix().m30();}
 public float transformY(MatrixStack m,float y){return y+m.peek().getPositionMatrix().m31();}
 public void rectangle(Matrix4f m,float x,float y,float w,float h,int color){roundedRectangle(m,x,y,w,h,0,0,0,0,color);}
 public void roundedRectangle(Matrix4f m,float x,float y,float w,float h,float r1,float r2,float r3,float r4,int color){lastBounds.setGui(x,y,w,h);pl.bkubiak.bkrynek.system.render.ShapeShader.rect(m,x,y,w,h,r1,0,0,color);}
 public void roundedRectangle(Matrix4f m,float x,float y,float w,float h,float r,float edge,int border,int fill){lastBounds.setGui(x,y,w,h);pl.bkubiak.bkrynek.system.render.ShapeShader.rect(m,x,y,w,h,r,edge,border,fill);}
 public void roundedRectangle(Matrix4f m,float x,float y,float w,float h,float a,float b,float c,float d,float edge,int border,int fill){roundedRectangle(m,x,y,w,h,a,edge,border,fill);}
 public void roundedRectangle(Matrix4f m,float x,float y,float w,float h,float r,int a,int b,int c,int d){roundedRectangle(m,x,y,w,h,r,r,r,r,a);}
 public void roundedRectangle(Matrix4f m,float x,float y,float w,float h,float r,float edge,int a,int b,int c,int d,int e,int f,int g,int i){roundedRectangle(m,x,y,w,h,r,edge,a,e);}
 public void radialRoundedRectangle(Matrix4f m,float x,float y,float w,float h,float r,int a,int b){roundedRectangle(m,x,y,w,h,r,r,r,r,a);}
 public void roundedBlur(Matrix4f m,float x,float y,float w,float h,float a,float b,float c,float d,int color,int id){roundedTexture(m,x,y,w,h,a,id,color);}
 public void texture(Matrix4f m,float x,float y,float w,float h,int id,int color){texture(m,x,y,w,h,0,0,1,1,id,color);}
 public void texture(Matrix4f m,float x,float y,float w,float h,float u0,float v0,float u1,float v1,int id,int color){RoundedTextureShader.texture(m,id,x,y,w,h,0,u0,v0,u1,v1,color);}
 public void roundedTexture(Matrix4f m,float x,float y,float w,float h,float r,int id,int color){RoundedTextureShader.texture(m,id,x,y,w,h,r,0,0,1,1,color);}
 public void circle(Matrix4f m,float x,float y,float size,int color){roundedRectangle(m,x-size,y-size,size*2,size*2,size,size,size,size,color);}
 public void circle(Matrix4f m,float x,float y,float size,float edge,int border,int fill){roundedRectangle(m,x-size,y-size,size*2,size*2,size,edge,border,fill);}
 public void msdfFont(Matrix4f m,MsdfFont font,String text,float x,float y,float size,float weight,int color){SystemFonts.draw(m,font.name(),text,x,y,size,color);}
 public void msdfFontWithHorizontalGradient(Matrix4f m,MsdfFont font,String text,float x,float y,float size,float weight,int a,int b){msdfFont(m,font,text,x,y,size,weight,a);}
 public void textureMsdf(Matrix4f m,float x,float y,float w,float h,float u0,float v0,float u1,float v1,int id,int color){texture(m,x,y,w,h,u0,v0,u1,v1,id,color);}
 public void textureMsdf(Matrix4f m,float x,float y,float w,float h,float u0,float v0,float u1,float v1,int id,int a,int b,int c,int d){texture(m,x,y,w,h,u0,v0,u1,v1,id,a);}
}
