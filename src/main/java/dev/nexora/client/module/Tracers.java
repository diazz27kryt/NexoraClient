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
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;

/** Линии от нижнего центра экрана к игрокам и мобам. */
public final class Tracers extends Module {
    private final Setting players = add(Setting.bool("players", "Игроки", true));
    private final Setting mobs = add(Setting.bool("mobs", "Мобы", true));
    private final Setting dist = add(Setting.num("dist", "Дальность", 48, 8, 128, 8));

    public Tracers() {
        super("Tracers", "Линии к сущностям", Category.VISUAL);
    }

    public static void render(GuiGraphics g, Projector pr) {
        Tracers m = ModuleManager.get(Tracers.class);
        if (!m.isEnabled()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        double max = m.dist.asDouble() * m.dist.asDouble();
        for (Entity e : mc.level.entitiesForRendering()) {
            if (e == mc.player || e == mc.getCameraEntity() || !(e instanceof LivingEntity) || e instanceof ArmorStand
                    || !e.isAlive() || e.distanceToSqr(pr.cam) > max) {
                continue;
            }
            boolean isPlayer = e instanceof Player;
            if (isPlayer ? !m.players.asBool() : !m.mobs.asBool()) {
                continue;
            }
            double[] s = pr.project(e.getX(), e.getY() + e.getBbHeight() / 2.0, e.getZ());
            if (s == null) {
                continue;
            }
            int color = isPlayer ? 0xFF2FE3D6 : (e instanceof Enemy ? 0xFFFF5555 : 0xFF77FF77);
            Projector.line(g, pr.sw / 2.0, pr.sh, s[0], s[1], color);
        }
    }
}
