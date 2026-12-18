package dev.nexora.client.mixin;

import dev.nexora.client.core.ModuleManager;
import dev.nexora.client.module.Reach;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Reach: добавка к дальности удара только для локального игрока. */
@Mixin(Player.class)
public abstract class PlayerMixin {
    @Inject(method = "entityInteractionRange", at = @At("RETURN"), cancellable = true)
    private void nexora$reach(CallbackInfoReturnable<Double> cir) {
        if ((Object) this instanceof LocalPlayer) {
            double bonus = ModuleManager.get(Reach.class).bonus();
            if (bonus > 0) {
                cir.setReturnValue(cir.getReturnValue() + bonus);
            }
        }
    }
}
