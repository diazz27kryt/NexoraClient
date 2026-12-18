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
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Окружает игрока обсидианом с четырёх сторон (защита от кристаллов). */
public final class Surround extends Module {
    private final Setting perTick = add(Setting.num("perTick", "Блоков за тик", 2, 1, 4, 1));
    private final Setting onGroundOnly = add(Setting.bool("ground", "Только на земле", true));
    private final Setting back = add(Setting.bool("back", "Возвращать прошлый слот", true));

    public Surround() {
        super("Surround", "Обсидиан вокруг ног", Category.COMBAT);
    }

    @Override
    public void onTick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null || mc.gameMode == null || mc.screen != null) {
            return;
        }
        if (onGroundOnly.asBool() && !p.onGround()) {
            return;
        }
        int slot = Combat.findHotbar(p, s -> s.is(Items.OBSIDIAN));
        if (slot < 0) {
            return;
        }
        BlockPos feet = p.blockPosition();
        int placed = 0;
        int prev = p.getInventory().getSelectedSlot();
        for (Direction d : Direction.Plane.HORIZONTAL) {
            if (placed >= perTick.asDouble()) {
                break;
            }
            BlockPos pos = feet.relative(d);
            if (!mc.level.getBlockState(pos).canBeReplaced()) {
                continue;
            }
            BlockPos support = pos.below();
            if (mc.level.getBlockState(support).isAir()) {
                continue;
            }
            Combat.select(p, slot);
            Vec3 hit = Vec3.atCenterOf(support).add(0, 0.5, 0);
            mc.gameMode.useItemOn(p, InteractionHand.MAIN_HAND, new BlockHitResult(hit, Direction.UP, support, false));
            p.swing(InteractionHand.MAIN_HAND);
            placed++;
        }
        if (placed > 0 && back.asBool()) {
            Combat.select(p, prev);
        }
    }
}
