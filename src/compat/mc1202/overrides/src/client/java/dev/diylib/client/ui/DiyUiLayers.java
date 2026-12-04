package dev.diylib.client.ui;

import dev.diylib.math.DiyMath;

import dev.diylib.animation.RetargetableValue;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import dev.diylib.client.input.KeyEvent;
import dev.diylib.client.input.MouseButtonEvent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;
import java.util.function.Supplier;

public final class DiyUiLayers {
    public enum Plane { TILE, POPUP, MODAL }

    public record Area(int x, int y, int width, int height) {
        public Area {
            if (width < 0 || height < 0) throw new IllegalArgumentException("Negative layer size");
        }

        public int right() { return x + width; }
        public int bottom() { return y + height; }

        public boolean contains(double mouseX, double mouseY) {
            return mouseX >= x && mouseX < right() && mouseY >= y && mouseY < bottom();
        }

        public boolean intersects(Area other) {
            return width > 0 && height > 0 && other.width > 0 && other.height > 0
                    && x < other.right() && right() > other.x && y < other.bottom() && bottom() > other.y;
        }

        public Area at(int x, int y) { return new Area(x, y, width, height); }

        public Area intersection(Area other) {
            int left = Math.max(x, other.x), top = Math.max(y, other.y);
            return new Area(left, top, Math.max(0, Math.min(right(), other.right()) - left),
                    Math.max(0, Math.min(bottom(), other.bottom()) - top));
        }
    }

    @FunctionalInterface
    public interface Layer {
        void draw(GuiGraphics graphics, int mouseX, int mouseY, float delta);
        default boolean visible() { return true; }
        default boolean click(MouseButtonEvent event, boolean doubleClick) { return false; }
        default boolean release(MouseButtonEvent event) { return false; }
        default boolean drag(MouseButtonEvent event, double dx, double dy) { return false; }
        default boolean scroll(double x, double y, double amount) { return false; }
        default boolean key(KeyEvent event) { return false; }
    }

    public record HoverPriority(double lift, double lower, long durationMillis) {
        public HoverPriority {
            if (!Double.isFinite(lift) || !Double.isFinite(lower) || lift < 0 || lower < 0
                    || durationMillis <= 0 || durationMillis > Long.MAX_VALUE / 1_000_000)
                throw new IllegalArgumentException("Invalid hover priority");
        }
    }

    public static final class Group {
        private final DiyUiLayers owner;
        private final Plane plane;
        private final long order;
        private final RetargetableValue motion;
        private double currentPriority;
        private double targetPriority;
        private Supplier<Area> viewport;

        private Group(DiyUiLayers owner, Plane plane, double priority, long order) {
            this.owner = owner;
            this.plane = Objects.requireNonNull(plane);
            this.order = order;
            currentPriority = targetPriority = finitePriority(priority);
            motion = new RetargetableValue(currentPriority, 190_000_000);
        }

        public double priority() { return targetPriority; }

        public Group clipTo(Supplier<Area> viewport) {
            this.viewport = viewport;
            return this;
        }

        public void setPriority(double priority) {
            currentPriority = targetPriority = finitePriority(priority);
            motion.reset(currentPriority);
            owner.layers.get(plane).sort(BY_PRIORITY);
        }

        public void animatePriority(double priority) {
            targetPriority = finitePriority(priority);
            motion.target(targetPriority, System.nanoTime());
        }
    }

    private static final class Entry {
        private final Layer layer;
        private final Supplier<Area> bounds;
        private final double hoverDim;
        private final RetargetableValue dim;
        private final Group group;
        private long order;
        private final HoverPriority hover;
        private final RetargetableValue hoverOffset;
        private double priority, offset;

