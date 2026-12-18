package dev.nexora.client.module;

import dev.nexora.client.core.Category;
import dev.nexora.client.core.Module;
import dev.nexora.client.core.Setting;
import dev.nexora.client.util.Combat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/**
 * Наведение лука и арбалета с упреждением: учитывает скорость цели, гравитацию и сопротивление стрелы.
 * Работает, пока игрок натягивает лук или держит заряженный арбалет.
 */
public final class BowAimbot extends Module {
    private final Setting range = add(Setting.num("range", "Дальность", 40, 10, 80, 5));
    private final Setting fov = add(Setting.num("fov", "Угол захвата (°)", 90, 20, 180, 10));
    private final Setting predict = add(Setting.bool("predict", "Упреждение", true));
    private final Setting players = add(Setting.bool("players", "Игроки", true));
    private final Setting mobs = add(Setting.bool("mobs", "Мобы", true));

    public BowAimbot() {
        super("BowAimbot", "Наведение лука с упреждением", Category.COMBAT);
    }

    @Override
    public void onPreTick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null || mc.screen != null) {
            return;
        }
        ItemStack held = p.getUseItem();
        boolean bow = p.isUsingItem() && held.is(Items.BOW);
        boolean crossbow = p.getMainHandItem().is(Items.CROSSBOW) && net.minecraft.world.item.CrossbowItem.isCharged(p.getMainHandItem());
        if (!bow && !crossbow) {
            return;
        }
        float power = 3.0f;
        if (bow) {
            float f = p.getTicksUsingItem() / 20.0f;
            f = (f * f + f * 2.0f) / 3.0f;
            power = Math.min(f, 1.0f) * 3.0f;
            if (power < 0.5f) {
                return;
            }
        }
        LivingEntity t = pick(mc, p);
        if (t == null) {
            return;
        }
        Vec3 eye = p.getEyePosition();
        Vec3 aim = t.getBoundingBox().getCenter();
        if (predict.asBool()) {
            Vec3 vel = new Vec3(t.getX() - t.xo, t.getY() - t.yo, t.getZ() - t.zo);
            double t0 = eye.distanceTo(aim) / power;
            for (int i = 0; i < 3; i++) {
                Vec3 future = aim.add(vel.scale(t0));
                t0 = eye.distanceTo(future) / power;
            }
            aim = aim.add(vel.scale(t0));
        }
        double dx = aim.x - eye.x;
        double dz = aim.z - eye.z;
        double flat = Math.sqrt(dx * dx + dz * dz);
        float yaw = (float) (Mth.atan2(dz, dx) * 57.2957763671875) - 90f;
        float pitch = solvePitch(flat, aim.y - eye.y, power);
        p.setYRot(yaw);
        p.setXRot(pitch);
    }

    private LivingEntity pick(Minecraft mc, LocalPlayer p) {
        double best = Double.MAX_VALUE;
        LivingEntity target = null;
        for (Entity e : mc.level.entitiesForRendering()) {
            if (!Combat.validTarget(p, e, players.asBool(), mobs.asBool())) {
                continue;
            }
            double d = p.distanceTo(e);
            if (d > range.asDouble() || !p.hasLineOfSight(e)) {
                continue;
            }
            Vec3 eye = p.getEyePosition();
            Vec3 c = e.getBoundingBox().getCenter();
            float yawTo = (float) (Mth.atan2(c.z - eye.z, c.x - eye.x) * 57.2957763671875) - 90f;
            if (Math.abs(Mth.wrapDegrees(yawTo - p.getYRot())) > fov.asFloat() / 2f) {
                continue;
            }
            if (d < best) {
                best = d;
                target = (LivingEntity) e;
            }
        }
        return target;
    }

    /** Подбирает угол по симуляции полёта стрелы: gravity 0.05, сопротивление 0.99 за тик. */
    private static float solvePitch(double flat, double dy, float v) {
        float bestPitch = 0;
        double bestErr = Double.MAX_VALUE;
        for (float pitch = -80f; pitch <= 80f; pitch += 0.5f) {
            double rad = Math.toRadians(pitch);
            double vx = Math.cos(rad) * v;
            double vy = -Math.sin(rad) * v;
            double x = 0;
            double y = 0;
            for (int i = 0; i < 120; i++) {
                x += vx;
                y += vy;
                vx *= 0.99;
                vy = vy * 0.99 - 0.05;
                if (x >= flat) {
                    double err = Math.abs(y - dy);
                    if (err < bestErr) {
                        bestErr = err;
                        bestPitch = pitch;
                    }
                    break;
                }
            }
        }
        return bestPitch;
    }
}
