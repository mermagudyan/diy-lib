package dev.diylib.theme;

public record DiyVersionAccent(int first, int last) {
    private static final DiyVersionAccent DEEP_FREEZE = new DiyVersionAccent(0xFF92C9F5, 0xFF5364B8);

    public static DiyVersionAccent forMinecraft(String version) {
        return version.equals("26.4") || version.startsWith("26.4.") || version.startsWith("26.4-")
                ? DEEP_FREEZE : null;
    }
}