        private Entry(Layer layer, double priority, Supplier<Area> bounds, double hoverDim,
                      Group group, long order, HoverPriority hover) {
            this.layer = Objects.requireNonNull(layer);
            this.bounds = bounds;
            this.hoverDim = DiyMath.clamp(hoverDim, 0, 1);
            this.group = group;
            this.order = order;
            this.hover = hover;
            setPriority(priority);
            dim = this.hoverDim > 0 ? new RetargetableValue(0, 145_000_000) : null;
            hoverOffset = hover == null ? null : new RetargetableValue(0, hover.durationMillis() * 1_000_000);
        }

        private void setPriority(double value) { priority = checkedPriority(value); }

        private double checkedPriority(double value) {
            value = finitePriority(value);
            if (hover != null) {
                finitePriority(value + hover.lift());
                finitePriority(value - hover.lower());
            }
            return value;
        }

        private Area visibleBounds() {
            var area = bounds == null ? null : bounds.get();
            if (group == null || group.viewport == null) return area;
            var viewport = group.viewport.get();
            return area == null ? viewport : area.intersection(viewport);
        }

        private boolean visible() {
            if (!layer.visible()) return false;
            var area = visibleBounds();
            return area == null || area.width() > 0 && area.height() > 0;
        }

        private double parentPriority() { return group == null ? priority : group.currentPriority; }
        private long parentOrder() { return group == null ? order : group.order; }
        private double localPriority() { return priority + offset; }
    }

    private static double finitePriority(double value) {
        if (!Double.isFinite(value)) throw new IllegalArgumentException("Priority must be finite");
        return value == 0 ? 0 : value;
    }

    private static final Plane[] PLANES = Plane.values();
    // local priority only affects order within a group
    private static final Comparator<Entry> BY_PRIORITY = Comparator.comparingDouble(Entry::parentPriority)
            .thenComparingLong(Entry::parentOrder)
            .thenComparingDouble(Entry::localPriority)
            .thenComparingLong(entry -> entry.order);
    private final EnumMap<Plane, List<Entry>> layers = new EnumMap<>(Plane.class);
    private Entry captured;
    private WidgetLayer focusedWidget;
    private long nextOrder;

    public DiyUiLayers() {
        for (Plane plane : PLANES) layers.put(plane, new ArrayList<>());
    }

    public Group group(Plane plane, double priority) {
        return new Group(this, plane, priority, nextOrder++);
    }

    public void add(Plane plane, Layer layer) { add(plane, 0, layer); }

    public void add(Plane plane, int priority, Layer layer) { add(plane, (double) priority, layer); }

    public void add(Plane plane, double priority, Layer layer) {
        add(plane, priority, null, 0, layer);
    }

    public void add(Plane plane, int priority, Supplier<Area> bounds, double hoverDim, Layer layer) {
        add(plane, (double) priority, bounds, hoverDim, layer);
    }

    public void add(Plane plane, double priority, Supplier<Area> bounds, double hoverDim, Layer layer) {
        add(plane, new Entry(layer, priority, bounds, hoverDim, null, nextOrder++, null));
    }

    public void add(Group group, double priority, Supplier<Area> bounds, double hoverDim,
                    HoverPriority hover, Layer layer) {
        requireGroup(group);
        add(group.plane, new Entry(layer, priority, bounds, hoverDim, group, nextOrder++, hover));
    }

    public Layer addWidget(Group group, double priority, HoverPriority hover, AbstractWidget widget) {
        var layer = new WidgetLayer(Objects.requireNonNull(widget));
        add(group, priority, () -> new Area(widget.getX(), widget.getY(), widget.getWidth(), widget.getHeight()),
                0, hover, layer);
        return layer;
    }

    private void requireGroup(Group group) {
        if (group.owner != this) throw new IllegalArgumentException("Group belongs to another layer stack");
    }

    private void add(Plane plane, Entry entry) {
        var planeLayers = layers.get(plane);
        planeLayers.add(entry);
        planeLayers.sort(BY_PRIORITY);
    }

    public void setPriority(Plane plane, Layer layer, int priority) { setPriority(plane, layer, (double) priority); }

