package dev.nexora.client.module;

import dev.nexora.client.core.Category;
import dev.nexora.client.core.Module;
import dev.nexora.client.core.Setting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.Items;

/** Автоподсечка: когда поплавок резко уходит вниз, вытаскивает удочку и закидывает заново. */
public final class AutoFish extends Module {
    private final Setting recast = add(Setting.bool("recast", "Закидывать снова", true));
    private int cooldown;
    private boolean active;

    public AutoFish() {
        super("AutoFish", "Автоматическая рыбалка с удочкой в руке", Category.PLAYER);
    }

    @Override
    public void onTick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || mc.gameMode == null || mc.screen != null) {
            return;
        }
        InteractionHand hand = p.getMainHandItem().is(Items.FISHING_ROD) ? InteractionHand.MAIN_HAND
                : p.getOffhandItem().is(Items.FISHING_ROD) ? InteractionHand.OFF_HAND : null;
        if (hand == null) {
            return;
        }
        if (cooldown > 0) {
            cooldown--;
            return;
        }
        FishingHook hook = p.fishing;
        if (hook != null) {
            active = true;
            if (hook.tickCount > 30 && hook.getDeltaMovement().y < -0.08) {
                mc.gameMode.useItem(p, hand);
                cooldown = 14;
            }
        } else if (active && recast.asBool()) {
            mc.gameMode.useItem(p, hand);
            cooldown = 10;
        }
    }

    @Override
    protected void onDisable() {
        active = false;
        cooldown = 0;
    }
}
