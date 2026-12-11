package ruby.ruby_races.client.mixin;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ruby.ruby_races.client.QuakeClient;

@Mixin(Entity.class)
public abstract class EntityMixin {
    /** Quake air acceleration replaces vanilla's air control for the local player while Quake is active. */
    @Inject(method = "moveRelative", at = @At("HEAD"), cancellable = true)
    private void ruby_companion$quakeAir(float amount, Vec3 input, CallbackInfo ci) {
        if (QuakeClient.airAccelerate((Entity) (Object) this, input)) ci.cancel();
    }
}
