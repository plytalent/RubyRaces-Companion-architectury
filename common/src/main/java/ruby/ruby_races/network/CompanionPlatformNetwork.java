package ruby.ruby_races.network;

import dev.architectury.injectables.annotations.ExpectPlatform;

/** Loader-specific client->server payload transport. */
public final class CompanionPlatformNetwork {
    private CompanionPlatformNetwork() {
    }

    @ExpectPlatform
    public static void registerClientNetworking() {
        throw new AssertionError("Platform implementation missing");
    }

    @ExpectPlatform
    public static boolean canSend(CompanionNetworkPayloadType type) {
        throw new AssertionError("Platform implementation missing");
    }

    @ExpectPlatform
    public static void sendHello(byte[] data) {
        throw new AssertionError("Platform implementation missing");
    }

    @ExpectPlatform
    public static void sendInput(byte keys) {
        throw new AssertionError("Platform implementation missing");
    }

    @ExpectPlatform
    public static void sendAbility(byte slot) {
        throw new AssertionError("Platform implementation missing");
    }

    @ExpectPlatform
    public static void sendKey(int code, boolean up) {
        throw new AssertionError("Platform implementation missing");
    }

    public enum CompanionNetworkPayloadType {
        HELLO,
        INPUT,
        ABILITY,
        KEY
    }
}
