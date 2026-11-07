package pl.bkubiak.bkrynek.client.market.clean;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;

public final class ScreenshotHelper {
    private ScreenshotHelper() {}
    public static byte[] takeScreenshotBytes() {
        File tmp = null;
        try {
            var fb = MinecraftClient.getInstance().getFramebuffer();
            if (fb == null || fb.textureWidth <= 0 || fb.textureHeight <= 0) return null;
            try (NativeImage image = new NativeImage(fb.textureWidth, fb.textureHeight, false)) {
                int previous=org.lwjgl.opengl.GL11.glGetInteger(org.lwjgl.opengl.GL11.GL_TEXTURE_BINDING_2D);
                var pixels=org.lwjgl.system.MemoryUtil.memAlloc(fb.textureWidth*fb.textureHeight*4);
                try {
                    org.lwjgl.opengl.GL11.glBindTexture(org.lwjgl.opengl.GL11.GL_TEXTURE_2D,((net.minecraft.client.texture.GlTexture)fb.getColorAttachment()).getGlId());
                    org.lwjgl.opengl.GL11.glGetTexImage(org.lwjgl.opengl.GL11.GL_TEXTURE_2D,0,org.lwjgl.opengl.GL11.GL_RGBA,org.lwjgl.opengl.GL11.GL_UNSIGNED_BYTE,pixels);
                    for(int y=0;y<fb.textureHeight;y++)for(int x=0;x<fb.textureWidth;x++){int i=(y*fb.textureWidth+x)*4;int r=pixels.get(i)&255,g=pixels.get(i+1)&255,b=pixels.get(i+2)&255,a=pixels.get(i+3)&255;image.setColorArgb(x,y,(a<<24)|(r<<16)|(g<<8)|b);}
                } finally {org.lwjgl.opengl.GL11.glBindTexture(org.lwjgl.opengl.GL11.GL_TEXTURE_2D,previous);org.lwjgl.system.MemoryUtil.memFree(pixels);}
                tmp = File.createTempFile("bkclient_shot_", ".png");
                return encode(image, tmp);
            }
        } catch (Exception failure) {
            return null;
        } finally {
            if (tmp != null) tmp.delete();
        }
    }

    static byte[] encode(NativeImage source, File output) throws IOException {
        try (source; NativeImage flipped = new NativeImage(source.getWidth(), source.getHeight(), false)) {
            int w = source.getWidth(), h = source.getHeight();
            for (int y = 0; y < h; y++) for (int x = 0; x < w; x++)
                flipped.setColorArgb(x, h - 1 - y, source.getColorArgb(x, y));
            flipped.writeTo(output);
            return Files.readAllBytes(output.toPath());
        }
    }
}
