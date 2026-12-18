package dev.nexora.client.util;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.function.Predicate;

/** Общие помощники для боевых модулей. */
public final class Combat {
    private Combat() {
    }

    public static boolean isMace(ItemStack s) {
        return s.is(Items.MACE);
    }

    public static boolean isAxe(ItemStack s) {
        return s.is(ItemTags.AXES);
    }

    /** Слот хотбара (0-8) с подходящим предметом или -1. */
    public static int findHotbar(LocalPlayer p, Predicate<ItemStack> test) {
        for (int i = 0; i < 9; i++) {
            if (test.test(p.getInventory().getItem(i))) {
                return i;
            }
        }
        return -1;
    }

    public static void select(LocalPlayer p, int slot) {
        if (slot >= 0 && slot < 9 && p.getInventory().getSelectedSlot() != slot) {
            p.getInventory().setSelectedSlot(slot);
        }
    }

    public static boolean validTarget(LocalPlayer self, Entity e, boolean players, boolean mobs) {
        if (e == self || !(e instanceof LivingEntity) || e instanceof ArmorStand || !e.isAlive()) {
            return false;
        }
        if (e instanceof Player pl) {
            return players && !pl.isSpectator();
        }
        return mobs && e instanceof Mob;
    }

    /** Ближайшая подходящая цель в радиусе (с прямой видимостью) или null. */
    public static LivingEntity nearest(Minecraft mc, double range, boolean players, boolean mobs) {
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null) {
            return null;
        }
        double best = range * range;
        LivingEntity target = null;
        for (Entity e : mc.level.entitiesForRendering()) {
            if (!validTarget(p, e, players, mobs)) {
                continue;
            }
            double d = p.distanceToSqr(e);
            if (d <= best && p.hasLineOfSight(e)) {
                best = d;
                target = (LivingEntity) e;
            }
        }
        return target;
    }

    /** Сущность под прицелом или null. */
    public static Entity crosshair(Minecraft mc) {
        HitResult hr = mc.hitResult;
        if (hr instanceof EntityHitResult ehr && hr.getType() == HitResult.Type.ENTITY) {
            return ehr.getEntity();
        }
        return null;
    }
}
