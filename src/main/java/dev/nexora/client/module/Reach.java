package dev.nexora.client.module;

import dev.nexora.client.core.Category;
import dev.nexora.client.core.Module;
import dev.nexora.client.core.Setting;

/**
 * Увеличивает дистанцию удара на клиенте (миксин Player.entityInteractionRange).
 * Сервер проверяет дистанцию сам: ваниль принимает примерно до 4.5 блока,
 * для большего нужен свой сервер без этой проверки.
 */
public final class Reach extends Module {
    private final Setting extra = add(Setting.num("extra", "Добавка (блоков)", 1.0, 0.5, 3.0, 0.25));

    public Reach() {
        super("Reach", "Увеличивает дальность удара", Category.COMBAT);
    }

    public double bonus() {
        return isEnabled() ? extra.asDouble() : 0.0;
    }
}
