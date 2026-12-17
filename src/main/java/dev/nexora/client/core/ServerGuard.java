package dev.nexora.client.core;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.chat.Component;

import java.util.Locale;

/**
 * Защита: функции клиента работают только в одиночной игре и на серверах,
 * которые владелец сам вписал в allowedServers (config/nexora.json).
 * На любых других серверах все модули принудительно выключаются.
 */
public final class ServerGuard {
    private static long lastNotice;

    private ServerGuard() {
    }

    public static boolean allowed(Minecraft mc) {
        if (mc == null || mc.player == null || mc.level == null) {
            return false;
        }
        if (mc.hasSingleplayerServer()) {
            return true;
        }
        ServerData sd = mc.getCurrentServer();
        if (sd == null || sd.ip == null) {
            return false;
        }
        String ip = sd.ip.toLowerCase(Locale.ROOT).trim();
        String host = ip;
        int colon = ip.lastIndexOf(':');
        if (colon > 0 && !ip.startsWith("[")) {
            host = ip.substring(0, colon);
        }
        return Config.allowedServers.contains(ip) || Config.allowedServers.contains(host);
    }

    public static void notifyDenied() {
        Minecraft mc = Minecraft.getInstance();
        long now = System.currentTimeMillis();
        if (mc.player == null || now - lastNotice < 3000) {
            return;
        }
        lastNotice = now;
        mc.player.displayClientMessage(
                Component.literal("NEXORA: доступно только в одиночной игре или на сервере из allowedServers"), true);
    }
}
