package dev.nexora.client.module;

import dev.nexora.client.core.Category;
import dev.nexora.client.core.Module;
import dev.nexora.client.core.Move;
import dev.nexora.client.core.Setting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

/** Полёт: ходьба в сторону взгляда, пробел вверх, приседание вниз. */
public final class Fly extends Module {
    private final Setting speed = add(Setting.num("speed", "Скорость", 0.6, 0.1, 2.0, 0.1));
    private final Setting vertical = add(Setting.num("vertical", "Вертикальная скорость", 0.5, 0.1, 2.0, 0.1));

    public Fly() {
        super("Fly", "Свободный полёт", Category.MOVEMENT);
    }

    @Override
    public void onTick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || p.isPassenger() || mc.screen != null) {
            return;
        }
        Vec3 dir = Move.horizontalDir(mc);
        double vy = 0;
        if (mc.options.keyJump.isDown()) {
            vy += vertical.asDouble();
        }
        if (mc.options.keyShift.isDown()) {
            vy -= vertical.asDouble();
        }
        p.setDeltaMovement(dir.x * speed.asDouble(), vy, dir.z * speed.asDouble());
        p.resetFallDistance();
    }
}
