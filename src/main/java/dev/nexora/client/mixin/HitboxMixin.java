package dev.nexora.client.mixin;

import dev.nexora.client.core.ModuleManager;
import dev.nexora.client.module.Hitboxes;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Hitboxes: добавка к радиусу выбора для чужих игроков. */
@Mixin(Entity.class)
public abstract class HitboxMixin {
    @Inject(method = "getPickRadius", at = @At("RETURN"), cancellable = true)
    private void nexora$pick(CallbackInfoReturnable<Float> cir) {
        Entity self = (Entity) (Object) this;
        if (self instanceof Player && self != Minecraft.getInstance().player) {
            float extra = ModuleManager.get(Hitboxes.class).expand();
            if (extra > 0f) {
                cir.setReturnValue(cir.getReturnValue() + extra);
            }
        }
    }
}