    public void setPriority(Plane plane, Layer layer, double priority) {
        setPriority(plane, null, layer, priority);
    }

    public void setPriority(Group group, Layer layer, double priority) {
        requireGroup(group);
        setPriority(group.plane, group, layer, priority);
    }

    private void setPriority(Plane plane, Group group, Layer layer, double priority) {
        var planeLayers = layers.get(plane);
        for (Entry entry : planeLayers) {
            if (entry.group == group && entry.layer == layer) {
                entry.setPriority(priority);
                planeLayers.sort(BY_PRIORITY);
                return;
            }
        }
    }

    void reorder(Group group, List<Layer> backToFront) {
        requireGroup(group);
        var plane = layers.get(group.plane);
        var entries = new ArrayList<Entry>();
        for (Layer layer : backToFront) {
            Entry match = plane.stream().filter(entry -> entry.group == group && entry.layer == layer)
                    .findFirst().orElseThrow(() -> new IllegalStateException("Child layer is detached"));
            entries.add(match);
        }
        // move entries without recreating focused or animated widgets
        record Slot(double priority, long order) {}
        var slots = entries.stream().sorted(Comparator.comparingDouble((Entry entry) -> entry.priority)
                        .thenComparingLong(entry -> entry.order))
                .map(entry -> new Slot(entry.priority, entry.order)).toList();
        for (int i = 0; i < entries.size(); i++) entries.get(i).checkedPriority(slots.get(i).priority());
        for (int i = 0; i < entries.size(); i++) {
            var entry = entries.get(i);
            var slot = slots.get(i);
            entry.priority = slot.priority();
            entry.order = slot.order();
        }
        plane.sort(BY_PRIORITY);
    }


    public void remove(Plane plane, Layer layer) {
        remove(plane, entry -> entry.layer == layer);
    }

    void remove(Group group, Layer layer) {
        requireGroup(group);
        remove(group.plane, entry -> entry.group == group && entry.layer == layer);
    }

    private void remove(Plane plane, Predicate<Entry> matches) {
        layers.get(plane).removeIf(entry -> {
            if (!matches.test(entry)) return false;
            if (captured == entry) captured = null;
            if (focusedWidget == entry.layer) focusWidget(null);
            return true;
        });
    }

    public Runnable rememberFocus() {
        WidgetLayer previous = focusedWidget;
        return () -> {
            if (previous == null) return;
            for (Plane plane : PLANES) {
                for (Entry entry : layers.get(plane)) {
                    if (entry.layer == previous && entry.visible() && previous.widget.active
                            && (plane == Plane.MODAL || !hasVisibleModal())) {
                        focusWidget(previous);
                        return;
                    }
                }
            }
        };
    }

    public void clear() {
        captured = null;
        focusWidget(null);
        layers.values().forEach(List::clear);
    }

    private static void samplePriorities(List<Entry> entries, long now) {
        boolean changed = false;
        for (Entry entry : entries) {
            if (entry.group != null) {
                double priority = entry.group.motion.value(now);
                changed |= priority != entry.group.currentPriority;
                entry.group.currentPriority = priority;
            }
            if (entry.hoverOffset != null) {
                double offset = entry.hoverOffset.value(now);
                changed |= offset != entry.offset;
                entry.offset = offset;
            }
        }
        if (changed) entries.sort(BY_PRIORITY);
    }

