package dev.nexora.client.module;

import dev.nexora.client.Compat;
import dev.nexora.client.core.Category;
import dev.nexora.client.core.Module;
import dev.nexora.client.core.ModuleManager;
import dev.nexora.client.core.Setting;
import dev.nexora.client.util.KeyNames;
import dev.nexora.client.util.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Экранные панели: водяной знак, список модулей, список биндов, Target HUD, список эффектов. */
public final class Hud extends Module {
    private static final Identifier LOGO = Compat.id("textures/gui/logo.png");
    private final Setting watermark = add(Setting.bool("watermark", "Водяной знак", true));
    private final Setting arraylist = add(Setting.bool("arraylist", "Список модулей", true));
    private final Setting binds = add(Setting.bool("binds", "Список биндов", true));
    private final Setting target = add(Setting.bool("target", "Target HUD", true));
    private final Setting effects = add(Setting.bool("effects", "Список эффектов", true));

    public Hud() {
        super("HUD", "Водяной знак, списки модулей и биндов, Target HUD, эффекты", Category.HUD);
    }

    public static void render(GuiGraphics g) {
        Hud h = ModuleManager.get(Hud.class);
        Minecraft mc = Minecraft.getInstance();
        if (!h.isEnabled() || mc.player == null || mc.options.hideGui) {
            return;
        }
        int acc = Theme.accent();
        if (h.watermark.asBool()) {
            watermark(g, mc, acc);
        }
        if (h.arraylist.asBool()) {
            arraylist(g, mc, acc);
        }
        if (h.binds.asBool()) {
            bindList(g, mc, acc);
        }
        if (h.target.asBool()) {
            targetHud(g, mc, acc);
        }
        if (h.effects.asBool()) {
            effectList(g, mc, acc);
        }
    }

    private static void box(GuiGraphics g, int x, int y, int w, int h, int acc) {
        g.fill(x, y, x + w, y + h, 0x990B2A3D);
        g.fill(x, y, x + w, y + 1, 0x66FFFFFF);
        g.fill(x, y + h - 1, x + w, y + h, acc);
    }

    private static void watermark(GuiGraphics g, Minecraft mc, int acc) {
        String text = "NexoraClient  " + mc.getFps() + " FPS";
        int w = mc.font.width(text) + 30;
        box(g, 6, 6, w, 20, acc);
        g.blit(RenderPipelines.GUI_TEXTURED, LOGO, 8, 8, 0f, 0f, 16, 16, 256, 256, 256, 256);
        g.drawString(mc.font, text, 28, 12, 0xFFFFFFFF, false);
    }

    private static void arraylist(GuiGraphics g, Minecraft mc, int acc) {
        List<Module> on = new ArrayList<>();
        for (Module m : ModuleManager.ALL) {
            if (m.isEnabled() && !(m instanceof Hud)) {
                on.add(m);
            }
        }
        Font f = mc.font;
        on.sort(Comparator.comparingInt((Module m) -> f.width(m.name)).reversed());
        int sw = g.guiWidth();
        int y = 6;
        for (Module m : on) {
            int w = f.width(m.name) + 8;
            g.fill(sw - w - 6, y, sw - 6, y + 11, 0x990B2A3D);
            g.fill(sw - 6, y, sw - 4, y + 11, acc);
            g.drawString(f, m.name, sw - w - 2, y + 2, acc, false);
            y += 11;
        }
    }

    private static void bindList(GuiGraphics g, Minecraft mc, int acc) {
        List<Module> bound = new ArrayList<>();
        for (Module m : ModuleManager.ALL) {
            if (m.key >= 0 && !(m instanceof Hud)) {
                bound.add(m);
            }
        }
        if (bound.isEmpty()) {
            return;
        }
        Font f = mc.font;
        int w = 70;
        for (Module m : bound) {
            w = Math.max(w, f.width(m.name + "  [" + KeyNames.of(m.key) + "]") + 10);
        }
        int h = 14 + bound.size() * 11;
        int x = 6;
        int y = 34;
        box(g, x, y, w, h, acc);
        g.drawString(f, "Бинды", x + 4, y + 3, acc, false);
        int ry = y + 14;
        for (Module m : bound) {
            g.drawString(f, m.name + "  [" + KeyNames.of(m.key) + "]", x + 4, ry,
                    m.isEnabled() ? 0xFFFFFFFF : 0xFF8FB5C4, false);
            ry += 11;
        }
    }

    private static void targetHud(GuiGraphics g, Minecraft mc, int acc) {
        if (!(mc.crosshairPickEntity instanceof LivingEntity t) || !t.isAlive()) {
            return;
        }
        Font f = mc.font;
        int w = 120;
        int x = g.guiWidth() / 2 + 20;
        int y = g.guiHeight() / 2 + 20;
        box(g, x, y, w, 34, acc);
        g.drawString(f, t.getName().getString(), x + 5, y + 4, 0xFFFFFFFF, false);
        float hp = Math.max(0f, t.getHealth());
        float max = Math.max(1f, t.getMaxHealth());
        int bw = w - 10;
        g.fill(x + 5, y + 16, x + 5 + bw, y + 21, 0x66FFFFFF);
        g.fill(x + 5, y + 16, x + 5 + Math.round(bw * Math.min(1f, hp / max)), y + 21, acc);
        String info = (int) Math.ceil(hp) + " / " + (int) max + "   " + (int) mc.player.distanceTo(t) + "m";
        g.drawString(f, info, x + 5, y + 24, 0xFFA9D8E6, false);
    }

    private static void effectList(GuiGraphics g, Minecraft mc, int acc) {
        var list = mc.player.getActiveEffects();
        if (list.isEmpty()) {
            return;
        }
        Font f = mc.font;
        int y = g.guiHeight() - 14 - list.size() * 11;
        int x = g.guiWidth() - 130;
        box(g, x, y - 2, 124, list.size() * 11 + 4, acc);
        int ry = y;
        for (MobEffectInstance e : list) {
            String name = e.getEffect().value().getDisplayName().getString();
            if (e.getAmplifier() > 0) {
                name += " " + (e.getAmplifier() + 1);
            }
            String time;
            if (e.isInfiniteDuration()) {
                time = "inf";
            } else {
                int s = e.getDuration() / 20;
                time = (s / 60) + ":" + String.format(java.util.Locale.ROOT, "%02d", s % 60);
            }
            g.drawString(f, name, x + 4, ry, 0xFFFFFFFF, false);
            g.drawString(f, time, x + 120 - f.width(time), ry, 0xFFA9D8E6, false);
            ry += 11;
        }
    }
}
