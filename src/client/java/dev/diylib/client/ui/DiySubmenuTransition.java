package dev.diylib.client.ui;

import dev.diylib.math.DiyMath;

import dev.diylib.animation.RetargetableValue;
import dev.diylib.client.ui.DiyUiLayers.Area;

/** Reveals a submenu from the edge and row where it joins its parent. */
public final class DiySubmenuTransition {
    private static final long DURATION_NANOS = 205_000_000L;
    private static final double EXTENSION_PHASE = .55;
    private final RetargetableValue fraction = new RetargetableValue(0, DURATION_NANOS);

    public void open(boolean open, long now) {
        fraction.target(open ? 1 : 0, now);
    }

    public double progress(long now) {
        return fraction.value(now);
    }

    public Area mask(Area bounds, int direction, int anchorY, int rowHeight, long now) {
        double progress = progress(now);
        if (progress >= 1) return bounds;
        int height = Math.min(rowHeight, bounds.height());
        int y = DiyMath.clamp(anchorY - height / 2, bounds.y(), bounds.bottom() - height);
        if (progress <= EXTENSION_PHASE) {
            double extension = smooth(progress / EXTENSION_PHASE);
            int width = (int) Math.round(bounds.width() * extension);
            int x = direction > 0 ? bounds.x() : bounds.right() - width;
            return new Area(x, y, width, height);
        }
        var strip = new Area(bounds.x(), y, bounds.width(), height);
        return DiyUiLayers.revealFrom(bounds, strip, smooth((progress - EXTENSION_PHASE) / (1 - EXTENSION_PHASE)));
    }

    public static final class Chevron {
        private final RetargetableValue direction;
        private final RetargetableValue opening = new RetargetableValue(0, DURATION_NANOS);

        public Chevron(int initialDirection) {
            direction = new RetargetableValue(initialDirection, DURATION_NANOS);
        }

        public void update(int nextDirection, boolean expanded, long now) {
            direction.target(nextDirection, now);
            opening.target(expanded ? 1 : 0, now);
        }

        public double direction(long now) {
            return direction.value(now);
        }

        public double opening(long now) {
            return opening.value(now);
        }
    }

    private static double smooth(double fraction) {
        return fraction * fraction * (3 - 2 * fraction);
    }
}
