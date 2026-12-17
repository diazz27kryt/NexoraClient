package dev.nexora.client.gui;

import com.mojang.blaze3d.platform.InputConstants;
import dev.nexora.client.Compat;
import dev.nexora.client.NexoraClient;
import dev.nexora.client.core.Category;
import dev.nexora.client.core.Config;
import dev.nexora.client.core.Module;
import dev.nexora.client.core.ModuleManager;
import dev.nexora.client.core.ServerGuard;
import dev.nexora.client.core.Setting;
import dev.nexora.client.util.Animation;
import dev.nexora.client.util.Easing;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * ClickGUI NEXORA в стиле Liquid Glass (бирюзовый, голубой, белый).
 * Открывается и закрывается правым Shift прямо в игровом мире (см. NexoraClient).
 * Раскладка: слева логотип и разделы, справа карточки функций с переключателями и ползунками.
 * Анимации (Animation, Easing) перенесены из LightClient (MIT, автор kryszv_).
 */
public class NexoraScreen extends Screen {
    private static final Identifier LOGO = Compat.id("textures/gui/logo.png");
    private static final int[] ACCENTS = {0xFF2FE3D6, 0xFF7CC8FF, 0xFFFFFFFF};
    private static final String[] ACCENT_NAMES = {"Бирюзовый", "Голубой", "Белый"};
    private static final int TEXT = 0xFFFFFFFF;
    private static final int SUB = 0xFFA9D8E6;

    private enum Page {
        HOME("Главная", null),
        COMBAT("Бой", Category.COMBAT),
        MOVEMENT("Движение", Category.MOVEMENT),
        VISUAL("Визуал", Category.VISUAL),
        SETTINGS("Настройки", null);

        final String title;
        final Category category;

        Page(String title, Category category) {
            this.title = title;
            this.category = category;
        }
    }

    private record Hit(int x, int y, int w, int h, boolean clipped, Runnable action) {
        boolean contains(double mx, double my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }
    }

    private record SliderHit(int x, int y, int w, int h, Setting setting, int trackX, int trackW) {
        boolean contains(double mx, double my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }
    }

    private interface Drawer {
        void draw(GuiGraphics g, int x, int y, int w);
    }

    private record Card(String key, int height, Drawer drawer) {
    }

    private final List<Hit> hits = new ArrayList<>();
    private final List<SliderHit> sliders = new ArrayList<>();
    private final Map<Object, Animation> anims = new HashMap<>();
    private final Animation open = new Animation(280, Easing.EASE_OUT_CUBIC, 0);
    private Page page = Page.HOME;
    private SliderHit activeSlider;
    private int scroll;
    private int contentTop;
    private int contentBottom;
    private int contentHeight;
    private int mouseX;
    private int mouseY;
    private float k = 1f;

    public NexoraScreen() {
        super(Component.literal("NEXORA CLIENT"));
    }

