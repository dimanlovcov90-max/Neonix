package dev.neonix;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Menu with tabs, search, themes and GPS. Scales down on small screens. */
public class MenuScreen extends Screen {
    private static final int W = 460;
    private static final int H = 290;
    private static final int SIDE = 112;
    private static final String[] TABS = {"HUD", "Render", "Combat", "World", "Cosmetic", "GPS", "Themes"};
    private static final Item[] ICONS = {Items.PAINTING, Items.ENDER_EYE, Items.IRON_SWORD, Items.GRASS_BLOCK,
            Items.FEATHER, Items.COMPASS, Items.AMETHYST_SHARD};

    private static final Map<String, String> INFO = Map.ofEntries(
            Map.entry("watermark", "Логотип мода"),
            Map.entry("arraylist", "Список включённого"),
            Map.entry("info", "FPS, пинг, XYZ"),
            Map.entry("keystrokes", "Клавиши и CPS"),
            Map.entry("targethud", "Панель цели"),
            Map.entry("armor", "Твоя броня и тотемы"),
            Map.entry("potions", "Твои эффекты"),
            Map.entry("fullbright", "Светло в темноте"),
            Map.entry("zoom", "Зум на клавишу C"),
            Map.entry("vignette", "Мало здоровья"),
            Map.entry("hitmarkers", "Метка попадания"),
            Map.entry("hitparticles", "Частицы при ударе"),
            Map.entry("autosprint", "Бег без кнопки"),
            Map.entry("duel", "Счёт ударов"),
            Map.entry("jumpcircles", "Круги при прыжке"),
            Map.entry("trail", "Шлейф за тобой"),
            Map.entry("crosshair", "Плавный прицел"),
            Map.entry("clock", "Часы и время игры"),
            Map.entry("durability", "Вещь почти сломана"),
            Map.entry("killbolt", "Молния из частиц"),
            Map.entry("killsouls", "Души и пламя"),
            Map.entry("killwave", "Ударная волна"),
            Map.entry("sky", "Свой цвет неба"),
            Map.entry("fog", "Горизонт в цвет неба"),
            Map.entry("time", "Время суток"),
            Map.entry("weather", "Погода"),
            Map.entry("ambience", "Частицы вокруг"),
            Map.entry("meteors", "Падающие звёзды"),
            Map.entry("hat", "3D шляпа"),
            Map.entry("halo", "3D нимб"),
            Map.entry("wings", "3D крылья"),
            Map.entry("aura", "Кристаллы вокруг"),
            Map.entry("gps", "Компас к метке"),
            Map.entry("hitburst", "3D искры удара"),
            Map.entry("outline", "Цветной контур блока"),
            Map.entry("aurora", "Сияние в небе"),
            Map.entry("hand", "Вид руки и предмета"));

    private record Hit(int x, int y, int w, int h, Runnable left, Runnable right) {
    }

    private static String tab = "HUD";
    private final List<Hit> hits = new ArrayList<>();
    private EditBox search;
    private EditBox gpsX;
    private EditBox gpsZ;
    private String status = "";
    private String lastQuery = "";
    private int scroll;
    private float open;
    private float scale = 1;
    private float originX;
    private float originY;
    private float indicator = -1;

    public MenuScreen() {
        super(Component.literal("Neonix"));
    }

    @Override
    protected void init() {
        search = box(24);
        gpsX = box(9);
        gpsZ = box(9);
    }

    private EditBox box(int maxLength) {
        EditBox box = new EditBox(this.font, 0, 0, 100, 10, Component.literal(""));
        box.setBordered(false);
        box.setMaxLength(maxLength);
        box.setTextColor(0xFFFFFFFF);
        this.addWidget(box);
        return box;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float delta) {
        g.fill(0, 0, this.width, this.height, ((int) (170 * open)) << 24);
    }

    private int localX(double screenX) {
        return (int) ((screenX - originX) / scale);
    }

