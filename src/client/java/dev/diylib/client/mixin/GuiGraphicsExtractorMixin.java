package dev.diylib.client.mixin;

import dev.diylib.client.render.DiyBlurMarker;
import dev.diylib.client.ui.DiyBlur;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(GuiGraphicsExtractor.class)
abstract class GuiGraphicsExtractorMixin {
    @ModifyArg(method = "innerFill", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/client/renderer/state/gui/GuiRenderState;addGuiElement(Lnet/minecraft/client/renderer/state/gui/GuiElementRenderState;)V"))
    private GuiElementRenderState diylib$blurMarker(GuiElementRenderState element) {
        int radius = DiyBlur.pendingRadius();
        return radius == 0 ? element : new DiyBlurMarker(element.bounds(), element.scissorArea(), radius);
    }
}