    @Override
    protected void init() {
        open.animateTo(1);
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

    // ---------- анимации ----------

    private float anim(Object key, double target) {
        Animation a = anims.computeIfAbsent(key, kk -> new Animation(180, Easing.EASE_OUT_CUBIC, target));
        if (!Config.UI_ANIM.asBool()) {
            return (float) target;
        }
        a.animateTo(target);
        return a.getFloat();
    }

    private int accent() {
        int i = (int) Math.round(Config.UI_ACCENT.asDouble());
        return ACCENTS[Math.max(0, Math.min(ACCENTS.length - 1, i))];
    }

    private float opacity() {
        return (float) (Config.UI_OPACITY.asDouble() / 100.0);
    }

    // ---------- основной рендер ----------

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        this.mouseX = mx;
        this.mouseY = my;
        hits.clear();
        sliders.clear();
        k = Config.UI_ANIM.asBool() ? open.getFloat() : 1f;

        g.fill(0, 0, width, height, Glass.alpha(0xFF04121E, 0.55f * k));

        int pw = Math.min(width - 16, 640);
        int ph = Math.min(height - 16, 380);
        int px = (width - pw) / 2;
        int py = (height - ph) / 2 + Math.round((1f - k) * 14f);
        int acc = accent();

        Glass.glow(g, px, py, pw, ph, 16, acc & 0xFFFFFF, 7, k);
        Glass.panel(g, px, py, pw, ph, 16, opacity(), 0f, k);

        // сайдбар
        int sw = Math.min(138, pw / 4 + 28);
        int sx = px + 8;
        int sy = py + 8;
        int sh = ph - 16;
        Glass.fill(g, sx, sy, sw, sh, 12, Glass.alpha(0xFF123C54, 0.45f * opacity() * k));
        Glass.stroke(g, sx, sy, sw, sh, 12, Glass.alpha(0x40FFFFFF, k));

        int logo = Math.min(sw - 16, Math.max(48, ph / 3));
        int lx = sx + (sw - logo) / 2;
        int ly = sy + 6;
        Glass.glow(g, lx, ly, logo, logo, 8, acc & 0xFFFFFF, 5, k * 0.9f);
        g.blit(RenderPipelines.GUI_TEXTURED, LOGO, lx, ly, 0f, 0f, logo, logo, 256, 256, 256, 256);
        Glass.stroke(g, lx, ly, logo, logo, 8, Glass.alpha(0x88FFFFFF, k));

        int iy = ly + logo + 8;
        int itemH = 22;
        for (Page p : Page.values()) {
            boolean on = p == page;
            float sel = anim("page:" + p, on ? 1 : 0);
            boolean hover = mx >= sx + 6 && mx < sx + sw - 6 && my >= iy && my < iy + itemH;
            float hv = anim("pagehover:" + p, hover ? 1 : 0);
            int fill = Glass.lerp(Glass.alpha(0x30FFFFFF, hv), Glass.alpha(acc, 0.55f), sel);
            Glass.fill(g, sx + 6, iy, sw - 12, itemH, 9, Glass.alpha(fill, k));
            if (sel > 0.02f) {
                Glass.stroke(g, sx + 6, iy, sw - 12, itemH, 9, Glass.alpha(0xCCFFFFFF, sel * k));
            }
            g.drawString(font, p.title, sx + 16 + Math.round(sel * 3), iy + 7, Glass.alpha(TEXT, k), false);
            final Page target = p;
            hits.add(new Hit(sx + 6, iy, sw - 12, itemH, false, () -> {
                page = target;
                scroll = 0;
            }));
            iy += itemH + 3;
        }

        // заголовок
        int mxl = sx + sw + 12;
        int mw = px + pw - 12 - mxl;
        g.drawString(font, page.title, mxl, py + 14, Glass.alpha(TEXT, k), false);
        String hint = "Right Shift: закрыть";
        g.drawString(font, hint, mxl + mw - font.width(hint), py + 14, Glass.alpha(SUB, k), false);

        contentTop = py + 32;
        contentBottom = py + ph - 10;
        List<Card> cards = buildCards();
        layout(g, cards, mxl, mw);
    }

    private void layout(GuiGraphics g, List<Card> cards, int cx, int cw) {
        int cols = cw >= 330 ? 2 : 1;
        int gap = 8;
        int colW = (cw - gap * (cols - 1)) / cols;
        int[] colY = new int[cols];
        for (int i = 0; i < cols; i++) {
            colY[i] = contentTop - scroll;
        }
        g.enableScissor(cx - 6, contentTop, cx + cw + 6, contentBottom);
        for (Card c : cards) {
            int col = 0;
            for (int i = 1; i < cols; i++) {
                if (colY[i] < colY[col]) {
                    col = i;
                }
            }
            int x = cx + col * (colW + gap);
            int y = colY[col];
            boolean hover = mouseX >= x && mouseX < x + colW && mouseY >= Math.max(y, contentTop)
                    && mouseY < Math.min(y + c.height(), contentBottom);
            float hv = anim("card:" + c.key(), hover ? 1 : 0);
            Glass.panel(g, x, y, colW, c.height(), 12, opacity(), hv, k);
            c.drawer().draw(g, x, y, colW);
            colY[col] = y + c.height() + gap;
        }
        g.disableScissor();
        int maxY = 0;
        for (int v : colY) {
            maxY = Math.max(maxY, v);
        }
        contentHeight = maxY + scroll - contentTop - gap;
        int maxScroll = Math.max(0, contentHeight - (contentBottom - contentTop));
        if (scroll > maxScroll) {
            scroll = maxScroll;
        }
    }

    // ---------- карточки ----------

    private List<Card> buildCards() {
        List<Card> cards = new ArrayList<>();
        switch (page) {
            case HOME -> {
                cards.add(popularCard());
                cards.add(infoCard());
                cards.add(quickCard());
                cards.add(securityCard());
            }
            case SETTINGS -> {
                cards.add(quickCard());
                cards.add(securityCard());
                cards.add(keysCard());
            }
            default -> {
                for (Module m : ModuleManager.ALL) {
                    if (m.category == page.category) {
                        cards.add(moduleCard(m));
                    }
                }
            }
        }
        return cards;
    }

