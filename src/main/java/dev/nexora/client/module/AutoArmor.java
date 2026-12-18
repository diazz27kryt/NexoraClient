package dev.nexora.client.module;

import dev.nexora.client.core.Category;
import dev.nexora.client.core.Module;
import dev.nexora.client.core.Setting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemAttributeModifiers;

/** Надевает лучшую броню из инвентаря в пустые или худшие слоты. */
public final class AutoArmor extends Module {
    private final Setting delay = add(Setting.num("delay", "Задержка (тики)", 6, 1, 20, 1));
    private int timer;

    public AutoArmor() {
        super("AutoArmor", "Автоматически надевает лучшую броню", Category.PLAYER);
    }

    private static double score(ItemStack s) {
        if (s.isEmpty()) {
            return -1;
        }
        double total = 0;
        for (var e : s.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY).modifiers()) {
            if (e.attribute().equals(Attributes.ARMOR) || e.attribute().equals(Attributes.ARMOR_TOUGHNESS)) {
                total += e.modifier().amount();
            }
        }
        return total;
    }

    private static int armorMenuSlot(EquipmentSlot slot) {
        return switch (slot) {
            case HEAD -> 5;
            case CHEST -> 6;
            case LEGS -> 7;
            case FEET -> 8;
            default -> -1;
        };
    }

    @Override
    public void onTick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || mc.gameMode == null) {
            return;
        }
        if (++timer < delay.asDouble()) {
            return;
        }
        timer = 0;
        var menu = p.inventoryMenu;
        for (int slot = 9; slot <= 44; slot++) {
            ItemStack cand = menu.getSlot(slot).getItem();
            if (cand.isEmpty() || cand.is(Items.ELYTRA)) {
                continue;
            }
            var eq = cand.get(DataComponents.EQUIPPABLE);
            if (eq == null) {
                continue;
            }
            int target = armorMenuSlot(eq.slot());
            if (target < 0) {
                continue;
            }
            ItemStack worn = menu.getSlot(target).getItem();
            if (score(cand) <= score(worn)) {
                continue;
            }
            if (worn.isEmpty()) {
                mc.gameMode.handleInventoryMouseClick(menu.containerId, slot, 0, ClickType.QUICK_MOVE, p);
            } else {
                mc.gameMode.handleInventoryMouseClick(menu.containerId, slot, 0, ClickType.PICKUP, p);
                mc.gameMode.handleInventoryMouseClick(menu.containerId, target, 0, ClickType.PICKUP, p);
                mc.gameMode.handleInventoryMouseClick(menu.containerId, slot, 0, ClickType.PICKUP, p);
            }
            return;
        }
    }
}
