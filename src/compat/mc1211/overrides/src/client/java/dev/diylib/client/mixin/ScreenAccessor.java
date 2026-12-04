package dev.diylib.client.mixin;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.renderer.PanoramaRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;

@Mixin(Screen.class)
public interface ScreenAccessor {
    @Accessor("PANORAMA")
    static PanoramaRenderer diy$getPanorama() { throw new AssertionError(); }

    @Accessor("renderables")
    List<Renderable> diy$getRenderables();
}
