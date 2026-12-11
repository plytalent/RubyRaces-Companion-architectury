package ruby.ruby_races.network.neoforge;

import net.neoforged.neoforge.network.PacketDistributor;
import ruby.ruby_races.network.CompanionNetwork;
import ruby.ruby_races.network.CompanionPlatformNetwork;

/**
 * NeoForge client transport implementation.
 *
 * Architectury's @ExpectPlatform requires this class to live at
 * {@code <package of CompanionPlatformNetwork>.neoforge.CompanionPlatformNetworkImpl},
 * i.e. {@code ruby.ruby_races.network.neoforge}.
 */
public final class CompanionPlatformNetworkImpl {
    private static boolean registered;

    private CompanionPlatformNetworkImpl() {
    }

    public static void registerClientNetworking() {
        // Payload types are registered by CompanionNeoForgeClient on the mod event bus.
    }

    public static boolean canSend(CompanionPlatformNetwork.CompanionNetworkPayloadType type) {
        return registered;
    }

    public static void sendHello(byte[] data) {
        PacketDistributor.sendToServer(new CompanionNetwork.HelloPayload(data));
    }

    public static void sendInput(byte keys) {
        PacketDistributor.sendToServer(new CompanionNetwork.InputPayload(keys));
    }

    public static void sendAbility(byte slot) {
        PacketDistributor.sendToServer(new CompanionNetwork.AbilityPayload(slot));
    }

    public static void sendKey(int code, boolean up) {
        PacketDistributor.sendToServer(new CompanionNetwork.KeyPayload(code, up));
    }

    public static void markRegistered() {
        registered = true;
    }
}
