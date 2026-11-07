package pl.bkubiak.bkrynek.system.render;
public final class BrandLogo {
 private static final net.minecraft.util.Identifier ID=net.minecraft.util.Identifier.of("bkrynek","textures/gui/bk-logo.png");
 private static net.minecraft.client.texture.AbstractTexture filtered;
 public static void draw(aethereal.render.DrawCtx d,float x,float y,float size,int color){
  TextShader.update2();var texture=net.minecraft.client.MinecraftClient.getInstance().getTextureManager().getTexture(ID);
  if(filtered!=texture){texture.setFilter(true,false);filtered=texture;}
  var l=d.layoutContext();d.drawEngine().texture(d.matrixStack().peek().getPositionMatrix(),l.toPhysical(x),l.toPhysical(y),l.toPhysical(size),l.toPhysical(size),pl.bkubiak.bkrynek.compat.TextureIds.id(texture),color);
 }
}