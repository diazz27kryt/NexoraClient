package dev.nexora.client.module;

import dev.nexora.client.core.Category;
import dev.nexora.client.core.Module;
import dev.nexora.client.core.Setting;
import dev.nexora.client.util.Combat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Кристалл-PvP: ставит кристалл на обсидиан/бедрок рядом с целью и взрывает кристаллы рядом с ней.
 * Кристаллы ближе заданной дистанции к тебе не трогает, чтобы не взорвать себя.
 */
public final class AutoCrystal extends Module {
    private final Setting targetRange = add(Setting.num("target", "Дальность цели", 8, 3, 12, 1));
    private final Setting placeRange = add(Setting.num("place", "Дальность установки", 4.5, 2, 6, 0.5));
    private final Setting breakRange = add(Setting.num("break", "Дальность взрыва", 4.5, 2, 6, 0.5));
    private final Setting safe = add(Setting.num("safe", "Мин. дистанция кристалла до тебя", 3.5, 1, 6, 0.5));
    private final Setting delay = add(Setting.num("delay", "Задержка (тиков)", 2, 0, 10, 1));
    private final Setting place = add(Setting.bool("placeOn", "Ставить кристаллы", true));
    private final Setting swap = add(Setting.bool("swap", "Брать кристалл из хотбара", true));

    private int cooldown;

    public AutoCrystal() {
        super("AutoCrystal", "Ставит и взрывает кристаллы у цели", Category.COMBAT);
    }

    @Override
    public void onTick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null || mc.gameMode == null || mc.screen != null) {
            return;
        }
        if (cooldown > 0) {
            cooldown--;
            return;
        }
        LivingEntity target = Combat.nearest(mc, targetRange.asDouble(), true, false);
        if (target == null) {
            return;
        }
        // 1. взрываем кристалл рядом с целью
        EndCrystal crystal = findCrystal(mc, p, target);
        if (crystal != null) {
            mc.gameMode.attack(p, crystal);
            p.swing(InteractionHand.MAIN_HAND);
            cooldown = (int) delay.asDouble();
            return;
        }
        // 2. ставим новый
        if (!place.asBool()) {
            return;
        }
        BlockPos spot = findSpot(mc, p, target);
        if (spot == null) {
            return;
        }
        int slot = Combat.findHotbar(p, s -> s.is(Items.END_CRYSTAL));
        if (slot < 0) {
            return;
        }
        if (!p.getMainHandItem().is(Items.END_CRYSTAL)) {
            if (!swap.asBool()) {
                return;
            }
            Combat.select(p, slot);
        }
        Vec3 hit = Vec3.atCenterOf(spot).add(0, 0.5, 0);
        mc.gameMode.useItemOn(p, InteractionHand.MAIN_HAND, new BlockHitResult(hit, Direction.UP, spot, false));
        p.swing(InteractionHand.MAIN_HAND);
        cooldown = (int) delay.asDouble();
    }

    private EndCrystal findCrystal(Minecraft mc, LocalPlayer p, LivingEntity target) {
        EndCrystal best = null;
        double bestD = Double.MAX_VALUE;
        for (Entity e : mc.level.entitiesForRendering()) {
            if (!(e instanceof EndCrystal c) || !c.isAlive()) {
                continue;
            }
            if (p.distanceTo(c) > breakRange.asDouble() || p.distanceTo(c) < safe.asDouble()) {
                continue;
            }
            double d = c.distanceTo(target);
            if (d <= 6.0 && d < bestD) {
                bestD = d;
                best = c;
            }
        }
        return best;
    }

    private BlockPos findSpot(Minecraft mc, LocalPlayer p, LivingEntity target) {
        BlockPos base = target.blockPosition();
        BlockPos best = null;
        double bestD = Double.MAX_VALUE;
        int r = 3;
        for (int dx = -r; dx <= r; dx++) {
            for (int dy = -2; dy <= 1; dy++) {
                for (int dz = -r; dz <= r; dz++) {
                    BlockPos pos = base.offset(dx, dy, dz);
                    if (!mc.level.getBlockState(pos).is(Blocks.OBSIDIAN) && !mc.level.getBlockState(pos).is(Blocks.BEDROCK)) {
                        continue;
                    }
                    BlockPos up1 = pos.above();
                    BlockPos up2 = pos.above(2);
                    if (!mc.level.getBlockState(up1).isAir() || !mc.level.getBlockState(up2).isAir()) {
                        continue;
                    }
                    Vec3 c = Vec3.atCenterOf(pos).add(0, 0.5, 0);
                    if (p.getEyePosition().distanceTo(c) > placeRange.asDouble() || c.distanceTo(p.position()) < safe.asDouble()) {
                        continue;
                    }
                    if (!mc.level.getEntitiesOfClass(Entity.class, new AABB(up1).expandTowards(0, 1, 0)).isEmpty()) {
                        continue;
                    }
                    double d = c.distanceTo(target.position());
                    if (d < bestD) {
                        bestD = d;
                        best = pos;
                    }
                }
            }
        }
        return best;
    }
}