    private static final int HEAD = 26;
    private static final int ROW = 22;

    private int title(GuiGraphics g, String text, int x, int y) {
        g.drawString(font, text, x + 12, y + 9, Glass.alpha(accent(), k), false);
        return y + HEAD;
    }

    private Card popularCard() {
        int n = ModuleManager.ALL.size();
        return new Card("popular", HEAD + n * ROW + 8, (g, x, y, w) -> {
            int ry = title(g, "Популярные функции", x, y);
            for (Module m : ModuleManager.ALL) {
                moduleRow(g, m, x, ry, w);
                ry += ROW;
            }
        });
    }

    private void moduleRow(GuiGraphics g, Module m, int x, int y, int w) {
        g.drawString(font, m.name, x + 12, y + 7, Glass.alpha(TEXT, k), false);
        drawSwitch(g, x + w - 12 - 32, y + 3, anim(m, m.isEnabled() ? 1 : 0));
        hits.add(new Hit(x + 4, y, w - 8, ROW, true, m::toggle));
    }

    private Card moduleCard(Module m) {
        int head = 34;
        return new Card("mod:" + m.name, head + m.settings.size() * ROW + 8, (g, x, y, w) -> {
            g.drawString(font, m.name, x + 12, y + 8, Glass.alpha(TEXT, k), false);
            g.drawString(font, fit(m.description, w - 70), x + 12, y + 20, Glass.alpha(SUB, k), false);
            drawSwitch(g, x + w - 12 - 32, y + 9, anim(m, m.isEnabled() ? 1 : 0));
            hits.add(new Hit(x + 4, y, w - 8, head, true, m::toggle));
            int ry = y + head;
            for (Setting s : m.settings) {
                settingRow(g, s, x, ry, w);
                ry += ROW;
            }
        });
    }

    private void settingRow(GuiGraphics g, Setting s, int x, int y, int w) {
        g.drawString(font, s.label, x + 12, y + 7, Glass.alpha(TEXT, k), false);
        if (s.toggle) {
            drawSwitch(g, x + w - 12 - 32, y + 3, anim(s, s.asBool() ? 1 : 0));
            hits.add(new Hit(x + 4, y, w - 8, ROW, true, () -> s.step(1)));
        } else {
            drawSlider(g, s, x, y, w);
        }
    }

    private void drawSlider(GuiGraphics g, Setting s, int x, int y, int w) {
        int trackW = Math.max(46, Math.min(110, w / 2 - 14));
        int tx = x + w - 14 - trackW;
        double t = (s.asDouble() - s.min) / Math.max(1e-9, s.max - s.min);
        float shown = anim(s, t);
        int ty = y + 9;
        Glass.fill(g, tx, ty, trackW, 4, 2, Glass.alpha(0x66FFFFFF, k));
        int fw = Math.max(4, Math.round(trackW * shown));
        Glass.fill(g, tx, ty, fw, 4, 2, Glass.alpha(accent(), k));
        Glass.fill(g, tx + fw - 4, ty - 3, 10, 10, 5, Glass.alpha(0xFFFFFFFF, k));
        String v = s.display();
        g.drawString(font, v, tx - 8 - font.width(v), y + 7, Glass.alpha(SUB, k), false);
        sliders.add(new SliderHit(tx - 6, y, trackW + 12, ROW, s, tx, trackW));
    }

    private void drawSwitch(GuiGraphics g, int x, int y, float on) {
        int track = Glass.lerp(Glass.alpha(0x66FFFFFF, k), Glass.alpha(accent(), 0.95f * k), on);
        Glass.fill(g, x, y, 32, 16, 8, track);
        Glass.stroke(g, x, y, 32, 16, 8, Glass.alpha(0x99FFFFFF, k));
        int kx = x + 2 + Math.round(on * 16);
        Glass.fill(g, kx, y + 2, 12, 12, 6, Glass.alpha(0xFFFFFFFF, k));
    }

    private Card infoCard() {
        return new Card("info", HEAD + 4 * ROW + 8, (g, x, y, w) -> {
            int ry = title(g, "Информация", x, y);
            Minecraft mc = Minecraft.getInstance();
            String version = FabricLoader.getInstance().getModContainer("nexora")
                    .map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("1.0.0");
            String ping = "—";
            if (mc.player != null && mc.getConnection() != null && !mc.hasSingleplayerServer()) {
                var info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
                if (info != null) {
                    ping = info.getLatency() + " ms";
                }
            }
            String mode = mc.hasSingleplayerServer() ? "одиночная игра" : (mc.getCurrentServer() != null ? "сервер" : "—");
            infoRow(g, "Версия", version, x, ry, w);
            infoRow(g, "FPS", Integer.toString(mc.getFps()), x, ry + ROW, w);
            infoRow(g, "Пинг", ping, x, ry + 2 * ROW, w);
            infoRow(g, "Режим", mode, x, ry + 3 * ROW, w);
        });
    }