    public void draw(Plane plane, GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        var planeLayers = layers.get(plane);
        long now = System.nanoTime();
        // use one frame timestamp for all priority animations
        samplePriorities(planeLayers, now);
        boolean coveredByModal = plane != Plane.MODAL && hasVisibleModal();
        if (coveredByModal) {
            mouseX = -1;
            mouseY = -1;
        }
        final int pointerX = mouseX, pointerY = mouseY;
        Entry hovered = null;
        for (int layer = planeLayers.size() - 1; layer >= 0; layer--) {
            Entry entry = planeLayers.get(layer);
            var area = entry.visibleBounds();
            if (entry.layer.visible() && area != null && area.contains(mouseX, mouseY)) {
                hovered = entry;
                break;
            }
        }
        for (Entry entry : planeLayers) {
            if (entry.hoverOffset != null) {
                double target = hovered == null || hovered.group != entry.group || !entry.layer.visible() ? 0
                        : hovered == entry ? entry.hover.lift() : -entry.hover.lower();
                entry.hoverOffset.target(target, now);
            }
            if (!entry.layer.visible()) continue;
            Area area = entry.visibleBounds();
            if (area == null) {
                drawLayer(graphics, () -> entry.layer.draw(graphics, pointerX, pointerY, delta));
                continue;
            }
            if (area.width() == 0 || area.height() == 0) continue;
            if (entry.dim != null) entry.dim.target(hovered != null && entry != hovered ? entry.hoverDim : 0, now);
            boolean ownPointer = hovered == entry;
            drawTile(graphics, area, () -> {
                entry.layer.draw(graphics, ownPointer ? pointerX : -1, ownPointer ? pointerY : -1, delta);
                if (entry.dim != null) dim(graphics, area, entry.dim.value(now));
            });
        }
    }

    public static void dim(GuiGraphics graphics, Area area, double opacity) {
        int alpha = (int) Math.round(255 * DiyMath.clamp(opacity, 0, 1));
        if (alpha > 0) graphics.fill(area.x(), area.y(), area.right(), area.bottom(), alpha << 24);
    }

    public static void drawLayer(GuiGraphics graphics, Runnable draw) {
        graphics.flush();
        // legacy gui items write depth even when their layer is covered by a later panel
        com.mojang.blaze3d.systems.RenderSystem.clear(org.lwjgl.opengl.GL11.GL_DEPTH_BUFFER_BIT,
                net.minecraft.client.Minecraft.ON_OSX);
        var pose = graphics.pose();
        pose.pushPose();
        // Batched labels and vanilla item models must also sort behind the modal.
        pose.translate(0, 0, 200);
        try {
            draw.run();
        } finally {
            try { graphics.flush(); }
            finally { pose.popPose(); }
        }
    }

    public static void drawTile(GuiGraphics graphics, Area area, Runnable draw) {
        clip(graphics, area, () -> drawLayer(graphics, draw));
    }

    // keep the content in its final layout and move only the clip edges
    public static Area revealFrom(Area bounds, Area origin, double progress) {
        double fraction = Double.isNaN(progress) ? 0 : DiyMath.clamp(progress, 0, 1);
        if (fraction == 1) return bounds;
        int left = revealEdge(origin.x(), bounds.x(), bounds.x(), bounds.right(), fraction);
        int top = revealEdge(origin.y(), bounds.y(), bounds.y(), bounds.bottom(), fraction);
        int right = revealEdge(origin.right(), bounds.right(), bounds.x(), bounds.right(), fraction);
        int bottom = revealEdge(origin.bottom(), bounds.bottom(), bounds.y(), bounds.bottom(), fraction);
        return new Area(left, top, right - left, bottom - top);
    }

    private static int revealEdge(int start, int end, int low, int high, double fraction) {
        int clipped = DiyMath.clamp(start, low, high);
        return (int) Math.round(clipped + (end - (double) clipped) * fraction);
    }

    public static Area verticalReveal(Area bounds, boolean upwards, double progress) {
        double fraction = DiyMath.clamp(progress, 0, 1);
        int shown = (int) Math.floor(bounds.height() * fraction);
        return new Area(bounds.x(), upwards ? bounds.bottom() - shown : bounds.y(), bounds.width(), shown);
    }

    public static void clip(GuiGraphics graphics, Area area, Runnable draw) {
        if (area.width() == 0 || area.height() == 0) return;
        graphics.flush();
        graphics.enableScissor(area.x(), area.y(), area.right(), area.bottom());
        try {
            draw.run();
        } finally {
            graphics.flush();
            graphics.disableScissor();
        }
    }

