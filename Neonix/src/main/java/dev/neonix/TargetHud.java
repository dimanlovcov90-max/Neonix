package dev.neonix;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** Target HUD: name, animated health bar, armor, distance and 6 equipment slots of the entity you fight. */
public final class TargetHud {
    private static LivingEntity target;
    private static long lastHit;
    private static float animHp = 20f;
    private static float lagHp = 20f;
    private static float slide = 0f;

    private TargetHud() {}

    public static void setTarget(LivingEntity e) {
        if (e != target) {
            animHp = e.getHealth();
            lagHp = e.getHealth();
        }
        target = e;
        lastHit = System.currentTimeMillis();
    }

    public static void render(GuiGraphics g, Minecraft mc, Font font, long now) {
        if (!Modules.TARGET.enabled || mc.player == null) {
            return;
        }

        boolean active = target != null
                && target.isAlive()
                && !target.isRemoved()
                && now - lastHit < 4500
                && mc.player.distanceTo(target) < 32f;

        slide += ((active ? 1f : 0f) - slide) * 0.2f;
        if (slide < 0.02f) {
            if (!active) {
                target = null;
            }
            return;
        }
        if (target == null) {
            return;
        }

        int sw = g.guiWidth();
        int sh = g.guiHeight();
        int w = 156;
        int h = 62;
        int x = sw / 2 + 24;
        int y = sh / 2 + 14 + (int) ((1f - slide) * 10);

        int accent = Ui.accent(now / 800.0);
        int glow = Theme.current().b;
        int fade = Math.max(8, (int) (255 * slide));

        Ui.panel(g, x, y, w, h, Ui.withAlpha(0x080B12, (int) (0xE6 * slide)), Ui.withAlpha(accent, (int) (0xCC * slide)));
        g.fill(x, y + 4, x + 2, y + h - 4, Ui.withAlpha(glow, fade));

        float hp = target.getHealth();
        float maxHp = Math.max(1f, target.getMaxHealth());
        float abs = target.getAbsorptionAmount();
        animHp += (hp - animHp) * 0.25f;
        lagHp += (hp - lagHp) * 0.07f;

        String name = target.getName().getString();
        if (name.length() > 14) {
            name = name.substring(0, 14);
        }
        g.drawString(font, name, x + 8, y + 6, Ui.withAlpha(0xFFFFFF, fade), true);

        String hpText = String.format("%.1f HP", hp + abs);
        g.drawString(font, hpText, x + w - font.width(hpText) - 7, y + 6, Ui.withAlpha(glow, fade), true);

        // health bar with a lagging "damage" trail
        int barX = x + 8;
        int barY = y + 19;
        int barW = w - 16;
        int barH = 7;
        g.fill(barX, barY, barX + barW, barY + barH, Ui.withAlpha(0x131926, (int) (255 * slide)));

        float lagRatio = Math.max(0f, Math.min(1f, lagHp / maxHp));
        int lagW = (int) (barW * lagRatio);
        if (lagW > 0) {
            g.fill(barX, barY, barX + lagW, barY + barH, Ui.withAlpha(0xFFFFFF, (int) (70 * slide)));
        }

        float ratio = Math.max(0f, Math.min(1f, animHp / maxHp));
        int fillW = (int) (barW * ratio);
        if (fillW > 0) {
            int c1 = ratio < 0.3f ? 0xFFEF4444 : Theme.current().a;
            int c2 = ratio < 0.3f ? 0xFFFCA5A5 : Theme.current().b;
            Ui.hGradient(g, barX, barY, fillW, barH, c1, c2);
        }
        if (abs > 0f) {
            int absW = (int) (barW * Math.max(0f, Math.min(1f, abs / maxHp)));
            g.fill(barX, barY + barH - 2, barX + absW, barY + barH, 0xFFFACC15);
        }

        // second row: armor, distance and who is winning
        int armor = target.getArmorValue();
        float dist = mc.player.distanceTo(target);
        String info = "Armor " + armor + "  " + String.format("%.1fm", dist);
        g.drawString(font, info, x + 8, y + 30, Ui.withAlpha(0x8A93B0, fade), true);

        float mine = mc.player.getHealth() + mc.player.getAbsorptionAmount();
        float theirs = hp + abs;
        String tag = mine > theirs ? "WINNING" : (mine < theirs ? "LOSING" : "EVEN");
        int tagColor = mine > theirs ? 0xFF4ADE80 : (mine < theirs ? 0xFFEF4444 : 0xFFFACC15);
        g.drawString(font, tag, x + w - font.width(tag) - 7, y + 30, Ui.withAlpha(tagColor, fade), true);

        // equipment (drawn only when the panel is almost fully visible)
        if (slide > 0.85f) {
            ItemStack[] gear = {
                    target.getItemBySlot(EquipmentSlot.HEAD),
                    target.getItemBySlot(EquipmentSlot.CHEST),
                    target.getItemBySlot(EquipmentSlot.LEGS),
                    target.getItemBySlot(EquipmentSlot.FEET),
                    target.getMainHandItem(),
                    target.getOffhandItem()
            };
            int gx = x + 8;
            int gy = y + 42;
            for (ItemStack st : gear) {
                g.fill(gx, gy, gx + 18, gy + 18, 0xFF0F1522);
                if (!st.isEmpty()) {
                    g.renderItem(st, gx + 1, gy + 1);
                }
                gx += 23;
            }
        }
    }
}
