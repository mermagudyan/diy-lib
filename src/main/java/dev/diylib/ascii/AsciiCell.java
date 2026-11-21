package dev.diylib.ascii;

public record AsciiCell(char character, int foreground, int background) {
    public static final AsciiCell EMPTY = new AsciiCell(' ', 0xFFFFFFFF, 0x00000000);

    public AsciiCell withCharacter(char character) {
        return new AsciiCell(character, foreground, background);
    }

    public String text() {
        return String.valueOf(character);
    }
}
