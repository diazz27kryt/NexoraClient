package dev.nexora.client.core;

public enum Category {
    COMBAT("Бой"),
    MOVEMENT("Движение"),
    VISUAL("Визуал");

    public final String title;

    Category(String title) {
        this.title = title;
    }
}
