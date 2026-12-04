package dev.diylib.client.mixin;

import dev.diylib.client.ui.LegacyCursor;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
abstract class GameRendererMixin {
    @Inject(method = "render", at = @At("RETURN"))
    private void diy$applyCursor(DeltaTracker delta, boolean tick, CallbackInfo info) {
        LegacyCursor.finishFrame();
    }
}
