package ruby.ruby_races.client.mixin;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ruby.ruby_races.client.QuakeClient;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    @Inject(method = "aiStep", at = @At("HEAD"))
    private void ruby_companion$aiStep(CallbackInfo ci) {
        QuakeClient.onAiStep((LivingEntity) (Object) this);
    }

    @Inject(method = "travel", at = @At("HEAD"))
    private void ruby_companion$travelHead(Vec3 input, CallbackInfo ci) {
        QuakeClient.beginTravel((LivingEntity) (Object) this);
    }

    @Inject(method = "travel", at = @At("RETURN"))
    private void ruby_companion$travelReturn(Vec3 input, CallbackInfo ci) {
        QuakeClient.endTravel((LivingEntity) (Object) this);
    }
}
