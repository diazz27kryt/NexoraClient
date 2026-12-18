package dev.nexora.client.module;

import dev.nexora.client.core.Category;
import dev.nexora.client.core.Module;
import dev.nexora.client.core.Setting;
import dev.nexora.client.util.Combat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;

/** В падении берёт булаву и бьёт цель под собой (удар с разгона). */
public final class AutoMace extends Module {
    private final Setting minFall = add(Setting.num("minFall", "Мин. высота падения", 2.0, 1.0, 20.0, 0.5));
    private final Setting range = add(Setting.num("range", "Дальность", 3.0, 2, 6, 0.5));
    private final Setting swap = add(Setting.bool("swap", "Брать булаву из хотбара", true));
    private final Setting back = add(Setting.bool("back", "Возвращать прошлый слот", true));
    private final Setting players = add(Setting.bool("players", "Игроки", true));
    private final Setting mobs = add(Setting.bool("mobs", "Мобы", true));

    private int prevSlot = -1;

    public AutoMace() {
        super("AutoMace", "Удар булавой в падении", Category.COMBAT);
    }

    @Override
    protected void onDisable() {
        prevSlot = -1;
    }

    @Override
    public void onTick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null || mc.gameMode == null || mc.screen != null) {
            return;
        }
        boolean falling = !p.onGround() && !p.isFallFlying() && p.fallDistance >= minFall.asDouble();
        if (!falling) {
            restore(p);
            return;
        }
        LivingEntity target = Combat.nearest(mc, range.asDouble(), players.asBool(), mobs.asBool());
        if (target == null) {
            return;
        }
        if (!Combat.isMace(p.getMainHandItem())) {
            int slot = swap.asBool() ? Combat.findHotbar(p, Combat::isMace) : -1;
            if (slot < 0) {
                return;
            }
            if (prevSlot < 0) {
                prevSlot = p.getInventory().getSelectedSlot();
            }
            Combat.select(p, slot);
        }
        mc.gameMode.attack(p, target);
        p.swing(InteractionHand.MAIN_HAND);
    }

    private void restore(LocalPlayer p) {
        if (prevSlot >= 0) {
            if (back.asBool()) {
                Combat.select(p, prevSlot);
            }
            prevSlot = -1;
        }
    }
}
