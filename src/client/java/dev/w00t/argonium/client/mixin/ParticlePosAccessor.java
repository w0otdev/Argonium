package dev.w00t.argonium.client.mixin;

import net.minecraft.client.particle.Particle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Particle.class)
public interface ParticlePosAccessor {
    @Accessor("x")
    double w00t$getX();

    @Accessor("y")
    double w00t$getY();

    @Accessor("z")
    double w00t$getZ();
}
