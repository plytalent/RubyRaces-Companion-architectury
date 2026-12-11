package ruby.ruby_races.race.impl;

import net.minecraft.server.level.ServerPlayer;
import ruby.ruby_races.race.PlayerData;
import ruby.ruby_races.race.RaceStats;
import ruby.ruby_races.station.Alchemy;
import ruby.ruby_races.station.Armory;
import ruby.ruby_races.station.Cookery;
import ruby.ruby_races.station.Station;
import ruby.ruby_races.station.StationSupport;
import ruby.ruby_races.station.StationSupport.Sync;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

/** Ruby, Grand Alchemical Artificer: lifesteal 0.5 plus Alchemy, Cookery and Armory stations. */
public final class CrystalsArtificer extends LifestealRace {
    private final StationSupport stations;

    public CrystalsArtificer(String id, String name, RaceStats stats) {
        super(id, name, stats, 0.5);
        Map<String, Supplier<Station>> factories = new LinkedHashMap<>();
        factories.put("alchemy", () -> new Alchemy(1));
        factories.put("cookery", () -> new Cookery(1));
        factories.put("armory", Armory::new);
        // hotbar 8 <- alchemy, 7 <- cookery, 0 <- armory (same slots as the plugin)
        stations = new StationSupport(factories, new Sync(8, "alchemy", 0), new Sync(7, "cookery", 0), new Sync(0, "armory", 0));
    }

    public StationSupport stations() { return stations; }

    @Override public boolean ownsStations() { return true; }
    @Override public void onRespawn(ServerPlayer p, PlayerData d) { StationSupport.removeLegacyKeys(p); }
    @Override public void onTickStart(ServerPlayer p, PlayerData d) { stations.syncHotbar(p, d); }
    @Override public void onLeave(ServerPlayer p, PlayerData d) { stations.removeEverything(p); }
}
