package dev.neonix;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;

import java.util.Properties;

/** Compass that points to the coordinates entered in the menu. */
public final class Gps {
    private static boolean set;
    private static int x, z;
    private static String dim = "";

    private static boolean hasDeath;
    private static int deathX, deathZ;
    private static String deathDim = "";
    private static boolean wasDead;
    private static float shownAngle;

    private Gps() {}

    public static boolean isSet() {
        return set;
    }

    public static String describe() {
        return set ? "Метка: X " + x + "  Z " + z : "Метка не задана";
    }

    private static String currentDim() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level == null ? "" : mc.level.dimension().toString();
    }

    public static void setTarget(int newX, int newZ) {
        x = newX;
        z = newZ;
        dim = currentDim();
        set = true;
        Modules.GPS.enabled = true;
        Modules.save();
    }

    public static boolean useDeath() {
        if (!hasDeath) {
            return false;
        }
        setTarget(deathX, deathZ);
        dim = deathDim;
        Modules.save();
        return true;
    }

    public static void clear() {
        set = false;
        Modules.save();
    }

    public static void tick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null) {
            wasDead = false;
            return;
        }
        boolean dead = p.isDeadOrDying();
        if (dead && !wasDead) {
            hasDeath = true;
            deathX = p.getBlockX();
            deathZ = p.getBlockZ();
            deathDim = currentDim();
        }
        wasDead = dead;
    }

    public static void render(GuiGraphics g, Minecraft mc, Font font, long now) {
        boolean sample = Layout.editing();
        if (!Modules.GPS.enabled || (!set && !sample)) {
            return;
        }
        LocalPlayer p = mc.player;
        double dx = set ? x + 0.5 - p.getX() : 100;
        double dz = set ? z + 0.5 - p.getZ() : 100;
        double distance = Math.sqrt(dx * dx + dz * dz);
        boolean otherWorld = set && !dim.equals(currentDim());

        float bearing = (float) Math.toDegrees(Math.atan2(-dx, dz));
        float relative = ((bearing - p.getYRot()) % 360f + 540f) % 360f - 180f;
        float turn = ((relative - shownAngle) % 360f + 540f) % 360f - 180f;
        shownAngle += turn * 0.25f;

        int w = 92;
        int h = 66;
        int left = g.guiWidth() / 2 - w / 2;
        int top = 24;
        Layout.begin(g, "gps", left, top, w, h);
        Ui.card(g, left, top, w, h, now);
        int cx = left + w / 2;
        int cy = top + 22;
        Ui.round(g, cx - 17, cy - 17, 35, 35, 17, 0xFF151A2B);

        int color = distance < 5 ? 0xFF4ADE80 : Ui.accent(now / 600.0);
        g.pose().pushMatrix();
        g.pose().translate(cx + 0.5f, cy + 0.5f);
        g.pose().rotate((float) Math.toRadians(shownAngle));
        for (int i = 0; i < 17; i++) {
            int half = i / 2;
            if (i < 12) {
                g.fill(-half, -13 + i, half + 1, -12 + i, color);
            } else {
                // notch at the tail of the arrow
                int gap = i - 11;
                g.fill(-half, -13 + i, -gap, -12 + i, color);
                g.fill(gap + 1, -13 + i, half + 1, -12 + i, color);
            }
        }
        g.pose().popMatrix();

        String meters = distance < 5 ? "Ты на месте" : (int) distance + " м";
        g.drawCenteredString(font, meters, cx, top + 42, 0xFFFFFFFF);
        String line = otherWorld ? "другое измерение" : (set ? x + " / " + z : "X / Z");
        g.drawCenteredString(font, line, cx, top + 53, otherWorld ? 0xFFFACC15 : 0xFF8A93B0);
        Layout.end(g);
    }

    static void load(Properties props) {
        try {
            set = Boolean.parseBoolean(props.getProperty("gps.set", "false"));
            x = Integer.parseInt(props.getProperty("gps.x", "0"));
            z = Integer.parseInt(props.getProperty("gps.z", "0"));
            dim = props.getProperty("gps.dim", "");
        } catch (NumberFormatException ignored) {
            set = false;
        }
    }

    static void save(Properties props) {
        props.setProperty("gps.set", String.valueOf(set));
        props.setProperty("gps.x", String.valueOf(x));
        props.setProperty("gps.z", String.valueOf(z));
        props.setProperty("gps.dim", dim);
    }
}
