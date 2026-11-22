package dev.diylib.client.render;

import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import dev.diylib.core.log.DiyLog;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.Identifier;
import org.joml.Vector4f;
import org.joml.Vector4fc;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

public final class DiyShaderPass implements AutoCloseable {
    public record Options(double resolutionScale, int pixelBudget, int maxUpdatesPerSecond, FilterMode filter) {
        public static final Options DEFAULT = new Options(1, 2_097_152, 0, FilterMode.LINEAR);

        public Options {
            if (!(resolutionScale > 0 && resolutionScale <= 1) || pixelBudget < 1 || maxUpdatesPerSecond < 0)
                throw new IllegalArgumentException("Invalid shader resolution, pixel budget or update rate");
            Objects.requireNonNull(filter, "filter");
        }
    }

    public record Uniforms(float seconds, float x, float y, float z, float w) {
        public static final Uniforms ZERO = new Uniforms(0, 0, 0, 0, 0);

        public Uniforms {
            if (!Float.isFinite(seconds) || !Float.isFinite(x) || !Float.isFinite(y)
                    || !Float.isFinite(z) || !Float.isFinite(w))
                throw new IllegalArgumentException("Shader uniforms must be finite");
        }
    }

    private record Size(int width, int height) {
        private static Size bounded(int width, int height, int textureLimit, Options options) {
            double factor = Math.min(options.resolutionScale, Math.sqrt(options.pixelBudget / ((double) width * height)));
            factor = Math.min(factor, textureLimit / (double) Math.max(width, height));
            int outputWidth = Math.clamp((int) Math.floor(width * factor), 1, options.pixelBudget);
            int outputHeight = Math.clamp((int) Math.floor(height * factor), 1, options.pixelBudget);
            // for extreme aspect ratios the shorter dimension was rounded up to one
            return new Size(Math.min(outputWidth, options.pixelBudget / outputHeight), outputHeight);
        }
    }

    private static final int UNIFORM_BYTES = 8 * Float.BYTES;
    private static final AtomicLong NEXT_TEXTURE = new AtomicLong();
    private static final DiyLog LOG = DiyLog.of(DiyShaderPass.class);
    private static final Optional<Vector4fc> TRANSPARENT = Optional.of(new Vector4f());
    private final Identifier textureId = Identifier.fromNamespaceAndPath("diylib",
            "shader_output/" + NEXT_TEXTURE.incrementAndGet());
    private final RenderPipeline pipeline;
    private final boolean samplesSource;
    private final Options options;
    private final long updateInterval;
    private final ByteBuffer staging = ByteBuffer.allocateDirect(UNIFORM_BYTES).order(ByteOrder.nativeOrder());
    private TextureTarget target;
    private GpuBuffer uniformBuffer;
    private Size size, uniformSize;
    private Uniforms lastUniforms;
    private CompiledRenderPipeline lastPipeline, failedPipeline;
    private GpuTextureView lastSource;
    private long updatedAt, submitted, reused, allocations;
    private boolean ready, registered, closed;

    DiyShaderPass(RenderPipeline pipeline, boolean samplesSource, Options options) {
        this.pipeline = pipeline;
        this.samplesSource = samplesSource;
        this.options = Objects.requireNonNull(options, "options");
        updateInterval = options.maxUpdatesPerSecond == 0 ? 0 : 1_000_000_000L / options.maxUpdatesPerSecond;
    }

    public boolean render(int width, int height, Uniforms values) {
        return render(width, height, values, null);
    }

