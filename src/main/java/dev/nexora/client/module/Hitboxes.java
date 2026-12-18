package dev.nexora.client.module;

import dev.nexora.client.core.Category;
import dev.nexora.client.core.Module;
import dev.nexora.client.core.Setting;

/**
 * Расширяет хитбоксы других игроков для прицеливания (миксин Entity.getPickRadius).
 * Сервер проверяет попадание по своему хитбоксу, так что эффект зависит от сервера.
 */
public final class Hitboxes extends Module {
    private final Setting size = add(Setting.num("size", "Расширение (блоков)", 0.2, 0.1, 1.0, 0.05));

    public Hitboxes() {
        super("Hitboxes", "Увеличивает хитбоксы игроков", Category.COMBAT);
    }

    public float expand() {
        return isEnabled() ? size.asFloat() : 0f;
    }
}
