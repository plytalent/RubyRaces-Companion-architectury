package ruby.ruby_races.race;

import net.minecraft.server.level.ServerPlayer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * A race is now a plain object instead of a class full of static methods found by reflection.
 * Override only the hooks a race needs. Damage hooks return the new damage amount.
 */
public class Race {
    public final String id;
    public final String name;
    public final RaceStats stats;

    /** Not shown in the selector (phase 3) but still settable by command. */
    public boolean hidden = false;
    /** Race may use the companion-assisted Quake movement (phase 4). */
    public boolean quakeMovement = false;
    /** Outgoing-damage multiplier for races that scale it (DamageDeal_MULTIPLIER). */
    public double damageDeal = 1.0;
    /** Villager trade discount. Declared by the plugin's Foxians but never read anywhere. */
    public double tradeDiscount = 0.0;

    /**
     * Permission group needed to pick this race. The plugin used Bukkit nodes
     * (ruby.Ruby_Races_System.allow_<key>); here an op, or a player unlocked with /races unlock, qualifies.
     */
    public String permissionKey = null;

    /** What this race takes from blunt / pierce / slash hits (3-point budget, see DamageProfile). */
    public DamageProfile profile = DamageProfile.NEUTRAL;

    /** Player-facing passive descriptions, shown on the race info page. Keep in step with the behaviour. */
    public final List<String> passives = new ArrayList<>();

    public Race profile(DamageProfile p) { this.profile = p; return this; }
    public Race passive(String text) { this.passives.add(text); return this; }

    public Race locked(String key) { this.permissionKey = key; return this; }
    public Race hidden() { this.hidden = true; return this; }
    public Race quake() { this.quakeMovement = true; return this; }
    public Race damageDeal(double v) { this.damageDeal = v; return this; }
    public Race tradeDiscount(double v) { this.tradeDiscount = v; return this; }

    public Race(String id, String name, RaceStats stats) {
        this.id = id;
        this.name = name;
        this.stats = stats;
    }

    public void onTickStart(ServerPlayer p, PlayerData d) {}
    public void onTickEnd(ServerPlayer p, PlayerData d) {}
    public void onRespawn(ServerPlayer p, PlayerData d) {}
    public void onSave() {}

    /** True for races that own crafting stations (their hotbar output is cleaned up for everyone else). */
    public boolean ownsStations() { return false; }

    /** Called when the player switches away from this race (remove race-owned items, etc.). */
    public void onLeave(ServerPlayer p, PlayerData d) {}

    /** Victim-side hook, runs only for player-vs-player hits (matches the plugin). */
    public float onDamaged(ServerPlayer victim, PlayerData d, DamageSource src, float amount) { return amount; }

    /** Right-click with an item in the air. Return true if the race consumed the use. */
    public boolean onUseItem(ServerPlayer p, PlayerData d, ItemStack stack) { return false; }

    /** Attacker-side hook. */
    public float onAttackLanded(ServerPlayer attacker, PlayerData d, LivingEntity target, DamageSource src, float amount) { return amount; }
}
