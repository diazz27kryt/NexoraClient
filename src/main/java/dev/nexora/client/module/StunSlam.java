package dev.nexora.client.module;

import dev.nexora.client.core.Category;
import dev.nexora.client.core.Module;
import dev.nexora.client.core.Setting;
import dev.nexora.client.util.Combat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;

/**
 * Комбо в падении: топор оглушает (сбивает щит), следующим ударом булава.
 * Если щита нет, сразу бьёт булавой.
 */
public final class StunSlam extends Module {
    private final Setting minFall = add(Setting.num("minFall", "Мин. высота падения", 2.0, 1.0, 20.0, 0.5));
    private final Setting range = add(Setting.num("range", "Дальность", 3.0, 2, 6, 0.5));
    private final Setting back = add(Setting.bool("back", "Возвращать прошлый слот", true));

    private enum Stage { IDLE, AXE_SELECTED, MACE_SELECTED }

    private Stage stage = Stage.IDLE;
    private int prevSlot = -1;

    public StunSlam() {
        super("StunSlam", "Топор оглушает, булава добивает в падении", Category.COMBAT);
    }

    @Override
    protected void onDisable() {
        stage = Stage.IDLE;
        prevSlot = -1;
    }

    @Override
    public void onTick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null || mc.gameMode == null || mc.screen != null) {
            return;
        }
        boolean falling = !p.onGround() && !p.isFallFlying() && p.fallDistance >= minFall.asDouble();
        LivingEntity t = Combat.nearest(mc, range.asDouble(), true, false);
        if (!falling || t == null) {
            reset(p);
            return;
        }
        int axe = Combat.findHotbar(p, Combat::isAxe);
        int mace = Combat.findHotbar(p, Combat::isMace);
        if (mace < 0) {
            return;
        }
        if (prevSlot < 0) {
            prevSlot = p.getInventory().getSelectedSlot();
        }
        switch (stage) {
            case IDLE -> {
                if (t.isBlocking() && axe >= 0) {
                    Combat.select(p, axe);
                    stage = Stage.AXE_SELECTED;
                } else {
                    Combat.select(p, mace);
                    stage = Stage.MACE_SELECTED;
                }
            }
            case AXE_SELECTED -> {
                mc.gameMode.attack(p, t);
                p.swing(InteractionHand.MAIN_HAND);
                Combat.select(p, mace);
                stage = Stage.MACE_SELECTED;
            }
            case MACE_SELECTED -> {
                if (!t.isBlocking()) {
                    mc.gameMode.attack(p, t);
                    p.swing(InteractionHand.MAIN_HAND);
                    reset(p);
                }
            }
        }
    }

    private void reset(LocalPlayer p) {
        if (stage != Stage.IDLE && back.asBool() && prevSlot >= 0) {
            Combat.select(p, prevSlot);
        }
        stage = Stage.IDLE;
        prevSlot = -1;
    }
}
