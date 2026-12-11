package ruby.ruby_races.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import ruby.ruby_races.network.CompanionClientState;

/**
 * Client-side Quake movement for the local player, only while the server's state packet says quake = true.
 *
 *  - AIR: vanilla's weak air control (Entity.moveRelative) is replaced by Quake's accelerate: you may add speed along
 *    the wish direction until your speed along it reaches max speed. Because that is measured along the wish
 *    direction only, turning while strafing keeps adding speed (air-strafing). Vanilla's 0.91 per-tick air drag is
 *    undone, since Quake has none.
 *  - HOP: if the jump key is held when landing, the hop tick skips ground friction and the sprint-jump boost, so the
 *    landing speed is kept (bunny hop).
 * Ground walking, water, ladders, elytra, flying and riding stay vanilla.
 */
public final class QuakeClient {
    private enum Mode { NONE, AIR, HOP }

    private static final double VANILLA_AIR_DRAG = 0.91;
    /** Hard ceiling on horizontal speed (blocks/tick) so a tuning mistake can't trip the server's speed check. */
    private static final double SPEED_CAP = 3.0;

    private static Mode mode = Mode.NONE;
    /** Horizontal velocity at the start of the tick, before the jump (and its sprint boost) is applied. */
    private static double aiVx, aiVz;
    private static boolean haveAi;

    private QuakeClient() {}

    private static boolean isActiveFor(Entity e) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || e != p || !CompanionClientState.quakeEnabled()) return false;
        return !p.getAbilities().flying && !p.isFallFlying() && !p.isInWater() && !p.isInLava()
                && !p.onClimbable() && !p.isPassenger() && !p.isSwimming() && !p.isSpectator()
                && !p.isSleeping() && !p.hasEffect(MobEffects.LEVITATION);
    }

    /** LivingEntity.aiStep, HEAD: remember the velocity before the jump is applied. */
    public static void onAiStep(LivingEntity e) {
        if (isActiveFor(e)) {
            Vec3 v = e.getDeltaMovement();
            aiVx = v.x;
            aiVz = v.z;
            haveAi = true;
        } else {
            haveAi = false;
        }
    }

    /** LivingEntity.travel, HEAD: decide what kind of tick this is. */
    public static void beginTravel(LivingEntity e) {
        mode = Mode.NONE;
        if (!isActiveFor(e)) return;
        if (!e.onGround()) {
            mode = Mode.AIR;
        } else if (haveAi && e.getDeltaMovement().y > 0.1 && Minecraft.getInstance().options.keyJump.isDown()) {
            mode = Mode.HOP; // jumped this tick while holding the key: it is a bunny hop
        }
    }

    /** Entity.moveRelative, HEAD: Quake air acceleration. Returns true when vanilla's version must be skipped. */
    public static boolean airAccelerate(Entity e, Vec3 input) {
        if (mode != Mode.AIR || !(e instanceof LocalPlayer p) || e != Minecraft.getInstance().player) return false;

        double strafe = input.x;    // left is positive
        double forward = input.z;
        double len = Math.sqrt(strafe * strafe + forward * forward);
        if (len < 1.0E-4) return true; // no movement keys: nothing to add (vanilla would add nothing either)

        double yaw = Math.toRadians(p.getYRot());
        double sin = Math.sin(yaw), cos = Math.cos(yaw);
        double wishX = (strafe * cos - forward * sin) / len;
        double wishZ = (forward * cos + strafe * sin) / len;

        Vec3 v = p.getDeltaMovement();
        double maxSpeed = p.isSprinting() ? CompanionClientState.quakeMaxSprint() : CompanionClientState.quakeMaxWalk();
        double addSpeed = maxSpeed - (v.x * wishX + v.z * wishZ);
        if (addSpeed <= 0) return true;
        double accelSpeed = Math.min(CompanionClientState.quakeAccel() * maxSpeed, addSpeed);

        p.setDeltaMovement(v.x + wishX * accelSpeed, v.y, v.z + wishZ * accelSpeed);
        return true;
    }

    /** LivingEntity.travel, RETURN: undo vanilla's air drag / ground friction where Quake does not have them. */
    public static void endTravel(LivingEntity e) {
        Mode m = mode;
        mode = Mode.NONE;
        if (m == Mode.NONE || e != Minecraft.getInstance().player) return;

        Vec3 d = e.getDeltaMovement();
        double x, z;
        if (m == Mode.AIR) {
            x = d.x / VANILLA_AIR_DRAG;
            z = d.z / VANILLA_AIR_DRAG;
        } else { // HOP: restore the speed from before the jump (no friction, no sprint-jump boost)
            x = aiVx;
            z = aiVz;
        }
        double speed = Math.sqrt(x * x + z * z);
        if (speed > SPEED_CAP) {
            x *= SPEED_CAP / speed;
            z *= SPEED_CAP / speed;
        }
        e.setDeltaMovement(x, d.y, z);
    }
}
