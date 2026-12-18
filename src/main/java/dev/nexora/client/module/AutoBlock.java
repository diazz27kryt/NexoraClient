package dev.nexora.client.module;

import dev.nexora.client.core.Category;
import dev.nexora.client.core.Module;
import dev.nexora.client.core.Setting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;

/** Поднимает щит, когда рядом враг замахивается, и опускает, когда опасность прошла. */
public final class AutoBlock extends Module {
    private final Setting range = add(Setting.num("range", "Дальность угрозы", 4.5, 2, 8, 0.5));
    private final Setting hold = add(Setting.num("hold", "Держать щит (тиков)", 6, 1, 20, 1));

    private int left;
    private boolean forced;

    public AutoBlock() {
        super("AutoBlock", "Автощит при замахе врага", Category.COMBAT);
    }

    @Override
    protected void onDisable() {
        release();
    }

    private void release() {
        if (forced) {
            Minecraft.getInstance().options.keyUse.setDown(false);
            forced = false;
        }
        left = 0;
    }

    @Override
    public void onPreTick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null || mc.screen != null) {
            return;
        }
        boolean shield = p.getOffhandItem().is(Items.SHIELD) || p.getMainHandItem().is(Items.SHIELD);
        if (!shield) {
            release();
            return;
        }
        boolean threat = false;
        for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof Player other && other != p && other.isAlive()
                    && ((LivingEntity) other).swinging && p.distanceTo(other) <= range.asDouble()) {
                threat = true;
                break;
            }
        }
        if (threat) {
            left = (int) hold.asDouble();
        }
        if (left > 0) {
            left--;
            mc.options.keyUse.setDown(true);
            forced = true;
        } else {
            release();
        }
    }
}