    private void infoRow(GuiGraphics g, String label, String value, int x, int y, int w) {
        g.drawString(font, label, x + 12, y + 7, Glass.alpha(SUB, k), false);
        g.drawString(font, value, x + w - 12 - font.width(value), y + 7, Glass.alpha(TEXT, k), false);
    }

    private Card quickCard() {
        return new Card("quick", HEAD + 3 * ROW + 8, (g, x, y, w) -> {
            int ry = title(g, "Интерфейс", x, y);
            settingRow(g, Config.UI_OPACITY, x, ry, w);
            settingRow(g, Config.UI_ANIM, x, ry + ROW, w);
            // акцент: три цветных кружка
            int ay = ry + 2 * ROW;
            g.drawString(font, "Цвет", x + 12, ay + 7, Glass.alpha(TEXT, k), false);
            int cur = (int) Math.round(Config.UI_ACCENT.asDouble());
            for (int i = 0; i < ACCENTS.length; i++) {
                int cx = x + w - 12 - 16 - (ACCENTS.length - 1 - i) * 22;
                float sel = anim("acc" + i, i == cur ? 1 : 0);
                Glass.fill(g, cx - 2, ay + 2, 18, 18, 9, Glass.alpha(0xFFFFFFFF, sel * k));
                Glass.fill(g, cx, ay + 4, 14, 14, 7, Glass.alpha(ACCENTS[i], k));
                final int idx = i;
                hits.add(new Hit(cx - 3, ay, 20, ROW, true, () -> Config.UI_ACCENT.set(idx)));
            }
            String name = ACCENT_NAMES[Math.max(0, Math.min(ACCENT_NAMES.length - 1, cur))];
            g.drawString(font, name, x + w - 12 - 3 * 22 - font.width(name) - 4, ay + 7, Glass.alpha(SUB, k), false);
        });
    }

    private Card securityCard() {
        return new Card("security", HEAD + 3 * ROW + 8, (g, x, y, w) -> {
            int ry = title(g, "Защита по серверам", x, y);
            boolean ok = ServerGuard.allowed(Minecraft.getInstance());
            infoRow(g, "Модули", ok ? "доступны" : "выключены", x, ry, w);
            g.drawString(font, "Только одиночная игра и allowedServers", x + 12, ry + ROW + 7, Glass.alpha(SUB, k), false);
            String list = fit("config/nexora.json: " + String.join(", ", Config.allowedServers), w - 24);
            g.drawString(font, list, x + 12, ry + 2 * ROW + 7, Glass.alpha(SUB, k), false);
        });
    }

    private Card keysCard() {
        return new Card("keys", HEAD + 2 * ROW + 8, (g, x, y, w) -> {
            int ry = title(g, "Управление", x, y);
            infoRow(g, "Меню", "Right Shift", x, ry, w);
            infoRow(g, "Команда в чате", "/nexora", x, ry + ROW, w);
        });
    }

    private String fit(String text, int maxW) {
        if (font.width(text) <= maxW) {
            return text;
        }
        String t = text;
        while (t.length() > 1 && font.width(t + "...") > maxW) {
            t = t.substring(0, t.length() - 1);
        }
        return t + "...";
    }

    // ---------- ввод ----------

    private void applySlider(SliderHit h, double mx) {
        Setting s = h.setting();
        double t = Math.max(0, Math.min(1, (mx - h.trackX()) / h.trackW()));
        double raw = s.min + t * (s.max - s.min);
        s.set(Math.round(raw / s.step) * s.step);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x();
        double my = event.y();
        if (my >= contentTop && my <= contentBottom) {
            for (int i = sliders.size() - 1; i >= 0; i--) {
                SliderHit h = sliders.get(i);
                if (h.contains(mx, my)) {
                    activeSlider = h;
                    applySlider(h, mx);
                    return true;
                }
            }
        }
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

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        activeSlider = null;
        return super.mouseReleased(event);
    }

    /** Ползунки тянутся мышью или пальцем, а список прокручивается перетаскиванием вне ползунков. */
    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (activeSlider != null) {
            applySlider(activeSlider, event.x());
            return true;
        }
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

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == InputConstants.KEY_RSHIFT) {
            NexoraClient.suppressReopen = true;
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }
}
