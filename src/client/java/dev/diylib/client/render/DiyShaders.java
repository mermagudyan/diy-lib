package dev.diylib.client.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.UniformType;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

public final class DiyShaders {
    static final String UNIFORMS = "DiyShaderParams";
    static final String SOURCE = "Source";
    private static final Identifier SCREEN_TRIANGLE = Identifier.withDefaultNamespace("core/screenquad");
    private static final Map<Identifier, Program> PROGRAMS = new HashMap<>();

    private DiyShaders() {}

    public static Program register(Identifier id, Identifier fragment, boolean samplesSource) {
        return register(id, SCREEN_TRIANGLE, fragment, samplesSource);
    }

    public static synchronized Program register(Identifier id, Identifier vertex, Identifier fragment, boolean samplesSource) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(vertex, "vertex");
        Objects.requireNonNull(fragment, "fragment");
        var previous = PROGRAMS.get(id);
        if (previous != null) {
            if (previous.vertex.equals(vertex) && previous.fragment.equals(fragment)
                    && previous.samplesSource == samplesSource) return previous;
            throw new IllegalArgumentException("Shader program ID is already registered: " + id);
        }
        var layout = BindGroupLayout.builder().withUniform(UNIFORMS, UniformType.UNIFORM_BUFFER);
        if (samplesSource) layout.withUniform(SOURCE, UniformType.COMBINED_IMAGE_SAMPLER);
        var pipeline = RenderPipeline.builder().withLocation(id.withPrefix("pipeline/diy_shader/"))
                .withVertexShader(vertex).withFragmentShader(fragment)
                .withBindGroupLayout(layout.build()).withColorTargetState(ColorTargetState.DEFAULT)
                .withPrimitiveTopology(PrimitiveTopology.TRIANGLES).withCull(false).build();
        var program = new Program(id, vertex, fragment, samplesSource, RenderPipelines.registerOptional(pipeline));
        PROGRAMS.put(id, program);
        return program;
    }

    public static String backend() {
        var device = RenderSystem.tryGetDevice();
        return device == null ? "" : device.getDeviceInfo().backendName();
    }

    public static final class Program {
        private final Identifier id, vertex, fragment;
        private final boolean samplesSource;
        private final RenderPipeline pipeline;

        private Program(Identifier id, Identifier vertex, Identifier fragment, boolean samplesSource,
                        RenderPipeline pipeline) {
            this.id = id;
            this.vertex = vertex;
            this.fragment = fragment;
            this.samplesSource = samplesSource;
            this.pipeline = pipeline;
        }

        public Identifier id() { return id; }

        public DiyShaderPass open() { return open(DiyShaderPass.Options.DEFAULT); }

        public DiyShaderPass open(DiyShaderPass.Options options) {
            return new DiyShaderPass(pipeline, samplesSource, options);
        }
    }
}
