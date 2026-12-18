package dev.nexora.client.mixin;

import dev.nexora.client.core.ModuleManager;
import dev.nexora.client.module.Velocity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Velocity: масштабируем отбрасывание, пришедшее пакетом движения. */
@Mixin(ClientPacketListener.class)
public abstract class PacketListenerMixin {
    @Inject(method = "handleSetEntityMotion", at = @At("HEAD"))
    private void nexora$velBefore(ClientboundSetEntityMotionPacket packet, CallbackInfo ci) {
        ModuleManager.get(Velocity.class).before(Minecraft.getInstance());
    }

    @Inject(method = "handleSetEntityMotion", at = @At("TAIL"))
    private void nexora$velAfter(ClientboundSetEntityMotionPacket packet, CallbackInfo ci) {
        ModuleManager.get(Velocity.class).after(Minecraft.getInstance());
    }
}
