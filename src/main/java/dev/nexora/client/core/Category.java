package dev.nexora.client.core;

public enum Category {
    COMBAT("Бой"),
    MOVEMENT("Движение"),
    PLAYER("Игрок"),
    WORLD("Мир"),
    VISUAL("Визуал"),
    HUD("Интерфейс");

    public final String title;

    Category(String title) {
        this.title = title;
    }
}
