package dev.nexora.client.core;

import dev.nexora.client.module.AimAssist;
import dev.nexora.client.module.BowAimbot;
import dev.nexora.client.module.FastBow;
import dev.nexora.client.module.AutoCrystal;
import dev.nexora.client.module.Surround;
import dev.nexora.client.module.AutoPot;
import dev.nexora.client.module.Hitboxes;
import dev.nexora.client.module.AutoBlock;
import dev.nexora.client.module.AutoArmor;
import dev.nexora.client.module.AutoEat;
import dev.nexora.client.module.AutoFish;
import dev.nexora.client.module.Chams;
import dev.nexora.client.module.ChestStealer;
import dev.nexora.client.module.FreeCam;
import dev.nexora.client.module.Fullbright;
import dev.nexora.client.module.Hud;
import dev.nexora.client.module.Nametags;
import dev.nexora.client.module.Nuker;
import dev.nexora.client.module.Scaffold;
import dev.nexora.client.module.Tracers;
import dev.nexora.client.module.XRay;
import dev.nexora.client.module.Zoom;
import dev.nexora.client.module.AutoCombo;
import dev.nexora.client.module.AutoMace;
import dev.nexora.client.module.ShieldBreaker;
import dev.nexora.client.module.StunSlam;
import dev.nexora.client.module.Criticals;
import dev.nexora.client.module.Velocity;
import dev.nexora.client.module.Reach;
import dev.nexora.client.module.AutoTool;
import dev.nexora.client.module.AutoTotem;
import dev.nexora.client.module.AutoClicker;
import dev.nexora.client.module.TriggerBot;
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
        ALL.add(new AutoMace());
        ALL.add(new AutoCombo());
        ALL.add(new ShieldBreaker());
        ALL.add(new StunSlam());
        ALL.add(new Criticals());
        ALL.add(new Velocity());
        ALL.add(new Reach());
        ALL.add(new AutoTotem());
        ALL.add(new AutoTool());
        ALL.add(new AutoClicker());
        ALL.add(new TriggerBot());
        ALL.add(new BowAimbot());
        ALL.add(new FastBow());
        ALL.add(new AutoCrystal());
        ALL.add(new Surround());
        ALL.add(new AutoPot());
        ALL.add(new Hitboxes());
        ALL.add(new AutoBlock());
        ALL.add(new Fly());
        ALL.add(new Speed());
        ALL.add(new NoFall());
        ALL.add(new Esp());
        registerPlayerWorldVisualHud();
    }

    /** Игрок, мир, визуал и интерфейс (отдельный блок, чтобы не пересекаться с боем и движением). */
    private static void registerPlayerWorldVisualHud() {
        ALL.add(new AutoEat());
        ALL.add(new AutoFish());
        ALL.add(new AutoArmor());
        ALL.add(new ChestStealer());
        ALL.add(new Scaffold());
        ALL.add(new Nuker());
        ALL.add(new Fullbright());
        ALL.add(new Zoom());
        ALL.add(new FreeCam());
        ALL.add(new Tracers());
        ALL.add(new Nametags());
        ALL.add(new XRay());
        ALL.add(new Chams());
        ALL.add(new Hud());
    }

    /** Переключение модулей по биндам (в мире, без открытого экрана). */
    public static void tickBinds(Minecraft mc) {
        boolean can = mc.screen == null && mc.player != null;
        long handle = mc.getWindow().handle();
        for (Module m : ALL) {
            if (m.key < 0) {
                continue;
            }
            boolean down = org.lwjgl.glfw.GLFW.glfwGetKey(handle, m.key) == org.lwjgl.glfw.GLFW.GLFW_PRESS;
            if (can && down && !m.keyWasDown) {
                m.toggle();
            }
            m.keyWasDown = down;
        }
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
