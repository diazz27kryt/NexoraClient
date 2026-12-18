package dev.nexora.client.module;

import dev.nexora.client.core.Category;
import dev.nexora.client.core.Module;
import dev.nexora.client.core.Setting;
import dev.nexora.client.util.Combat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;

/** Бьёт сам, когда в прицеле подходящая цель и восстановился кулдаун. */
public final class TriggerBot extends Module {
    private final Setting players = add(Setting.bool("players", "Игроки", true));
    private final Setting mobs = add(Setting.bool("mobs", "Мобы", true));
    private final Setting critOnly = add(Setting.bool("critOnly", "Только критами (в падении)", false));

    public TriggerBot() {
        super("TriggerBot", "Автоудар по цели в прицеле", Category.COMBAT);
    }

    @Override
    public void onTick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || mc.gameMode == null || mc.screen != null) {
            return;
        }
        Entity e = Combat.crosshair(mc);
        if (e == null || !Combat.validTarget(p, e, players.asBool(), mobs.asBool())) {
            return;
        }
        if (p.getAttackStrengthScale(0.5f) < 1f) {
            return;
        }
        if (critOnly.asBool() && (p.onGround() || p.fallDistance <= 0f)) {
            return;
        }
        mc.gameMode.attack(p, e);
        p.swing(InteractionHand.MAIN_HAND);
    }
}
