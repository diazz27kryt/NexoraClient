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
import dev.nexora.client.util.KeyNames;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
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
        PLAYER("Игрок", Category.PLAYER),
        WORLD("Мир", Category.WORLD),
        VISUAL("Визуал", Category.VISUAL),
        HUD("Интерфейс", Category.HUD),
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
    /** Прогресс появления 0..1 (по реальному времени) и флаг закрытия. */
    private float t;
    private boolean closing;
    private long lastNanos;
    private final Map<String, Component> textCache = new HashMap<>();
    private static final FontDescription F_REG = new FontDescription.Resource(Compat.id("ui"));
    private static final FontDescription F_BOLD = new FontDescription.Resource(Compat.id("ui_bold"));
    private Page page = Page.HOME;
    private SliderHit activeSlider;
    private String search = "";
    private boolean searchFocused;
    private Module listening;
    private List<String> profiles = new ArrayList<>();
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
        profiles = Config.listProfiles();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /** Закрытие плавное: сначала проигрывается анимация, потом экран реально закрывается. */
    @Override
    public void onClose() {
        if (closing) {
            return;
        }
        Config.save();
        if (!Config.UI_ANIM.asBool()) {
            super.onClose();
            return;
        }
        closing = true;
        searchFocused = false;
        listening = null;
        activeSlider = null;
    }

    // ---------- текст (шрифт Inter) ----------

    private Component comp(String s, boolean bold) {
        if (textCache.size() > 600) {
            textCache.clear();
        }
        return textCache.computeIfAbsent((bold ? "b" : "r") + s,
                kk -> Component.literal(s).withStyle(st -> st.withFont(bold ? F_BOLD : F_REG)));
    }

    private void txt(GuiGraphics g, String s, int x, int y, int color) {
        // Minecraft рисует текст с alpha < 4 полностью непрозрачным: такие кадры пропускаем
        if ((color >>> 24) < 6) {
            return;
        }
        g.drawString(font, comp(s, false), x, y, color, false);
    }

    private void txtB(GuiGraphics g, String s, int x, int y, int color) {
        if ((color >>> 24) < 6) {
            return;
        }
        g.drawString(font, comp(s, true), x, y, color, false);
    }

    private int tw(String s) {
        return font.width(comp(s, false));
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

        // прогресс анимации по реальному времени: открытие 320 мс, закрытие 200 мс
        long now = System.nanoTime();
        float dt = lastNanos == 0 ? 0f : Math.min(0.05f, (now - lastNanos) / 1.0e9f);
        lastNanos = now;
        if (Config.UI_ANIM.asBool()) {
            t = Math.max(0f, Math.min(1f, t + (closing ? -dt / 0.20f : dt / 0.32f)));
        } else {
            t = 1f;
        }
        if (closing && t <= 0f) {
            super.onClose();
            return;
        }
        float e = t * t * (3f - 2f * t);      // smoothstep
        k = e;

        // затемнение фона с градиентом
        g.fillGradient(0, 0, width, height, Glass.alpha(0xFF020B14, 0.62f * k), Glass.alpha(0xFF06202E, 0.50f * k));

        int pw = Math.min(width - 16, 640);
        int ph = Math.min(height - 16, 380);
        int px = (width - pw) / 2;
        int py = (height - ph) / 2;
        int acc = accent();

        // окно слегка увеличивается и всплывает
        float scale = 0.94f + 0.06f * e;
        float cx = width / 2f;
        float cy = height / 2f + (1f - e) * 10f;
        g.pose().pushMatrix();
        g.pose().translate(cx, cy);
        g.pose().scale(scale, scale);
        g.pose().translate(-width / 2f, -height / 2f);

        // тень и свечение
        Glass.glow(g, px, py + 3, pw, ph, 18, 0x000000, 9, k * 0.9f);
        Glass.glow(g, px, py, pw, ph, 18, acc & 0xFFFFFF, 6, k * 0.8f);
        Glass.panel(g, px, py, pw, ph, 18, opacity(), 0f, k);

        // сайдбар
        int sw = Math.min(138, pw / 4 + 28);
        int sx = px + 8;
        int sy = py + 8;
        int sh = ph - 16;
        Glass.fillV(g, sx, sy, sw, sh, 14, Glass.alpha(0xFF1A5470, 0.50f * opacity() * k), Glass.alpha(0xFF0B2A3D, 0.55f * opacity() * k));
        Glass.stroke(g, sx, sy, sw, sh, 14, Glass.alpha(0x38FFFFFF, k));

        int logo = Math.min(sw - 16, Math.max(48, ph / 3));
        int lx = sx + (sw - logo) / 2;
        int ly = sy + 6;
        Glass.glow(g, lx, ly, logo, logo, 9, acc & 0xFFFFFF, 6, k * 0.9f);
        g.blit(RenderPipelines.GUI_TEXTURED, LOGO, lx, ly, 0f, 0f, logo, logo, 256, 256, 256, 256);
        Glass.stroke(g, lx, ly, logo, logo, 9, Glass.alpha(0x88FFFFFF, k));

        int iy = ly + logo + 8;
        int count = Page.values().length;
        int itemH = Math.max(14, Math.min(22, (sy + sh - iy - 6) / count - 2));
        for (Page p : Page.values()) {
            boolean on = p == page;
            float sel = anim("page:" + p, on ? 1 : 0);
            boolean hover = mx >= sx + 6 && mx < sx + sw - 6 && my >= iy && my < iy + itemH;
            float hv = anim("pagehover:" + p, hover ? 1 : 0);
            Glass.fill(g, sx + 6, iy, sw - 12, itemH, 10, Glass.alpha(0x30FFFFFF, hv * (1f - sel) * k));
            if (sel > 0.02f) {
                Glass.fillV(g, sx + 6, iy, sw - 12, itemH, 10,
                        Glass.alpha(Glass.lerp(acc, 0xFFFFFFFF, 0.25f), 0.70f * sel * k),
                        Glass.alpha(acc, 0.45f * sel * k));
                Glass.stroke(g, sx + 6, iy, sw - 12, itemH, 10, Glass.alpha(0xAAFFFFFF, sel * k));
                Glass.fill(g, sx + 9, iy + 4, 2, itemH - 8, 1, Glass.alpha(0xFFFFFFFF, sel * k));
            }
            int tc = Glass.lerp(Glass.alpha(0xFFCFE9F2, k), Glass.alpha(TEXT, k), Math.max(sel, hv));
            txt(g, p.title, sx + 17 + Math.round(sel * 3), iy + (itemH - 8) / 2, tc);
            final Page target = p;
            hits.add(new Hit(sx + 6, iy, sw - 12, itemH, false, () -> {
                page = target;
                scroll = 0;
            }));
            iy += itemH + 2;
        }

        // заголовок
        int mxl = sx + sw + 12;
        int mw = px + pw - 12 - mxl;
        txtB(g, search.isEmpty() ? page.title : "Поиск", mxl, py + 14, Glass.alpha(TEXT, k));
        int sbW = Math.min(130, mw - 70);
        int sbX = mxl + mw - sbW;
        int sbY = py + 9;
        float sf = anim("searchFocus", searchFocused ? 1 : 0);
        Glass.fill(g, sbX, sbY, sbW, 16, 8, Glass.alpha(0x66000000, k));
        Glass.stroke(g, sbX, sbY, sbW, 16, 8, Glass.alpha(Glass.lerp(0x66FFFFFF, acc, sf), k));
        String shown = search.isEmpty() && !searchFocused ? "Поиск модулей..." : fit(search + (searchFocused ? "_" : ""), sbW - 12);
        txt(g, shown, sbX + 7, sbY + 4, Glass.alpha(search.isEmpty() && !searchFocused ? SUB : TEXT, k));
        hits.add(new Hit(sbX, sbY, sbW, 16, false, () -> searchFocused = true));

        contentTop = py + 32;
        contentBottom = py + ph - 10;
        List<Card> cards = buildCards();
        layout(g, cards, mxl, mw);

        g.pose().popMatrix();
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
        if (!search.isEmpty()) {
            String q = search.toLowerCase(java.util.Locale.ROOT);
            for (Module m : ModuleManager.ALL) {
                if (m.name.toLowerCase(java.util.Locale.ROOT).contains(q)
                        || m.description.toLowerCase(java.util.Locale.ROOT).contains(q)) {
                    cards.add(moduleCard(m));
                }
            }
            return cards;
        }
        switch (page) {
            case HOME -> {
                cards.add(popularCard());
                cards.add(infoCard());
                cards.add(quickCard());
                cards.add(securityCard());
            }
            case SETTINGS -> {
                cards.add(quickCard());
                cards.add(configsCard());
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
        txtB(g, text, x + 12, y + 9, Glass.alpha(accent(), k));
        return y + HEAD;
    }

    private Card popularCard() {
        List<Module> pop = new ArrayList<>(ModuleManager.ALL.subList(0, Math.min(6, ModuleManager.ALL.size())));
        int n = pop.size();
        return new Card("popular", HEAD + n * ROW + 8, (g, x, y, w) -> {
            int ry = title(g, "Популярные функции", x, y);
            for (Module m : pop) {
                moduleRow(g, m, x, ry, w);
                ry += ROW;
            }
        });
    }

    private void moduleRow(GuiGraphics g, Module m, int x, int y, int w) {
        txt(g, m.name, x + 12, y + 7, Glass.alpha(TEXT, k));
        drawSwitch(g, x + w - 12 - 32, y + 3, anim(m, m.isEnabled() ? 1 : 0));
        hits.add(new Hit(x + 4, y, w - 8, ROW, true, m::toggle));
    }

    private Card moduleCard(Module m) {
        int head = 34;
        int cardH = head + (m.settings.size() + 1) * ROW + 8;
        return new Card("mod:" + m.name, cardH, (g, x, y, w) -> {
            float onF = anim(m, m.isEnabled() ? 1 : 0);
            if (onF > 0.02f) {
                Glass.fillV(g, x, y, w, cardH, 12, Glass.alpha(accent(), 0.16f * onF * k), Glass.alpha(accent(), 0.03f * onF * k));
                Glass.fill(g, x + 1, y + 8, 2, 22, 1, Glass.alpha(accent(), onF * k));
            }
            txtB(g, m.name, x + 12, y + 8, Glass.alpha(TEXT, k));
            txt(g, fit(m.description, w - 70), x + 12, y + 20, Glass.alpha(SUB, k));
            drawSwitch(g, x + w - 12 - 32, y + 9, anim(m, m.isEnabled() ? 1 : 0));
            hits.add(new Hit(x + 4, y, w - 8, head, true, m::toggle));
            int ry = y + head;
            for (Setting s : m.settings) {
                settingRow(g, s, x, ry, w);
                ry += ROW;
            }
            txt(g, "Бинд", x + 12, ry + 7, Glass.alpha(TEXT, k));
            String kn = listening == m ? "нажмите клавишу..." : KeyNames.of(m.key);
            int bw = tw(kn) + 14;
            int bx = x + w - 12 - bw;
            Glass.fill(g, bx, ry + 3, bw, 16, 8, Glass.alpha(listening == m ? accent() : 0x55FFFFFF, listening == m ? 0.6f * k : k));
            Glass.stroke(g, bx, ry + 3, bw, 16, 8, Glass.alpha(0x99FFFFFF, k));
            txt(g, kn, bx + 7, ry + 7, Glass.alpha(TEXT, k));
            hits.add(new Hit(bx, ry, bw, ROW, true, () -> listening = (listening == m ? null : m)));
        });
    }

    private Card configsCard() {
        int n = Math.min(profiles.size(), 6);
        return new Card("configs", HEAD + (n + 1) * ROW + 8, (g, x, y, w) -> {
            int ry = title(g, "Конфиги", x, y);
            for (int i = 0; i < n; i++) {
                String name = profiles.get(i);
                txt(g, fit(name, w - 130), x + 12, ry + 7, Glass.alpha(TEXT, k));
                int bx = x + w - 12 - 56;
                Glass.fill(g, bx, ry + 3, 56, 16, 8, Glass.alpha(accent(), 0.55f * k));
                txt(g, "Загрузить", bx + 6, ry + 7, Glass.alpha(TEXT, k));
                int sx2 = bx - 8 - 40;
                Glass.fill(g, sx2, ry + 3, 40, 16, 8, Glass.alpha(0x55FFFFFF, k));
                txt(g, "Сохр.", sx2 + 7, ry + 7, Glass.alpha(TEXT, k));
                hits.add(new Hit(bx, ry, 56, ROW, true, () -> Config.loadProfile(name)));
                hits.add(new Hit(sx2, ry, 40, ROW, true, () -> Config.saveProfile(name)));
                ry += ROW;
            }
            txt(g, "+ Создать конфиг", x + 12, ry + 7, Glass.alpha(accent(), k));
            hits.add(new Hit(x + 4, ry, w - 8, ROW, true, () -> {
                int idx = 1;
                while (profiles.contains("config" + idx)) {
                    idx++;
                }
                Config.saveProfile("config" + idx);
                profiles = Config.listProfiles();
            }));
        });
    }

    private void settingRow(GuiGraphics g, Setting s, int x, int y, int w) {
        txt(g, s.label, x + 12, y + 7, Glass.alpha(TEXT, k));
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
        Glass.fill(g, tx, ty, trackW, 4, 2, Glass.alpha(0x55FFFFFF, k));
        int fw = Math.max(4, Math.round(trackW * shown));
        Glass.fillV(g, tx, ty, fw, 4, 2, Glass.alpha(Glass.lerp(accent(), 0xFFFFFFFF, 0.35f), k), Glass.alpha(accent(), k));
        Glass.glow(g, tx + fw - 4, ty - 3, 10, 10, 5, accent() & 0xFFFFFF, 4, k * 0.8f);
        Glass.fill(g, tx + fw - 4, ty - 2, 10, 10, 5, Glass.alpha(0x40000000, k));
        Glass.fill(g, tx + fw - 4, ty - 3, 10, 10, 5, Glass.alpha(0xFFFFFFFF, k));
        String v = s.display();
        txt(g, v, tx - 8 - tw(v), y + 7, Glass.alpha(SUB, k));
        sliders.add(new SliderHit(tx - 6, y, trackW + 12, ROW, s, tx, trackW));
    }

    private void drawSwitch(GuiGraphics g, int x, int y, float on) {
        if (on > 0.05f) {
            Glass.glow(g, x, y, 32, 16, 8, accent() & 0xFFFFFF, 4, on * k);
        }
        int track = Glass.lerp(Glass.alpha(0x55FFFFFF, k), Glass.alpha(accent(), 0.95f * k), on);
        Glass.fill(g, x, y, 32, 16, 8, track);
        Glass.stroke(g, x, y, 32, 16, 8, Glass.alpha(0x99FFFFFF, k));
        int kx = x + 2 + Math.round(on * 16);
        Glass.fill(g, kx, y + 3, 12, 12, 6, Glass.alpha(0x40000000, k));      // тень кружка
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
        txt(g, label, x + 12, y + 7, Glass.alpha(SUB, k));
        txt(g, value, x + w - 12 - tw(value), y + 7, Glass.alpha(TEXT, k));
    }

    private Card quickCard() {
        return new Card("quick", HEAD + 3 * ROW + 8, (g, x, y, w) -> {
            int ry = title(g, "Интерфейс", x, y);
            settingRow(g, Config.UI_OPACITY, x, ry, w);
            settingRow(g, Config.UI_ANIM, x, ry + ROW, w);
            // акцент: три цветных кружка
            int ay = ry + 2 * ROW;
            txt(g, "Цвет", x + 12, ay + 7, Glass.alpha(TEXT, k));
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
            txt(g, name, x + w - 12 - 3 * 22 - tw(name) - 4, ay + 7, Glass.alpha(SUB, k));
        });
    }

    private Card securityCard() {
        return new Card("security", HEAD + 3 * ROW + 8, (g, x, y, w) -> {
            int ry = title(g, "Защита по серверам", x, y);
            boolean ok = ServerGuard.allowed(Minecraft.getInstance());
            infoRow(g, "Модули", ok ? "доступны" : "выключены", x, ry, w);
            txt(g, "Только одиночная игра и allowedServers", x + 12, ry + ROW + 7, Glass.alpha(SUB, k));
            String list = fit("config/nexora.json: " + String.join(", ", Config.allowedServers), w - 24);
            txt(g, list, x + 12, ry + 2 * ROW + 7, Glass.alpha(SUB, k));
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
        if (tw(text) <= maxW) {
            return text;
        }
        String t = text;
        while (t.length() > 1 && tw(t + "...") > maxW) {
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
        if (closing || t < 0.9f) {
            return true; // пока идёт анимация, клики не обрабатываем
        }
        double mx = event.x();
        double my = event.y();
        searchFocused = false;
        listening = null;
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
    public boolean charTyped(CharacterEvent event) {
        if (searchFocused && search.length() < 24) {
            int cp = event.codepoint();
            if (cp >= 32 && cp != 127) {
                search += new String(Character.toChars(cp));
                scroll = 0;
            }
            return true;
        }
        return super.charTyped(event);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int key = event.key();
        if (listening != null) {
            if (key == InputConstants.KEY_ESCAPE) {
                listening.key = -1;
            } else if (key != InputConstants.KEY_RSHIFT) {
                listening.key = key;
            }
            listening = null;
            return true;
        }
        if (searchFocused) {
            if (key == InputConstants.KEY_BACKSPACE && !search.isEmpty()) {
                search = search.substring(0, search.length() - 1);
                scroll = 0;
            } else if (key == InputConstants.KEY_ESCAPE || key == InputConstants.KEY_RETURN) {
                searchFocused = false;
            }
            return true;
        }
        if (event.key() == InputConstants.KEY_RSHIFT) {
            NexoraClient.suppressReopen = true;
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }
}
