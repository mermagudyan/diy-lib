package dev.diylib.client.ui;

import dev.diylib.client.ui.DiyUiLayers.Area;

import java.util.List;

public final class DiyTileLayout {
    public record Tile(Area area, int priority) {}

    private DiyTileLayout() {}

    public static boolean canPlace(Area area, int priority, List<Tile> peers) {
        return peers.stream().noneMatch(peer -> peer.priority() == priority && area.intersects(peer.area()));
    }

    public static Area move(Area current, int x, int y, Area workspace, int priority, List<Tile> peers) {
        int targetX = Math.clamp(x, workspace.x(), Math.max(workspace.x(), workspace.right() - current.width()));
        int targetY = Math.clamp(y, workspace.y(), Math.max(workspace.y(), workspace.bottom() - current.height()));
        return sweep(sweep(current, targetX, true, priority, peers), targetY, false, priority, peers);
    }

    public static Area resize(Area current, int width, int height, Area workspace, int priority, List<Tile> peers) {
        int w = Math.clamp(width, 1, Math.max(1, workspace.right() - current.x()));
        int h = Math.clamp(height, 1, Math.max(1, workspace.bottom() - current.y()));
        for (Tile peer : peers) {
            Area area = peer.area();
            if (peer.priority() != priority) continue;
            if (current.bottom() > area.y() && current.y() < area.bottom() && area.x() >= current.right())
                w = Math.min(w, area.x() - current.x());
        }
        for (Tile peer : peers) {
            Area area = peer.area();
            if (peer.priority() != priority) continue;
            if (current.x() + w > area.x() && current.x() < area.right() && area.y() >= current.bottom())
                h = Math.min(h, area.y() - current.y());
        }
        return new Area(current.x(), current.y(), w, h);
    }

    private static Area sweep(Area card, int target, boolean horizontal, int priority, List<Tile> peers) {
        int start = horizontal ? card.x() : card.y();
        int size = horizontal ? card.width() : card.height();
        int crossStart = horizontal ? card.y() : card.x();
        int crossEnd = horizontal ? card.bottom() : card.right();
        for (Tile peer : peers) {
            if (peer.priority() != priority) continue;
            Area area = peer.area();
            int peerCrossStart = horizontal ? area.y() : area.x();
            int peerCrossEnd = horizontal ? area.bottom() : area.right();
            if (crossStart >= peerCrossEnd || crossEnd <= peerCrossStart) continue;
            int peerStart = horizontal ? area.x() : area.y();
            int peerEnd = horizontal ? area.right() : area.bottom();
            if (target > start && start + size <= peerStart) target = Math.min(target, peerStart - size);
            if (target < start && start >= peerEnd) target = Math.max(target, peerEnd);
        }
        return horizontal ? card.at(target, card.y()) : card.at(card.x(), target);
    }
}
