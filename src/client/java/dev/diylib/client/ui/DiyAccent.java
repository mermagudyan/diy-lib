package dev.diylib.client.ui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import dev.diylib.theme.DiyColorMath;
import dev.diylib.theme.DiyVersionAccent;
import net.minecraft.SharedConstants;
import net.minecraft.network.chat.Component;
import java.util.*;

public final class DiyAccent {
    private record LabelFrame(String text, int first, int last, long millis) {}

    private static final Map<LabelFrame,Component> LABELS=new LinkedHashMap<>(32,0.75f,true){
        @Override protected boolean removeEldestEntry(Map.Entry<LabelFrame,Component> entry){return size()>128;}
    };
    public static int mix(int first, int last, float progress) {
        return DiyColorMath.mix(first, last, progress);
    }

    public static Component text(String value,int first,int last){
        return animated(value, first, last);
    }
    public static Component conflictText(String value){return animated(value,0xFFF39A95,0xFFDA757D);}
    private static synchronized Component animated(String value,int a,int b){
        long millis = DiyColorMath.textSampleTime(java.util.concurrent.TimeUnit.NANOSECONDS.toMillis(System.nanoTime()));
        var key = new LabelFrame(value, a, b, millis);
        return LABELS.computeIfAbsent(key,k->{
            var result=Component.empty();
            int[] points=value.codePoints().toArray();
            for(int i=0;i<points.length;i++){
                float position = points.length <= 1 ? 0 : i / (float)(points.length - 1);
                float wave = DiyColorMath.wave(millis, position);
                float blend = DiyColorMath.borderBlend(millis, position / 2.0);
                int color = mix(tone(a, (wave - .5f) * .48f),
                        tone(b, (wave - .5f) * .48f), blend) & 0xFFFFFF;
                result.append(Component.literal(new String(Character.toChars(points[i]))).withStyle(style->style.withColor(color)));
            }
            return result;
        });
    }
    public static float sheen(long now, int x, int y, long seed) {
        double t = (now / 1_000_000L) / 1000d;
        double offset = (seed ^ seed >>> 32) % 4096 / 360d;
        double a = .5 + .5 * Math.cos(x * .114 + y * .168 - t * 1.65 + offset);
        double b = .5 + .5 * Math.cos(x * -.075 + y * .091 - t * 1.07 + offset * .83);
        return (float)(.78 * a * a * a * a + .22 * b * b * a);
    }

    public static void frame(GuiGraphicsExtractor g, int x, int y, int width, int height, int thickness,
                      int first, int second, long now, long seed, float strength) {
        if (thickness < 1 || width < 2 * thickness || height < 2 * thickness) return;
        int right = x + width, bottom = y + height;
        double perimeter = 2.0 * (width + height - 2);
        for (int dx = 0; dx < width; dx++) {
            g.fill(x + dx, y, x + dx + 1, y + thickness,
                    frameColor(first, second, dx / perimeter, dx, 0, now, seed, strength));
            g.fill(x + dx, bottom - thickness, x + dx + 1, bottom,
                    frameColor(first, second, (2.0 * (width - 1) + height - 1 - dx) / perimeter,
                            dx, height - 1, now, seed, strength));
        }
        for (int dy = thickness; dy < height - thickness; dy++) {
            g.fill(x, y + dy, x + thickness, y + dy + 1,
                    frameColor(first, second, (perimeter - dy) / perimeter, 0, dy, now, seed, strength));
            g.fill(right - thickness, y + dy, right, y + dy + 1,
                    frameColor(first, second, (width - 1.0 + dy) / perimeter, width - 1, dy, now, seed, strength));
        }
    }

    private static int frameColor(int first, int second, double position, int x, int y,
                                  long now, long seed, float strength) {
        long millis = now / 1_000_000L;
        float blend = DiyColorMath.borderBlend(millis, position);
        float light = (sheen(now, x, y, seed) * .42f - .11f) * strength;
        return mix(tone(first, light), tone(second, light), blend);
    }
    public static Component gradient(String text, int first, int last) {
        int[] points = text.codePoints().toArray();
        var result = Component.empty();
        for (int i = 0; i < points.length; i++) {
            int color = mix(first, last, i / (float) Math.max(1, points.length - 1)) & 0xFFFFFF;
            result.append(Component.literal(Character.toString(points[i])).withStyle(style -> style.withColor(color)));
        }
        return result;
    }

    public static Component heading(String text) {
        var palette = DiyVersionAccent.forMinecraft(SharedConstants.getCurrentVersion().id());
        if (palette != null) return animated(text, palette.first(), palette.last());
        int gold = 0xFFE8BE68;
        return animated(text, tone(gold, -.18f), tone(gold, .26f));
    }

    public static Component monochrome(String text, int color) {
        return gradient(text, tone(color, -.18f), tone(color, .26f));
    }

    public static int tone(int color, float lightness) {
        return DiyColorMath.tone(color, lightness);
    }

    private DiyAccent() {}
}
