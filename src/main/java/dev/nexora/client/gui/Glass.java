package dev.nexora.client.gui;

import net.minecraft.client.gui.GuiGraphics;

/** Стеклянные скруглённые панели из обычных fill-прямоугольников (без шейдеров). */
final class Glass {
    private Glass() {
    }

    private static int inset(int r, int i, int h) {
        int dy;
        if (i < r) {
            dy = r - i;
        } else if (i >= h - r) {
            dy = i - (h - r) + 1;
        } else {
            return 0;
        }
        double d = r - Math.sqrt(Math.max(0.0, (double) r * r - (dy - 0.5) * (dy - 0.5)));
        return (int) Math.round(d);
    }

    static void fill(GuiGraphics g, int x, int y, int w, int h, int r, int color) {
        r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
        for (int i = 0; i < h; i++) {
            int in = inset(r, i, h);
            g.fill(x + in, y + i, x + w - in, y + i + 1, color);
        }
    }

    static void stroke(GuiGraphics g, int x, int y, int w, int h, int r, int color) {
        r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
        for (int i = 0; i < h; i++) {
            int in = inset(r, i, h);
            if (i == 0 || i == h - 1) {
                g.fill(x + in, y + i, x + w - in, y + i + 1, color);
                continue;
            }
            int prev = inset(r, i - 1, h);
            int next = inset(r, i + 1, h);
            int wd = Math.max(1, Math.max(prev - in, next - in));
            g.fill(x + in, y + i, x + in + wd, y + i + 1, color);
            g.fill(x + w - in - wd, y + i, x + w - in, y + i + 1, color);
        }
    }

    /** Панель: тёмное стекло, светлый блик сверху, тонкая светлая граница. */
    static void panel(GuiGraphics g, int x, int y, int w, int h, int r, boolean strong) {
        fill(g, x, y, w, h, r, strong ? 0xB0141414 : 0x90101010);
        fill(g, x + 2, y + 2, w - 4, Math.max(2, h / 3), Math.max(0, r - 2), 0x14FFFFFF);
        stroke(g, x, y, w, h, r, strong ? 0x80FFFFFF : 0x50FFFFFF);
    }
}
