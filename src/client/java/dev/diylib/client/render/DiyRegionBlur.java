package dev.diylib.client.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.resource.CrossFrameResourcePool;
import com.mojang.blaze3d.resource.RenderTargetDescriptor;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.backend.opengl.GlTexture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.renderer.PostChainConfig;
import net.minecraft.client.renderer.Projection;
import net.minecraft.client.renderer.ProjectionMatrixBuffer;
import net.minecraft.client.renderer.ShaderManager;
import net.minecraft.client.renderer.UniformValue;
import net.minecraft.resources.Identifier;
import org.joml.Vector2f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public final class DiyRegionBlur implements AutoCloseable {
    private static final int ROUNDS = 3;
    private static final Identifier MAIN = PostChain.MAIN_TARGET_ID;
    private static final Identifier SWAP = Identifier.fromNamespaceAndPath("diylib", "blur_swap");
    private static final Identifier SCREEN_QUAD = Identifier.withDefaultNamespace("core/screenquad");
    private static final Identifier BOX_BLUR = Identifier.withDefaultNamespace("post/box_blur");

    private final CrossFrameResourcePool pool = new CrossFrameResourcePool(3);
    private final ProjectionMatrixBuffer projection = new ProjectionMatrixBuffer("DIY UI blur");
    private final Map<Integer, PostChain> chains = new HashMap<>();
    private OpenGlRegionCopy glCopy;

    public void apply(RenderTarget target, DiyBlurMarker marker) {
        var bounds = marker.bounds();
        var minecraft = Minecraft.getInstance();
        int scale = minecraft.gameRenderer.gameRenderState().windowRenderState.guiScale;
        int left = Math.clamp((long) bounds.left() * scale, 0, target.width);
        int right = Math.clamp((long) bounds.right() * scale, 0, target.width);
        int top = Math.clamp((long) bounds.top() * scale, 0, target.height);
        int bottom = Math.clamp((long) bounds.bottom() * scale, 0, target.height);
        if (right <= left || bottom <= top) return;

        // convert top-down gui coordinates to bottom-up texture coordinates
        int y = target.height - bottom;
        int width = right - left;
        int height = bottom - top;
        // capture neighboring pixels to avoid artifacts along the blur boundary
        int padding = ROUNDS * marker.radius();
        int captureX = Math.max(0, left - padding);
        int captureY = Math.max(0, y - padding);
        int captureWidth = Math.min(target.width, right + padding) - captureX;
        int captureHeight = Math.min(target.height, y + height + padding) - captureY;
        var color = target.getColorTexture();
        var description = new RenderTargetDescriptor(captureWidth, captureHeight,
                new RenderTargetDescriptor.TextureProperties(null, color.getFormat()), null);
        var chain = chains.computeIfAbsent(marker.radius(), radius -> createChain(minecraft, radius));
        var scratch = pool.acquire(description);
        try {
            copy(color, scratch.getColorTexture(), captureX, captureY, 0, 0, captureWidth, captureHeight);
            chain.process(scratch, pool);
            copy(scratch.getColorTexture(), color, left - captureX, y - captureY, left, y, width, height);
        } finally {
            pool.release(description, scratch);
        }
    }

    private void copy(GpuTexture source, GpuTexture destination, int sx, int sy, int dx, int dy, int width, int height) {
        if (source instanceof GlTexture glSource && destination instanceof GlTexture glDestination) {
            if (glCopy == null) glCopy = new OpenGlRegionCopy();
            glCopy.copy(glSource, glDestination, sx, sy, dx, dy, width, height);
            return;
        }
        RenderSystem.getDevice().createCommandEncoder().copyTextureToTexture(source, destination,
                0, dx, dy, sx, sy, width, height);
    }

    private PostChain createChain(Minecraft minecraft, int radius) {
        var swap = new PostChainConfig.InternalTarget(Optional.empty(), Optional.empty(), false, 0);
        var passes = new ArrayList<PostChainConfig.Pass>(2 * ROUNDS);
        for (int i = 0; i < ROUNDS; i++) {
            passes.add(pass(MAIN, SWAP, new Vector2f(1, 0), radius));
            passes.add(pass(SWAP, MAIN, new Vector2f(0, 1), radius));
        }
        try {
            var config = new PostChainConfig(Map.of(SWAP, swap), List.copyOf(passes));
            return PostChain.load(config, minecraft.getTextureManager(), Set.of(MAIN),
                    Identifier.fromNamespaceAndPath("diylib", "blur_" + radius), new Projection(), projection);
        } catch (ShaderManager.CompilationException error) {
            throw new IllegalStateException("Could not prepare DIY UI blur", error);
        }
    }

    private static PostChainConfig.Pass pass(Identifier input, Identifier output, Vector2f direction, int radius) {
        return new PostChainConfig.Pass(SCREEN_QUAD, BOX_BLUR,
                List.of(new PostChainConfig.TargetInput("In", input, false, true)), output,
                Map.of("BlurConfig", List.of(new UniformValue.Vec2Uniform(direction), new UniformValue.FloatUniform(radius))));
    }

    public void endFrame() { pool.endFrame(); }

    @Override public void close() {
        if (glCopy != null) glCopy.close();
        chains.values().forEach(PostChain::close);
        projection.close();
        pool.close();
    }
}
