package dev.diylib.data;

import dev.diylib.cache.LruCache;
import net.minecraft.resources.ResourceLocation;

public final class ScreenStateStore {
    public record State(String tab, int scroll) {
        public State {
            if (tab == null || tab.isBlank() || scroll < 0) {
                throw new IllegalArgumentException("Expected a tab ID and non-negative scroll offset");
            }
        }
    }

    private final LruCache<ResourceLocation, State> states;

    public ScreenStateStore(int capacity) {
        states = LruCache.of("screen-state", capacity);
    }

    public State restore(ResourceLocation screen, State fallback) {
        return states.get(screen, fallback);
    }

    public void save(ResourceLocation screen, State state) {
        states.put(screen, state);
    }
}
