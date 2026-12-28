package dev.neonix;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.Map;

/** Drag HUD elements with the mouse. Right click returns one to its place. */
public class HudEditScreen extends Screen {
    private String dragging;
    private double grabX, grabY;

    public HudEditScreen() {
        super(Component.literal("Neonix HUD editor"));
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float delta) {
        g.fill(0, 0, this.width, this.height, 0x44000000);
    }

    private String at(double mx, double my) {
        String found = null;
        for (Map.Entry<String, Layout.Box> e : Layout.BOXES.entrySet()) {
            Layout.Box b = e.getValue();
            if (mx >= b.x && mx <= b.x + b.w && my >= b.y && my <= b.y + b.h) {
                found = e.getKey();
            }
        }
        return found;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        String hover = dragging != null ? dragging : at(mx, my);
        for (Map.Entry<String, Layout.Box> e : Layout.BOXES.entrySet()) {
            Layout.Box b = e.getValue();
            int color = e.getKey().equals(hover) ? Ui.accent(System.currentTimeMillis() / 300.0) : 0x66FFFFFF;
            g.fill(b.x - 1, b.y - 1, b.x + b.w + 1, b.y, color);
            g.fill(b.x - 1, b.y + b.h, b.x + b.w + 1, b.y + b.h + 1, color);
            g.fill(b.x - 1, b.y, b.x, b.y + b.h, color);
            g.fill(b.x + b.w, b.y, b.x + b.w + 1, b.y + b.h, color);
        }
        g.drawCenteredString(this.font, "Тащи ЛКМ  |  ПКМ: вернуть  |  Колесо: сбросить всё  |  ESC: готово",
                this.width / 2, this.height / 3, 0xFFFFFFFF);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        String id = at(event.x(), event.y());
        if (event.button() == 2) {
            Layout.resetAll();
        } else if (id != null && event.button() == 1) {
            Layout.reset(id);
        } else if (id != null) {
            dragging = id;
            Layout.Box b = Layout.BOXES.get(id);
            grabX = event.x() - b.x;
            grabY = event.y() - b.y;
        }
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        Layout.Box b = dragging == null ? null : Layout.BOXES.get(dragging);
        if (b != null) {
            Layout.move(dragging, (int) (event.x() - grabX) - b.baseX, (int) (event.y() - grabY) - b.baseY);
        }
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        dragging = null;
        return true;
    }

    @Override
    public void onClose() {
        Modules.save();
        this.minecraft.setScreen(new MenuScreen());
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
