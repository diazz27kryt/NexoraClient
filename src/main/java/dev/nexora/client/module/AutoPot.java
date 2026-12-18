package dev.nexora.client.module;

import dev.nexora.client.core.Category;
import dev.nexora.client.core.Module;
import dev.nexora.client.core.Setting;
import dev.nexora.client.util.Combat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;

/** При низком здоровье кидает себе под ноги зелье лечения из хотбара. */
public final class AutoPot extends Module {
    private final Setting health = add(Setting.num("health", "Порог здоровья (сердец)", 6, 1, 10, 0.5));
    private final Setting delay = add(Setting.num("delay", "Пауза между зельями (тиков)", 10, 2, 40, 1));
    private final Setting back = add(Setting.bool("back", "Возвращать прошлый слот", true));

    private int cooldown;

    public AutoPot() {
        super("AutoPot", "Кидает зелье лечения при низком здоровье", Category.COMBAT);
    }

    @Override
    public void onTick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || mc.gameMode == null || mc.screen != null) {
            return;
        }
        if (cooldown > 0) {
            cooldown--;
            return;
        }
        if (p.getHealth() > health.asFloat() * 2f) {
            return;
        }
        int slot = Combat.findHotbar(p, AutoPot::isHealingSplash);
        if (slot < 0) {
            return;
        }
        int prev = p.getInventory().getSelectedSlot();
        float oldPitch = p.getXRot();
        Combat.select(p, slot);
        p.setXRot(90f);
        mc.gameMode.useItem(p, InteractionHand.MAIN_HAND);
        p.setXRot(oldPitch);
        if (back.asBool()) {
            Combat.select(p, prev);
        }
        cooldown = (int) delay.asDouble();
    }

    private static boolean isHealingSplash(ItemStack s) {
        if (!s.is(Items.SPLASH_POTION)) {
            return false;
        }
        PotionContents c = s.get(DataComponents.POTION_CONTENTS);
        if (c == null) {
            return false;
        }
        for (MobEffectInstance e : c.getAllEffects()) {
            if (e.getEffect().value() == MobEffects.INSTANT_HEALTH.value()) {
                return true;
            }
        }
        return false;
    }
}
