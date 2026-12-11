package ruby.ruby_races.network;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import ruby.ruby_races.CompanionMod;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Client-side handshake and exact keyboard-state sender. */
public final class CompanionClientProtocol {
    private static boolean serverMarked;
    /** Set when a send threw (e.g. the server does not actually have our channels); cleared on disconnect. */
    private static boolean sendFailed;
    private static boolean helloSent;
    private static boolean haveInputState;
    private static int lastState = -1;
    /** GLFW codes of the keys whose press was sent on the key channel and whose release has not been yet. */
    private static final Set<Integer> HELD = new HashSet<>();
    /** True once the hello went out and the key channel can be used on this connection. */
    private static boolean keysReady;

    private CompanionClientProtocol() {
    }

    public static void clientTick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null) {
            drainAbilityKeys();
            resetConnectionState();
            return;
        }

        ServerData server = minecraft.getCurrentServer();
        String markerSource = server == null ? "" :
                ((server.name == null ? "" : server.name) + "\n" +
                 (server.motd == null ? "" : server.motd.getString()));
        boolean marked = markerSource.contains(CompanionMod.SERVER_MARKER);

        if (!marked) {
            drainAbilityKeys();
            resetConnectionState();
            return;
        }

        if (!serverMarked) {
            serverMarked = true;
            helloSent = false;
            haveInputState = false;
            lastState = -1;
        }

        if (sendFailed) return;
        try {
            tickConnected(minecraft);
        } catch (Throwable t) {
            sendFailed = true;
            System.err.println("[RubyRaces Companion] disabled for this connection: " + t);
        }
    }

    private static void tickConnected(Minecraft minecraft) {
        if (!helloSent && CompanionPlatformNetwork.canSend(
                CompanionPlatformNetwork.CompanionNetworkPayloadType.HELLO)) {
            CompanionPlatformNetwork.sendHello(createHello());
            helloSent = true;
        }

        pollAbilityKeys();
        keysReady = helloSent && CompanionPlatformNetwork.canSend(
                CompanionPlatformNetwork.CompanionNetworkPayloadType.KEY);
        releaseKeysIfNeeded(minecraft);

        if (!CompanionPlatformNetwork.canSend(
                CompanionPlatformNetwork.CompanionNetworkPayloadType.INPUT)) {
            return;
        }

        boolean forward = minecraft.options.keyUp.isDown();
        boolean back = minecraft.options.keyDown.isDown();
        boolean left = minecraft.options.keyLeft.isDown();
        boolean right = minecraft.options.keyRight.isDown();
        boolean jump = minecraft.options.keyJump.isDown();
        boolean sneak = minecraft.options.keyShift.isDown();
        boolean sprint = minecraft.options.keySprint.isDown() || minecraft.player.isSprinting();

        int keys = encodeKeys(forward, back, left, right, jump, sneak, sprint);
        if (!haveInputState || keys != lastState) {
            CompanionPlatformNetwork.sendInput((byte) keys);
            lastState = keys;
            haveInputState = true;
        }
    }

    /**
     * Key channel entry point, called from KeyboardHandlerMixin for every raw key event on the render thread.
     * Presses are only sent while no screen is open, so text typed into chat, signs, anvils or any other GUI never
     * leaves the client. A release is sent for every key whose press was sent.
     */
    public static void onRawKey(int key, int action) {
        if (action == 2 || key < 0) return; // GLFW_REPEAT / GLFW_KEY_UNKNOWN
        try {
            if (action == 1) {
                if (!keysReady || sendFailed || Minecraft.getInstance().screen != null) return;
                if (HELD.add(key)) CompanionPlatformNetwork.sendKey(key, false);
            } else if (action == 0) {
                if (HELD.remove(key) && !sendFailed) CompanionPlatformNetwork.sendKey(key, true);
            }
        } catch (Throwable t) {
            sendFailed = true;
            System.err.println("[RubyRaces Companion] disabled for this connection: " + t);
        }
    }

    /** Opening a screen or losing window focus must not leave keys "held" on the server. */
    private static void releaseKeysIfNeeded(Minecraft minecraft) {
        if (HELD.isEmpty()) return;
        if (minecraft.screen == null && minecraft.isWindowActive()) return;
        for (Integer key : new ArrayList<>(HELD)) {
            CompanionPlatformNetwork.sendKey(key, true);
        }
        HELD.clear();
    }

    /** Sends one packet per ability key press (slot 1..4). */
    private static void pollAbilityKeys() {
        boolean canSend = CompanionPlatformNetwork.canSend(
                CompanionPlatformNetwork.CompanionNetworkPayloadType.ABILITY);
        for (int i = 0; i < CompanionKeys.ABILITIES.length; i++) {
            while (CompanionKeys.ABILITIES[i].consumeClick()) {
                if (canSend) {
                    CompanionPlatformNetwork.sendAbility((byte) (i + 1));
                }
            }
        }
    }

    /** Throw away presses made while not connected to a Companion server, so they cannot fire later. */
    private static void drainAbilityKeys() {
        for (var key : CompanionKeys.ABILITIES) {
            while (key.consumeClick()) {
                // discard
            }
        }
    }

    private static byte[] createHello() {
        // "quake": this client runs Quake movement itself (client/QuakeClient + mixins) when the server's state packet
        // says so, so the server switches its own fallback off for us.
        List<String> features = List.of("input", "ability", "quake", "keys");
        byte[] version = CompanionMod.MOD_VERSION.getBytes(StandardCharsets.UTF_8);
        byte[] modId = CompanionMod.MOD_ID.getBytes(StandardCharsets.UTF_8);

        int size = 4 + 4 + version.length + 4 + modId.length + 4;
        List<byte[]> featureBytes = features.stream()
                .map(s -> s.getBytes(StandardCharsets.UTF_8))
                .toList();
        for (byte[] feature : featureBytes) {
            size += 4 + feature.length;
        }

        ByteBuffer buffer = ByteBuffer.allocate(size);
        buffer.putInt(0x52425259);
        putString(buffer, version);
        putString(buffer, modId);
        buffer.putInt(featureBytes.size());
        for (byte[] feature : featureBytes) {
            putString(buffer, feature);
        }
        return buffer.array();
    }

    private static void putString(ByteBuffer buffer, byte[] bytes) {
        buffer.putInt(bytes.length);
        buffer.put(bytes);
    }

    private static int encodeKeys(boolean forward, boolean back, boolean left, boolean right,
                                  boolean jump, boolean sneak, boolean sprint) {
        int keys = 0;
        if (forward) keys |= 1;
        if (back) keys |= 2;
        if (left) keys |= 4;
        if (right) keys |= 8;
        if (jump) keys |= 16;
        if (sneak) keys |= 32;
        if (sprint) keys |= 64;
        return keys;
    }

    public static void resetConnectionState() {
        CompanionClientState.reset();
        sendFailed = false;
        serverMarked = false;
        helloSent = false;
        haveInputState = false;
        lastState = -1;
        keysReady = false;
        HELD.clear(); // the connection is gone, so there is nobody to send the releases to
    }
}
