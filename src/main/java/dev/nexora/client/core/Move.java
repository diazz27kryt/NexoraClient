package dev.nexora.client.core;

import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

/** Направление движения по нажатым клавишам (на телефоне их нажимает виртуальный джойстик). */
public final class Move {
    private Move() {
    }

    /** Нормализованный горизонтальный вектор или Vec3.ZERO, если игрок не двигается. */
    public static Vec3 horizontalDir(Minecraft mc) {
        double yaw = Math.toRadians(mc.player.getYRot());
        double sin = Math.sin(yaw);
        double cos = Math.cos(yaw);
        double x = 0;
        double z = 0;
        if (mc.options.keyUp.isDown()) {
            x += -sin;
            z += cos;
        }
        if (mc.options.keyDown.isDown()) {
            x -= -sin;
            z -= cos;
        }
        if (mc.options.keyLeft.isDown()) {
            x += cos;
            z += sin;
        }
        if (mc.options.keyRight.isDown()) {
            x -= cos;
            z -= sin;
        }
        double len = Math.sqrt(x * x + z * z);
        if (len < 1.0E-6) {
            return Vec3.ZERO;
        }
        return new Vec3(x / len, 0, z / len);
    }
}
