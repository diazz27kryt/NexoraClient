package dev.nexora.client.module;

import dev.nexora.client.core.Category;
import dev.nexora.client.core.Module;
import dev.nexora.client.core.ModuleManager;
import dev.nexora.client.core.Setting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;

/** Цветная подсветка сущностей сквозь стены: игроки бирюзовые, враги красные, остальные зелёные. */
public final class Chams extends Module {
    private final Setting players = add(Setting.bool("players", "Игроки", true));
    private final Setting hostile = add(Setting.bool("hostile", "Враждебные", true));
    private final Setting passive = add(Setting.bool("passive", "Мирные", false));

    public Chams() {
        super("Chams", "Цветная подсветка сущностей сквозь стены", Category.VISUAL);
    }

    public static boolean shouldGlow(Entity e) {
        Chams m = ModuleManager.get(Chams.class);
        if (!m.isEnabled() || e == Minecraft.getInstance().player || !(e instanceof LivingEntity)
                || e instanceof ArmorStand || !e.isAlive()) {
            return false;
        }
        if (e instanceof Player) {
            return m.players.asBool();
        }
        return e instanceof Enemy ? m.hostile.asBool() : m.passive.asBool();
    }

    public static int color(Entity e) {
        if (e instanceof Player) {
            return 0x2FE3D6;
        }
        return e instanceof Enemy ? 0xFF5555 : 0x77FF77;
    }
}