    public boolean click(MouseButtonEvent event, boolean doubleClick) {
        captured = null;
        boolean handled = dispatch(entry -> {
            var area = entry.visibleBounds();
            if (area != null && !area.contains(event.x(), event.y())) return false;
            if (entry.layer.click(event, doubleClick)) {
                if (registered(entry)) {
                    if (area != null) captured = entry;
                    focusWidget(entry.layer instanceof WidgetLayer widget ? widget : null);
                }
                return true;
            }
            if (area != null) {
                focusWidget(null);
                return true;
            }
            return false;
        });
        if (!handled) focusWidget(null);
        return handled;
    }

    private void focusWidget(WidgetLayer next) {
        if (focusedWidget == next) return;
        if (focusedWidget != null) focusedWidget.widget.setFocused(false);
        focusedWidget = next;
        if (next != null) next.widget.setFocused(true);
    }

    private boolean registered(Entry entry) {
        for (var plane : layers.values()) if (plane.contains(entry)) return true;
        return false;
    }

    private boolean hasVisibleModal() {
        for (Entry entry : layers.get(Plane.MODAL)) if (entry.visible()) return true;
        return false;
    }

    private Entry visibleCapture() {
        if (captured != null && (!captured.visible()
                || (hasVisibleModal() && !layers.get(Plane.MODAL).contains(captured)))) captured = null;
        return captured;
    }

    public boolean release(MouseButtonEvent event) {
        Entry current = visibleCapture();
        captured = null;
        if (current != null) {
            current.layer.release(event);
            return true;
        }
        return dispatch(entry -> entry.layer.release(event));
    }

    public boolean drag(MouseButtonEvent event, double dx, double dy) {
        Entry current = visibleCapture();
        if (current != null) {
            current.layer.drag(event, dx, dy);
            return true;
        }
        return dispatch(entry -> entry.layer.drag(event, dx, dy));
    }

    public boolean scroll(double x, double y, double amount) {
        return dispatch(entry -> {
            var area = entry.visibleBounds();
            if (area == null) return entry.layer.scroll(x, y, amount);
            if (!area.contains(x, y)) return false;
            entry.layer.scroll(x, y, amount);
            return true;
        });
    }

    public boolean key(KeyEvent event) { return dispatch(entry -> entry.layer.key(event)); }

    private record WidgetLayer(AbstractWidget widget) implements Layer {
        @Override public void draw(GuiGraphics g, int x, int y, float delta) {
            widget.render(g, x, y, delta);
        }
        @Override public boolean visible() { return widget.visible; }
        @Override public boolean click(MouseButtonEvent event, boolean doubleClick) { return widget.mouseClicked(event.x(), event.y(), event.button()); }
        @Override public boolean release(MouseButtonEvent event) { return widget.mouseReleased(event.x(), event.y(), event.button()); }
        @Override public boolean drag(MouseButtonEvent event, double dx, double dy) { return widget.mouseDragged(event.x(), event.y(), event.button(), dx, dy); }
        @Override public boolean scroll(double x, double y, double amount) { return widget.mouseScrolled(x, y, 0, amount); }
        @Override public boolean key(KeyEvent event) { return widget.isFocused() && widget.keyPressed(event.key(), event.scanCode(), event.modifiers()); }
    }

    private boolean dispatch(Predicate<Entry> input) {
        for (int i = PLANES.length - 1; i >= 0; i--) {
            Plane plane = PLANES[i];
            var planeLayers = layers.get(plane);
            for (int layer = planeLayers.size() - 1; layer >= 0; layer--) {
                Entry entry = planeLayers.get(layer);
                // modal layers consume input even when they do not handle it
                if (entry.visible() && (input.test(entry) || plane == Plane.MODAL)) return true;
            }
        }
        return false;
    }
}
