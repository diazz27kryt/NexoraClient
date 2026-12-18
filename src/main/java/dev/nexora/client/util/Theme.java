package dev.nexora.client.util;

import dev.nexora.client.core.Config;

/** Цвет акцента меню (бирюзовый, голубой, белый), общий для меню и HUD. */
public final class Theme {
    public static final int[] ACCENTS = {0xFF2FE3D6, 0xFF7CC8FF, 0xFFFFFFFF};

    private Theme() {
    }

    public static int accent() {
        int i = (int) Math.round(Config.UI_ACCENT.asDouble());
        return ACCENTS[Math.max(0, Math.min(ACCENTS.length - 1, i))];
    }
}
