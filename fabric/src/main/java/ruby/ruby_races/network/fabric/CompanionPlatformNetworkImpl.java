package ruby.ruby_races.network.fabric;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import ruby.ruby_races.network.CompanionNetwork;
import ruby.ruby_races.network.CompanionPlatformNetwork;

/** Fabric client transport implementation. */
public final class CompanionPlatformNetworkImpl {
    private static boolean registered;

    private CompanionPlatformNetworkImpl() {
    }

    public static void registerClientNetworking() {
        registered = true;
    }

    public static boolean canSend(CompanionPlatformNetwork.CompanionNetworkPayloadType type) {
        return registered && ClientPlayNetworking.canSend(switch (type) {
            case HELLO -> CompanionNetwork.HELLO_TYPE;
            case INPUT -> CompanionNetwork.INPUT_TYPE;
            case ABILITY -> CompanionNetwork.ABILITY_TYPE;
            case KEY -> CompanionNetwork.KEY_TYPE;
        });
    }

    public static void sendHello(byte[] data) {
        ClientPlayNetworking.send(new CompanionNetwork.HelloPayload(data));
    }

    public static void sendInput(byte keys) {
        ClientPlayNetworking.send(new CompanionNetwork.InputPayload(keys));
    }

    public static void sendAbility(byte slot) {
        ClientPlayNetworking.send(new CompanionNetwork.AbilityPayload(slot));
    }

    public static void sendKey(int code, boolean up) {
        ClientPlayNetworking.send(new CompanionNetwork.KeyPayload(code, up));
    }

    public static void markRegistered() {
        registered = true;
    }
}
