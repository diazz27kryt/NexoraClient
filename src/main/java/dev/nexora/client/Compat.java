package dev.nexora.client;

import net.minecraft.resources.Identifier;

/**
 * Всё, что чаще всего ломается между версиями Minecraft, собрано здесь и в gui/NexoraScreen.
 * Если сборка ругается на Identifier, замени на ResourceLocation (в Mojang-маппингах до 1.21.10).
 */
public final class Compat {
    private Compat() {
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("nexora", path);
    }
}
