package dev.diylib.client;

import dev.diylib.Diy;
import dev.diylib.theme.Theme;
import dev.diylib.theme.ThemeJson;
import com.google.gson.JsonParser;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.IdentifiableResourceReloadListener;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

final class DiyThemeResources extends SimplePreparableReloadListener<DiyThemeResources.Themes> implements IdentifiableResourceReloadListener {
    private static final String DIRECTORY = "diylib/themes";
    private boolean firstReload = true;

    record Themes(Map<String, Theme> loaded, Set<String> invalid) {}

    static void register() {
        ResourceManagerHelper.get(PackType.CLIENT_RESOURCES).registerReloadListener(new DiyThemeResources());
    }

    @Override public ResourceLocation getFabricId() { return new ResourceLocation("diylib", "themes"); }

    @Override
    protected Themes prepare(ResourceManager resources, ProfilerFiller profiler) {
        var loaded = new LinkedHashMap<String, Theme>();
        var invalid = new LinkedHashSet<String>();
        resources.listResources(DIRECTORY, id -> id.getPath().endsWith(".json")).entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .forEach(entry -> {
                    ResourceLocation location = entry.getKey();
                    var resource = entry.getValue();
                    String path = location.getPath();
                    String id = location.getNamespace() + ":" + path.substring(DIRECTORY.length() + 1, path.length() - 5);
                    try (var reader = resource.openAsReader()) {
                        var json = JsonParser.parseReader(reader).getAsJsonObject();
                        if (!json.has("id")) json.addProperty("id", id);
                        if (!json.has("dark")) json.addProperty("dark", true);
                        Theme theme = ThemeJson.CODEC.decode(json);
                        if (!id.equals(theme.id())) throw new IllegalArgumentException("Expected theme ID " + id);
                        loaded.put(id, theme);
                    } catch (IOException | RuntimeException error) {
                        invalid.add(id);
                        Diy.log().warn("Could not load theme {} from pack {}: {}", location, resource.sourcePackId(),
                                error.getMessage());
                    }
                });
        return new Themes(loaded, invalid);
    }

    @Override
    protected void apply(Themes themes, ResourceManager resources, ProfilerFiller profiler) {
        // restore the saved choice once pack themes are available
        String preferredId = firstReload ? Diy.config().get("diylib").getString("ui.theme", null) : null;
        Diy.themes().replaceResourceThemes(themes.loaded(), themes.invalid(), preferredId);
        firstReload = false;
        dev.diylib.client.ui.DiyBlur.reset();
    }
}
