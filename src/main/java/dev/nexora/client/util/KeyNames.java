package dev.nexora.client.util;

import com.mojang.blaze3d.platform.InputConstants;

/** Читаемое имя клавиши GLFW для биндов. */
public final class KeyNames {
    private KeyNames() {
    }

    public static String of(int key) {
        if (key < 0) {
            return "нет";
        }
        try {
            return InputConstants.Type.KEYSYM.getOrCreate(key).getDisplayName().getString();
        } catch (Throwable t) {
            return "KEY_" + key;
        }
    }
}
