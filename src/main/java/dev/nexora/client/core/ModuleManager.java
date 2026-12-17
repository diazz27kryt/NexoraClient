package dev.nexora.client.core;

import dev.nexora.client.module.AimAssist;
import dev.nexora.client.module.Esp;
import dev.nexora.client.module.Fly;
import dev.nexora.client.module.KillAura;
import dev.nexora.client.module.NoFall;
import dev.nexora.client.module.Speed;
import net.minecraft.client.Minecraft;

import java.util.ArrayList;
import java.util.List;

public final class ModuleManager {
    public static final List<Module> ALL = new ArrayList<>();

    private ModuleManager() {
    }

    public static void init() {
        ALL.add(new AimAssist());
        ALL.add(new KillAura());
        ALL.add(new Fly());
        ALL.add(new Speed());
        ALL.add(new NoFall());
        ALL.add(new Esp());
    }

    @SuppressWarnings("unchecked")
    public static <T extends Module> T get(Class<T> type) {
        for (Module m : ALL) {
            if (type.isInstance(m)) {
                return (T) m;
            }
        }
        throw new IllegalStateException("Модуль не зарегистрирован: " + type.getSimpleName());
    }

    public static void tick(Minecraft mc, boolean pre) {
        boolean ok = ServerGuard.allowed(mc);
        for (Module m : ALL) {
            if (!m.isEnabled()) {
                continue;
            }
            if (!ok) {
                m.setEnabled(false);
                continue;
            }
            if (pre) {
                m.onPreTick(mc);
            } else {
                m.onTick(mc);
            }
        }
    }
}
