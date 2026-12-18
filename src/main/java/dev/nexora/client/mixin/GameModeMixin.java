package dev.nexora.client.mixin;

import dev.nexora.client.core.ModuleManager;
import dev.nexora.client.module.Criticals;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Criticals: перед каждым ударом шлём пакеты мини-прыжка. */
@Mixin(MultiPlayerGameMode.class)
public abstract class GameModeMixin {
    @Inject(method = "attack", at = @At("HEAD"))
    private void nexora$beforeAttack(Player player, Entity target, CallbackInfo ci) {
        ModuleManager.get(Criticals.class).beforeAttack(Minecraft.getInstance());
    }
}
