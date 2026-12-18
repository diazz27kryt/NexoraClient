package dev.nexora.client.module;

import dev.nexora.client.core.Category;
import dev.nexora.client.core.Module;
import dev.nexora.client.core.ModuleManager;
import dev.nexora.client.core.Setting;
import dev.nexora.client.util.Projector;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;

/** Крупные подписи над игроками (и мобами): ник, здоровье и дальность, видны сквозь стены. */
public final class Nametags extends Module {
    private final Setting mobs = add(Setting.bool("mobs", "Показывать мобов", false));
    private final Setting dist = add(Setting.num("dist", "Дальность", 64, 8, 128, 8));

    public Nametags() {
        super("Nametags", "Ник, здоровье и расстояние над целью", Category.VISUAL);
    }

    public static void render(GuiGraphics g, Projector pr) {
        Nametags m = ModuleManager.get(Nametags.class);
        if (!m.isEnabled()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        double max = m.dist.asDouble() * m.dist.asDouble();
        for (Entity e : mc.level.entitiesForRendering()) {
            if (e == mc.player || e == mc.getCameraEntity() || !(e instanceof LivingEntity le) || e instanceof ArmorStand
                    || !e.isAlive() || e.distanceToSqr(pr.cam) > max) {
                continue;
            }
            if (!(e instanceof Player) && !m.mobs.asBool()) {
                continue;
            }
            double[] s = pr.project(e.getX(), e.getY() + e.getBbHeight() + 0.35, e.getZ());
            if (s == null) {
                continue;
            }
            String text = e.getName().getString() + "  " + (int) Math.ceil(le.getHealth()) + " HP  "
                    + (int) Math.sqrt(e.distanceToSqr(pr.cam)) + "m";
            int w = mc.font.width(text);
            int x = (int) s[0] - w / 2;
            int y = (int) s[1] - 10;
            g.fill(x - 3, y - 2, x + w + 3, y + 10, 0x99000000);
            g.fill(x - 3, y + 9, x + w + 3, y + 10, 0xFF2FE3D6);
            g.drawString(mc.font, text, x, y, 0xFFFFFFFF, false);
        }
    }
}
