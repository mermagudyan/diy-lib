package dev.diylib.client.render;

import dev.diylib.core.log.DiyLog;
import net.minecraft.client.Minecraft;
import dev.diylib.client.mixin.BlockColorsAccessor;
import net.minecraft.client.color.block.BlockColor;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.material.FluidState;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class DiyBlockColors {
    public static final int NO_TINT = 0;
    private static final DiyLog LOG = DiyLog.of(DiyBlockColors.class);
    private static final Set<Class<?>> REPORTED = ConcurrentHashMap.newKeySet();

    private DiyBlockColors() {}

    public static List<BlockColor> sources(BlockState state) {
        var client = Minecraft.getInstance();
        var colors = client == null ? null : client.getBlockColors();
        if (colors == null) return List.of();
        var source = ((BlockColorsAccessor) colors).diy$getBlockColors().byId(BuiltInRegistries.BLOCK.getId(state.getBlock()));
        return source == null ? List.of() : List.of(source);
    }

    public static void recordBiomeColor(java.util.Map<String, Integer> colors, String id,
                                        net.minecraft.world.level.biome.Biome biome) {
        if (!id.startsWith("minecraft:"))
            colors.computeIfAbsent(id, key -> 0xFF000000 | biome.getGrassColor(0, 0));
    }

    public static int sample(BlockState state, BlockGetter world, BlockPos pos) {
        return sample(sources(state), state, world, pos);
    }

    // sample on the thread that owns the level being read
    public static int sample(List<BlockColor> sources, BlockState state, BlockGetter world, BlockPos pos) {
        if (sources.isEmpty()) return NO_TINT;
        BlockAndTintGetter view = world instanceof BlockAndTintGetter client ? client
                : world instanceof LevelReader level ? new BiomeView(level) : null;
        for (var source : sources) {
            try {
                int color = source.getColor(state, view, view == null ? null : pos, 0);
                if (color != -1)
                    return 0xFF000000 | color;
            } catch (RuntimeException error) {
                if (REPORTED.add(source.getClass()))
                    LOG.warn("Could not sample block tint from " + source.getClass().getName(), error);
            }
        }
        return NO_TINT;
    }

    private record BiomeView(LevelReader level) implements BlockAndTintGetter {
        @Override public int getBlockTint(BlockPos pos, ColorResolver resolver) {
            return resolver.getColor(level.getBiome(pos).value(), pos.getX(), pos.getZ());
        }

        @Override public float getShade(Direction direction, boolean shade) { return 1.0f; }
        @Override public LevelLightEngine getLightEngine() { return level.getLightEngine(); }

        @Override public int getHeight() { return level.getHeight(); }
        @Override public int getMinBuildHeight() { return level.getMinBuildHeight(); }
        @Override public BlockState getBlockState(BlockPos pos) { return level.getBlockState(pos); }
        @Override public FluidState getFluidState(BlockPos pos) { return level.getFluidState(pos); }
        @Override public BlockEntity getBlockEntity(BlockPos pos) { return level.getBlockEntity(pos); }
    }
}
