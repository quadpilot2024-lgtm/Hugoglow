package de.hugoglow.mixin;

import de.hugoglow.Particles;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleManager;
import net.minecraft.particle.ParticleEffect;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ParticleManager.class)
public class ParticleMixin {
    private static final String ADD =
            "addParticle(Lnet/minecraft/particle/ParticleEffect;DDDDDD)Lnet/minecraft/client/particle/Particle;";

    @Inject(method = ADD, at = @At("HEAD"), cancellable = true)
    private void floopy$off(ParticleEffect effect, double x, double y, double z,
                            double vx, double vy, double vz, CallbackInfoReturnable<Particle> cir) {
        if (Particles.size(effect) == 0) cir.setReturnValue(null);
    }

    @Inject(method = ADD, at = @At("RETURN"))
    private void floopy$size(ParticleEffect effect, double x, double y, double z,
                             double vx, double vy, double vz, CallbackInfoReturnable<Particle> cir) {
        int size = Particles.size(effect);
        if (size != 100 && cir.getReturnValue() != null) cir.getReturnValue().scale(size / 100f);
    }
}
