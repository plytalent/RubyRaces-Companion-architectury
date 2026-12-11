package ruby.ruby_races.fabric.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import ruby.ruby_races.network.CompanionClientProtocol;
import ruby.ruby_races.network.CompanionClientState;
import ruby.ruby_races.network.CompanionKeys;
import ruby.ruby_races.network.CompanionNetwork;
import ruby.ruby_races.network.fabric.CompanionPlatformNetworkImpl;

public final class CompanionFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        PayloadTypeRegistry.playC2S().register(CompanionNetwork.HELLO_TYPE, CompanionNetwork.HELLO_CODEC);
        PayloadTypeRegistry.playC2S().register(CompanionNetwork.INPUT_TYPE, CompanionNetwork.INPUT_CODEC);
        PayloadTypeRegistry.playC2S().register(CompanionNetwork.ABILITY_TYPE, CompanionNetwork.ABILITY_CODEC);
        PayloadTypeRegistry.playC2S().register(CompanionNetwork.KEY_TYPE, CompanionNetwork.KEY_CODEC);
        PayloadTypeRegistry.playS2C().register(CompanionNetwork.STATE_TYPE, CompanionNetwork.STATE_CODEC);
        ClientPlayNetworking.registerGlobalReceiver(CompanionNetwork.STATE_TYPE, (payload, context) ->
                CompanionClientState.update(payload.quake(), payload.raceId(), payload.accel(), payload.maxWalk(), payload.maxSprint()));
        for (var key : CompanionKeys.ABILITIES) {
            KeyBindingHelper.registerKeyBinding(key);
        }
        CompanionPlatformNetworkImpl.markRegistered();
        ClientTickEvents.END_CLIENT_TICK.register(client -> CompanionClientProtocol.clientTick());
    }
}
