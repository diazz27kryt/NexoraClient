package dev.nexora.client.module;

import dev.nexora.client.core.Category;
import dev.nexora.client.core.Module;
import dev.nexora.client.core.Setting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Ставит блок под ноги при ходьбе: берёт блок из хотбара и возвращает прежний слот при выключении. */
public final class Scaffold extends Module {
    private final Setting swing = add(Setting.bool("swing", "Взмах рукой", true));
    private int prevSlot = -1;

    public Scaffold() {
        super("Scaffold", "Автоматически ставит блоки под ногами", Category.WORLD);
    }

    @Override
    public void onPreTick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null || mc.gameMode == null || mc.screen != null) {
            return;
        }
        BlockPos pos = p.blockPosition().below();
        if (!mc.level.getBlockState(pos).canBeReplaced()) {
            return;
        }
        int slot = -1;
        for (int i = 0; i < 9; i++) {
            if (p.getInventory().getItem(i).getItem() instanceof BlockItem) {
                slot = i;
                break;
            }
        }
        if (slot < 0) {
            return;
        }
        for (Direction d : Direction.values()) {
            BlockPos nb = pos.relative(d);
            if (mc.level.getBlockState(nb).isAir() || mc.level.getBlockState(nb).canBeReplaced()) {
                continue;
            }
            if (prevSlot < 0) {
                prevSlot = p.getInventory().getSelectedSlot();
            }
            p.getInventory().setSelectedSlot(slot);
            Direction face = d.getOpposite();
            Vec3 hitPos = Vec3.atCenterOf(nb).add(face.getStepX() * 0.5, face.getStepY() * 0.5, face.getStepZ() * 0.5);
            mc.gameMode.useItemOn(p, InteractionHand.MAIN_HAND, new BlockHitResult(hitPos, face, nb, false));
            if (swing.asBool()) {
                p.swing(InteractionHand.MAIN_HAND);
            }
            return;
        }
    }

    @Override
    protected void onDisable() {
        Minecraft mc = Minecraft.getInstance();
        if (prevSlot >= 0 && mc.player != null) {
            mc.player.getInventory().setSelectedSlot(prevSlot);
        }
        prevSlot = -1;
    }
}
