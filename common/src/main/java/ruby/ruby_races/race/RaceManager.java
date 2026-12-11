package ruby.ruby_races.race;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import dev.architectury.event.CompoundEventResult;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import ruby.ruby_races.debug.PacketLogger;
import ruby.ruby_races.gui.RaceSelectorGui;
import ruby.ruby_races.movement.Movement;
import ruby.ruby_races.race.impl.Elytrian;
import ruby.ruby_races.station.StationSupport;
import ruby.ruby_races.net.Companion;
import ruby.ruby_races.gui.VoidStorage;
import ruby.ruby_races.util.Scheduler;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.resources.ResourceLocation;
import ruby.ruby_races.RaceConfig;
import ruby.ruby_races.RubyRaces;
import ruby.ruby_races.compat.Compat;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Owns per-player race state. All access is on the server thread.
 * Persistence: <world>/ruby_races.json (replaces the Players_Races config string).
 */
public final class RaceManager {
    // Vanilla base values (same constants the plugin used).
    private static final double DEFAULT_SCALE = 1d;
    private static final double DEFAULT_SPEED = 0.10000000149011612d;
    private static final double DEFAULT_MAXHEALTH = 20d;
    private static final double DEFAULT_STEPHEIGHT = 0.6d;
    private static final double DEFAULT_JUMPSTRENGTH = 0.41999998688697815d;

    private static final ResourceLocation SCALE_ID = Compat.id("scale");
    private static final ResourceLocation SPEED_ID = Compat.id("speed");
    private static final ResourceLocation HEALTH_ID = Compat.id("health");
    private static final ResourceLocation STEP_ID = Compat.id("step_height");
    private static final ResourceLocation JUMP_ID = Compat.id("jump_strength");

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    /** uuid -> [raceId, "selected"|"unselected"] persisted between restarts. */
    private static final Map<UUID, Saved> SAVED = new LinkedHashMap<>();
    private static final Map<UUID, PlayerData> ONLINE = new HashMap<>();
    private static Path file;

    private static final class Saved {
        String race = Races.DEFAULT_ID;
        boolean selected = false;
        Set<String> unlocked = new HashSet<>();
    }

    private RaceManager() {}

    // ---- persistence ------------------------------------------------------------------

    public static void load(MinecraftServer srv) {
        SAVED.clear();
        file = srv.getWorldPath(LevelResource.ROOT).resolve("ruby_races.json");
        if (!Files.exists(file)) return;
        try (Reader r = Files.newBufferedReader(file)) {
            Map<String, Saved> raw = GSON.fromJson(r, new TypeToken<Map<String, Saved>>() {}.getType());
            if (raw == null) return;
            for (var e : raw.entrySet()) {
                try { SAVED.put(UUID.fromString(e.getKey()), e.getValue()); }
                catch (IllegalArgumentException bad) { RubyRaces.LOG.warn("Skipping bad uuid '{}'", e.getKey()); }
            }
        } catch (Exception e) {
            RubyRaces.LOG.warn("Could not read race data: {}", e.toString());
        }
    }

    public static void save() {
        if (file == null) return;
        Map<String, Saved> raw = new LinkedHashMap<>();
        SAVED.forEach((k, v) -> raw.put(k.toString(), v));
        try (Writer w = Files.newBufferedWriter(file)) { GSON.toJson(raw, w); }
        catch (IOException e) { RubyRaces.LOG.warn("Could not write race data: {}", e.toString()); }
    }

    // ---- lookup ----------------------------------------------------------------------

    public static PlayerData data(ServerPlayer p) { return ONLINE.get(p.getUUID()); }

    public static boolean keepsGliding(ServerPlayer p) {
        PlayerData d = ONLINE.get(p.getUUID());
        return d != null && Movement.keepsGliding(p, d);
    }

    public static boolean needsSelection(ServerPlayer p) {
        Saved s = SAVED.get(p.getUUID());
        return s == null || !s.selected;
    }

    // ---- lifecycle -------------------------------------------------------------------

    public static void onJoin(ServerPlayer p) {
        Saved s = SAVED.computeIfAbsent(p.getUUID(), k -> new Saved());
        Race race = Races.get(s.race);
        if (race == null) race = Races.defaultRace();
        ONLINE.put(p.getUUID(), new PlayerData(race, RaceConfig.sampleWindow));
        StationSupport.removeLegacyKeys(p);
        if (!race.ownsStations()) StationSupport.removeSynced(p);
        Elytrian.removeLeftoverWings(p); // wings given by an earlier build
        applyAttributes(p);
        if (!s.selected) {
            Scheduler.later(2, () -> {
                if (ONLINE.containsKey(p.getUUID()) && needsSelection(p)) promptSelection(p, false);
            });
        }
    }

