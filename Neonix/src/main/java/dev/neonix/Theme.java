package dev.neonix;

public enum Theme {
    CYAN("Cyber Cyan", 0xFF06B6D4, 0xFF67E8F9),
    AMETHYST("Royal Amethyst", 0xFF9333EA, 0xFFD8B4FE),
    CRIMSON("Crimson Rose", 0xFFE11D48, 0xFFFDA4AF),
    EMERALD("Emerald Matrix", 0xFF10B981, 0xFF6EE7B7),
    WAVE("Neon Wave", 0xFF00E5FF, 0xFFFF2BB5);

    public final String title;
    /** Main color. */
    public final int a;
    /** Glow color. */
    public final int b;

    private static int index = 0;

    Theme(String title, int a, int b) {
        this.title = title;
        this.a = a;
        this.b = b;
    }

    public static Theme current() {
        return values()[index];
    }

    public static int index() {
        return index;
    }

    public static void set(int i) {
        Theme[] all = values();
        index = Math.floorMod(i, all.length);
    }
}
