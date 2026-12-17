package dev.nexora.client;

import dev.nexora.client.core.Config;
import dev.nexora.client.core.ModuleManager;
import dev.nexora.client.gui.NexoraScreen;
import dev.nexora.client.module.AimAssist;
import dev.nexora.client.module.Esp;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.world.InteractionResult;

public class NexoraClient implements ClientModInitializer {
    /** Меню открывается в конце тика: чат-экран после команды закрывается сам. */
    public static volatile boolean openMenu;

    @Override
    public void onInitializeClient() {
        ModuleManager.init();
        Config.load();
        Config.save();

        ClientTickEvents.START_CLIENT_TICK.register(mc -> ModuleManager.tick(mc, true));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            ModuleManager.tick(mc, false);
            if (openMenu) {
                openMenu = false;
                mc.setScreen(new NexoraScreen());
            }
        });

        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (level.isClientSide()) {
                ModuleManager.get(AimAssist.class).onAttack(entity);
            }
            return InteractionResult.PASS;
        });

        // /nexora открывает меню (удобно с телефона, без горячих клавиш)
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                dispatcher.register(ClientCommandManager.literal("nexora").executes(ctx -> {
                    openMenu = true;
                    return 1;
                })));

        HudElementRegistry.attachElementAfter(VanillaHudElements.MISC_OVERLAYS, Compat.id("esp_fill"),
                (graphics, tracker) -> Esp.renderFill(graphics, tracker));
    }
}
