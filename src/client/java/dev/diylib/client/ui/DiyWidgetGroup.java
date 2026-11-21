package dev.diylib.client.ui;

import net.minecraft.client.gui.components.AbstractWidget;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;

public final class DiyWidgetGroup implements AutoCloseable {
    private record Child(DiyUiLayers.Layer layer, Runnable detach) {}

    private final DiyUiLayers layers;
    private final DiyUiLayers.Group group;
    private final Map<String, Child> children = new LinkedHashMap<>();
    private boolean closed;

    public DiyWidgetGroup(DiyUiLayers layers, DiyUiLayers.Group group) {
        this.layers = Objects.requireNonNull(layers);
        this.group = Objects.requireNonNull(group);
    }

    public <W extends AbstractWidget> W addWidget(String id, double priority, DiyUiLayers.HoverPriority hover, W widget) {
        requireFree(id);
        children.put(id, new Child(layers.addWidget(group, priority, hover, widget), () -> {}));
        return widget;
    }

    public void attach(String id, double priority, Supplier<DiyUiLayers.Area> bounds, DiyUiLayers.Layer layer,
                       Runnable detach) {
        requireFree(id);
        Objects.requireNonNull(detach);
        Objects.requireNonNull(bounds);
        if (children.values().stream().anyMatch(child -> child.layer() == layer)) {
            throw new IllegalArgumentException("Layer is already attached to this group");
        }
        layers.add(group, priority, bounds, 0, null, layer);
        children.put(id, new Child(layer, detach));
    }

    public void rename(String id, String nextId) {
        var child = children.get(id);
        if (child == null) throw new IllegalArgumentException("Unknown child: " + id);
        if (id.equals(nextId)) return;
        requireFree(nextId);
        children.remove(id);
        children.put(nextId, child);
    }

    public void reorder(List<String> backToFront) {
        requireOpen();
        var order = List.copyOf(backToFront);
        if (order.size() != children.size() || !children.keySet().equals(new HashSet<>(order))) {
            throw new IllegalArgumentException("Order must list each child exactly once");
        }
        layers.reorder(group, order.stream().map(id -> children.get(id).layer()).toList());
    }

    public boolean remove(String id) {
        var child = children.remove(id);
        if (child == null) return false;
        layers.remove(group, child.layer());
        child.detach().run();
        return true;
    }

    @Override
    public void close() {
        if (closed) return;
        closed = true;
        // keep detaching children if one cleanup callback fails
        RuntimeException failure = null;
        for (String id : List.copyOf(children.keySet())) {
            try {
                remove(id);
            } catch (RuntimeException error) {
                if (failure == null) failure = error;
                else if (failure != error) failure.addSuppressed(error);
            }
        }
        if (failure != null) throw failure;
    }

    private void requireFree(String id) {
        requireOpen();
        if (id == null || id.isBlank() || children.containsKey(id)) {
            throw new IllegalArgumentException("Invalid or duplicate child ID: " + id);
        }
    }

    private void requireOpen() {
        if (closed) throw new IllegalStateException("Widget group is closed");
    }
}
