package dev.nexora.client.util;

/**
 * Анимация значения от 0 до 1 по времени. Основана на Animation из LightClient (MIT, автор kryszv_);
 * добавлен конструктор с начальным значением, чтобы переключатели не «доезжали» при открытии меню.
 */
public final class Animation {
    private final long durationMs;
    private final Easing easing;
    private long startTime;
    private double from;
    private double to;

    public Animation(long durationMs, Easing easing, double initial) {
        this.durationMs = durationMs;
        this.easing = easing;
        this.startTime = System.currentTimeMillis() - durationMs;
        this.from = initial;
        this.to = initial;
    }

    public void animateTo(double target) {
        if (Double.compare(target, to) == 0) {
            return;
        }
        this.from = getValue();
        this.to = target;
        this.startTime = System.currentTimeMillis();
    }

    public double getValue() {
        long elapsed = System.currentTimeMillis() - startTime;
        if (elapsed >= durationMs) {
            return to;
        }
        double progress = (double) elapsed / durationMs;
        return from + (to - from) * easing.apply(progress);
    }

    public float getFloat() {
        return (float) getValue();
    }
}
