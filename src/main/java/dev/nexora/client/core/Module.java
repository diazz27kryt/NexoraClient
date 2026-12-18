package dev.nexora.client.core;

import net.minecraft.client.Minecraft;

import java.util.ArrayList;
import java.util.List;

public abstract class Module {
    public final String name;
    public final String description;
    public final Category category;
    public final List<Setting> settings = new ArrayList<>();
    /** Код клавиши GLFW для переключения модуля, -1 = без бинда. */
    public int key = -1;
    public boolean keyWasDown;
    private boolean enabled;

    protected Module(String name, String description, Category category) {
        this.name = name;
        this.description = description;
        this.category = category;
    }

    protected Setting add(Setting s) {
        settings.add(s);
        return s;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void toggle() {
        setEnabled(!enabled);
    }

    public void setEnabled(boolean on) {
        if (on == enabled) {
            return;
        }
        if (on && !ServerGuard.allowed(Minecraft.getInstance())) {
            ServerGuard.notifyDenied();
            return;
        }
        enabled = on;
        if (on) {
            onEnable();
        } else {
            onDisable();
        }
    }

    protected void onEnable() {
    }

    protected void onDisable() {
    }

    /** Начало клиентского тика (до отправки пакетов движения). */
    public void onPreTick(Minecraft mc) {
    }

    /** Конец клиентского тика. */
    public void onTick(Minecraft mc) {
    }
}
