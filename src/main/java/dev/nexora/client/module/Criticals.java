package dev.nexora.client.module;

import dev.nexora.client.core.Category;
import dev.nexora.client.core.Module;
import dev.nexora.client.core.Setting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;

/**
 * Крит с земли: перед ударом шлёт серверу мини-прыжок (пакеты позиции).
 * Вызывается миксином MultiPlayerGameMode.attack.
 */
public final class Criticals extends Module {
    private final Setting skipSprint = add(Setting.bool("sprintOff", "Не при беге", false));

    public Criticals() {
        super("Criticals", "Критические удары с земли", Category.COMBAT);
    }

    public void beforeAttack(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (!isEnabled() || p == null || mc.getConnection() == null) {
            return;
        }
        if (!p.onGround() || p.isInWater() || p.isInLava() || p.onClimbable() || p.isPassenger()) {
            return;
        }
        if (skipSprint.asBool() && p.isSprinting()) {
            return;
        }
        double x = p.getX();
        double y = p.getY();
        double z = p.getZ();
        boolean hc = p.horizontalCollision;
        mc.getConnection().send(new ServerboundMovePlayerPacket.Pos(x, y + 0.0625, z, false, hc));
        mc.getConnection().send(new ServerboundMovePlayerPacket.Pos(x, y, z, false, hc));
    }
}
