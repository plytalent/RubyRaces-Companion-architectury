package ruby.ruby_races.client.mixin;

import net.minecraft.client.KeyboardHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ruby.ruby_races.network.CompanionClientProtocol;

/** Raw GLFW key events, so the Companion's key channel sees every key and not only the ones bound in Controls. */
@Mixin(KeyboardHandler.class)
public abstract class KeyboardHandlerMixin {
    @Inject(method = "keyPress", at = @At("HEAD"))
    private void ruby_companion$rawKey(long window, int key, int scanCode, int action, int modifiers, CallbackInfo ci) {
        CompanionClientProtocol.onRawKey(key, action);
    }
}