    public static void onQuit(ServerPlayer p) {
        ONLINE.remove(p.getUUID());
        PacketLogger.onQuit(p.getUUID());
        VoidStorage.release(p.level().getServer(), p.getUUID());
        save();
    }

    public static void onRespawn(ServerPlayer p) {
        PlayerData d = ONLINE.get(p.getUUID());
        if (d == null) return;
        d.resetMotion();
        d.glideEnabled = false;
        d.fireworkBoostLeft = 0;
        applyAttributes(p);
        d.race.onRespawn(p, d);
    }

    /** Right-click with an item in the air; lets a race consume the use (Bird/Parrot seeds). */
    public static CompoundEventResult<ItemStack> onUseItem(Player player, InteractionHand hand) {
        if (!(player instanceof ServerPlayer sp)) return CompoundEventResult.pass();
        PlayerData d = ONLINE.get(sp.getUUID());
        if (d == null) return CompoundEventResult.pass();
        ItemStack stack = sp.getItemInHand(hand);
        if (Movement.useFirework(sp, d, stack)) return CompoundEventResult.interruptTrue(stack);
        return d.race.onUseItem(sp, d, stack) ? CompoundEventResult.interruptTrue(stack) : CompoundEventResult.pass();
    }

    public static void tick(ServerPlayer p) {
        PlayerData d = ONLINE.get(p.getUUID());
        if (d == null) return;
        d.race.onTickStart(p, d);

        // Forced selection: keep (re)opening the selector until a race is picked (was InventoryCloseEvent).
        if (p.tickCount % 20 == 0 && p.isAlive() && p.containerMenu == p.inventoryMenu && needsSelection(p)) {
            promptSelection(p, true);
        }

        // Vertical speed from position delta. (The plugin used Bukkit's player.getVelocity();
        // a server-side ServerPlayer's deltaMovement is not the client's real velocity.)
        double y = p.getY();
        if (!Double.isNaN(d.prevY)) {
            double dy = d.prevY - y; // positive while falling, blocks/tick
            if (Math.abs(dy) < 4.0) d.pushVelocity(dy); // ignore teleports
            else d.resetMotion();
        }
        d.prevY = y;

        Movement.sample(p, d);
        Movement.tick(p, d);

        d.race.onTickEnd(p, d);
    }

    // ---- selection, permissions, potions -----------------------------------------------------

    public static void promptSelection(ServerPlayer p, boolean warn) {
        if (warn) p.sendSystemMessage(Component.literal("⚠ You must select a race before playing!")
                .withStyle(net.minecraft.ChatFormatting.RED));
        RaceSelectorGui.open(p);
    }

    public static boolean canUse(ServerPlayer p, Race race) {
        if (race.permissionKey == null || !RaceConfig.enforceRacePermissions) return true;
        // Everything starts locked, ops included: unlock explicitly with /races unlock. (/races race set still
        // lets an op assign any race directly.)
        Saved s = SAVED.get(p.getUUID());
        return s != null && (s.unlocked.contains(race.permissionKey) || s.unlocked.contains("all"));
    }

    public static void setUnlocked(UUID id, String key, boolean unlocked) {
        Saved s = SAVED.computeIfAbsent(id, k -> new Saved());
        if (unlocked) s.unlocked.add(key); else s.unlocked.remove(key);
        save();
    }

    /** Race Reset / race potions, called from LivingEntityMixin when a player finishes drinking. */
    public static void onFinishUsing(ServerPlayer p, ItemStack stack) {
        PlayerData d = ONLINE.get(p.getUUID());
        if (d == null) return;

        // Cookery snacks: the effect is applied when the food is eaten (the plugin tagged it but never did this).
        if (Compat.hasTag(stack, "ruby_food_effect")) {
            Scheduler.later(1, () -> Compat.addEffect(p, Compat.stringTag(stack, "ruby_food_effect"),
                    Math.max(1, Compat.intTag(stack, "ruby_food_duration")), 0));
            return;
        }

        if (!stack.is(Items.POTION)) return;

        if (Compat.hasTag(stack, "ruby_race_reset")) {
            Scheduler.later(2, () -> {
                Saved s = SAVED.computeIfAbsent(p.getUUID(), k -> new Saved());
                s.selected = false; // clearRaceSelected
                save();
                if (ONLINE.containsKey(p.getUUID())) promptSelection(p, false);
            });
            return;
        }

        String raceId = Compat.stringTag(stack, "ruby_race_potion");
        if (raceId.isEmpty()) return;
        String target = raceId.equals("hsr_foxian") ? pickFoxianVariant() : raceId;
        Scheduler.later(1, () -> {
            Race race = Races.get(target);
            if (race != null && setRace(p, target)) {
                p.sendSystemMessage(Component.literal("Potion Switched To New Race ")
                        .append(Component.literal(race.name).withStyle(net.minecraft.ChatFormatting.LIGHT_PURPLE)));
            } else {
                p.sendSystemMessage(Component.literal("Switched To New Race Failed")
                        .withStyle(net.minecraft.ChatFormatting.AQUA));
            }
        });
    }

