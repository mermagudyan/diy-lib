package dev.diylib.client.render;

import com.mojang.renderpearl.backend.opengl.GlStateManager;
import com.mojang.renderpearl.backend.opengl.GlTexture;
import org.lwjgl.opengl.GL11C;
import org.lwjgl.opengl.GL30C;

final class OpenGlRegionCopy implements AutoCloseable {
    private final int read = GlStateManager.glGenFramebuffers();
    private final int draw = GlStateManager.glGenFramebuffers();

    void copy(GlTexture source, GlTexture destination, int sx, int sy, int dx, int dy, int width, int height) {
        int previousRead = GlStateManager.getFrameBuffer(GL30C.GL_READ_FRAMEBUFFER);
        int previousDraw = GlStateManager.getFrameBuffer(GL30C.GL_DRAW_FRAMEBUFFER);
        boolean restoreScissor = GL11C.glIsEnabled(GL11C.GL_SCISSOR_TEST);
        GlStateManager._disableScissorTest();
        GlStateManager._glBindFramebuffer(GL30C.GL_READ_FRAMEBUFFER, read);
        GlStateManager._glBindFramebuffer(GL30C.GL_DRAW_FRAMEBUFFER, draw);
        try {
            GlStateManager._glFramebufferTexture2D(GL30C.GL_READ_FRAMEBUFFER, GL30C.GL_COLOR_ATTACHMENT0, GL11C.GL_TEXTURE_2D, source.glId(), 0);
            GlStateManager._glFramebufferTexture2D(GL30C.GL_DRAW_FRAMEBUFFER, GL30C.GL_COLOR_ATTACHMENT0, GL11C.GL_TEXTURE_2D, destination.glId(), 0);
            GlStateManager._glBlitFrameBuffer(sx, sy, sx + width, sy + height, dx, dy, dx + width, dy + height,
                    GL11C.GL_COLOR_BUFFER_BIT, GL11C.GL_NEAREST);
        } finally {
            GlStateManager._glFramebufferTexture2D(GL30C.GL_READ_FRAMEBUFFER, GL30C.GL_COLOR_ATTACHMENT0, GL11C.GL_TEXTURE_2D, 0, 0);
            GlStateManager._glFramebufferTexture2D(GL30C.GL_DRAW_FRAMEBUFFER, GL30C.GL_COLOR_ATTACHMENT0, GL11C.GL_TEXTURE_2D, 0, 0);
            GlStateManager._glBindFramebuffer(GL30C.GL_READ_FRAMEBUFFER, previousRead);
            GlStateManager._glBindFramebuffer(GL30C.GL_DRAW_FRAMEBUFFER, previousDraw);
            if (restoreScissor) GlStateManager._enableScissorTest();
        }
    }

    @Override public void close() {
        GlStateManager._glDeleteFramebuffers(read);
        GlStateManager._glDeleteFramebuffers(draw);
    }
}
