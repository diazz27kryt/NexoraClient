package dev.nexora.client.module;

import dev.nexora.client.core.Category;
import dev.nexora.client.core.Module;
import dev.nexora.client.core.Setting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;

/** Сам ест еду из хотбара, когда голод опустился до порога, и возвращает прежний слот. */
public final class AutoEat extends Module {
    private final Setting hunger = add(Setting.num("hunger", "Есть при голоде ниже", 14, 1, 19, 1));
    private boolean eating;
    private int prevSlot = -1;

    public AutoEat() {
        super("AutoEat", "Автоматически ест еду из хотбара", Category.PLAYER);
    }

    private static boolean isFood(ItemStack s) {
        if (s.isEmpty()) {
            return false;
        }
        var food = s.get(DataComponents.FOOD);
        return food != null && !food.canAlwaysEat();
    }

    @Override
    public void onTick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || mc.screen != null) {
            return;
        }
        int level = p.getFoodData().getFoodLevel();
        if (eating) {
            if (level >= 20 || !isFood(p.getMainHandItem())) {
                stop(mc, p);
            } else {
                mc.options.keyUse.setDown(true);
            }
            return;
        }
        if (level <= hunger.asDouble()) {
            for (int i = 0; i < 9; i++) {
                if (isFood(p.getInventory().getItem(i))) {
                    prevSlot = p.getInventory().getSelectedSlot();
                    p.getInventory().setSelectedSlot(i);
                    eating = true;
                    mc.options.keyUse.setDown(true);
                    return;
                }
            }
        }
    }

    private void stop(Minecraft mc, LocalPlayer p) {
        mc.options.keyUse.setDown(false);
        if (prevSlot >= 0) {
            p.getInventory().setSelectedSlot(prevSlot);
        }
        prevSlot = -1;
        eating = false;
    }

    @Override
    protected void onDisable() {
        Minecraft mc = Minecraft.getInstance();
        if (eating && mc.player != null) {
            stop(mc, mc.player);
        }
        eating = false;
    }
}