    private static String pickFoxianVariant() {
        double r = Math.random() * 100.0;
        if (r < 49.0) return "hsr_foxiancombat";
        if (r < 98.0) return "hsr_foxiantrade";
        return "hsr_foxian_jack_of_all_trade";
    }

    // ---- race changes -----------------------------------------------------------------

    public static boolean setRace(ServerPlayer p, String raceId) {
        Race race = Races.get(raceId);
        PlayerData d = ONLINE.get(p.getUUID());
        if (race == null || d == null) return false;
        if (d.race != race) d.race.onLeave(p, d);
        d.race = race;
        Saved s = SAVED.computeIfAbsent(p.getUUID(), k -> new Saved());
        s.race = race.id;
        s.selected = true;
        applyAttributes(p);
        d.race.onRespawn(p, d);
        Companion.sendState(p, d);
        save();
        return true;
    }

    /** Idempotent: strips our modifiers, resets bases, re-adds from the race's stats. */
    public static void applyAttributes(ServerPlayer p) {
        PlayerData d = ONLINE.get(p.getUUID());
        if (d == null) return;
        RaceStats st = d.race.stats;

        AttributeInstance scale = p.getAttribute(Attributes.SCALE);
        AttributeInstance speed = p.getAttribute(Attributes.MOVEMENT_SPEED);
        AttributeInstance health = p.getAttribute(Attributes.MAX_HEALTH);
        AttributeInstance step = p.getAttribute(Attributes.STEP_HEIGHT);
        AttributeInstance jump = p.getAttribute(Attributes.JUMP_STRENGTH);
        if (scale == null || speed == null || health == null || step == null || jump == null) return;

        scale.removeModifier(SCALE_ID);   scale.setBaseValue(DEFAULT_SCALE);
        speed.removeModifier(SPEED_ID);   speed.setBaseValue(DEFAULT_SPEED);
        health.removeModifier(HEALTH_ID); health.setBaseValue(DEFAULT_MAXHEALTH);
        step.removeModifier(STEP_ID);     step.setBaseValue(DEFAULT_STEPHEIGHT);
        jump.removeModifier(JUMP_ID);     jump.setBaseValue(DEFAULT_JUMPSTRENGTH);

        // Same formulas as BaseRaces.on_respawn.
        double healthDiff = DEFAULT_MAXHEALTH * st.hp() - DEFAULT_MAXHEALTH;
        double speedDiff = DEFAULT_SPEED * st.speed() - DEFAULT_SPEED;
        double scaleDiff = st.scale() * DEFAULT_SCALE - DEFAULT_SCALE;
        double jumpDiff = (scaleDiff * DEFAULT_JUMPSTRENGTH) / 3;
        double stepDiff = (scaleDiff * DEFAULT_STEPHEIGHT) / 2;

        if (scaleDiff != 0 || stepDiff != 0 || jumpDiff != 0 || speedDiff != 0 || healthDiff != 0) {
            var op = AttributeModifier.Operation.ADD_VALUE;
            scale.addOrReplacePermanentModifier(new AttributeModifier(SCALE_ID, scaleDiff, op));
            speed.addOrReplacePermanentModifier(new AttributeModifier(SPEED_ID, speedDiff, op));
            health.addOrReplacePermanentModifier(new AttributeModifier(HEALTH_ID, healthDiff, op));
            step.addOrReplacePermanentModifier(new AttributeModifier(STEP_ID, stepDiff, op));
            jump.addOrReplacePermanentModifier(new AttributeModifier(JUMP_ID, jumpDiff, op));
        }

        if (p.getHealth() > p.getMaxHealth()) p.setHealth(p.getMaxHealth());
    }
}
