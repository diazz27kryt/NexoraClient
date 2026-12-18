package dev.nexora.client.module;

import dev.nexora.client.core.Category;
import dev.nexora.client.core.Module;
import dev.nexora.client.core.Setting;
import net.minecraft.client.Minecraft;

/** Приближение через поле зрения (минимум в игре 30); прежнее значение возвращается при выключении. */
public final class Zoom extends Module {
    private final Setting fov = add(Setting.num("fov", "Поле зрения", 30, 30, 70, 5));
    private int prev = -1;

    public Zoom() {
        super("Zoom", "Приближение картинки", Category.VISUAL);
    }

    @Override
    protected void onEnable() {
        prev = Minecraft.getInstance().options.fov().get();
    }

    @Override
    public void onTick(Minecraft mc) {
        int want = (int) fov.asDouble();
        if (mc.options.fov().get() != want) {
            mc.options.fov().set(want);
        }
    }

    @Override
    protected void onDisable() {
        restore();
    }

    /** Вызывается и при выходе из игры, чтобы не сохранить приближение в options.txt. */
    public void restore() {
        if (prev > 0) {
            Minecraft.getInstance().options.fov().set(prev);
            prev = -1;
        }
    }
}
