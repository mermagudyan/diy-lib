package dev.diylib.client.ui;

import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class DiyChevron {
    private DiyChevron() {}

    public static void vertical(GuiGraphicsExtractor graphics, int x, int y, double direction,
                                double opening, int barDirection, int color) {
        draw(graphics, x, y, direction, opening, barDirection, 0, color);
    }

    public static void horizontal(GuiGraphicsExtractor graphics, int x, int y, double direction,
                                  double opening, int color) {
        double straightAt = .4;
        double bend = direction * ease(1 - opening / straightAt);
        double separation = ease((opening - straightAt) / (1 - straightAt));
        draw(graphics, x, y, bend, separation, direction, (float) (-Math.PI / 2), color);
    }

    private static double ease(double progress) {
        double t = Math.clamp(progress, 0, 1);
        return t * t * (3 - 2 * t);
    }

    private static void draw(GuiGraphicsExtractor graphics, int x, int y, double bend,
                             double opening, double barDirection, float rotation, int color) {
        float center = (float) (1.5 + .5 * opening);
        double chevronLength = 3 * Math.hypot(1, bend);
        float length = (float) (chevronLength + (4.5 - chevronLength) * opening + .4);
        float angle = (float) (Math.atan(bend) * (1 - opening) + barDirection * Math.PI / 2 * opening);
        var pose = graphics.pose();
        pose.pushMatrix().translate(x + .5f, y + .5f).rotate(rotation);
        try {
            stroke(graphics, -center, angle, length, color);
            stroke(graphics, center, -angle, length, color);
        } finally {
            pose.popMatrix();
        }
    }

    private static void stroke(GuiGraphicsExtractor graphics, float x, float angle, float length, int color) {
        var pose = graphics.pose();
        pose.pushMatrix().translate(x, 0).rotate(angle).scale(length / 2, 1).translate(0, -.5f);
        try {
            graphics.fill(-1, 0, 1, 1, color);
        } finally {
            pose.popMatrix();
        }
    }
}
