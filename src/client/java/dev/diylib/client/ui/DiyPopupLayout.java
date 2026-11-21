package dev.diylib.client.ui;

import dev.diylib.client.ui.DiyUiLayers.Area;

import java.util.List;

public final class DiyPopupLayout {
    private DiyPopupLayout() {}

    public static Area fit(Area anchor, Area viewport, List<Area> obstacles,
                           int rowHeight, int optionCount, int rowLimit) {
        if (rowHeight < 1 || rowLimit < 1 || optionCount < 0) throw new IllegalArgumentException("Invalid popup dimensions");
        Area empty = new Area(anchor.x(), anchor.bottom(), anchor.width(), 0);
        if (anchor.width() == 0 || anchor.x() < viewport.x() || anchor.right() > viewport.right()
                || anchor.y() < viewport.y() || anchor.bottom() > viewport.bottom()) return empty;

        int top = viewport.y(), bottom = viewport.bottom();
        for (Area obstacle : obstacles) {
            if (obstacle.width() == 0 || obstacle.height() == 0
                    || obstacle.right() <= anchor.x() || obstacle.x() >= anchor.right()) continue;
            if (anchor.intersects(obstacle)) return empty;
            if (obstacle.bottom() <= anchor.y()) top = Math.max(top, obstacle.bottom());
            if (obstacle.y() >= anchor.bottom()) bottom = Math.min(bottom, obstacle.y());
        }
        int desired = Math.min(optionCount, rowLimit);
        int above = Math.max(0, anchor.y() - top) / rowHeight;
        int below = Math.max(0, bottom - anchor.bottom()) / rowHeight;
        boolean upward = below < desired && (above >= desired || above > below);
        int shown = Math.min(desired, upward ? above : below) * rowHeight;
        return new Area(anchor.x(), upward ? anchor.y() - shown : anchor.bottom(), anchor.width(), shown);
    }
}
