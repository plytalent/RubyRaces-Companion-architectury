# Ruby Races Companion - Architectury 1.21.1(This Readme is outdated)

Separate client-only Architectury mod for Fabric and NeoForge.

## Networking
The Companion sends only two client-to-server play payloads:
- `ruby_races:hello`
- `ruby_races:input`

There is no clientbound state packet.

NeoForge payload registration is **NeoForge-module-only**. `RegisterPayloadHandlersEvent` must never be imported from `common` or `fabric` sources. For NeoForge 21.1.238, registration is done from the mod event bus and uses `PayloadRegistrar.playToServer(...)`.

Fabric uses `PayloadTypeRegistry.playC2S()` and `ClientPlayNetworking.send()`.

Run:
`./gradlew clean build`

## ExpectPlatform layout
`CompanionPlatformNetwork` lives in `ruby.ruby_races.network` (common), so Architectury requires the loader implementations at:
- `neoforge/.../ruby/ruby_races/network/neoforge/CompanionPlatformNetworkImpl.java`
- `fabric/.../ruby/ruby_races/network/fabric/CompanionPlatformNetworkImpl.java`

NeoForge 21.1 injects the mod event bus through the `@Mod` constructor (`IEventBus`); `FMLJavaModLoadingContext` is gone.

## What this jar contains (cleanup)
Earlier copies of this project carried the whole server mod (`RubyRaces.java`, races, GUIs, mixins, the race-reset recipe, a second
`@Mod`) inside the client jar. That is removed: the Companion is now only `CompanionMod`, the `network` package, the two loader entry
points and their transport classes. Never install it next to the server jar in the same game instance (singleplayer/dev client): they
are separate mods and no longer share any classes.

## Protocol notes
- Hello features announced: `input`, `ability`, `quake`. Announcing `quake` makes the server switch its own Quake fallback off for this client.
- A failed send (for example a server that has the RBRY marker but not our channels) now switches the Companion off for that connection
  instead of throwing inside the client tick.
- The handshake is triggered by the `RBRY` marker in the server list **name or MOTD**. The server adds it to its MOTD at startup, so it
  works from the multiplayer list (which pings). Direct Connect never pings, so the marker is not seen there.

## Client-side Quake (1.2.0)
- The server sends `ruby_races:state` (clientbound; bool quake, string raceId, floats accel / maxWalk / maxSprint, wrapped in Architectury's
  byte-array framing like the other channels) after the hello and whenever the race changes. `CompanionClientState` holds it and resets on disconnect.
- While `quake` is true, `client/QuakeClient` + two client mixins (`EntityMixin.moveRelative`, `LivingEntityMixin.aiStep/travel`) change the local
  player's movement: Quake air acceleration with no air drag, and bunny hops that keep landing speed when the jump key is held.
  Ground, water, ladders, elytra/fake glide, creative flight and riding stay vanilla.
- Tuning lives on the server (`QUAKE_ACCEL`, `QUAKE_MAX_WALK`, `QUAKE_MAX_SPRINT` in `config/ruby_races.json`, blocks per tick); clients get it in the state packet.
- New files in the jar: `ruby_races_companion.mixins.json` (referenced from both manifests) and package `ruby.ruby_races.client`.
