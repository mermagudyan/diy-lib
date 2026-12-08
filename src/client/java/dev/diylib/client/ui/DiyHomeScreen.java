package dev.diylib.client.ui;

import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.InputConstants;
import dev.diylib.Diy;
import dev.diylib.client.DiyFrameClock;
import dev.diylib.client.DiyClientState;
import dev.diylib.data.ScreenStateStore;
import net.minecraft.resources.Identifier;
import dev.diylib.client.DiyKeyMappings;
import dev.diylib.client.config.DiyClothIntegration;
import dev.diylib.config.ConfigDocument;
import dev.diylib.core.env.DiyEnvironment;
import dev.diylib.core.lifecycle.LifecyclePhase;
import dev.diylib.core.metrics.MetricsSnapshot;
import dev.diylib.data.DataCodec;
import dev.diylib.data.DataRegistry;
import dev.diylib.data.JsonData;
import dev.diylib.profiler.ProfilerSnapshot;
import dev.diylib.query.Query;
import dev.diylib.query.QueryResult;
import dev.diylib.theme.Theme;
import dev.diylib.theme.ThemeColor;
import dev.diylib.theme.ThemeTokens;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractScrollArea;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class DiyHomeScreen extends DiyScreen {
    private static final int SIDEBAR_X = 10;
    private static final int SIDEBAR_WIDTH = 108;
    private static final int CONTENT_GAP = 12;
    private static final int TAB_HEIGHT = 20;
    private static final int TAB_STEP = 23;

    private static final List<DemoEntry> DEMO_ENTRIES = List.of(
            new DemoEntry("Frame clock", "core", 96, true),
            new DemoEntry("Task scheduler", "core", 92, true),
            new DemoEntry("Scope guard", "core", 54, false),
            new DemoEntry("Event bus", "core", 88, true),
            new DemoEntry("Service registry", "core", 61, false),
            new DemoEntry("Capability keys", "core", 73, false),
            new DemoEntry("Theme engine", "ui", 91, true),
            new DemoEntry("Widget toolkit", "ui", 78, false),
            new DemoEntry("Renderer", "ui", 69, false),
            new DemoEntry("Modal dialog", "ui", 85, true),
            new DemoEntry("Key map", "ui", 42, false),
            new DemoEntry("ASCII canvas", "ui", 35, false),
            new DemoEntry("Config store", "data", 83, true),
            new DemoEntry("JSON helpers", "data", 57, false),
            new DemoEntry("Typed codecs", "data", 66, false),
            new DemoEntry("Data registry", "data", 74, true),
            new DemoEntry("Query planner", "query", 89, true),
            new DemoEntry("Spatial index", "query", 81, false),
            new DemoEntry("Lru cache", "cache", 76, false),
            new DemoEntry("Cache stats", "cache", 44, false),
            new DemoEntry("Profiler", "diagnostics", 94, true),
            new DemoEntry("Metrics", "diagnostics", 87, true),
            new DemoEntry("Diagnostics dump", "diagnostics", 63, false),
            new DemoEntry("Animation spring", "animation", 58, false)
    );

    private static final DataCodec<DemoEntry> DEMO_CODEC = new DataCodec<>() {
        @Override
        public com.google.gson.JsonElement encode(DemoEntry value) {
            JsonObject json = new JsonObject();
            json.addProperty("name", value.name());
            json.addProperty("category", value.category());
            json.addProperty("weight", value.weight());
            json.addProperty("favorite", value.favorite());
            return json;
        }

        @Override
        public DemoEntry decode(com.google.gson.JsonElement json) {
            JsonObject object = json.getAsJsonObject();
            return new DemoEntry(
                    object.get("name").getAsString(),
                    object.get("category").getAsString(),
                    object.get("weight").getAsInt(),
                    object.get("favorite").getAsBoolean()
            );
        }
    };

    public static volatile boolean OPEN;

    private static final Identifier SCREEN_ID = Identifier.fromNamespaceAndPath("diylib", "console");
    private Tab tab;
    private ConsoleBody body;
    private QueryFilter queryFilter = QueryFilter.ALL;
    private QuerySort querySort = QuerySort.NAME;
    private QueryLimit queryLimit = QueryLimit.EIGHT;
    private QueryResult<DemoEntry> queryResult;
    private DataRegistry<DemoEntry> dataRegistry = createDemoRegistry();
    private int dataSequence = 3;
    private String roundTrip = "not run yet";

    public DiyHomeScreen() {
        super("DIY Console");
        var fallback = new ScreenStateStore.State(Tab.OVERVIEW.name(), 0);
        var saved = DiyClientState.screens().restore(SCREEN_ID, fallback);
        String savedTab = saved.tab();
        tab = Tab.OVERVIEW;
        for (Tab candidate : Tab.values()) {
            if (candidate.name().equals(savedTab)) tab = candidate;
        }
        OPEN = true;
    }

    private static DataRegistry<DemoEntry> createDemoRegistry() {
        DataRegistry<DemoEntry> registry = new DataRegistry<>("console.demo", DEMO_CODEC);
        for (int i = 0; i < 3; i++) {
            registry.register("demo-" + i, DEMO_ENTRIES.get(i));
        }
        return registry;
    }

    @Override
    protected void init() {
        super.init();
        OPEN = true;
        if (queryResult == null) {
            queryResult = runQuery();
        }
        if (body != null) body.savePosition();
        body = addRenderableWidget(new ConsoleBody(tab));
        body.restorePosition();

        buildSidebar();
        addRenderableWidget(consoleButton(width - 78, height - 28, 68, 20, "Close", this::onClose));

        int controlY = contentTop() + 18;
        switch (tab) {
            case CONFIG -> buildConfigControls(controlY);
            case QUERY -> buildQueryControls(controlY);
            case DATA -> buildDataControls(controlY);
            default -> {
            }
        }
    }

    private static DiyVanillaButton consoleButton(int x, int y, int width, int height, String label, Runnable action) {
        return DiyVanillaButton.create(x, y, width, height, Component.literal(label), button -> action.run());
    }

    private static void select(DiyVanillaButton button) {
        button.outlines(DiyOutline.solid(0xFFC9C9C9), DiyOutline.solid(0xFFFFFFFF));
    }

    private void buildSidebar() {
        Tab[] tabs = Tab.values();
        for (int i = 0; i < tabs.length; i++) {
            Tab target = tabs[i];
            DiyVanillaButton button = consoleButton(SIDEBAR_X + 6, 46 + i * TAB_STEP,
                    SIDEBAR_WIDTH - 12, TAB_HEIGHT, target.label, () -> switchTab(target));
            if (tab == target) select(button);
            addRenderableWidget(button);
        }
    }

    private void buildConfigControls(int y) {
        addRenderableWidget(consoleButton(contentX(), y, 54, 20, "Save", () -> {
            Diy.config().saveAll();
            rebuildWidgets();
        }));
        addRenderableWidget(consoleButton(contentX() + 60, y, 58, 20, "Reload", () -> {
            Diy.config().reloadAll();
            DiyClientState.load();
            rebuildWidgets();
        }));
        if (DiyClothIntegration.isAvailable()) {
            addRenderableWidget(consoleButton(contentX() + 124, y, 72, 20, "Cloth UI", () -> {
                Screen screen = DiyClothIntegration.create(this);
                if (screen != null) {
                    minecraft.setScreenAndShow(screen);
                }
            }));
        }

        int second = y + 24;
        DiyVanillaButton debug = consoleButton(contentX(), second, 92, 20,
                "Debug: " + (DiyClientState.debug() ? "on" : "off"), () -> {
            DiyClientState.setDebug(!DiyClientState.debug());
            DiyClientState.save();
            rebuildWidgets();
        });
        addRenderableWidget(debug);

        int sliderWidth = Math.min(260, contentWidth() - 8);
        addRenderableWidget(new DiySlider(contentX(), second + 24, sliderWidth, 18,
                "Saved demo value", 0.5, 2.0, DiyClientState.uiScale(), value -> {
            DiyClientState.setUiScale(value);
        }));
    }

    private void buildQueryControls(int y) {
        int gap = 4;
        int total = Math.max(160, contentWidth() - gap * 3);
        int runWidth = Math.max(36, total / 6);
        int limitWidth = Math.max(40, total / 5);
        int remaining = total - runWidth - limitWidth;
        int filterWidth = remaining / 2;
        int sortWidth = remaining - filterWidth;
        int x = contentX();

        addRenderableWidget(consoleButton(x, y, runWidth, 20, "Run", () -> {
            queryResult = runQuery();
            rebuildWidgets();
        }));
        x += runWidth + gap;
        addRenderableWidget(consoleButton(x, y, filterWidth, 20,
                "Filter: " + queryFilter.label, () -> {
            queryFilter = queryFilter.next();
            queryResult = runQuery();
            rebuildWidgets();
        }));
        x += filterWidth + gap;
        addRenderableWidget(consoleButton(x, y, sortWidth, 20,
                "Sort: " + querySort.label, () -> {
            querySort = querySort.next();
            queryResult = runQuery();
            rebuildWidgets();
        }));
        x += sortWidth + gap;
        addRenderableWidget(consoleButton(x, y, limitWidth, 20,
                "Limit: " + queryLimit.label, () -> {
            queryLimit = queryLimit.next();
            queryResult = runQuery();
            rebuildWidgets();
        }));
    }

    private void buildDataControls(int y) {
        addRenderableWidget(consoleButton(contentX(), y, 82, 20, "Add entry", () -> {
            String id = "demo-" + dataSequence++;
            dataRegistry.register(id, new DemoEntry("Custom " + id, "console",
                    40 + (dataSequence * 7) % 60, true));
            rebuildWidgets();
        }));
        addRenderableWidget(consoleButton(contentX() + 88, y, 58, 20, "Reset", () -> {
            dataRegistry = createDemoRegistry();
            dataSequence = 3;
            roundTrip = "registry reset";
            rebuildWidgets();
        }));
        addRenderableWidget(consoleButton(contentX() + 152, y, 92, 20, "Round-trip", () -> {
            DemoEntry source = dataRegistry.entries().values().stream().findFirst().orElse(null);
            if (source == null) {
                roundTrip = "registry is empty";
            } else {
                DemoEntry decoded = DEMO_CODEC.decode(DEMO_CODEC.encode(source));
                roundTrip = source.equals(decoded)
                        ? "OK: " + source.name() + " survived encode/decode"
                        : "FAILED: " + source.name();
            }
            rebuildWidgets();
        }));
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (body != null && body.pageKey(event)) return true;
        return super.keyPressed(event);
    }

    private void switchTab(Tab next) {
        if (tab == next) {
            return;
        }
        tab = next;
        rebuildWidgets();
    }

    private QueryResult<DemoEntry> runQuery() {
        Query<DemoEntry> query = Diy.queries().from(DEMO_ENTRIES)
                .named("console.demo")
                .where("filter", queryFilter.predicate());
        query.orderBy(querySort.comparator());
        query.limit(queryLimit.limit);
        return query.execute();
    }

    @Override
    protected Theme theme() {
        return DiyRenderer.DARK;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        float partialTick = graphics.partialTicks();
        extractPanoramaBackdrop(graphics, partialTick);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        float partialTick = graphics.partialTicks();
        DiyFrameClock.sample();
        DiyRenderer.withTheme(theme(), () -> drawConsole(graphics, mouseX, mouseY, partialTick));
    }

    private void drawConsole(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        String title = getTitle().getString();
        DiyRenderer.textShadow(graphics, title, (width - font.width(title)) / 2, 13, color(ThemeTokens.TEXT));
        drawSidebarPanel(graphics);
        drawHeading(graphics, tab.label, contentTop());
        super.extractRenderState(graphics);
    }

    private void drawPage(GuiGraphicsExtractor graphics) {
        switch (tab) {
            case OVERVIEW -> renderOverview(graphics);
            case MODULES -> renderModules(graphics);
            case CONFIG -> renderConfig(graphics);
            case QUERY -> renderQuery(graphics);
            case DATA -> renderData(graphics);
            case ABOUT -> renderAbout(graphics);
        }
    }

    private void drawSidebarPanel(GuiGraphicsExtractor graphics) {
        int panelHeight = Tab.values().length * TAB_STEP + 6;
        DiyRenderer.tile(graphics, SIDEBAR_X, 40, SIDEBAR_WIDTH, panelHeight, color(ThemeTokens.SURFACE),
                DiyOutline.solid(color(ThemeTokens.BORDER)));
        String version = "Fabric " + Diy.environment().minecraftVersion();
        int versionY = 40 + panelHeight + 8;
        if (versionY + 22 <= height) {
            DiyRenderer.text(graphics, version, SIDEBAR_X + 6, versionY, muted());
            DiyRenderer.text(graphics, "API " + Diy.apiVersion(), SIDEBAR_X + 6,
                    versionY + 11, theme().color(ThemeTokens.TEXT_MUTED).argb());
        }
    }

    private void renderOverview(GuiGraphicsExtractor graphics) {
        int x = contentX();
        int width = body.layoutWidth();
        int y = bodyTop();
        int gap = 8;
        int column = (width - gap) / 2;
        int topHeight = 99;
        int rowStep = 9;


        DiyEnvironment environment = Diy.environment();
        drawPanel(graphics, "Environment", x, y, column, topHeight);
        int row = y + 21;
        keyValue(graphics, "Platform", environment.platform().name().toLowerCase(Locale.ROOT),
                x + 8, row, column - 16);
        row += rowStep;
        keyValue(graphics, "Minecraft", environment.minecraftVersion(), x + 8, row, column - 16);
        row += rowStep;
        keyValue(graphics, "Loader", environment.loaderVersion(), x + 8, row, column - 16);
        row += rowStep;
        keyValue(graphics, "DIY Lib", environment.modVersion(), x + 8, row, column - 16);
        row += rowStep;
        keyValue(graphics, "API", environment.apiVersion(), x + 8, row, column - 16);
        row += rowStep;
        keyValue(graphics, "Mode", environment.development() ? "development" : "release",
                x + 8, row, column - 16);
        row += rowStep;
        keyValue(graphics, "Data", environment.dataDirectory().toString(), x + 8, row, column - 16);

        int rightX = x + column + gap;
        drawPanel(graphics, "Runtime", rightX, y, column, topHeight);
        row = y + 21;
        keyValue(graphics, "Lifecycle", Diy.runtime().lifecycle().phase().name().toLowerCase(Locale.ROOT),
                rightX + 8, row, column - 16);
        row += rowStep;
        keyValue(graphics, "Uptime", String.format(Locale.ROOT, "%.1fs", Diy.runtime().uptimeMillis() / 1000.0),
                rightX + 8, row, column - 16);
        row += rowStep;
        keyValue(graphics, "Tick", String.valueOf(Diy.tasks().currentTick()), rightX + 8, row, column - 16);
        row += rowStep;
        keyValue(graphics, "Tasks", Diy.tasks().pendingCount() + " pending", rightX + 8, row, column - 16);
        row += rowStep;
        keyValue(graphics, "Scopes", String.valueOf(Diy.scopes().openScopeCount()), rightX + 8, row, column - 16);
        row += rowStep;
        keyValue(graphics, "Services", Diy.services().size() + " / caps " + Diy.capabilities().size(),
                rightX + 8, row, column - 16);
        row += rowStep;
        keyValue(graphics, "Caches", Diy.caches().size() + " / themes " + Diy.themes().themes().size(),
                rightX + 8, row, column - 16);
        row += rowStep;
        keyValue(graphics, "Animations", String.valueOf(Diy.animations().size()), rightX + 8, row, column - 16);

        int secondRow = y + topHeight + gap;
        int frameHeight = 43;
        drawPanel(graphics, "Frame budget", x, secondRow, width, frameHeight);
        ProfilerSnapshot profiler = Diy.profiler().snapshot();
        Runtime jvm = Runtime.getRuntime();
        double used = (jvm.totalMemory() - jvm.freeMemory()) / (1024.0 * 1024.0);
        double max = jvm.maxMemory() / (1024.0 * 1024.0);
        row = secondRow + 20;
        keyValue(graphics, "FPS", String.valueOf(minecraft.getFps()), x + 8, row, column - 16);
        keyValue(graphics, "Memory", String.format(Locale.ROOT, "%.0f / %.0f MiB", used, max),
                rightX + 8, row, column - 16);
        row += rowStep + 1;
        keyValue(graphics, "Frame avg", DiyRenderer.millis(profiler.averageFrameMillis()), x + 8, row, column - 16);
        keyValue(graphics, "p95", DiyRenderer.millis(profiler.p95FrameMillis()), rightX + 8, row, column - 16);
        int metricsY = secondRow + frameHeight + gap;
        int metricsHeight = y + body.layoutHeight() - metricsY;
        if (metricsHeight >= 40) {
            drawPanel(graphics, "Metrics", x, metricsY, width, metricsHeight);
            MetricsSnapshot snapshot = Diy.metrics().snapshot();
            List<Map.Entry<String, String>> metrics = new ArrayList<>();
            snapshot.gauges().forEach((name, value) -> metrics.add(Map.entry(name,
                    String.format(Locale.ROOT, "%.3f", value))));
            snapshot.counters().forEach((name, value) -> metrics.add(Map.entry(name, String.valueOf(value))));
            snapshot.timers().forEach((name, sample) -> metrics.add(Map.entry(name,
                    String.format(Locale.ROOT, "count=%d avg=%.2fms", sample.count(), sample.averageMillis()))));
            int limit = Math.max(1, (metricsHeight - 24) / 11);
            for (int i = 0; i < Math.min(limit, metrics.size()); i++) {
                Map.Entry<String, String> entry = metrics.get(i);
                int metricY = metricsY + 23 + i * 11;
                DiyRenderer.text(graphics, DiyRenderer.clip(entry.getKey(), width - 140),
                        x + 8, metricY, muted());
                String value = DiyRenderer.clip(entry.getValue(), 120);
                DiyRenderer.text(graphics, value, x + width - 8 - DiyRenderer.font().width(value),
                        metricY, color(ThemeTokens.TEXT));
            }
        }
    }

    private void renderModules(GuiGraphicsExtractor graphics) {
        int x = contentX();
        int width = body.layoutWidth();
        int y = bodyTop();
        int height = body.layoutHeight();
        int gap = 8;
        int leftWidth = (int) (width * 0.58);
        int rightWidth = width - leftWidth - gap;

        drawPanel(graphics, "Lifecycle", x, y, leftWidth, height);
        int row = y + 24;
        for (dev.diylib.api.DiyModule module : Diy.runtime().lifecycle().modulesInOrder()) {
            if (row > y + height - 20) {
                break;
            }
            LifecyclePhase phase = Diy.runtime().lifecycle().modulePhase(module.id());
            DiyRenderer.statusDot(graphics, theme(), x + 10, row + 2, phaseColor(phase));
            DiyRenderer.text(graphics, module.id(), x + 22, row, color(ThemeTokens.TEXT));
            String deps = module.dependencies().isEmpty()
                    ? "no dependencies"
                    : "depends on " + String.join(", ", module.dependencies());
            DiyRenderer.text(graphics, DiyRenderer.clip(deps, 150), x + 100, row, muted());
            String phaseLabel = phase.name().toLowerCase(Locale.ROOT);
            DiyRenderer.text(graphics, phaseLabel, x + leftWidth - 10 - DiyRenderer.font().width(phaseLabel),
                    row, phaseColor(phase).argb());
            row += 20;
        }
        DiyRenderer.text(graphics, "Modules run in topological order; stop is reverse order.",
                x + 10, y + height - 14, muted());

        int rightX = x + leftWidth + gap;
        int half = (height - gap) / 2;
        drawPanel(graphics, "Services", rightX, y, rightWidth, half);
        Set<Class<?>> services = Diy.services().keys();
        int serviceRow = y + 24;
        for (Class<?> type : services.stream().sorted(Comparator.comparing(Class::getName)).toList()) {
            if (serviceRow > y + half - 16) {
                break;
            }
            DiyRenderer.text(graphics, type.getSimpleName(), rightX + 8, serviceRow,
                    color(ThemeTokens.TEXT));
            serviceRow += 13;
        }

        int capsY = y + half + gap;
        drawPanel(graphics, "Capabilities", rightX, capsY, rightWidth, half);
        int capRow = capsY + 24;
        for (var id : Diy.capabilities().ids()) {
            if (capRow > capsY + half - 16) {
                break;
            }
            DiyRenderer.text(graphics, id.toString(), rightX + 8, capRow, color(ThemeTokens.TEXT));
            capRow += 13;
        }
    }

    private void renderConfig(GuiGraphicsExtractor graphics) {
        int x = contentX();
        int width = body.layoutWidth();
        int y = contentTop() + 94;
        int height = body.layoutHeight();
        int gap = 8;
        int leftWidth = (int) (width * 0.52);
        int rightWidth = width - leftWidth - gap;

        drawPanel(graphics, "Documents", x, y, leftWidth, height);
        int row = y + 24;
        for (ConfigDocument document : Diy.config().documents()) {
            if (row > y + height - 18) {
                break;
            }
            DiyRenderer.text(graphics, document.id(), x + 8, row, color(ThemeTokens.TEXT));
            String state = document.isDirty() ? "dirty" : "saved";
            DiyRenderer.text(graphics, state, x + leftWidth - 10 - DiyRenderer.font().width(state),
                    row, document.isDirty() ? color(ThemeTokens.WARNING) : color(ThemeTokens.SUCCESS));
            String path = Diy.config().directory().resolve(document.id() + ".json").toString();
            DiyRenderer.text(graphics, DiyRenderer.clip(path, leftWidth - 18), x + 8, row + 10, muted());
            row += 24;
        }
        DiyRenderer.text(graphics, "Writes are atomic; reload re-reads every document.",
                x + 8, y + height - 14, muted());

        int rightX = x + leftWidth + gap;
        drawPanel(graphics, "Live values", rightX, y, rightWidth, height);
        int valueRow = y + 24;
        keyValue(graphics, "Theme", Diy.themes().activeId(), rightX + 8, valueRow, rightWidth - 16);
        valueRow += 11;
        keyValue(graphics, "Debug", DiyClientState.debug() ? "on" : "off",
                rightX + 8, valueRow, rightWidth - 16);
        valueRow += 11;
        keyValue(graphics, "Saved demo value", String.format(Locale.ROOT, "%.2f", DiyClientState.uiScale()),
                rightX + 8, valueRow, rightWidth - 16);
        valueRow += 11;
        keyValue(graphics, "Query limit", String.valueOf(Diy.config().get("diylib")
                .getInt("query.demo.limit", 8)), rightX + 8, valueRow, rightWidth - 16);
        valueRow += 15;
        DiyRenderer.text(graphics, DiyClothIntegration.isAvailable()
                        ? "Cloth Config detected: the Cloth UI button is active."
                        : "Cloth Config not installed: DIY screens work on their own.",
                rightX + 8, valueRow, muted());
    }

    private void renderQuery(GuiGraphicsExtractor graphics) {
        int x = contentX();
        int width = body.layoutWidth();
        int y = contentTop() + 46;
        int height = body.layoutHeight();
        int gap = 8;
        int leftWidth = (int) (width * 0.48);
        int rightWidth = width - leftWidth - gap;

        drawPanel(graphics, "Plan", x, y, leftWidth, height);
        QueryResult<DemoEntry> result = queryResult;
        int row = y + 24;
        if (result == null) {
            DiyRenderer.text(graphics, "No query executed yet.", x + 8, row, muted());
        } else {
            keyValue(graphics, "Scanned", String.valueOf(result.scanned()), x + 8, row, leftWidth - 16);
            row += 11;
            keyValue(graphics, "Matched", String.valueOf(result.matched()), x + 8, row, leftWidth - 16);
            row += 11;
            keyValue(graphics, "Returned", String.valueOf(result.items().size()), x + 8, row, leftWidth - 16);
            row += 11;
            keyValue(graphics, "Duration", DiyRenderer.millis(result.durationMillis()), x + 8, row, leftWidth - 16);
            row += 16;
            DiyRenderer.text(graphics, "Steps", x + 8, row, color(ThemeTokens.ACCENT));
            row += 12;
            for (String step : result.plan().steps()) {
                if (row > y + height - 16) {
                    break;
                }
                DiyRenderer.text(graphics, "-> " + DiyRenderer.clip(step, leftWidth - 34),
                        x + 12, row, muted());
                row += 10;
            }
        }

        int rightX = x + leftWidth + gap;
        drawPanel(graphics, "Results", rightX, y, rightWidth, height);
        int resultRow = y + 24;
        if (result != null) {
            int index = 1;
            for (DemoEntry entry : result.items()) {
                if (resultRow > y + height - 18) {
                    break;
                }
                String prefix = String.format(Locale.ROOT, "%02d", index++);
                DiyRenderer.text(graphics, prefix, rightX + 8, resultRow, muted());
                DiyRenderer.text(graphics, DiyRenderer.clip(entry.name(), rightWidth - 120),
                        rightX + 28, resultRow, color(ThemeTokens.TEXT));
                String meta = entry.category() + "  w" + entry.weight() + (entry.favorite() ? "  *" : "");
                DiyRenderer.text(graphics, meta, rightX + rightWidth - 10 - DiyRenderer.font().width(meta),
                        resultRow, entry.favorite() ? color(ThemeTokens.SUCCESS) : muted());
                resultRow += 17;
            }
            if (result.items().isEmpty()) {
                DiyRenderer.text(graphics, "No rows matched this filter.", rightX + 8, resultRow, muted());
            }
        }
        DiyRenderer.text(graphics, "Filter, sort and limit are compiled into a query plan.",
                rightX + 8, y + height - 14, muted());
    }

    private void renderData(GuiGraphicsExtractor graphics) {
        int x = contentX();
        int width = body.layoutWidth();
        int y = contentTop() + 46;
        int height = body.layoutHeight();
        int gap = 8;
        int leftWidth = (int) (width * 0.55);
        int rightWidth = width - leftWidth - gap;

        drawPanel(graphics, "Data registry (" + dataRegistry.size() + ")", x, y, leftWidth, height);
        int row = y + 24;
        for (Map.Entry<String, DemoEntry> entry : dataRegistry.entries().entrySet()) {
            if (row > y + height - 18) {
                break;
            }
            DiyRenderer.text(graphics, entry.getKey(), x + 8, row, muted());
            DiyRenderer.text(graphics, DiyRenderer.clip(entry.getValue().name(), leftWidth - 160),
                    x + 76, row, color(ThemeTokens.TEXT));
            String meta = entry.getValue().category() + " / " + entry.getValue().weight();
            DiyRenderer.text(graphics, meta, x + leftWidth - 10 - DiyRenderer.font().width(meta),
                    row, muted());
            row += 15;
        }
        DiyRenderer.text(graphics, "Round-trip: " + DiyRenderer.clip(roundTrip, leftWidth - 90),
                x + 8, y + height - 14, color(ThemeTokens.INFO));

        int rightX = x + leftWidth + gap;
        drawPanel(graphics, "JSON preview", rightX, y, rightWidth, height);
        JsonObject root = new JsonObject();
        dataRegistry.entries().forEach((id, entry) -> root.add(id, DEMO_CODEC.encode(entry)));
        String json = JsonData.GSON.toJson(root);
        List<String> lines = json.lines().toList();
        int limit = Math.max(1, (height - 24) / 9);
        for (int i = 0; i < Math.min(limit, lines.size()); i++) {
            DiyRenderer.text(graphics, DiyRenderer.clip(lines.get(i), rightWidth - 16),
                    rightX + 8, y + 22 + i * 9, theme().color(ThemeTokens.TEXT_MUTED).argb());
        }
    }

    private void renderAbout(GuiGraphicsExtractor graphics) {
        int x = contentX();
        int width = body.layoutWidth();
        int y = bodyTop();
        int height = body.layoutHeight();
        int gap = 8;
        int leftWidth = (int) (width * 0.56);
        int rightWidth = width - leftWidth - gap;

        drawPanel(graphics, "DIY Lib", x, y, leftWidth, height);
        int row = y + 24;
        row = DiyRenderer.wrappedText(graphics, theme(),
                "Fabric library for Minecraft 26.3 with GUI components, configuration, background tasks and profiling.",
                x + 8, row, leftWidth - 16, muted(), 10);
        row += 8;
        DiyRenderer.text(graphics, "API " + Diy.apiVersion() + "  |  MIT  |  Java 25",
                x + 8, row, color(ThemeTokens.ACCENT));
        row += 14;
        DiyRenderer.text(graphics, "Config: " + Diy.environment().dataDirectory(),
                x + 8, row, muted());

        int rightX = x + leftWidth + gap;
        drawPanel(graphics, "Controls & integrations", rightX, y, rightWidth, height);
        int controlRow = y + 24;
        keyValue(graphics, "Open console", DiyKeyMappings.shortcutLabel(DiyKeyMappings.OPEN_MENU).getString(),
                rightX + 8, controlRow, rightWidth - 16);
        controlRow += 11;
        keyValue(graphics, "Open debug", DiyKeyMappings.shortcutLabel(DiyKeyMappings.OPEN_DEBUG).getString(),
                rightX + 8, controlRow, rightWidth - 16);
        controlRow += 11;
        keyValue(graphics, "Cloth Config", DiyClothIntegration.isAvailable() ? "yes" : "optional",
                rightX + 8, controlRow, rightWidth - 16);

    }

    private void drawHeading(GuiGraphicsExtractor graphics, String label, int y) {
        DiyRenderer.textShadow(graphics, label, contentX(), y, color(ThemeTokens.TEXT));
    }

    private void drawPanel(GuiGraphicsExtractor graphics, String title, int x, int y, int width, int height) {
        if (width <= 0 || height < 19) return;
        DiyRenderer.tile(graphics, x, y, width, height, color(ThemeTokens.SURFACE),
                DiyOutline.solid(color(ThemeTokens.BORDER)));
        DiyRenderer.text(graphics, title, x + 8, y + 7, color(ThemeTokens.TEXT));
    }

    private void keyValue(GuiGraphicsExtractor graphics, String key, String value, int x, int y, int width) {
        DiyRenderer.keyValue(graphics, theme(), key, value, x, y, width);
    }

    private ThemeColor phaseColor(LifecyclePhase phase) {
        return switch (phase) {
            case RUNNING -> theme().color(ThemeTokens.SUCCESS);
            case FAILED -> theme().color(ThemeTokens.DANGER);
            case NEW, STOPPED -> theme().color(ThemeTokens.TEXT_MUTED);
            default -> theme().color(ThemeTokens.WARNING);
        };
    }

    private int contentX() {
        return SIDEBAR_X + SIDEBAR_WIDTH + CONTENT_GAP;
    }

    private int contentWidth() {
        return Math.max(220, width - contentX() - 10);
    }

    private int contentTop() {
        return 36;
    }

    private int contentBottom() {
        return height - 34;
    }

    private int bodyTop() {
        return switch (tab) {
            case CONFIG -> contentTop() + 94;
            case QUERY, DATA -> contentTop() + 46;
            default -> contentTop() + 18;
        };
    }

    @Override
    public void onClose() {
        OPEN = false;
        DiyClientState.save();
        super.onClose();
    }

    @Override
    public void removed() {
        DiyFrameClock.reset();
        if (body != null) body.savePosition();
        DiyClientState.screens().save(SCREEN_ID, new ScreenStateStore.State(tab.name(), 0));
        OPEN = false;
        super.removed();
    }

    private final class ConsoleBody extends AbstractScrollArea {
        private final Tab page;
        private final Identifier stateKey;

        private ConsoleBody(Tab page) {
            super(contentX(), bodyTop(), Math.max(1, contentWidth()), Math.max(1, contentBottom() - bodyTop()),
                    Component.literal(page.label), defaultSettings(18));
            this.page = page;
            stateKey = SCREEN_ID.withSuffix("/" + page.name().toLowerCase(Locale.ROOT));
        }

        private int layoutWidth() {
            return Math.max(1, getWidth() - (scrollable() ? scrollbarWidth() + 3 : 0));
        }

        private int layoutHeight() {
            return Math.max(getHeight(), contentHeight());
        }

        @Override
        protected int contentHeight() {
            return switch (page) {
                case OVERVIEW -> 174 + 11 * Diy.metrics().size();
                case MODULES -> Math.max(48 + 20 * Diy.runtime().lifecycle().modulesInOrder().size(),
                        88 + 26 * Math.max(Diy.services().size(), Diy.capabilities().size()));
                case CONFIG -> Math.max(108, 56 + 24 * Diy.config().documents().size());
                case QUERY -> queryResult == null ? 120 : Math.max(112 + 10 * queryResult.plan().steps().size(),
                        45 + 17 * queryResult.items().size());
                case DATA -> Math.max(130, 45 + 22 * dataRegistry.size());
                case ABOUT -> 122;
            };
        }

        private void savePosition() {
            DiyClientState.screens().save(stateKey, new ScreenStateStore.State(page.name(), (int) scrollAmount()));
        }

        private void restorePosition() {
            setScrollAmount(DiyClientState.screens().restore(stateKey, new ScreenStateStore.State(page.name(), 0)).scroll());
        }

        @Override
        public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
            return updateScrolling(event);
        }

        @Override
        public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
            return scrollable() && isMouseOver(x, y) && super.mouseScrolled(x, y, horizontal, vertical);
        }

        private boolean pageKey(KeyEvent event) {
            if (!scrollable()) return false;
            switch (event.key()) {
                case InputConstants.KEY_PAGEUP -> setScrollAmount(scrollAmount() - getHeight());
                case InputConstants.KEY_PAGEDOWN -> setScrollAmount(scrollAmount() + getHeight());
                case InputConstants.KEY_HOME -> setScrollAmount(0);
                case InputConstants.KEY_END -> setScrollAmount(maxScrollAmount());
                default -> { return false; }
            }
            return true;
        }

        @Override
        protected void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
            int mouseX = graphics.mouseX();
            int mouseY = graphics.mouseY();
            float delta = graphics.partialTicks();
            refreshScrollAmount();
            // keep the clip fixed while the content scrolls
            DiyUiLayers.clip(graphics, new DiyUiLayers.Area(getX(), getY(), layoutWidth(), getHeight()), () -> {
                var pose = graphics.pose();
                pose.pushMatrix();
                try {
                    pose.translate(0, -(int) scrollAmount());
                    drawPage(graphics);
                } finally {
                    pose.popMatrix();
                }
            });
            extractScrollbar(graphics);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput narration) {
            defaultButtonNarrationText(narration);
        }
    }

    private enum Tab {
        OVERVIEW("Overview"),
        MODULES("Modules"),
        CONFIG("Config"),
        QUERY("Query"),
        DATA("Data"),
        ABOUT("About");

        private final String label;

        Tab(String label) {
            this.label = label;
        }
    }

    private enum QueryFilter {
        ALL("all"),
        FAVORITES("favorites"),
        HEAVY("heavy");

        private final String label;

        QueryFilter(String label) {
            this.label = label;
        }

        private java.util.function.Predicate<DemoEntry> predicate() {
            return switch (this) {
                case ALL -> entry -> true;
                case FAVORITES -> DemoEntry::favorite;
                case HEAVY -> entry -> entry.weight() >= 70;
            };
        }

        private QueryFilter next() {
            return values()[(ordinal() + 1) % values().length];
        }
    }

    private enum QuerySort {
        NAME("name"),
        WEIGHT_DESC("weight -"),
        WEIGHT_ASC("weight +");

        private final String label;

        QuerySort(String label) {
            this.label = label;
        }

        private Comparator<DemoEntry> comparator() {
            return switch (this) {
                case NAME -> Comparator.comparing(DemoEntry::name);
                case WEIGHT_DESC -> Comparator.comparingInt(DemoEntry::weight).reversed();
                case WEIGHT_ASC -> Comparator.comparingInt(DemoEntry::weight);
            };
        }

        private QuerySort next() {
            return values()[(ordinal() + 1) % values().length];
        }
    }

    private enum QueryLimit {
        EIGHT("8", 8),
        SIXTEEN("16", 16),
        ALL("all", 100);

        private final String label;
        private final int limit;

        QueryLimit(String label, int limit) {
            this.label = label;
            this.limit = limit;
        }

        private QueryLimit next() {
            return values()[(ordinal() + 1) % values().length];
        }
    }

    private record DemoEntry(String name, String category, int weight, boolean favorite) {
    }
}
