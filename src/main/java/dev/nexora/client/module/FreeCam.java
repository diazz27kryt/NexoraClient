package dev.nexora.client.module;

import com.mojang.authlib.GameProfile;
import dev.nexora.client.core.Category;
import dev.nexora.client.core.Module;
import dev.nexora.client.core.Move;
import dev.nexora.client.core.Setting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Свободная камера: игрок остаётся на месте, камера летает отдельно (WASD, пробел, Shift). */
public final class FreeCam extends Module {
    private final Setting speed = add(Setting.num("speed", "Скорость", 0.8, 0.2, 3.0, 0.1));
    private RemotePlayer cam;
    private Vec3 frozen;

    public FreeCam() {
        super("FreeCam", "Свободная камера, игрок стоит на месте", Category.VISUAL);
    }

    @Override
    protected void onEnable() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        ClientLevel level = mc.level;
        if (p == null || level == null) {
            return;
        }
        GameProfile profile = p.getGameProfile();
        cam = new RemotePlayer(level, profile);
        cam.copyPosition(p);
        cam.setYRot(p.getYRot());
        cam.setXRot(p.getXRot());
        cam.setOldPosAndRot();
        level.addEntity(cam);
        frozen = p.position();
        mc.setCameraEntity(cam);
    }

    @Override
    public void onPreTick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p != null && frozen != null) {
            p.setDeltaMovement(Vec3.ZERO);
            p.setPos(frozen.x, frozen.y, frozen.z);
        }
    }

    @Override
    public void onTick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || cam == null || mc.screen != null) {
            return;
        }
        Vec3 dir = Move.horizontalDir(mc);
        double vy = 0;
        if (mc.options.keyJump.isDown()) {
            vy += 1;
        }
        if (mc.options.keyShift.isDown()) {
            vy -= 1;
        }
        double s = speed.asDouble();
        cam.setOldPosAndRot();
        cam.setPos(cam.getX() + dir.x * s, cam.getY() + vy * s, cam.getZ() + dir.z * s);
        cam.setYRot(p.getYRot());
        cam.setXRot(p.getXRot());
    }

    @Override
    protected void onDisable() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            mc.setCameraEntity(mc.player);
        }
        if (cam != null) {
            cam.discard();
            cam = null;
        }
        frozen = null;
    }
}
