package de.hugoglow.mixin;

import de.hugoglow.Config;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.minecraft.registry.Registries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public class LivingEntityMixin {
    @Inject(method = "getHandSwingDuration", at = @At("RETURN"), cancellable = true)
    private void hugoglow$speed(CallbackInfoReturnable<Integer> cir) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (self != MinecraftClient.getInstance().player) return; // nur eigene Animation
        String id = Registries.ITEM.getId(self.getMainHandStack().getItem()).toString();
        int speed = Config.data.items.getOrDefault(id, Config.data.defaultSpeed);
        if (speed != 100) {
            cir.setReturnValue(Math.max(1, Math.round(cir.getReturnValueI() * 100f / Math.max(10, speed))));
        }
    }
}
