package dev.nexora.client.module;

import dev.nexora.client.core.Category;
import dev.nexora.client.core.Module;
import dev.nexora.client.core.Setting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Items;

/** Держит тотем бессмертия во второй руке: подтягивает его из инвентаря. */
public final class AutoTotem extends Module {
    private final Setting health = add(Setting.num("health", "Здоровье (сердец), 10 = всегда", 10, 1, 10, 1));
    private final Setting delay = add(Setting.num("delay", "Задержка (тиков)", 1, 0, 10, 1));

    private int cooldown;

    public AutoTotem() {
        super("AutoTotem", "Тотем всегда во второй руке", Category.COMBAT);
    }

    @Override
    public void onTick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || mc.gameMode == null) {
            return;
        }
        if (cooldown > 0) {
            cooldown--;
            return;
        }
        if (p.getOffhandItem().is(Items.TOTEM_OF_UNDYING)) {
            return;
        }
        if (p.getHealth() > health.asFloat() * 2f + 0.01f && health.asDouble() < 10) {
            return;
        }
        int slot = -1;
        // хотбар 36-44, основной инвентарь 9-35 (нумерация меню инвентаря)
        for (int i = 9; i <= 44; i++) {
            if (p.inventoryMenu.getSlot(i).getItem().is(Items.TOTEM_OF_UNDYING)) {
                slot = i;
                break;
            }
        }
        if (slot < 0) {
            return;
        }
        // SWAP с кнопкой 40 = обмен с левой рукой
        mc.gameMode.handleInventoryMouseClick(p.inventoryMenu.containerId, slot, 40, ClickType.SWAP, p);
        cooldown = delay.asDouble() > 0 ? (int) delay.asDouble() : 0;
    }
}
