package dev.diylib.ascii;

import dev.diylib.core.error.Guard;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class AsciiCanvas {
    private int width;
    private int height;
    private AsciiCell[] cells;
    private int defaultForeground = 0xFFFFFFFF;
    private int defaultBackground = 0x00000000;

    public AsciiCanvas(int width, int height) {
        this.width = Guard.positive(width, "width");
        this.height = Guard.positive(height, "height");
        this.cells = new AsciiCell[this.width * this.height];
        clear();
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }

    public AsciiCanvas defaults(int foreground, int background) {
        this.defaultForeground = foreground;
        this.defaultBackground = background;
        return this;
    }

    public AsciiCanvas clear() {
        Arrays.fill(cells, new AsciiCell(' ', defaultForeground, defaultBackground));
        return this;
    }

    public AsciiCanvas fill(char character) {
        Arrays.fill(cells, new AsciiCell(character, defaultForeground, defaultBackground));
        return this;
    }

    public boolean inside(int x, int y) {
        return x >= 0 && y >= 0 && x < width && y < height;
    }

    public AsciiCell cell(int x, int y) {
        if (!inside(x, y)) {
            return AsciiCell.EMPTY;
        }
        return cells[y * width + x];
    }

    public AsciiCanvas set(int x, int y, char character) {
        return set(x, y, character, defaultForeground, defaultBackground);
    }

    public AsciiCanvas set(int x, int y, AsciiCell cell) {
        if (inside(x, y)) {
            cells[y * width + x] = cell;
        }
        return this;
    }

    public AsciiCanvas set(int x, int y, char character, int foreground, int background) {
        if (inside(x, y)) {
            cells[y * width + x] = new AsciiCell(character, foreground, background);
        }
        return this;
    }

    public AsciiCanvas text(int x, int y, String text) {
        return text(x, y, text, defaultForeground, defaultBackground);
    }

    public AsciiCanvas text(int x, int y, String text, int foreground, int background) {
        Guard.notNull(text, "text");
        int cursorX = x;
        int cursorY = y;
        for (int i = 0; i < text.length(); i++) {
            char character = text.charAt(i);
            if (character == '\n') {
                cursorX = x;
                cursorY++;
            } else if (character == '\r') {
                cursorX = x;
            } else {
                set(cursorX++, cursorY, character, foreground, background);
            }
        }
        return this;
    }

    public AsciiCanvas hline(int x, int y, int length, char character) {
        for (int i = 0; i < length; i++) {
            set(x + i, y, character);
        }
        return this;
    }

    public AsciiCanvas vline(int x, int y, int length, char character) {
        for (int i = 0; i < length; i++) {
            set(x, y + i, character);
        }
        return this;
    }

    public AsciiCanvas line(int x0, int y0, int x1, int y1, char character) {
        int dx = Math.abs(x1 - x0);
        int sx = x0 < x1 ? 1 : -1;
        int dy = -Math.abs(y1 - y0);
        int sy = y0 < y1 ? 1 : -1;
        int error = dx + dy;
        while (true) {
            set(x0, y0, character);
            if (x0 == x1 && y0 == y1) {
                break;
            }
            int doubled = 2 * error;
            if (doubled >= dy) {
                error += dy;
                x0 += sx;
            }
            if (doubled <= dx) {
                error += dx;
                y0 += sy;
            }
        }
        return this;
    }

    public AsciiCanvas box(int x, int y, int boxWidth, int boxHeight, AsciiBoxStyle style) {
        Guard.notNull(style, "style");
        if (boxWidth <= 0 || boxHeight <= 0) {
            return this;
        }
        if (boxWidth == 1 && boxHeight == 1) {
            set(x, y, style.cross);
            return this;
        }
        for (int i = 1; i < boxWidth - 1; i++) {
            set(x + i, y, style.horizontal);
            set(x + i, y + boxHeight - 1, style.horizontal);
        }
        for (int i = 1; i < boxHeight - 1; i++) {
            set(x, y + i, style.vertical);
            set(x + boxWidth - 1, y + i, style.vertical);
        }
        set(x, y, style.topLeft);
        set(x + boxWidth - 1, y, style.topRight);
        set(x, y + boxHeight - 1, style.bottomLeft);
        set(x + boxWidth - 1, y + boxHeight - 1, style.bottomRight);
        return this;
    }

    public AsciiCanvas blit(AsciiCanvas source, int x, int y) {
        Guard.notNull(source, "source");
        for (int sourceY = 0; sourceY < source.height; sourceY++) {
            for (int sourceX = 0; sourceX < source.width; sourceX++) {
                set(x + sourceX, y + sourceY, source.cell(sourceX, sourceY));
            }
        }
        return this;
    }

    public AsciiCanvas resize(int newWidth, int newHeight) {
        Guard.positive(newWidth, "newWidth");
        Guard.positive(newHeight, "newHeight");
        AsciiCell[] resized = new AsciiCell[newWidth * newHeight];
        Arrays.fill(resized, new AsciiCell(' ', defaultForeground, defaultBackground));
        int copyWidth = Math.min(width, newWidth);
        int copyHeight = Math.min(height, newHeight);
        for (int y = 0; y < copyHeight; y++) {
            System.arraycopy(cells, y * width, resized, y * newWidth, copyWidth);
        }
        width = newWidth;
        height = newHeight;
        cells = resized;
        return this;
    }

    public List<String> lines() {
        List<String> lines = new ArrayList<>(height);
        for (int y = 0; y < height; y++) {
            StringBuilder line = new StringBuilder(width);
            for (int x = 0; x < width; x++) {
                line.append(cell(x, y).character());
            }
            lines.add(line.toString());
        }
        return lines;
    }

    @Override
    public String toString() {
        return String.join(System.lineSeparator(), lines());
    }
}
