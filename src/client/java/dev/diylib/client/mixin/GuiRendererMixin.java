package dev.diylib.client.mixin;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import dev.diylib.client.render.DiyBlurMarker;
import dev.diylib.client.render.DiyRegionBlur;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayDeque;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

@Mixin(GuiRenderer.class)
abstract class GuiRendererMixin {
    @Shadow @Final private List<?> draws;
    @Shadow private RenderPipeline previousPipeline;
    @Shadow private int firstDrawIndexAfterBlur;
    @Shadow private void executeDrawRange(Supplier<String> label, RenderTarget target,
            GpuBufferSlice transform, int start, int end) {
        throw new AssertionError();
    }

    @Unique private final ArrayDeque<Map.Entry<Integer, DiyBlurMarker>> diylib$before = new ArrayDeque<>();
    @Unique private final ArrayDeque<Map.Entry<Integer, DiyBlurMarker>> diylib$after = new ArrayDeque<>();
    @Unique private ArrayDeque<Map.Entry<Integer, DiyBlurMarker>> diylib$collect;
    @Unique private DiyRegionBlur diylib$blur;
    @Unique private boolean diylib$splitting;

    @Inject(method = "prepare", at = @At("HEAD"))
    private void diylib$startFrame(CallbackInfo ci) {
        diylib$before.clear();
        diylib$after.clear();
    }

    @Inject(method = "addElementsToMeshes", at = @At("HEAD"))
    private void diylib$beginRange(GuiRenderState.TraverseRange range, CallbackInfo ci) {
        diylib$collect = range == GuiRenderState.TraverseRange.BEFORE_BLUR ? diylib$before : diylib$after;
    }

    @Inject(method = "addElementToMesh", at = @At("HEAD"), cancellable = true)
    private void diylib$collectBlur(GuiElementRenderState element, CallbackInfo ci) {
        if (element instanceof DiyBlurMarker marker) {
            diylib$collect.addLast(Map.entry(draws.size(), marker));
            // prevent draw batches from spanning the blur pass
            previousPipeline = null;
            ci.cancel();
        }
    }

    @Inject(method = "executeDrawRange", at = @At("HEAD"), cancellable = true)
    private void diylib$splitDraws(Supplier<String> label, RenderTarget target, GpuBufferSlice transform,
                                  int start, int end, CallbackInfo ci) {
        // let recursive calls draw slices without splitting them again
        if (diylib$splitting) return;
        var passes = start == firstDrawIndexAfterBlur ? diylib$after : diylib$before;
        if (passes.isEmpty()) return;
        diylib$splitting = true;
        try {
            int next = start;
            while (!passes.isEmpty() && passes.peekFirst().getKey() <= end) {
                var pass = passes.removeFirst();
                if (pass.getKey() > next) executeDrawRange(label, target, transform, next, pass.getKey());
                diylib$apply(target, pass.getValue());
                next = pass.getKey();
            }
            if (next < end) executeDrawRange(label, target, transform, next, end);
        } finally {
            diylib$splitting = false;
        }
        ci.cancel();
    }

    @Inject(method = "draw", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/client/renderer/GameRenderer;processBlurEffect()V"))
    private void diylib$flushBeforeVanilla(CallbackInfo ci) {
        diylib$flush(diylib$before);
    }

    @Inject(method = "draw", at = @At("RETURN"))
    private void diylib$finish(CallbackInfo ci) {
        diylib$flush(diylib$before);
        diylib$flush(diylib$after);
        if (diylib$blur != null) diylib$blur.endFrame();
    }

    @Unique private void diylib$flush(ArrayDeque<Map.Entry<Integer, DiyBlurMarker>> passes) {
        if (passes.isEmpty()) return;
        RenderTarget target = Minecraft.getInstance().gameRenderer.mainRenderTarget();
        while (!passes.isEmpty()) diylib$apply(target, passes.removeFirst().getValue());
    }

    @Unique private void diylib$apply(RenderTarget target, DiyBlurMarker marker) {
        if (diylib$blur == null) diylib$blur = new DiyRegionBlur();
        diylib$blur.apply(target, marker);
    }

    @Inject(method = "close", at = @At("HEAD"))
    private void diylib$close(CallbackInfo ci) {
        if (diylib$blur != null) diylib$blur.close();
    }
}
