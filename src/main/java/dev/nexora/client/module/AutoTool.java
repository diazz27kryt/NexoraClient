package dev.nexora.client.module;

import dev.nexora.client.core.Category;
import dev.nexora.client.core.Module;
import dev.nexora.client.core.Setting;
import dev.nexora.client.util.Combat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Пока ломаешь блок, берёт из хотбара самый быстрый для него инструмент
 * (топор, кирка, лопата, мотыга, ножницы). Когда отпустил кнопку, возвращает слот.
 */
public final class AutoTool extends Module {
    private final Setting back = add(Setting.bool("back", "Возвращать прошлый слот", true));
    private final Setting creative = add(Setting.bool("creative", "Работать в творческом режиме", false));

    private int prevSlot = -1;

    public AutoTool() {
        super("AutoTool", "Сам берёт нужный инструмент для блока", Category.WORLD);
    }

    @Override
    protected void onDisable() {
        prevSlot = -1;
    }

    @Override
    public void onTick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null || mc.screen != null) {
            return;
        }
        boolean mining = mc.options.keyAttack.isDown()
                && mc.hitResult instanceof BlockHitResult
                && mc.hitResult.getType() == HitResult.Type.BLOCK;
        if (!mining || (p.isCreative() && !creative.asBool())) {
            restore(p);
            return;
        }
        BlockState state = mc.level.getBlockState(((BlockHitResult) mc.hitResult).getBlockPos());
        if (state.isAir()) {
            return;
        }
        int bestSlot = -1;
        float best = speed(p.getInventory().getItem(p.getInventory().getSelectedSlot()), state);
        for (int i = 0; i < 9; i++) {
            float s = speed(p.getInventory().getItem(i), state);
            if (s > best + 0.01f) {
                best = s;
                bestSlot = i;
            }
        }
        if (bestSlot >= 0) {
            if (prevSlot < 0) {
                prevSlot = p.getInventory().getSelectedSlot();
            }
            Combat.select(p, bestSlot);
        }
    }

    private static float speed(ItemStack stack, BlockState state) {
        return stack.getDestroySpeed(state);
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
