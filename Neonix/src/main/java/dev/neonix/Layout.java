package dev.neonix;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;

/** Positions of movable HUD elements. */
public final class Layout {
    public static final class Box {
        public int x, y, w, h, baseX, baseY;
    }

    /** Elements drawn in the last frame. */
    public static final Map<String, Box> BOXES = new LinkedHashMap<>();
    private static final Map<String, int[]> OFFSETS = new LinkedHashMap<>();

    private Layout() {}

    public static boolean editing() {
        return Minecraft.getInstance().screen instanceof HudEditScreen;
    }

    public static void begin(GuiGraphics g, String id, int x, int y, int w, int h) {
        int[] off = OFFSETS.getOrDefault(id, new int[2]);
        Box box = new Box();
        box.baseX = x;
        box.baseY = y;
        box.w = w;
        box.h = h;
        box.x = Math.max(0, Math.min(g.guiWidth() - w, x + off[0]));
        box.y = Math.max(0, Math.min(g.guiHeight() - h, y + off[1]));
        BOXES.put(id, box);
        g.pose().pushMatrix();
        g.pose().translate(box.x - x, box.y - y);
    }

    public static void end(GuiGraphics g) {
        g.pose().popMatrix();
    }

    public static void move(String id, int dx, int dy) {
        OFFSETS.put(id, new int[]{dx, dy});
    }

    public static void reset(String id) {
        OFFSETS.remove(id);
    }

    public static void resetAll() {
        OFFSETS.clear();
    }

    static void load(Properties props) {
        OFFSETS.clear();
        for (String key : props.stringPropertyNames()) {
            if (!key.startsWith("hud.")) {
                continue;
            }
            String[] parts = props.getProperty(key).split(",");
            try {
                move(key.substring(4), Integer.parseInt(parts[0]), Integer.parseInt(parts[1]));
            } catch (RuntimeException ignored) {
                // broken line: keep the default position
            }
        }
    }

    static void save(Properties props) {
        OFFSETS.forEach((id, off) -> props.setProperty("hud." + id, off[0] + "," + off[1]));
    }
}
