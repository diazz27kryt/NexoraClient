package dev.nexora.client.module;

import dev.nexora.client.core.Category;
import dev.nexora.client.core.Module;
import dev.nexora.client.core.Setting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;

/** Убирает урон от падения: сообщает серверу, что игрок на земле. */
public final class NoFall extends Module {
    private final Setting minFall = add(Setting.num("minFall", "Срабатывать с высоты (блоков)", 2.5, 1.0, 10.0, 0.5));

    public NoFall() {
        super("NoFall", "Без урона от падения", Category.MOVEMENT);
    }

    @Override
    public void onPreTick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || mc.getConnection() == null || p.isFallFlying() || p.getAbilities().flying) {
            return;
        }
        if (!p.onGround() && p.fallDistance > minFall.asDouble()) {
            mc.getConnection().send(new ServerboundMovePlayerPacket.StatusOnly(true, p.horizontalCollision));
            p.resetFallDistance();
        }
    }
}
