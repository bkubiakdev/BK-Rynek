package pl.bkubiak.bkrynek.client.gui.cloud;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gl.*;import pl.bkubiak.bkrynek.system.render.ShaderProgramKey;import pl.bkubiak.bkrynek.system.render.Defines;
import net.minecraft.client.render.*;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import pl.bkubiak.bkrynek.system.render.TextShader;

public final class CloudShapes {
    private static final ShaderProgramKey KEY = new ShaderProgramKey(
            Identifier.of("bkrynek", "core/cloud_sdf"), VertexFormats.POSITION_TEXTURE_COLOR, Defines.EMPTY);
    private CloudShapes() {}

    public static void rect(Matrix4f matrix, float x, float y, float w, float h,
                            float radius, float borderWidth, int border, int fill) {
        draw(matrix,x,y,w,h,radius,borderWidth,border,fill,0,0);
    }

    public static void draw(Matrix4f matrix,float x,float y,float w,float h,float radius,
                            float borderWidth,int border,int fill,int shadow,float softness) {
        if(w<=0||h<=0)return;
        TextShader.update2();
        boolean depth=GL11.glIsEnabled(GL11.GL_DEPTH_TEST),cull=GL11.glIsEnabled(GL11.GL_CULL_FACE),blend=GL11.glIsEnabled(GL11.GL_BLEND);
        try {
            ShaderProgram shader=pl.bkubiak.bkrynek.system.render.ShaderCache.bind(KEY);
            if(shader==null)throw new IllegalStateException("Missing BK-Rynek Cloud SDF shader");
            RenderSystem.setShaderColor(1,1,1,1);
            RenderSystem.enableBlend();RenderSystem.disableDepthTest();RenderSystem.disableCull();
            RenderSystem.blendFuncSeparate(GL11.GL_ONE,GL11.GL_ONE_MINUS_SRC_ALPHA,GL11.GL_ONE,GL11.GL_ONE_MINUS_SRC_ALPHA);
            shader.getUniform("RectSize").set(w/2,h/2);
            shader.getUniform("Params").set(Math.min(radius,Math.min(w,h)/2),borderWidth,softness,0f);
            color(shader,"BorderColor",borderWidth>0?border:0);color(shader,"ShadowColor",shadow);
            float pad=softness+1,cx=x+w/2,cy=y+h/2;
            BufferBuilder b=Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS,VertexFormats.POSITION_TEXTURE_COLOR);
            vertex(b,matrix,x-pad,y-pad,cx,cy,fill);vertex(b,matrix,x-pad,y+h+pad,cx,cy,fill);
            vertex(b,matrix,x+w+pad,y+h+pad,cx,cy,fill);vertex(b,matrix,x+w+pad,y-pad,cx,cy,fill);
            BufferRenderer.drawWithGlobalProgram(b.end());
        } finally {
            RenderSystem.defaultBlendFunc();
            if(depth)RenderSystem.enableDepthTest();else RenderSystem.disableDepthTest();
            if(cull)RenderSystem.enableCull();else RenderSystem.disableCull();
            if(blend)RenderSystem.enableBlend();else RenderSystem.disableBlend();
        }
    }
    private static void vertex(BufferBuilder b,Matrix4f m,float x,float y,float cx,float cy,int c){b.vertex(m,x,y,0).texture(x-cx,y-cy).color(c);}
    private static void color(ShaderProgram s,String name,int c){s.getUniform(name).set((c>>16&255)/255f,(c>>8&255)/255f,(c&255)/255f,(c>>>24)/255f);}
}
