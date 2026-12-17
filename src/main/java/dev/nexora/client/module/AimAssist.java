package dev.nexora.client.module;

import dev.nexora.client.core.Category;
import dev.nexora.client.core.Module;
import dev.nexora.client.core.Setting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Помощь с наведением: после удара по игроку или мобу плавно подруливает на эту цель.
 * Не делает всё за игрока: поворот за тик ограничен (жёстко не более 35°),
 * при движении мышью или пальцем помощь сразу ставится на паузу.
 */
public final class AimAssist extends Module {
    public static final float HARD_LIMIT = 35f;

    private final Setting maxStep = add(Setting.num("maxStep", "Макс. поворот за тик (°)", 15, 1, 35, 1));
    private final Setting smooth = add(Setting.num("smooth", "Плавность", 0.30, 0.05, 1.0, 0.05));
    private final Setting range = add(Setting.num("range", "Дальность", 4.5, 2, 8, 0.5));
    private final Setting fov = add(Setting.num("fov", "Угол захвата (°)", 100, 30, 180, 10));
    private final Setting hold = add(Setting.num("hold", "Держать после удара (сек)", 3, 1, 10, 1));
    private final Setting players = add(Setting.bool("players", "Игроки", true));
    private final Setting mobs = add(Setting.bool("mobs", "Мобы", true));
    private final Setting needLos = add(Setting.bool("los", "Только в прямой видимости", true));

    private Entity target;
    private int ticksLeft;
    private int pause;
    private boolean hasLast;
    private float lastYaw;
    private float lastPitch;

    public AimAssist() {
        super("AimAssist", "После удара помогает наводиться на цель", Category.COMBAT);
    }

    @Override
    protected void onDisable() {
        target = null;
        hasLast = false;
        pause = 0;
    }

    /** Вызывается при ударе игрока по сущности. */
    public void onAttack(Entity e) {
        if (!isEnabled() || !(e instanceof LivingEntity) || e instanceof ArmorStand) {
            return;
        }
        if (e instanceof Player ? !players.asBool() : !(mobs.asBool() && e instanceof Mob)) {
            return;
        }
        target = e;
        ticksLeft = Math.max(1, Math.round(hold.asFloat() * 20f));
        pause = 0;
    }

    @Override
    public void onTick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || mc.screen != null) {
            return;
        }
        if (target == null) {
            hasLast = false;
            return;
        }
        ticksLeft--;
        if (!target.isAlive() || target.isRemoved() || target.level() != p.level() || ticksLeft <= 0) {
            target = null;
            hasLast = false;
            return;
        }

        // игрок сам двигает камеру: не мешаем
        if (hasLast) {
            float movedYaw = Math.abs(Mth.wrapDegrees(p.getYRot() - lastYaw));
            float movedPitch = Math.abs(p.getXRot() - lastPitch);
            if (movedYaw > 0.01f || movedPitch > 0.01f) {
                pause = 10;
            }
        }
        if (pause > 0) {
            pause--;
            remember(p);
            return;
        }

        Vec3 eye = p.getEyePosition();
        Vec3 aim = target.getBoundingBox().getCenter();
        double dx = aim.x - eye.x;
        double dy = aim.y - eye.y;
        double dz = aim.z - eye.z;
        double flat = Math.sqrt(dx * dx + dz * dz);
        double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (dist > range.asDouble() || (needLos.asBool() && !p.hasLineOfSight(target))) {
            remember(p);
            return;
        }

        float yawTarget = (float) (Mth.atan2(dz, dx) * 57.2957763671875) - 90f;
        float pitchTarget = (float) (-(Mth.atan2(dy, flat) * 57.2957763671875));
        float deltaYaw = Mth.wrapDegrees(yawTarget - p.getYRot());
        float deltaPitch = pitchTarget - p.getXRot();

        // цель должна быть примерно перед игроком
        if (Math.hypot(deltaYaw, deltaPitch) > fov.asFloat() / 2f) {
            remember(p);
            return;
        }

        float limit = Math.min(HARD_LIMIT, maxStep.asFloat());
        float stepYaw = Mth.clamp(deltaYaw * smooth.asFloat(), -limit, limit);
        float stepPitch = Mth.clamp(deltaPitch * smooth.asFloat(), -limit, limit);
        p.setYRot(p.getYRot() + stepYaw);
        p.setXRot(Mth.clamp(p.getXRot() + stepPitch, -90f, 90f));
        remember(p);
    }

    private void remember(LocalPlayer p) {
        lastYaw = p.getYRot();
        lastPitch = p.getXRot();
        hasLast = true;
    }
}
