package ruby.ruby_races.network;

/** Last state sent by the RubyRaces server to the Companion client. */
public final class CompanionClientState {
    // Defaults match the server's config defaults, used until the first state packet arrives.
    private static volatile boolean quakeEnabled;
    private static volatile String raceId = "";
    private static volatile float quakeAccel = 0.045f;
    private static volatile float quakeMaxWalk = 0.7f;
    private static volatile float quakeMaxSprint = 0.9f;

    private CompanionClientState() {
    }

    public static void update(boolean quake, String race, float accel, float maxWalk, float maxSprint) {
        quakeEnabled = quake;
        raceId = race == null ? "" : race;
        // Never trust the wire: keep the tuning inside a range that cannot break movement.
        if (Float.isFinite(accel)) quakeAccel = Math.max(0.001f, Math.min(accel, 0.5f));
        if (Float.isFinite(maxWalk)) quakeMaxWalk = Math.max(0.05f, Math.min(maxWalk, 3.0f));
        if (Float.isFinite(maxSprint)) quakeMaxSprint = Math.max(0.05f, Math.min(maxSprint, 3.0f));
    }

    public static void reset() {
        quakeEnabled = false;
        raceId = "";
        quakeAccel = 0.045f;
        quakeMaxWalk = 0.7f;
        quakeMaxSprint = 0.9f;
    }

    public static boolean quakeEnabled() { return quakeEnabled; }
    public static String raceId() { return raceId; }
    public static float quakeAccel() { return quakeAccel; }
    public static float quakeMaxWalk() { return quakeMaxWalk; }
    public static float quakeMaxSprint() { return quakeMaxSprint; }
}
