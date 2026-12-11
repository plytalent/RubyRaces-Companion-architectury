package ruby.ruby_races.network;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import ruby.ruby_races.CompanionMod;

/** Shared payload types/codecs. Registration is loader-specific. */
public final class CompanionNetwork {
    private CompanionNetwork() {
    }

    public static final CustomPacketPayload.Type<HelloPayload> HELLO_TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(
                    CompanionMod.NETWORK_NAMESPACE, "hello"));

    public static final StreamCodec<ByteBuf, HelloPayload> HELLO_CODEC =
            architecturyFramed(ByteBufCodecs.BYTE_ARRAY.map(HelloPayload::new, HelloPayload::data));

    public static final CustomPacketPayload.Type<InputPayload> INPUT_TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(
                    CompanionMod.NETWORK_NAMESPACE, "input"));

    public static final StreamCodec<ByteBuf, InputPayload> INPUT_CODEC =
            architecturyFramed(ByteBufCodecs.BYTE.map(InputPayload::new, InputPayload::keys));

    public static final CustomPacketPayload.Type<AbilityPayload> ABILITY_TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(
                    CompanionMod.NETWORK_NAMESPACE, "ability"));

    public static final StreamCodec<ByteBuf, AbilityPayload> ABILITY_CODEC =
            architecturyFramed(ByteBufCodecs.BYTE.map(AbilityPayload::new, AbilityPayload::slot));

    /** Every key edge the client detects, on its own channel: GLFW key code (varint) + released flag. Needs feature "keys". */
    public static final CustomPacketPayload.Type<KeyPayload> KEY_TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(
                    CompanionMod.NETWORK_NAMESPACE, "key"));

    public static final StreamCodec<ByteBuf, KeyPayload> KEY_CODEC = architecturyFramed(StreamCodec.composite(
            ByteBufCodecs.VAR_INT, KeyPayload::code,
            ByteBufCodecs.BOOL, KeyPayload::up,
            KeyPayload::new));

    /** Clientbound: server tells the Companion whether to run Quake and with which tuning. Field order = server State. */
    public static final CustomPacketPayload.Type<StatePayload> STATE_TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(
                    CompanionMod.NETWORK_NAMESPACE, "state"));

    public static final StreamCodec<ByteBuf, StatePayload> STATE_CODEC = architecturyFramed(StreamCodec.composite(
            ByteBufCodecs.BOOL, StatePayload::quake,
            ByteBufCodecs.STRING_UTF8, StatePayload::raceId,
            ByteBufCodecs.FLOAT, StatePayload::accel,
            ByteBufCodecs.FLOAT, StatePayload::maxWalk,
            ByteBufCodecs.FLOAT, StatePayload::maxSprint,
            StatePayload::new));

    /**
     * The server mod receives these channels through Architectury's NetworkManager. Architectury puts
     * every payload on the wire as one length-prefixed byte array (varint length + the inner codec's
     * bytes) and only then runs the receiver's own codec on those bytes. A bare payload is therefore
     * read at the wrong offset ("ByteArray with size 82 is bigger than allowed 59", or an empty
     * buffer for the 1-byte input packet). This wrapper produces that same framing.
     */
    private static <T> StreamCodec<ByteBuf, T> architecturyFramed(StreamCodec<ByteBuf, T> inner) {
        return new StreamCodec<ByteBuf, T>() {
            @Override
            public T decode(ByteBuf buf) {
                byte[] bytes = ByteBufCodecs.BYTE_ARRAY.decode(buf);
                ByteBuf in = Unpooled.wrappedBuffer(bytes);
                try {
                    return inner.decode(in);
                } finally {
                    in.release();
                }
            }

            @Override
            public void encode(ByteBuf buf, T value) {
                ByteBuf out = Unpooled.buffer();
                try {
                    inner.encode(out, value);
                    byte[] bytes = new byte[out.readableBytes()];
                    out.readBytes(bytes);
                    ByteBufCodecs.BYTE_ARRAY.encode(buf, bytes);
                } finally {
                    out.release();
                }
            }
        };
    }

    public record HelloPayload(byte[] data) implements CustomPacketPayload {
        @Override
        public Type<? extends CustomPacketPayload> type() {
            return HELLO_TYPE;
        }
    }

    public record StatePayload(boolean quake, String raceId, float accel, float maxWalk, float maxSprint)
            implements CustomPacketPayload {
        @Override
        public Type<? extends CustomPacketPayload> type() {
            return STATE_TYPE;
        }
    }

    public record AbilityPayload(byte slot) implements CustomPacketPayload {
        @Override
        public Type<? extends CustomPacketPayload> type() {
            return ABILITY_TYPE;
        }
    }

    public record KeyPayload(int code, boolean up) implements CustomPacketPayload {
        @Override
        public Type<? extends CustomPacketPayload> type() {
            return KEY_TYPE;
        }
    }

    public record InputPayload(byte keys) implements CustomPacketPayload {
        @Override
        public Type<? extends CustomPacketPayload> type() {
            return INPUT_TYPE;
        }
    }
}