    private int localY(double screenY) {
        return (int) ((screenY - originY) / scale);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        open += (1f - open) * 0.18f;
        float fit = Math.min(1f, Math.min((this.width - 12f) / W, (this.height - 12f) / H));
        scale = fit * (0.92f + 0.08f * open);
        originX = (this.width - W * scale) / 2f;
        originY = (this.height - H * scale) / 2f;
        int mx = localX(mouseX);
        int my = localY(mouseY);
        long now = System.currentTimeMillis();
        int accent = Ui.accent(now / 900.0);
        hits.clear();

        g.pose().pushMatrix();
        g.pose().translate(originX, originY);
        g.pose().scale(scale, scale);

        for (int i = 6; i >= 1; i--) {
            Ui.round(g, -i, -i, W + i * 2, H + i * 2, 10 + i, Ui.withAlpha(accent, 34 / i));
        }
        Ui.round(g, -1, -1, W + 2, H + 2, 11, Ui.withAlpha(accent, 0x99));
        Ui.round(g, 0, 0, W, H, 10, 0xF60D0F17);
        Ui.round(g, 5, 5, SIDE - 5, H - 10, 8, 0xFF121521);

        int lx = 24;
        for (char c : "NEONIX".toCharArray()) {
            String s = String.valueOf(c);
            g.drawString(this.font, s, lx, 17, Ui.accent(lx * 0.09 + now / 500.0), true);
            lx += this.font.width(s) + 2;
        }

        // search
        int cx = SIDE + 10;
        int cw = W - SIDE - 20;
        Ui.round(g, cx, 10, cw, 24, 8, search.isFocused() ? 0xFF222738 : 0xFF171B28);
        field(g, search, cx + 12, 18, cw - 24, "Поиск...", mx, my, delta);
        String query = search.getValue().trim().toLowerCase();
        if (!query.equals(lastQuery)) {
            lastQuery = query;
            scroll = 0;
        }

        // tabs
        int active = 0;
        for (int i = 0; i < TABS.length; i++) {
            if (TABS[i].equals(tab)) active = i;
        }
        float goal = 40 + active * 28;
        indicator = indicator < 0 ? goal : indicator + (goal - indicator) * 0.3f;
        Ui.round(g, 11, Math.round(indicator), SIDE - 17, 24, 7, Ui.withAlpha(accent, 0x38));
        Ui.round(g, 11, Math.round(indicator) + 6, 3, 12, 1, accent);
        for (int i = 0; i < TABS.length; i++) {
            int ty = 40 + i * 28;
            boolean hover = Ui.in(mx, my, 11, ty, SIDE - 17, 24);
            g.renderItem(new ItemStack(ICONS[i]), 19, ty + 4);
            g.drawString(this.font, TABS[i], 41, ty + 8, i == active || hover ? 0xFFFFFFFF : 0xFF8A93B0, true);
            String name = TABS[i];
            hits.add(new Hit(11, ty, SIDE - 17, 24, () -> {
                tab = name;
                scroll = 0;
                search.setValue("");
            }, null));
        }

        button(g, 11, H - 52, SIDE - 17, 20, "Двигать HUD", mx, my, () -> {
            Modules.save();
            this.minecraft.setScreen(new HudEditScreen());
        });
        button(g, 11, H - 28, SIDE - 17, 18, "Сброс счёта", mx, my, Duel::reset);

        gpsX.visible = false;
        gpsZ.visible = false;
        if (query.isEmpty() && tab.equals("Themes")) {
            themes(g, mx, my, cx, 44, cw);
        } else if (query.isEmpty() && tab.equals("GPS")) {
            gps(g, mx, my, delta, cx, 44, cw);
        } else {
            modules(g, mx, my, cx, 44, cw, accent, query);
        }
        g.pose().popMatrix();
    }

    private void field(GuiGraphics g, EditBox box, int x, int y, int w, String hint, int mx, int my, float delta) {
        box.visible = true;
        box.setX(x);
        box.setY(y);
        box.setWidth(w);
        box.render(g, mx, my, delta);
        if (box.getValue().isEmpty() && !box.isFocused()) {
            g.drawString(this.font, hint, x, y, 0xFF5E6579, false);
        }
    }

