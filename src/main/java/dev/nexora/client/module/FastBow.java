package dev.nexora.client.module;

import dev.nexora.client.core.Category;
import dev.nexora.client.core.Module;
import dev.nexora.client.core.Setting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.Items;

/**
 * Отпускает лук раньше полного натяжения. Урон стрелы зависит от натяжения на сервере,
 * так что слишком ранний выстрел слабый: подбирай значение.
 */
public final class FastBow extends Module {
    private final Setting ticks = add(Setting.num("ticks", "Натяжение (тиков, полное = 20)", 14, 3, 20, 1));

    public FastBow() {
        super("FastBow", "Быстрый выстрел из лука", Category.COMBAT);
    }

    @Override
    public void onTick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || mc.gameMode == null || mc.screen != null) {
            return;
        }
        if (p.isUsingItem() && p.getUseItem().is(Items.BOW) && p.getTicksUsingItem() >= ticks.asDouble()) {
            mc.gameMode.releaseUsingItem(p);
        }
    }
}
