package ruby.ruby_races.network;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/** Fabric client transport implementation. */
public final class CompanionPlatformNetworkImpl {
    private static boolean registered;

    private CompanionPlatformNetworkImpl() {
    }

    public static void registerClientNetworking() {
        registered = true;
    }

    public static boolean canSend(CompanionPlatformNetwork.CompanionNetworkPayloadType type) {
        return registered && ClientPlayNetworking.canSend(
                type == CompanionPlatformNetwork.CompanionNetworkPayloadType.HELLO
                        ? CompanionNetwork.HELLO_TYPE
                        : CompanionNetwork.INPUT_TYPE);
    }

    public static void sendHello(byte[] data) {
        ClientPlayNetworking.send(new CompanionNetwork.HelloPayload(data));
    }

    public static void sendInput(byte keys) {
        ClientPlayNetworking.send(new CompanionNetwork.InputPayload(keys));
    }

    public static void markRegistered() {
        registered = true;
    }
}
