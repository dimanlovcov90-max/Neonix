package dev.neonix;

import net.minecraft.client.gui.GuiGraphics;

/** Small drawing helpers: rounded rectangles, glow, gradients, colors. */
public final class Ui {
    private Ui() {}

    public static int withAlpha(int argb, int alpha) {
        int a = Math.max(0, Math.min(255, alpha));
        return (a << 24) | (argb & 0x00FFFFFF);
    }

    public static int lerp(int c1, int c2, float t) {
        float k = Math.max(0f, Math.min(1f, t));
        int a = (int) (((c1 >>> 24) & 255) * (1 - k) + ((c2 >>> 24) & 255) * k);
        int r = (int) (((c1 >> 16) & 255) * (1 - k) + ((c2 >> 16) & 255) * k);
        int g = (int) (((c1 >> 8) & 255) * (1 - k) + ((c2 >> 8) & 255) * k);
        int b = (int) ((c1 & 255) * (1 - k) + (c2 & 255) * k);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    /** Color that slowly moves between the two colors of the current theme. */
    public static int accent(double phase) {
        Theme t = Theme.current();
        return lerp(t.a, t.b, (float) (0.5 + 0.5 * Math.sin(phase)));
    }

    public static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    /** Rectangle with cut corners (looks rounded). */
    public static void rect(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x + 1, y, x + w - 1, y + h, color);
        g.fill(x, y + 1, x + w, y + h - 1, color);
    }

    /** Filled rounded panel with a 1px border. */
    public static void panel(GuiGraphics g, int x, int y, int w, int h, int fill, int border) {
        rect(g, x - 1, y - 1, w + 2, h + 2, border);
        rect(g, x, y, w, h, fill);
    }

    /** Soft glow around a rectangle. */
    public static void glow(GuiGraphics g, int x, int y, int w, int h, int color) {
        int[] alphas = {6, 12, 20, 28};
        for (int i = 4; i >= 1; i--) {
            rect(g, x - i - 1, y - i - 1, w + 2 * i + 2, h + 2 * i + 2, withAlpha(color, alphas[4 - i]));
        }
    }

    /** Smoothly rounded rectangle. */
    public static void round(GuiGraphics g, int x, int y, int w, int h, int r, int color) {
        r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
        for (int i = 0; i < r; i++) {
            double d = r - i - 0.5;
            int inset = (int) Math.round(r - Math.sqrt(r * r - d * d));
            g.fill(x + inset, y + i, x + w - inset, y + i + 1, color);
            g.fill(x + inset, y + h - 1 - i, x + w - inset, y + h - i, color);
        }
        g.fill(x, y + r, x + w, y + h - r, color);
    }

    /** HUD card: soft shadow, dark body and a thin colored line on top. */
    public static void card(GuiGraphics g, int x, int y, int w, int h, long now) {
        round(g, x - 2, y - 1, w + 4, h + 4, 7, 0x22000000);
        round(g, x - 1, y, w + 2, h + 2, 6, 0x33000000);
        round(g, x, y, w, h, 5, 0xC80C0F1A);
        int line = Math.max(0, w - 10);
        for (int i = 0; i < line; i++) {
            g.fill(x + 5 + i, y, x + 6 + i, y + 1, accent(now / 700.0 + i * 0.04));
        }
    }

    public static void hGradient(GuiGraphics g, int x, int y, int w, int h, int c1, int c2) {
        for (int i = 0; i < w; i++) {
            g.fill(x + i, y, x + i + 1, y + h, lerp(c1, c2, i / (float) Math.max(1, w - 1)));
        }
    }
}
