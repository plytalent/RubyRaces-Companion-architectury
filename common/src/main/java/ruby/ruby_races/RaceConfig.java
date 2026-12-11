package ruby.ruby_races;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.architectury.platform.Platform;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

/** Replaces config.yml. Stored at config/ruby_races.json. Redis support was dropped. */
public final class RaceConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    /** TF2 model: damage% of max HP = coefficient * (speed / divisor), speed in Hammer units/s. */
    public static double fallCoefficient = 5d;
    public static double fallDivisor = 300d;
    /** No fall damage at or below this speed (TF2: 650 Hammer units/s, about 12.4 blocks/s). */
    public static double fallSafeSpeed = 650d;
    /** Random spread, 0.2 = +-20% like TF2's default. 0 disables it. */
    public static double fallVariance = 0.2d;
    /** Number of ticks in the rolling fall-velocity window. */
    public static int sampleWindow = 8;
    /** Master toggle for the custom damage pipeline (was Enabled_Fall_Damage). */
    public static boolean enabledFallDamage = true;
    /**
     * The plugin only ran race damage hooks for player-vs-player melee hits (Listener.onPlayerDamage
     * returned early otherwise), which left arrow/wither/fire logic unreachable. false = same as the
     * plugin; true = run race hooks for every damage source.
     */
    public static boolean raceHooksAllDamage = true;
    /**
     * The plugin's permission check was misspelled (check_permmission) and never ran, so "locked" races
     * were open to everyone. true = enforce (ops, or players given /races unlock); false = legacy, open to all.
     */
    public static boolean enforceRacePermissions = true;
    /** Accept the optional companion client mod (adds payload channels; set false for a channel-free server). */
    public static boolean companionEnabled = true;
    /** What to do when the RBRY companion announces itself: KICK or FORCE_RACE. */
    public static String companionAction = "KICK";
    /** Race forced when companionAction=FORCE_RACE. */
    public static String companionFallbackRace = "human";
    /** Marker placed in the server MOTD so the companion knows this server wants the RBRY handshake. */
    public static String companionServerMarker = "RBRY";
    /** Elytrian rockets: false = vanilla boost; true = the plugin's custom 3 blocks/tick push. */
    public static boolean customFireworkBoost = false;
    /** Firework boost speed in blocks/tick. The plugin used 3.0, which is very fast. */
    public static double fireworkBoostSpeed = 3.0;

    private static final class Data {
        double FALL_COEFFICIENT = fallCoefficient;
        double FALL_DIVISOR = fallDivisor;
        double FALL_SAFE_SPEED = fallSafeSpeed;
        double FALL_VARIANCE = fallVariance;
        int MAX_SAMPLE_FALL_VELOCITY = sampleWindow;
        boolean Enabled_Fall_Damage = enabledFallDamage;
        boolean RACE_HOOKS_ALL_DAMAGE = raceHooksAllDamage;
        boolean ENFORCE_RACE_PERMISSIONS = enforceRacePermissions;
        boolean COMPANION_ENABLED = companionEnabled;
        String COMPANION_ACTION = companionAction;
        String COMPANION_FALLBACK_RACE = companionFallbackRace;
        String COMPANION_SERVER_MARKER = companionServerMarker;
        boolean CUSTOM_FIREWORK_BOOST = customFireworkBoost;
        double FIREWORK_BOOST_SPEED = fireworkBoostSpeed;
    }

    private static Path path() { return Platform.getConfigFolder().resolve("ruby_races.json"); }

    public static void load() {
        Path p = path();
        if (!Files.exists(p)) { save(); return; }
        try (Reader r = Files.newBufferedReader(p)) {
            Data d = GSON.fromJson(r, Data.class);
            if (d == null) return;
            fallCoefficient = d.FALL_COEFFICIENT;
            fallDivisor = d.FALL_DIVISOR > 0 ? d.FALL_DIVISOR : 300d;
            fallSafeSpeed = Math.max(0, d.FALL_SAFE_SPEED);
            fallVariance = Math.max(0, Math.min(1, d.FALL_VARIANCE));
            sampleWindow = Math.max(1, d.MAX_SAMPLE_FALL_VELOCITY);
            enabledFallDamage = d.Enabled_Fall_Damage;
            raceHooksAllDamage = d.RACE_HOOKS_ALL_DAMAGE;
            enforceRacePermissions = d.ENFORCE_RACE_PERMISSIONS;
            companionEnabled = d.COMPANION_ENABLED;
            companionAction = normalizeAction(d.COMPANION_ACTION);
            companionFallbackRace = d.COMPANION_FALLBACK_RACE == null || d.COMPANION_FALLBACK_RACE.isBlank() ? "human" : d.COMPANION_FALLBACK_RACE;
            companionServerMarker = d.COMPANION_SERVER_MARKER == null || d.COMPANION_SERVER_MARKER.isBlank() ? "RBRY" : d.COMPANION_SERVER_MARKER;
            customFireworkBoost = d.CUSTOM_FIREWORK_BOOST;
            fireworkBoostSpeed = d.FIREWORK_BOOST_SPEED > 0 ? d.FIREWORK_BOOST_SPEED : 3.0;
        } catch (Exception e) {
            RubyRaces.LOG.warn("Could not read {}, using defaults: {}", p, e.toString());
        }
    }

    private static String normalizeAction(String value) {
        return "FORCE_RACE".equalsIgnoreCase(value) ? "FORCE_RACE" : "KICK";
    }

    public static void save() {
        Data d = new Data();
        d.FALL_COEFFICIENT = fallCoefficient;
        d.FALL_DIVISOR = fallDivisor;
        d.FALL_SAFE_SPEED = fallSafeSpeed;
        d.FALL_VARIANCE = fallVariance;
        d.MAX_SAMPLE_FALL_VELOCITY = sampleWindow;
        d.Enabled_Fall_Damage = enabledFallDamage;
        d.RACE_HOOKS_ALL_DAMAGE = raceHooksAllDamage;
        d.ENFORCE_RACE_PERMISSIONS = enforceRacePermissions;
        d.COMPANION_ENABLED = companionEnabled;
        d.COMPANION_ACTION = normalizeAction(companionAction);
        d.COMPANION_FALLBACK_RACE = companionFallbackRace;
        d.COMPANION_SERVER_MARKER = companionServerMarker;
        d.CUSTOM_FIREWORK_BOOST = customFireworkBoost;
        d.FIREWORK_BOOST_SPEED = fireworkBoostSpeed;
        try {
            Files.createDirectories(path().getParent());
            try (Writer w = Files.newBufferedWriter(path())) { GSON.toJson(d, w); }
        } catch (IOException e) {
            RubyRaces.LOG.warn("Could not write config: {}", e.toString());
        }
    }
}
