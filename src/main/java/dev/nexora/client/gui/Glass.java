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

    /** Мягкое свечение вокруг скруглённого прямоугольника (расходящиеся полупрозрачные рамки). */
    static void glow(GuiGraphics g, int x, int y, int w, int h, int r, int rgb, int spread, float strength) {
        for (int i = spread; i >= 1; i--) {
            float f = (float) (spread - i + 1) / spread;
            int a = Math.max(0, Math.min(255, (int) (255 * strength * f * f * 0.22f)));
            stroke(g, x - i, y - i, w + 2 * i, h + 2 * i, r + i, (a << 24) | (rgb & 0xFFFFFF));
        }
    }

    static int alpha(int argb, float k) {
        int a = Math.max(0, Math.min(255, (int) ((argb >>> 24) * k)));
        return (a << 24) | (argb & 0xFFFFFF);
    }

    static int lerp(int c1, int c2, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int a = (int) ((c1 >>> 24) + ((c2 >>> 24) - (c1 >>> 24)) * t);
        int r = (int) (((c1 >> 16) & 255) + (((c2 >> 16) & 255) - ((c1 >> 16) & 255)) * t);
        int gg = (int) (((c1 >> 8) & 255) + (((c2 >> 8) & 255) - ((c1 >> 8) & 255)) * t);
        int b = (int) ((c1 & 255) + ((c2 & 255) - (c1 & 255)) * t);
        return (a << 24) | (r << 16) | (gg << 8) | b;
    }

    /** Заливка скруглённого прямоугольника с вертикальным градиентом. */
    static void fillV(GuiGraphics g, int x, int y, int w, int h, int r, int top, int bottom) {
        r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
        for (int i = 0; i < h; i++) {
            int in = inset(r, i, h);
            int c = lerp(top, bottom, h <= 1 ? 0f : (float) i / (h - 1));
            g.fill(x + in, y + i, x + w - in, y + i + 1, c);
        }
    }

    /** Liquid Glass: градиентная стеклянная панель, мягкий блик сверху, светлая граница. */
    static void panel(GuiGraphics g, int x, int y, int w, int h, int r, float opacity, float hover, float k) {
        fillV(g, x, y, w, h, r, alpha(0xFF14455F, 0.80f * opacity * k), alpha(0xFF071D2C, 0.88f * opacity * k));
        int gh = Math.max(4, h / 3);
        fillV(g, x + 2, y + 2, w - 4, gh, Math.max(0, r - 2), alpha(0xFFFFFFFF, 0.14f * k), alpha(0xFFFFFFFF, 0.0f));
        stroke(g, x, y, w, h, r, alpha(lerp(0x4DFFFFFF, 0xB3FFFFFF, hover), k));
    }
}
