package dev.nexora.client.module;

import dev.nexora.client.core.Category;
import dev.nexora.client.core.Module;
import dev.nexora.client.core.ModuleManager;
import dev.nexora.client.core.Setting;
import dev.nexora.client.util.Projector;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/** Подсветка руд сквозь стены: ищет руду рядом и рисует поверх экрана цветные рамки. */
public final class XRay extends Module {
    private final Setting radius = add(Setting.num("radius", "Радиус поиска", 16, 8, 32, 4));
    private final Setting diamond = add(Setting.bool("diamond", "Алмазы", true));
    private final Setting emerald = add(Setting.bool("emerald", "Изумруды", true));
    private final Setting gold = add(Setting.bool("gold", "Золото", true));
    private final Setting iron = add(Setting.bool("iron", "Железо", true));
    private final Setting coal = add(Setting.bool("coal", "Уголь", false));
    private final Setting redstone = add(Setting.bool("redstone", "Редстоун", false));
    private final Setting lapis = add(Setting.bool("lapis", "Лазурит", false));
    private final Setting copper = add(Setting.bool("copper", "Медь", false));
    private final Setting debris = add(Setting.bool("debris", "Древние обломки", true));

    private record Ore(BlockPos pos, int color) {
    }

    private final List<Ore> found = new ArrayList<>();
    private int timer;

    public XRay() {
        super("XRay", "Руды видны сквозь блоки", Category.VISUAL);
    }

    private int colorOf(BlockState s) {
        if (diamond.asBool() && s.is(BlockTags.DIAMOND_ORES)) {
            return 0xFF55FFFF;
        }
        if (emerald.asBool() && s.is(BlockTags.EMERALD_ORES)) {
            return 0xFF55FF55;
        }
        if (gold.asBool() && s.is(BlockTags.GOLD_ORES)) {
            return 0xFFFFD700;
        }
        if (iron.asBool() && s.is(BlockTags.IRON_ORES)) {
            return 0xFFE8B89A;
        }
        if (coal.asBool() && s.is(BlockTags.COAL_ORES)) {
            return 0xFF9A9A9A;
        }
        if (redstone.asBool() && s.is(BlockTags.REDSTONE_ORES)) {
            return 0xFFFF4040;
        }
        if (lapis.asBool() && s.is(BlockTags.LAPIS_ORES)) {
            return 0xFF4F7CFF;
        }
        if (copper.asBool() && s.is(BlockTags.COPPER_ORES)) {
            return 0xFFE07A4F;
        }
        if (debris.asBool() && s.is(Blocks.ANCIENT_DEBRIS)) {
            return 0xFFB5651D;
        }
        return 0;
    }

    @Override
    public void onTick(Minecraft mc) {
        if (mc.player == null || mc.level == null) {
            return;
        }
        if (--timer > 0) {
            return;
        }
        timer = 20;
        found.clear();
        int r = (int) radius.asDouble();
        BlockPos base = mc.player.blockPosition();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = -r; x <= r; x++) {
            for (int y = -r; y <= r; y++) {
                for (int z = -r; z <= r; z++) {
                    pos.set(base.getX() + x, base.getY() + y, base.getZ() + z);
                    BlockState st = mc.level.getBlockState(pos);
                    if (st.isAir()) {
                        continue;
                    }
                    int c = colorOf(st);
                    if (c != 0) {
                        found.add(new Ore(pos.immutable(), c));
                        if (found.size() >= 600) {
                            return;
                        }
                    }
                }
            }
        }
    }

    @Override
    protected void onDisable() {
        found.clear();
    }

    public static void render(GuiGraphics g, Projector pr) {
        XRay m = ModuleManager.get(XRay.class);
        if (!m.isEnabled()) {
            return;
        }
        for (Ore o : m.found) {
            double minX = Double.MAX_VALUE;
            double minY = Double.MAX_VALUE;
            double maxX = -Double.MAX_VALUE;
            double maxY = -Double.MAX_VALUE;
            boolean ok = true;
            for (int i = 0; i < 8 && ok; i++) {
                double[] s = pr.project(o.pos().getX() + (i & 1), o.pos().getY() + ((i >> 1) & 1), o.pos().getZ() + ((i >> 2) & 1));
                if (s == null) {
                    ok = false;
                    break;
                }
                minX = Math.min(minX, s[0]);
                maxX = Math.max(maxX, s[0]);
                minY = Math.min(minY, s[1]);
                maxY = Math.max(maxY, s[1]);
            }
            if (!ok) {
                continue;
            }
            int x1 = Mth.clamp((int) minX, 0, pr.sw);
            int x2 = Mth.clamp((int) Math.ceil(maxX), 0, pr.sw);
            int y1 = Mth.clamp((int) minY, 0, pr.sh);
            int y2 = Mth.clamp((int) Math.ceil(maxY), 0, pr.sh);
            if (x2 - x1 < 2 || y2 - y1 < 2) {
                continue;
            }
            int c = o.color();
            g.fill(x1, y1, x2, y2, (c & 0xFFFFFF) | 0x40000000);
            g.fill(x1, y1, x2, y1 + 1, c);
            g.fill(x1, y2 - 1, x2, y2, c);
            g.fill(x1, y1, x1 + 1, y2, c);
            g.fill(x2 - 1, y1, x2, y2, c);
        }
    }
}
