package dev.nexora.client.core;

/** Настройка модуля: переключатель или число с шагом. */
public final class Setting {
    public final String key;
    public final String label;
    public final boolean toggle;
    public final double min;
    public final double max;
    public final double step;
    private double value;

    private Setting(String key, String label, boolean toggle, double def, double min, double max, double step) {
        this.key = key;
        this.label = label;
        this.toggle = toggle;
        this.min = min;
        this.max = max;
        this.step = step;
        this.value = def;
    }

    public static Setting bool(String key, String label, boolean def) {
        return new Setting(key, label, true, def ? 1 : 0, 0, 1, 1);
    }

    public static Setting num(String key, String label, double def, double min, double max, double step) {
        return new Setting(key, label, false, def, min, max, step);
    }

    public boolean asBool() {
        return value > 0.5;
    }

    public double asDouble() {
        return value;
    }

    public float asFloat() {
        return (float) value;
    }

    public void set(double v) {
        if (toggle) {
            value = v > 0.5 ? 1 : 0;
        } else {
            value = Math.max(min, Math.min(max, v));
        }
    }

    /** dir = +1 / -1 для чисел, любое значение для переключателя. */
    public void step(int dir) {
        if (toggle) {
            set(asBool() ? 0 : 1);
        } else {
            double next = Math.round((value + dir * step) / step) * step;
            set(next);
        }
    }

    public String display() {
        if (toggle) {
            return asBool() ? "вкл" : "выкл";
        }
        if (step >= 1 && Math.abs(value - Math.rint(value)) < 1e-9) {
            return Long.toString(Math.round(value));
        }
        return String.format(java.util.Locale.ROOT, "%.2f", value);
    }
}
