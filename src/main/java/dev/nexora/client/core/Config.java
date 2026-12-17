package dev.nexora.client.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;

/** config/nexora.json: список разрешённых серверов и значения настроек модулей. */
public final class Config {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static final Set<String> allowedServers = new LinkedHashSet<>();

    /** Настройки интерфейса (вкладка «Настройки» в меню). */
    public static final Setting UI_OPACITY = Setting.num("opacity", "Прозрачность", 85, 40, 100, 5);
    public static final Setting UI_ACCENT = Setting.num("accent", "Акцент", 0, 0, 2, 1);
    public static final Setting UI_ANIM = Setting.bool("anim", "Анимации", true);

    static {
        allowedServers.add("localhost");
        allowedServers.add("127.0.0.1");
    }

    private Config() {
    }

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("nexora.json");
    }

    public static void load() {
        Path p = path();
        if (!Files.exists(p)) {
            return;
        }
        try (Reader r = Files.newBufferedReader(p, StandardCharsets.UTF_8)) {
            JsonObject root = GSON.fromJson(r, JsonObject.class);
            if (root == null) {
                return;
            }
            if (root.has("allowedServers") && root.get("allowedServers").isJsonArray()) {
                allowedServers.clear();
                for (JsonElement e : root.getAsJsonArray("allowedServers")) {
                    allowedServers.add(e.getAsString().toLowerCase(Locale.ROOT).trim());
                }
            }
            if (root.has("ui") && root.get("ui").isJsonObject()) {
                JsonObject ui = root.getAsJsonObject("ui");
                for (Setting st : new Setting[] {UI_OPACITY, UI_ACCENT, UI_ANIM}) {
                    if (ui.has(st.key)) {
                        st.set(ui.get(st.key).getAsDouble());
                    }
                }
            }
            if (root.has("modules") && root.get("modules").isJsonObject()) {
                JsonObject mods = root.getAsJsonObject("modules");
                for (Module m : ModuleManager.ALL) {
                    if (!mods.has(m.name) || !mods.get(m.name).isJsonObject()) {
                        continue;
                    }
                    JsonObject o = mods.getAsJsonObject(m.name);
                    for (Setting s : m.settings) {
                        if (o.has(s.key)) {
                            s.set(o.get(s.key).getAsDouble());
                        }
                    }
                }
            }
        } catch (Exception ex) {
            System.err.println("[NEXORA] не удалось прочитать nexora.json: " + ex);
        }
    }

    public static void save() {
        JsonObject root = new JsonObject();
        JsonArray arr = new JsonArray();
        for (String s : allowedServers) {
            arr.add(s);
        }
        root.add("allowedServers", arr);
        JsonObject mods = new JsonObject();
        for (Module m : ModuleManager.ALL) {
            JsonObject o = new JsonObject();
            for (Setting s : m.settings) {
                o.addProperty(s.key, s.asDouble());
            }
            mods.add(m.name, o);
        }
        root.add("modules", mods);
        JsonObject ui = new JsonObject();
        for (Setting st : new Setting[] {UI_OPACITY, UI_ACCENT, UI_ANIM}) {
            ui.addProperty(st.key, st.asDouble());
        }
        root.add("ui", ui);
        try {
            Path p = path();
            Files.createDirectories(p.getParent());
            try (Writer w = Files.newBufferedWriter(p, StandardCharsets.UTF_8)) {
                GSON.toJson(root, w);
            }
        } catch (Exception ex) {
            System.err.println("[NEXORA] не удалось сохранить nexora.json: " + ex);
        }
    }
}