    private void button(GuiGraphics g, int x, int y, int w, int h, String label, int mx, int my, Runnable action) {
        boolean hover = Ui.in(mx, my, x, y, w, h);
        Ui.round(g, x, y, w, h, 6, hover ? Ui.withAlpha(Ui.accent(0), 0x66) : 0xFF1D2232);
        g.drawCenteredString(this.font, label, x + w / 2, y + (h - 8) / 2, 0xFFFFFFFF);
        hits.add(new Hit(x, y, w, h, action, null));
    }

    private void modules(GuiGraphics g, int mx, int my, int x, int y, int w, int accent, String query) {
        List<Module> list = new ArrayList<>();
        for (Module m : Modules.ALL) {
            boolean match = query.isEmpty() ? m.category.equals(tab)
                    : m.name.toLowerCase().contains(query) || m.category.toLowerCase().contains(query)
                    || INFO.getOrDefault(m.id, "").toLowerCase().contains(query);
            if (match) list.add(m);
        }
        int rows = 5;
        int maxScroll = Math.max(0, (list.size() + 1) / 2 - rows);
        scroll = Math.max(0, Math.min(scroll, maxScroll));
        int colW = (w - 8) / 2;
        for (int i = 0; i < rows * 2 && i + scroll * 2 < list.size(); i++) {
            Module m = list.get(i + scroll * 2);
            int bx = x + (i % 2) * (colW + 8);
            int by = y + (i / 2) * 44;
            boolean hover = Ui.in(mx, my, bx, by, colW, 40);
            m.anim += ((m.enabled ? 1f : 0f) - m.anim) * 0.25f;

            if (m.enabled) {
                Ui.round(g, bx - 1, by - 1, colW + 2, 42, 9, Ui.withAlpha(accent, (int) (0x70 * m.anim)));
            }
            Ui.round(g, bx, by, colW, 40, 8, hover ? 0xFF202637 : 0xFF161A27);
            g.drawString(this.font, this.font.plainSubstrByWidth(m.name, colW - 46), bx + 9, by + 7,
                    m.enabled ? 0xFFFFFFFF : 0xFFB0B7C9, true);

            int chip = 0;
            if (m.modes != null) {
                String mode = m.modes[m.mode];
                chip = this.font.width(mode) + 10;
                Ui.round(g, bx + colW - chip - 6, by + 23, chip, 13, 6, Ui.withAlpha(accent, 0x40));
                g.drawString(this.font, mode, bx + colW - chip - 1, by + 26, 0xFFFFFFFF, false);
            }
            g.drawString(this.font, this.font.plainSubstrByWidth(INFO.getOrDefault(m.id, ""), colW - chip - 18),
                    bx + 9, by + 25, 0xFF6B7390, false);

            int tx = bx + colW - 34;
            Ui.round(g, tx, by + 6, 26, 12, 6, Ui.lerp(0xFF2A3042, accent, m.anim));
            Ui.round(g, tx + 2 + Math.round(m.anim * 14), by + 8, 8, 8, 4, 0xFFFFFFFF);

            if (chip > 0) {
                // the chip is checked before the card
                hits.add(new Hit(bx + colW - chip - 6, by + 23, chip, 13, m::nextMode, m::nextMode));
            }
            hits.add(new Hit(bx, by, colW, 40, m::toggle, m.modes == null ? null : m::nextMode));
        }
        if (list.isEmpty()) {
            g.drawString(this.font, "Ничего не найдено", x + 4, y + 6, 0xFF8A93B0, false);
        }
        if (maxScroll > 0) {
            g.drawCenteredString(this.font, "Колесо мыши: ещё " + (scroll + 1) + "/" + (maxScroll + 1),
                    x + w / 2, H - 22, 0xFF6B7390);
        }
    }

