package ruby.ruby_races.network;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;

/**
 * Ability keybinds (client only). Z / X / C / V / G by default; players can rebind them in Controls.
 * Registration is loader-specific: Fabric uses KeyBindingHelper, NeoForge uses RegisterKeyMappingsEvent.
 */
public final class CompanionKeys {
    public static final String CATEGORY = "key.categories.ruby_races_companion";

    public static final KeyMapping[] ABILITIES = {
            new KeyMapping("key.ruby_races_companion.ability1", InputConstants.Type.KEYSYM, InputConstants.KEY_Z, CATEGORY),
            new KeyMapping("key.ruby_races_companion.ability2", InputConstants.Type.KEYSYM, InputConstants.KEY_X, CATEGORY),
            new KeyMapping("key.ruby_races_companion.ability3", InputConstants.Type.KEYSYM, InputConstants.KEY_C, CATEGORY),
            new KeyMapping("key.ruby_races_companion.ability4", InputConstants.Type.KEYSYM, InputConstants.KEY_V, CATEGORY),
            new KeyMapping("key.ruby_races_companion.ability5", InputConstants.Type.KEYSYM, InputConstants.KEY_G, CATEGORY),
    };

    private CompanionKeys() {
    }
}
