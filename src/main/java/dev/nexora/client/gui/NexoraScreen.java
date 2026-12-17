package dev.nexora.client.gui;

import dev.nexora.client.core.Category;
import dev.nexora.client.core.Config;
import dev.nexora.client.core.Module;
import dev.nexora.client.core.ModuleManager;
import dev.nexora.client.core.Setting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Меню NEXORA в стиле Liquid Glass (чёрный, белый, серый). Крупные зоны нажатия для телефона:
 * тап по строке модуля раскрывает настройки, тап по переключателю включает модуль,
 * числа меняются кнопками "-" и "+".
 */
public class NexoraScreen extends Screen {
    private static final int WHITE = 0xFFFFFFFF;
    private static final int GRAY = 0xFF9A9A9A;
    private static final int DARK = 0xFF121212;

    private record Hit(int x, int y, int w, int h, boolean clipped, Runnable action) {
        boolean contains(double mx, double my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }
    }

    private final List<Hit> hits = new ArrayList<>();
    private Category tab = Category.COMBAT;
    private Module expanded;
    private int scroll;
    private int contentTop;
    private int contentBottom;
    private int contentHeight;

    public NexoraScreen() {
        super(Component.literal("NEXORA CLIENT"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        Config.save();
        super.onClose();
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        hits.clear();
        g.fill(0, 0, width, height, 0xA0000000);

        int pw = Math.min(width - 24, 560);
        int ph = Math.min(height - 24, 440);
        int px = (width - pw) / 2;
        int py = (height - ph) / 2;
        Glass.panel(g, px, py, pw, ph, 14, true);

        g.drawString(font, "NEXORA CLIENT", px + 18, py + 14, WHITE, false);
        String hint = "только одиночная игра / allowedServers";
        g.drawString(font, hint, px + pw - 18 - font.width(hint), py + 14, GRAY, false);

        // вкладки
        Category[] cats = Category.values();
        int tabY = py + 34;
        int tabW = (pw - 36 - (cats.length - 1) * 8) / cats.length;
        for (int i = 0; i < cats.length; i++) {
            Category c = cats[i];
            int tx = px + 18 + i * (tabW + 8);
            boolean on = c == tab;
            Glass.fill(g, tx, tabY, tabW, 30, 15, on ? 0xFFFFFFFF : 0x40FFFFFF);
            if (!on) {
                Glass.stroke(g, tx, tabY, tabW, 30, 15, 0x50FFFFFF);
            }
            int textW = font.width(c.title);
            g.drawString(font, c.title, tx + (tabW - textW) / 2, tabY + 11, on ? DARK : WHITE, false);
            hits.add(new Hit(tx, tabY, tabW, 30, false, () -> {
                tab = c;
                expanded = null;
                scroll = 0;
            }));
        }

        contentTop = tabY + 42;
        contentBottom = py + ph - 14;
        int cx = px + 18;
        int cw = pw - 36;

        g.enableScissor(px, contentTop, px + pw, contentBottom);
        int y = contentTop - scroll;
        for (Module m : ModuleManager.ALL) {
            if (m.category != tab) {
                continue;
            }
            y = drawModule(g, m, cx, y, cw);
        }
        contentHeight = y + scroll - contentTop;
        g.disableScissor();

        int maxScroll = Math.max(0, contentHeight - (contentBottom - contentTop));
        if (scroll > maxScroll) {
            scroll = maxScroll;
        }
    }

    private int drawModule(GuiGraphics g, Module m, int x, int y, int w) {
        int rowH = 40;
        boolean open = m == expanded;
        Glass.panel(g, x, y, w, rowH, 10, m.isEnabled());
        g.drawString(font, m.name, x + 14, y + 8, WHITE, false);
        g.drawString(font, m.description, x + 14, y + 22, GRAY, false);

        int sx = x + w - 14 - 46;
        drawSwitch(g, sx, y + 9, m.isEnabled());
        hits.add(new Hit(sx - 6, y, 58, rowH, true, m::toggle));
        hits.add(new Hit(x, y, w - 64, rowH, true, () -> expanded = open ? null : m));
        y += rowH + 6;

        if (open) {
            for (Setting s : m.settings) {
                int h = 34;
                Glass.fill(g, x + 10, y, w - 20, h, 8, 0x30FFFFFF);
                g.drawString(font, s.label, x + 22, y + 13, WHITE, false);
                if (s.toggle) {
                    int tx = x + w - 22 - 46;
                    drawSwitch(g, tx, y + 6, s.asBool());
                    hits.add(new Hit(x + 10, y, w - 20, h, true, () -> s.step(1)));
                } else {
                    int bx = x + w - 22 - 28;
                    int valW = 54;
                    drawButton(g, bx, y + 5, "+");
                    String v = s.display();
                    g.drawString(font, v, bx - 8 - valW / 2 - font.width(v) / 2, y + 13, WHITE, false);
                    drawButton(g, bx - 16 - valW - 28, y + 5, "-");
                    hits.add(new Hit(bx - 4, y, 36, h, true, () -> s.step(1)));
                    hits.add(new Hit(bx - 16 - valW - 32, y, 36, h, true, () -> s.step(-1)));
                }
                y += h + 4;
            }
            y += 2;
        }
        return y;
    }

    private void drawSwitch(GuiGraphics g, int x, int y, boolean on) {
        Glass.fill(g, x, y, 46, 22, 11, on ? 0xFFFFFFFF : 0x60FFFFFF);
        if (!on) {
            Glass.stroke(g, x, y, 46, 22, 11, 0x70FFFFFF);
        }
        int kx = on ? x + 46 - 20 : x + 2;
        Glass.fill(g, kx, y + 2, 18, 18, 9, on ? DARK : 0xFFE6E6E6);
    }

    private void drawButton(GuiGraphics g, int x, int y, String label) {
        Glass.fill(g, x, y, 28, 24, 8, 0x50FFFFFF);
        Glass.stroke(g, x, y, 28, 24, 8, 0x70FFFFFF);
        g.drawString(font, label, x + 14 - font.width(label) / 2, y + 8, WHITE, false);
    }

    // В 1.21.9+ мышь передаётся событием. Для другой версии поменяй сигнатуры здесь.
    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x();
        double my = event.y();
        for (int i = hits.size() - 1; i >= 0; i--) {
            Hit h = hits.get(i);
            if (!h.contains(mx, my)) {
                continue;
            }
            if (h.clipped() && (my < contentTop || my > contentBottom)) {
                continue;
            }
            h.action().run();
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    /** Прокрутка пальцем: тянем список вверх или вниз. */
    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (event.y() >= contentTop && event.y() <= contentBottom) {
            int maxScroll = Math.max(0, contentHeight - (contentBottom - contentTop));
            scroll = Math.max(0, Math.min(maxScroll, scroll - (int) Math.round(dragY)));
            return true;
        }
        return super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int maxScroll = Math.max(0, contentHeight - (contentBottom - contentTop));
        scroll = Math.max(0, Math.min(maxScroll, scroll - (int) (scrollY * 24)));
        return true;
    }
}
