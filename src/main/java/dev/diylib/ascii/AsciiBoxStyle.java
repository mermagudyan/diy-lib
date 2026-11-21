package dev.diylib.ascii;

public enum AsciiBoxStyle {
    LIGHT('─', '│', '┌', '┐', '└', '┘', '├', '┤', '┬', '┴', '┼'),
    DOUBLE('═', '║', '╔', '╗', '╚', '╝', '╠', '╣', '╦', '╩', '╬'),
    ROUNDED('─', '│', '╭', '╮', '╰', '╯', '├', '┤', '┬', '┴', '┼');

    public final char horizontal;
    public final char vertical;
    public final char topLeft;
    public final char topRight;
    public final char bottomLeft;
    public final char bottomRight;
    public final char leftTee;
    public final char rightTee;
    public final char topTee;
    public final char bottomTee;
    public final char cross;

    AsciiBoxStyle(char horizontal, char vertical, char topLeft, char topRight,
                  char bottomLeft, char bottomRight, char leftTee, char rightTee,
                  char topTee, char bottomTee, char cross) {
        this.horizontal = horizontal;
        this.vertical = vertical;
        this.topLeft = topLeft;
        this.topRight = topRight;
        this.bottomLeft = bottomLeft;
        this.bottomRight = bottomRight;
        this.leftTee = leftTee;
        this.rightTee = rightTee;
        this.topTee = topTee;
        this.bottomTee = bottomTee;
        this.cross = cross;
    }
}
