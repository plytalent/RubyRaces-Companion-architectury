package ruby.ruby_races.neoforge.client;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.minecraft.client.KeyMapping;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import ruby.ruby_races.CompanionMod;
import ruby.ruby_races.network.CompanionClientProtocol;
import ruby.ruby_races.network.CompanionClientState;
import ruby.ruby_races.network.CompanionKeys;
import ruby.ruby_races.network.CompanionNetwork;
import ruby.ruby_races.network.neoforge.CompanionPlatformNetworkImpl;

@Mod(value = CompanionMod.MOD_ID, dist = Dist.CLIENT)
public final class CompanionNeoForgeClient {
    // NeoForge 21.1 (FML 4) injects the mod event bus via the constructor;
    // FMLJavaModLoadingContext no longer exists.
    public CompanionNeoForgeClient(IEventBus modEventBus) {
        modEventBus.addListener(CompanionNeoForgeClient::registerPayloads);
        modEventBus.addListener(CompanionNeoForgeClient::registerKeys);
        NeoForge.EVENT_BUS.register(this);
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(CompanionMod.NETWORK_VERSION).optional();
        // IPayloadHandler<T> takes (payload, context), so the lambda needs two parameters.
        registrar.playToServer(CompanionNetwork.HELLO_TYPE, CompanionNetwork.HELLO_CODEC, (payload, context) -> { });
        registrar.playToServer(CompanionNetwork.INPUT_TYPE, CompanionNetwork.INPUT_CODEC, (payload, context) -> { });
        registrar.playToServer(CompanionNetwork.ABILITY_TYPE, CompanionNetwork.ABILITY_CODEC, (payload, context) -> { });
        registrar.playToServer(CompanionNetwork.KEY_TYPE, CompanionNetwork.KEY_CODEC, (payload, context) -> { });
        registrar.playToClient(CompanionNetwork.STATE_TYPE, CompanionNetwork.STATE_CODEC, (payload, context) ->
                CompanionClientState.update(payload.quake(), payload.raceId(), payload.accel(), payload.maxWalk(), payload.maxSprint()));
        CompanionPlatformNetworkImpl.markRegistered();
    }

    private static void registerKeys(RegisterKeyMappingsEvent event) {
        for (KeyMapping key : CompanionKeys.ABILITIES) {
            event.register(key);
        }
    }

    @SubscribeEvent
    public void onClientTick(ClientTickEvent.Post event) {
        CompanionClientProtocol.clientTick();
    }
}
