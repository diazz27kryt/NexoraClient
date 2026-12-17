package dev.nexora.client.module;

import dev.nexora.client.core.Category;
import dev.nexora.client.core.Module;
import dev.nexora.client.core.Setting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;

/** Простая автоатака ближайшей цели, когда кулдаун оружия восстановился. */
public final class KillAura extends Module {
    private final Setting range = add(Setting.num("range", "Дальность", 3.0, 2, 6, 0.5));
    private final Setting players = add(Setting.bool("players", "Игроки", true));
    private final Setting mobs = add(Setting.bool("mobs", "Мобы", true));

    public KillAura() {
        super("KillAura", "Автоатака ближайшей цели", Category.COMBAT);
    }

    @Override
    public void onTick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null || mc.gameMode == null || mc.screen != null) {
            return;
        }
        if (p.getAttackStrengthScale(0.5f) < 1f) {
            return;
        }
        double best = range.asDouble() * range.asDouble();
        Entity target = null;
        for (Entity e : mc.level.entitiesForRendering()) {
            if (!valid(p, e)) {
                continue;
            }
            double d = p.distanceToSqr(e);
            if (d <= best && p.hasLineOfSight(e)) {
                best = d;
                target = e;
            }
        }
        if (target != null) {
            mc.gameMode.attack(p, target);
            p.swing(InteractionHand.MAIN_HAND);
        }
    }

    private boolean valid(LocalPlayer self, Entity e) {
        if (e == self || !(e instanceof LivingEntity) || e instanceof ArmorStand || !e.isAlive()) {
            return false;
        }
        if (e instanceof Player pl) {
            return players.asBool() && !pl.isSpectator();
        }
        return mobs.asBool() && e instanceof Mob;
    }
}
