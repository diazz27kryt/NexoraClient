package dev.nexora.client.module;

import dev.nexora.client.core.Category;
import dev.nexora.client.core.Module;
import dev.nexora.client.core.Setting;
import dev.nexora.client.util.Combat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;

/** Если цель прикрылась щитом, берёт топор и сбивает щит ударом. */
public final class ShieldBreaker extends Module {
    private final Setting range = add(Setting.num("range", "Дальность", 3.0, 2, 6, 0.5));
    private final Setting back = add(Setting.bool("back", "Возвращать прошлый слот", true));

    /** Слот, на который вернуться после удара; -1 если мы ничего не меняли. */
    private int prevSlot = -1;
    private boolean swapped;

    public ShieldBreaker() {
        super("ShieldBreaker", "Сбивает щит топором", Category.COMBAT);
    }

    @Override
    protected void onDisable() {
        prevSlot = -1;
        swapped = false;
    }

    @Override
    public void onTick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null || mc.gameMode == null || mc.screen != null) {
            return;
        }
        LivingEntity t = Combat.nearest(mc, range.asDouble(), true, false);
        if (t == null || !t.isBlocking()) {
            finish(p);
            return;
        }
        if (!Combat.isAxe(p.getMainHandItem())) {
            int axe = Combat.findHotbar(p, Combat::isAxe);
            if (axe < 0) {
                return;
            }
            prevSlot = p.getInventory().getSelectedSlot();
            swapped = true;
            Combat.select(p, axe);
            return; // удар в следующем тике, когда слот уже синхронизирован
        }
        if (p.getAttackStrengthScale(0.5f) >= 1f) {
            mc.gameMode.attack(p, t);
            p.swing(InteractionHand.MAIN_HAND);
            finish(p);
        }
    }

    private void finish(LocalPlayer p) {
        if (swapped && back.asBool() && prevSlot >= 0) {
            Combat.select(p, prevSlot);
        }
        swapped = false;
        prevSlot = -1;
    }
}
