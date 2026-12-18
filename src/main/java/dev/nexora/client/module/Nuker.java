package dev.nexora.client.module;

import dev.nexora.client.core.Category;
import dev.nexora.client.core.Module;
import dev.nexora.client.core.Setting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.state.BlockState;

/** Ломает ближайшие блоки вокруг игрока по одному за тик. */
public final class Nuker extends Module {
    private final Setting radius = add(Setting.num("radius", "Радиус", 3, 1, 5, 1));
    private BlockPos target;

    public Nuker() {
        super("Nuker", "Автоматически ломает блоки вокруг", Category.WORLD);
    }

    private static boolean breakable(Minecraft mc, BlockPos pos) {
        BlockState st = mc.level.getBlockState(pos);
        return !st.isAir() && st.getFluidState().isEmpty() && st.getDestroySpeed(mc.level, pos) >= 0;
    }

    @Override
    public void onTick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null || mc.gameMode == null || mc.screen != null) {
            return;
        }
        if (target != null && breakable(mc, target) && p.getEyePosition().distanceToSqr(target.getCenter()) <= 36) {
            mc.gameMode.continueDestroyBlock(target, Direction.UP);
            p.swing(InteractionHand.MAIN_HAND);
            return;
        }
        target = null;
        int r = radius.asDouble() > 0 ? (int) radius.asDouble() : 1;
        BlockPos base = p.blockPosition();
        double best = Double.MAX_VALUE;
        for (int x = -r; x <= r; x++) {
            for (int y = -r; y <= r + 1; y++) {
                for (int z = -r; z <= r; z++) {
                    BlockPos pos = base.offset(x, y, z);
                    if (!breakable(mc, pos)) {
                        continue;
                    }
                    double d = p.getEyePosition().distanceToSqr(pos.getCenter());
                    if (d < best && d <= r * r + 4) {
                        best = d;
                        target = pos;
                    }
                }
            }
        }
        if (target != null) {
            mc.gameMode.startDestroyBlock(target, Direction.UP);
            p.swing(InteractionHand.MAIN_HAND);
        }
    }

    @Override
    protected void onDisable() {
        target = null;
    }
}
