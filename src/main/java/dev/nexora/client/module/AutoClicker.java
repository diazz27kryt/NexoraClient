package dev.nexora.client.module;

import dev.nexora.client.core.Category;
import dev.nexora.client.core.Module;
import dev.nexora.client.core.Setting;
import dev.nexora.client.util.Combat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;

import java.util.concurrent.ThreadLocalRandom;

/** Пока зажата левая кнопка и в прицеле сущность, бьёт с заданным CPS. */
public final class AutoClicker extends Module {
    private final Setting cps = add(Setting.num("cps", "Ударов в секунду", 10, 1, 20, 1));
    private final Setting jitter = add(Setting.num("jitter", "Разброс (%)", 20, 0, 50, 5));
    private final Setting cooldown = add(Setting.bool("cooldown", "Ждать кулдаун оружия", true));

    private double wait;

    public AutoClicker() {
        super("AutoClicker", "Автоклик при зажатой кнопке атаки", Category.COMBAT);
    }

    @Override
    public void onTick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || mc.gameMode == null || mc.screen != null || !mc.options.keyAttack.isDown()) {
            wait = 0;
            return;
        }
        if (wait > 0) {
            wait -= 1;
            return;
        }
        Entity e = Combat.crosshair(mc);
        if (e == null) {
            return;
        }
        if (cooldown.asBool() && p.getAttackStrengthScale(0.5f) < 1f) {
            return;
        }
        mc.gameMode.attack(p, e);
        p.swing(InteractionHand.MAIN_HAND);
        double ticks = 20.0 / cps.asDouble();
        double j = jitter.asDouble() / 100.0;
        wait = Math.max(0, ticks * (1 + ThreadLocalRandom.current().nextDouble(-j, j)) - 1);
    }
}