    public boolean render(int width, int height, Uniforms values, GpuTextureView source) {
        RenderSystem.assertOnRenderThread();
        if (closed) throw new IllegalStateException("Shader pass is closed");
        if (width <= 0 || height <= 0) {
            ready = false;
            return false;
        }
        if (samplesSource != (source != null)) throw new IllegalArgumentException("Shader source does not match its program");
        if (source != null && target != null && source.texture() == target.getColorTexture())
            throw new IllegalArgumentException("Use a separate pass for each step that reads a previous output");
        Objects.requireNonNull(values, "uniforms");
        var compiled = RenderSystem.getCompiledPipelineNullable(pipeline);
        if (compiled == null || compiled == failedPipeline) {
            ready = false;
            return false;
        }
        var device = RenderSystem.getDevice();
        int textureLimit = device.getDeviceInfo().limits().maxTextureSizeForFormat(GpuFormat.RGBA8_UNORM);
        var next = Size.bounded(width, height, textureLimit, options);
        long now = System.nanoTime();
        if (ready && next.equals(size) && compiled == lastPipeline && source == lastSource
                && (!samplesSource && values.equals(lastUniforms) || now - updatedAt < updateInterval)) {
            reused++;
            return true;
        }
        ready = false;
        try {
            if (!next.equals(size)) {
                closeTarget();
                target = new TextureTarget(textureId.toString(), next.width, next.height, GpuFormat.RGBA8_UNORM, null);
                size = next;
                allocations++;
            }
            if (uniformBuffer == null) uniformBuffer = device.createBuffer(() -> "DIY shader uniforms",
                    GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST, UNIFORM_BYTES);
            var encoder = device.createCommandEncoder();
            if (!size.equals(uniformSize) || !values.equals(lastUniforms)) {
                staging.clear();
                staging.putFloat(size.width).putFloat(size.height).putFloat(values.seconds).putFloat(0);
                staging.putFloat(values.x).putFloat(values.y).putFloat(values.z).putFloat(values.w).flip();
                encoder.writeToBuffer(uniformBuffer.slice(), staging);
            }
            try (var pass = encoder.createRenderPass(() -> textureId.toString(), target.getColorTextureView(), TRANSPARENT)) {
                pass.setPipeline(compiled);
                pass.setUniform(DiyShaders.UNIFORMS, uniformBuffer);
                if (source != null)
                    pass.setUniform(DiyShaders.SOURCE, source, RenderSystem.getSamplerCache().getClampToEdge(options.filter));
                pass.draw(3, 1, 0, 0);
            }
            encoder.submit();
            ready = true;
            submitted++;
            lastPipeline = compiled;
            lastSource = source;
            lastUniforms = values;
            uniformSize = size;
            updatedAt = now;
            return true;
        } catch (RuntimeException failure) {
            failedPipeline = compiled;
            uniformSize = null;
            LOG.warn("DIY shader pass failed on " + DiyShaders.backend(), failure);
            return false;
        }
    }

    public GpuTextureView output() {
        RenderSystem.assertOnRenderThread();
        return ready ? target.getColorTextureView() : null;
    }

    public record Stats(long submissions, long reuses, long targetAllocations, int width, int height) {}

    public Stats stats() {
        RenderSystem.assertOnRenderThread();
        return new Stats(submitted, reused, allocations, size == null ? 0 : size.width, size == null ? 0 : size.height);
    }

    public boolean draw(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
        RenderSystem.assertOnRenderThread();
        if (!ready || width <= 0 || height <= 0) return false;
        if (!registered) {
            Minecraft.getInstance().getTextureManager().register(textureId, new ShaderTexture(target, options.filter));
            registered = true;
        }
        graphics.blit(textureId, x, y, x + width, y + height, 0, 1, 0, 1);
        return true;
    }

    private void closeTarget() {
        if (registered) {
            Minecraft.getInstance().getTextureManager().release(textureId);
            registered = false;
        }
        if (target != null) {
            target.destroyBuffers();
            target = null;
        }
        size = null;
    }

    @Override public void close() {
        RenderSystem.assertOnRenderThread();
        if (closed) return;
        closed = true;
        ready = false;
        lastSource = null;
        closeTarget();
        if (uniformBuffer != null) {
            uniformBuffer.close();
            uniformBuffer = null;
        }
    }

    private static final class ShaderTexture extends AbstractTexture {
        private ShaderTexture(TextureTarget target, FilterMode filter) {
            texture = target.getColorTexture();
            textureView = target.getColorTextureView();
            sampler = RenderSystem.getSamplerCache().getClampToEdge(filter);
        }

        @Override public void close() {}
    }
}
