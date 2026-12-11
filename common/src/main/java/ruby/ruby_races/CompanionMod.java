package ruby.ruby_races;

/** Shared constants for the standalone client Companion. */
public final class CompanionMod {
    public static final String MOD_ID = "ruby_races_companion";
    public static final String NETWORK_NAMESPACE = "ruby_races";
    public static final String SERVER_MARKER = "RBRY";
    public static final int PROTOCOL_VERSION = 1;
    /**
     * Payload version string used in NeoForge channel negotiation. It must be EXACTLY equal to the
     * string the server mod (Ruby Races System) passes to {@code event.registrar(...)}.
     */
    public static final String NETWORK_VERSION = "ruby_races";
    public static final String MOD_VERSION = "1.3.0";

    private CompanionMod() {
    }
}
