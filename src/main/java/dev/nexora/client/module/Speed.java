package dev.nexora.client.module;

import dev.nexora.client.core.Category;
import dev.nexora.client.core.Module;
import dev.nexora.client.core.ModuleManager;
import dev.nexora.client.core.Move;
import dev.nexora.client.core.Setting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

/** Ускорение ходьбы: горизонтальная скорость в блоках за тик, пока игрок двигается. */
public final class Speed extends Module {
    private final Setting speed = add(Setting.num("speed", "Скорость (блоков/тик)", 0.35, 0.1, 1.0, 0.05));

    public Speed() {
        super("Speed", "Ускоренный бег", Category.MOVEMENT);
    }

    @Override
    public void onTick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || p.isPassenger() || p.isInWater() || p.isInLava() || mc.screen != null) {
            return;
        }
        if (ModuleManager.get(Fly.class).isEnabled()) {
            return;
        }
        Vec3 dir = Move.horizontalDir(mc);
        if (dir == Vec3.ZERO) {
            return;
        }
        Vec3 v = p.getDeltaMovement();
        p.setDeltaMovement(dir.x * speed.asDouble(), v.y, dir.z * speed.asDouble());
    }
}
