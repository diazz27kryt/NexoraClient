package dev.nexora.client.mixin;

import dev.nexora.client.module.Esp;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Включает штатный контур свечения (виден сквозь стены) и красит его в зелёный. */
@Mixin(Entity.class)
public abstract class EntityMixin {
    @Inject(method = "isCurrentlyGlowing", at = @At("HEAD"), cancellable = true)
    private void nexora$glow(CallbackInfoReturnable<Boolean> cir) {
        if (Esp.shouldGlow((Entity) (Object) this)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "getTeamColor", at = @At("HEAD"), cancellable = true)
    private void nexora$color(CallbackInfoReturnable<Integer> cir) {
        if (Esp.shouldGlow((Entity) (Object) this)) {
            cir.setReturnValue(Esp.COLOR_RGB);
        }
    }
}