    private void themes(GuiGraphics g, int mx, int my, int x, int y, int w) {
        Theme[] all = Theme.values();
        int colW = (w - 8) / 2;
        for (int i = 0; i < all.length; i++) {
            Theme t = all[i];
            int bx = x + (i % 2) * (colW + 8);
            int by = y + (i / 2) * 52;
            boolean current = i == Theme.index();
            if (current) {
                Ui.round(g, bx - 1, by - 1, colW + 2, 48, 9, t.b);
            }
            Ui.round(g, bx, by, colW, 46, 8, Ui.in(mx, my, bx, by, colW, 46) ? 0xFF202637 : 0xFF161A27);
            g.drawString(this.font, t.title, bx + 10, by + 10, 0xFFFFFFFF, true);
            Ui.hGradient(g, bx + 10, by + 30, colW - 20, 6, t.a, t.b);
            int index = i;
            hits.add(new Hit(bx, by, colW, 46, () -> {
                Theme.set(index);
                Modules.save();
            }, null));
        }
    }

    private void gps(GuiGraphics g, int mx, int my, float delta, int x, int y, int w) {
        Ui.round(g, x, y, w, 46, 8, 0xFF161A27);
        g.drawString(this.font, Gps.describe(), x + 10, y + 10, 0xFFFFFFFF, true);
        g.drawString(this.font, "Стрелка на экране покажет, куда идти", x + 10, y + 27, 0xFF6B7390, false);

        int half = (w - 8) / 2;
        Ui.round(g, x, y + 56, half, 24, 7, gpsX.isFocused() ? 0xFF222738 : 0xFF171B28);
        Ui.round(g, x + half + 8, y + 56, half, 24, 7, gpsZ.isFocused() ? 0xFF222738 : 0xFF171B28);
        field(g, gpsX, x + 10, y + 64, half - 20, "X", mx, my, delta);
        field(g, gpsZ, x + half + 18, y + 64, half - 20, "Z", mx, my, delta);

        button(g, x, y + 88, w, 24, "Поставить метку", mx, my, () -> {
            try {
                Gps.setTarget(Integer.parseInt(gpsX.getValue().trim()), Integer.parseInt(gpsZ.getValue().trim()));
                status = "Метка поставлена";
            } catch (NumberFormatException e) {
                status = "Введи целые числа в X и Z";
            }
        });
        button(g, x, y + 118, half, 22, "Запомнить это место", mx, my, () -> {
            if (this.minecraft.player != null) {
                Gps.setTarget(this.minecraft.player.getBlockX(), this.minecraft.player.getBlockZ());
                status = "Метка на твоей позиции";
            }
        });
        button(g, x + half + 8, y + 118, half, 22, "К месту смерти", mx, my,
                () -> status = Gps.useDeath() ? "Метка на месте смерти" : "Смертей пока не было");
        button(g, x, y + 146, half, 22, "Убрать метку", mx, my, () -> {
            Gps.clear();
            status = "Метка убрана";
        });
        button(g, x + half + 8, y + 146, half, 22, Modules.GPS.enabled ? "Компас: вкл" : "Компас: выкл",
                mx, my, Modules.GPS::toggle);
        g.drawCenteredString(this.font, status, x + w / 2, y + 180, 0xFFFACC15);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        int mx = localX(event.x());
        int my = localY(event.y());
        this.setFocused(null);
        for (EditBox box : new EditBox[]{search, gpsX, gpsZ}) {
            box.setFocused(false);
            if (box.visible && Ui.in(mx, my, box.getX() - 10, box.getY() - 8, box.getWidth() + 20, 24)) {
                this.setFocused(box);
                box.setFocused(true);
                return true;
            }
        }
        for (Hit hit : new ArrayList<>(hits)) {
            if (Ui.in(mx, my, hit.x(), hit.y(), hit.w(), hit.h())) {
                Runnable action = event.button() == 1 ? hit.right() : hit.left();
                if (action != null) {
                    action.run();
                }
                return true;
            }
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        scroll -= (int) Math.signum(scrollY);
        return true;
    }

    @Override
    public void onClose() {
        Modules.save();
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
