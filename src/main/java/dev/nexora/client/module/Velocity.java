package dev.nexora.client.module;

import dev.nexora.client.core.Category;
import dev.nexora.client.core.Module;
import dev.nexora.client.core.Setting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

/** Уменьшает отбрасывание. Миксин ClientPacketListener вызывает before/after вокруг пакета движения. */
public final class Velocity extends Module {
    private final Setting horizontal = add(Setting.num("horizontal", "Горизонталь (%)", 0, 0, 100, 5));
    private final Setting vertical = add(Setting.num("vertical", "Вертикаль (%)", 0, 0, 100, 5));

    private Vec3 before;

    public Velocity() {
        super("Velocity", "Уменьшает отбрасывание", Category.COMBAT);
    }

    public void before(Minecraft mc) {
        LocalPlayer p = mc.player;
        before = isEnabled() && p != null ? p.getDeltaMovement() : null;
    }

    public void after(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (before == null || p == null) {
            return;
        }
        Vec3 now = p.getDeltaMovement();
        if (!now.equals(before)) { // пакет изменил именно нашего игрока
            double h = horizontal.asDouble() / 100.0;
            double v = vertical.asDouble() / 100.0;
            p.setDeltaMovement(before.x + (now.x - before.x) * h,
                    before.y + (now.y - before.y) * v,
                    before.z + (now.z - before.z) * h);
        }
        before = null;
    }
}
