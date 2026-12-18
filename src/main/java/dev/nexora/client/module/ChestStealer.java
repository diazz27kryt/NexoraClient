package dev.nexora.client.module;

import dev.nexora.client.core.Category;
import dev.nexora.client.core.Module;
import dev.nexora.client.core.Setting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;

/** В открытом сундуке по одному забирает предметы в инвентарь. */
public final class ChestStealer extends Module {
    private final Setting delay = add(Setting.num("delay", "Задержка (тики)", 2, 1, 10, 1));
    private final Setting close = add(Setting.bool("close", "Закрывать пустой сундук", true));
    private int timer;

    public ChestStealer() {
        super("ChestStealer", "Быстро забирает всё из сундука", Category.WORLD);
    }

    @Override
    public void onTick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || mc.gameMode == null || !(mc.screen instanceof ContainerScreen screen)) {
            timer = 0;
            return;
        }
        if (++timer < delay.asDouble()) {
            return;
        }
        timer = 0;
        ChestMenu menu = screen.getMenu();
        int size = menu.getRowCount() * 9;
        for (int i = 0; i < size; i++) {
            if (!menu.getSlot(i).getItem().isEmpty()) {
                mc.gameMode.handleInventoryMouseClick(menu.containerId, i, 0, ClickType.QUICK_MOVE, p);
                return;
            }
        }
        if (close.asBool()) {
            p.closeContainer();
        }
    }
}
