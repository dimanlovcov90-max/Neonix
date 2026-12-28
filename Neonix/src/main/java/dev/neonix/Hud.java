package dev.neonix;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

public final class Hud {
    private static final int BG = 0xB0101420;
    private static final int PANEL = 0xC00B0E18;
    private static final int GRAY = 0xFF8A93B0;
    private static final int WHITE = 0xFFFFFFFF;

    private static boolean prevAttack;
    private static boolean prevUse;
    private static final ArrayDeque<Long> attackClicks = new ArrayDeque<>();
    private static final ArrayDeque<Long> useClicks = new ArrayDeque<>();

    private Hud() {}

    // ---------- main entry ----------

    public static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) {
            return;
        }
        Effects.frame(mc);

        Font font = mc.font;
        long now = System.currentTimeMillis();
        pollClicks(mc, now);

        int sw = g.guiWidth();
        int sh = g.guiHeight();
        Layout.BOXES.clear();

        if (Modules.VIGNETTE.enabled) vignette(g, mc, sw, sh, now);

        if (Modules.WATERMARK.enabled) watermark(g, font, now);
        int y = Modules.WATERMARK.enabled ? 28 : 6;
        if (Modules.INFO.enabled) y = info(g, font, mc, y, now) + 6;
        if (Modules.POTIONS.enabled) potions(g, font, mc, y, now);
        if (Modules.ARRAYLIST.enabled) arrayList(g, font, sw, now);
        if (Modules.KEYSTROKES.enabled) keystrokes(g, font, mc, sh, now);
        if (Modules.ARMOR.enabled) armor(g, font, mc, sw, sh, now);
        if (Modules.HITMARKERS.enabled) hitMarker(g, sw, sh, now);
        if (Modules.DUEL.enabled) duel(g, font, sw, sh, now);

        TargetHud.render(g, mc, font, now);
        Extras.renderHud(g, mc, font, now);
        Gps.render(g, mc, font, now);
    }

    // ---------- clicks ----------

    private static void pollClicks(Minecraft mc, long now) {
        boolean attack = mc.options.keyAttack.isDown();
        boolean use = mc.options.keyUse.isDown();
        if (attack && !prevAttack) attackClicks.add(now);
        if (use && !prevUse) useClicks.add(now);
        prevAttack = attack;
        prevUse = use;
        while (!attackClicks.isEmpty() && now - attackClicks.peekFirst() > 1000) attackClicks.pollFirst();
        while (!useClicks.isEmpty() && now - useClicks.peekFirst() > 1000) useClicks.pollFirst();
    }

    // ---------- low hp vignette ----------

    private static void vignette(GuiGraphics g, Minecraft mc, int sw, int sh, long now) {
        float hp = mc.player.getHealth() + mc.player.getAbsorptionAmount();
        if (hp > 8f) {
            return;
        }
        float severity = 1f - Math.max(hp, 0f) / 8f;
        float pulse = 0.65f + 0.35f * (float) Math.sin(now / 220.0);
        int a = (int) (150 * severity * pulse);
        if (a < 6) {
            return;
        }
        int red = 0xFF2030;
        int c1 = Ui.withAlpha(red, a);
        int c0 = Ui.withAlpha(red, 0);
        int e = 40;
        g.fillGradient(0, 0, sw, e, c1, c0);
        g.fillGradient(0, sh - e, sw, sh, c0, c1);
        int cols = 26;
        for (int i = 0; i < cols; i++) {
            int c = Ui.withAlpha(red, (int) (a * (1f - i / (float) cols)));
            g.fill(i, 0, i + 1, sh, c);
            g.fill(sw - 1 - i, 0, sw - i, sh, c);
        }
    }

    // ---------- watermark ----------

    private static void watermark(GuiGraphics g, Font font, long now) {
        String name = "NEONIX";
        String ver = " 2.0";
        int x = 6;
        int y = 6;
        int width = font.width(name) + font.width(ver) + 22;

        Layout.begin(g, "watermark", x, y, width, 17);
        Ui.card(g, x, y, width, 17, now);
        Ui.round(g, x + 6, y + 6, 5, 5, 2, Ui.accent(now / 400.0));
        int cx = x + 15;
        for (char c : name.toCharArray()) {
            String s = String.valueOf(c);
            g.drawString(font, s, cx, y + 5, Ui.accent(cx * 0.08 + now / 600.0), true);
            cx += font.width(s);
        }
        g.drawString(font, ver, cx, y + 5, GRAY, true);
        Layout.end(g);
    }

    // ---------- info panel ----------

    private static int ping(Minecraft mc) {
        ClientPacketListener connection = mc.getConnection();
        if (connection == null || mc.player == null) return -1;
        PlayerInfo info = connection.getPlayerInfo(mc.player.getUUID());
        return info == null ? -1 : info.getLatency();
    }

    private static String facing(LocalPlayer p) {
        String[] d = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"};
        float yaw = ((p.getYRot() % 360f) + 360f) % 360f;
        return d[(int) ((yaw + 22.5f) / 45f) % 8];
    }

    /** Returns the bottom y of the panel. */
    private static int info(GuiGraphics g, Font font, Minecraft mc, int y, long now) {
        LocalPlayer p = mc.player;
        Vec3 motion = p.getDeltaMovement();
        double bps = Math.sqrt(motion.x * motion.x + motion.z * motion.z) * 20.0;
        int ping = ping(mc);

        String[] labels = {"FPS", "Ping", "XYZ", "Speed", "Facing"};
        String[] values = {
                String.valueOf(mc.getFps()),
                ping < 0 ? "-" : ping + " ms",
                String.format("%.0f %.0f %.0f", p.getX(), p.getY(), p.getZ()),
                String.format("%.1f b/s", bps),
                facing(p)
        };

        int x = 6;
        int lineH = 11;
        int maxW = 0;
        for (int i = 0; i < labels.length; i++) {
            maxW = Math.max(maxW, font.width(labels[i]) + 6 + font.width(values[i]));
        }
        int h = labels.length * lineH + 6;
        Layout.begin(g, "info", x, y, maxW + 16, h);
        Ui.card(g, x, y, maxW + 16, h, now);

        for (int i = 0; i < labels.length; i++) {
            int ly = y + 4 + i * lineH;
            g.drawString(font, labels[i], x + 6, ly, GRAY, true);
            g.drawString(font, values[i], x + 6 + font.width(labels[i]) + 6, ly, WHITE, true);
        }
        Layout.end(g);
        return y + h;
    }

    // ---------- potion hud ----------

    private static String fmtTime(int seconds) {
        return String.format("%d:%02d", seconds / 60, seconds % 60);
    }

    private static void potions(GuiGraphics g, Font font, Minecraft mc, int y0, long now) {
        List<MobEffectInstance> list = new ArrayList<>(mc.player.getActiveEffects());
        int x = 6;
        int lineH = 15;
        if (list.isEmpty()) {
            if (Layout.editing()) {
                Layout.begin(g, "potions", x, y0, 90, 13);
                Ui.card(g, x, y0, 90, 13, now);
                g.drawString(font, "Эффекты", x + 8, y0 + 3, GRAY, true);
                Layout.end(g);
            }
            return;
        }
        int maxW = 0;
        for (MobEffectInstance e : list) {
            maxW = Math.max(maxW, font.width(effectName(e)) + font.width(effectTime(e)) + 24);
        }
        Layout.begin(g, "potions", x, y0, maxW, list.size() * lineH - 2);
        int y = y0;
        for (MobEffectInstance e : list) {
            String name = effectName(e);
            String time = effectTime(e);
            int color = 0xFF000000 | (e.getEffect().value().getColor() & 0xFFFFFF);
            Ui.card(g, x, y, maxW, 13, now);
            Ui.round(g, x + 4, y + 4, 5, 5, 2, color);
            g.drawString(font, name, x + 13, y + 3, WHITE, true);
            boolean low = !e.isInfiniteDuration() && e.getDuration() < 200;
            g.drawString(font, time, x + maxW - font.width(time) - 5, y + 3, low ? 0xFFEF4444 : GRAY, true);
            y += lineH;
        }
        Layout.end(g);
    }

    private static String effectName(MobEffectInstance e) {
        return e.getEffect().value().getDisplayName().getString() + " " + (e.getAmplifier() + 1);
    }

    private static String effectTime(MobEffectInstance e) {
        return e.isInfiniteDuration() ? "inf" : fmtTime(e.getDuration() / 20);
    }

    // ---------- arraylist ----------

    private static void arrayList(GuiGraphics g, Font font, int screenW, long now) {
        List<Module> active = new ArrayList<>();
        for (Module m : Modules.ALL) {
            if (m.enabled) active.add(m);
        }
        active.sort((a, b) -> Integer.compare(font.width(b.name), font.width(a.name)));

        int maxW = 0;
        for (Module m : active) maxW = Math.max(maxW, font.width(m.name) + 12);
        if (active.isEmpty()) return;
        // long lists are limited to the screen height
        int count = Math.min(active.size(), Math.max(1, (g.guiHeight() - 12) / 12));
        Layout.begin(g, "arraylist", screenW - 6 - maxW, 6, maxW, count * 12);
        int y = 6;
        for (int i = 0; i < count; i++) {
            String text = active.get(i).name;
            int right = screenW - 6;
            int left = right - font.width(text) - 10;
            int color = Ui.accent(now / 700.0 + i * 0.35);
            g.fill(left, y, right, y + 12, 0x990C0F1A);
            g.fill(right - 2, y, right, y + 12, color);
            g.drawString(font, text, left + 4, y + 2, color, true);
            y += 12;
        }
        Layout.end(g);
    }

    // ---------- keystrokes ----------

    private static void keyBox(GuiGraphics g, Font font, String label, int x, int y, int w, int h,
                               boolean pressed, long now) {
        Ui.round(g, x, y, w, h, 5, pressed ? Ui.withAlpha(Ui.accent(now / 600.0), 0xD0) : 0xC80C0F1A);
        int tx = x + (w - font.width(label)) / 2;
        int ty = y + (h - 8) / 2;
        g.drawString(font, label, tx, ty, pressed ? 0xFF0B0E18 : WHITE, !pressed);
    }

    private static void keystrokes(GuiGraphics g, Font font, Minecraft mc, int screenH, long now) {
        int bx = 8;
        int by = screenH - 100;
        int s = 22;
        Layout.begin(g, "keystrokes", bx, by, 72, 80);

        keyBox(g, font, "W", bx + 24, by, s, s, mc.options.keyUp.isDown(), now);
        keyBox(g, font, "A", bx, by + 24, s, s, mc.options.keyLeft.isDown(), now);
        keyBox(g, font, "S", bx + 24, by + 24, s, s, mc.options.keyDown.isDown(), now);
        keyBox(g, font, "D", bx + 48, by + 24, s, s, mc.options.keyRight.isDown(), now);

        keyBox(g, font, "LMB " + attackClicks.size(), bx, by + 48, 35, s, mc.options.keyAttack.isDown(), now);
        keyBox(g, font, "RMB " + useClicks.size(), bx + 37, by + 48, 35, s, mc.options.keyUse.isDown(), now);

        boolean jump = mc.options.keyJump.isDown();
        Ui.round(g, bx, by + 72, 72, 8, 3, jump ? Ui.withAlpha(Ui.accent(now / 600.0), 0xD0) : 0xC80C0F1A);
        Layout.end(g);
    }

    // ---------- armor and totems ----------

    private static void armor(GuiGraphics g, Font font, Minecraft mc, int sw, int sh, long now) {
        LocalPlayer p = mc.player;
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

        int totems = 0;
        for (int i = 0; i < 36; i++) {
            ItemStack st = p.getInventory().getItem(i);
            if (st.is(Items.TOTEM_OF_UNDYING)) totems += st.getCount();
        }
        ItemStack off = p.getOffhandItem();
        if (off.is(Items.TOTEM_OF_UNDYING)) totems += off.getCount();

        int x = sw / 2 + 100;
        int y = sh - 29;
        int w = 112;
        int h = 27;
        Layout.begin(g, "armor", x, y, w, h);
        Ui.card(g, x, y, w, h, now);

        int cx = x + 3;
        for (EquipmentSlot slot : slots) {
            ItemStack st = p.getItemBySlot(slot);
            if (!st.isEmpty()) {
                g.renderItem(st, cx, y + 1);
                if (st.isDamageableItem()) {
                    int max = st.getMaxDamage();
                    int pct = Math.max(0, Math.round((max - st.getDamageValue()) * 100f / max));
                    int col = pct > 50 ? 0xFF4ADE80 : (pct > 20 ? 0xFFFACC15 : 0xFFEF4444);
                    String txt = pct + "%";
                    g.drawString(font, txt, cx + 8 - font.width(txt) / 2, y + 17, col, true);
                }
            } else {
                g.fill(cx + 3, y + 4, cx + 13, y + 14, 0xFF131926);
            }
            cx += 21;
        }

        g.fill(cx + 1, y + 3, cx + 2, y + h - 3, Theme.current().a);
        cx += 5;
        g.renderItem(new ItemStack(Items.TOTEM_OF_UNDYING), cx, y + 1);
        String totText = String.valueOf(totems);
        g.drawString(font, totText, cx + 8 - font.width(totText) / 2, y + 17,
                totems > 0 ? Theme.current().b : 0xFF64748B, true);
        Layout.end(g);
    }

    // ---------- hit marker ----------

    private static void hitMarker(GuiGraphics g, int sw, int sh, long now) {
        long elapsed = now - Combat.hitTime;
        if (Combat.hitTime == 0 || elapsed >= 260) {
            return;
        }
        float progress = 1f - elapsed / 260f;
        int alpha = (int) (255 * progress);
        if (alpha < 8) {
            return;
        }
        int col = Ui.withAlpha(Theme.current().b, alpha);
        int cx = sw / 2;
        int cy = sh / 2;
        int offset = 4 + (int) ((1f - progress) * 4);
        for (int i = 0; i < 5; i++) {
            g.fill(cx - offset - i, cy - offset - i, cx - offset - i + 1, cy - offset - i + 1, col);
            g.fill(cx + offset + i, cy - offset - i, cx + offset + i + 1, cy - offset - i + 1, col);
            g.fill(cx - offset - i, cy + offset + i, cx - offset - i + 1, cy + offset + i + 1, col);
            g.fill(cx + offset + i, cy + offset + i, cx + offset + i + 1, cy + offset + i + 1, col);
        }
    }

    // ---------- duel tracker ----------

    private static void duel(GuiGraphics g, Font font, int screenW, int screenH, long now) {
        int pw = 120;
        int ph = 74;
        int x = screenW - pw - 6;
        int y = screenH / 2 - ph / 2;

        Layout.begin(g, "duel", x, y, pw, ph);
        Ui.card(g, x, y, pw, ph, now);

        long sinceTaken = now - Duel.lastTakenMs;
        if (Duel.lastTakenMs != 0 && sinceTaken < 300) {
            int a = (int) (255 * (1.0 - sinceTaken / 300.0));
            int red = Ui.withAlpha(0xFF3B5C, a);
            g.fill(x, y, x + pw, y + 1, red);
            g.fill(x, y + ph - 1, x + pw, y + ph, red);
            g.fill(x, y, x + 1, y + ph, red);
            g.fill(x + pw - 1, y, x + pw, y + ph, red);
        } else {
            g.fill(x + 1, y, x + pw - 1, y + 1, Ui.accent(now / 800.0));
        }

        g.drawString(font, "DUEL", x + 6, y + 6, GRAY, true);

        String combo = "x" + Duel.combo;
        double pulse = Math.max(0.0, 1.0 - (now - Duel.lastHitMs) / 250.0);
        float scale = (float) (2.0 + 0.8 * pulse);
        int comboColor = Duel.combo > 0 ? Ui.accent(now / 400.0) : GRAY;
        int comboW = (int) (font.width(combo) * scale);
        g.pose().pushMatrix();
        g.pose().translate(x + pw - 6 - comboW, y + 4);
        g.pose().scale(scale, scale);
        g.drawString(font, combo, 0, 0, comboColor, true);
        g.pose().popMatrix();

        int ly = y + 26;
        g.drawString(font, "Hits", x + 6, ly, GRAY, true);
        String hits = Duel.dealt + " / " + Duel.taken;
        g.drawString(font, hits, x + pw - 6 - font.width(hits), ly, WHITE, true);

        ly += 11;
        g.drawString(font, "Best combo", x + 6, ly, GRAY, true);
        String best = String.valueOf(Duel.best);
        g.drawString(font, best, x + pw - 6 - font.width(best), ly, WHITE, true);

        ly += 11;
        g.drawString(font, "Reach", x + 6, ly, GRAY, true);
        String reach = Duel.reach < 0 ? "-" : String.format("%.2f", Duel.reach);
        g.drawString(font, reach, x + pw - 6 - font.width(reach), ly, WHITE, true);

        int bx = x + 6;
        int bw = pw - 12;
        int by = y + ph - 10;
        int total = Duel.dealt + Duel.taken;
        if (total == 0) {
            g.fill(bx, by, bx + bw, by + 4, 0xFF2A2F45);
        } else {
            int left = (int) Math.round(bw * (Duel.dealt / (double) total));
            g.fill(bx, by, bx + left, by + 4, Theme.current().a);
            g.fill(bx + left, by, bx + bw, by + 4, 0xFFFF2BB5);
        }
        Layout.end(g);
    }
}
