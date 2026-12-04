package com.avatarbending.fx;

import net.minecraft.core.Holder;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Helpers shared by all abilities. If a Minecraft API call changes, fix it here once.
 */
public final class Fx {
    private Fx() {}

    public static void particles(ServerLevel l, ParticleOptions type, Vec3 pos, int count, double spread, double speed) {
        l.sendParticles(type, pos.x, pos.y, pos.z, count, spread, spread, spread, speed);
    }

    public static BlockParticleOption block(Block b) {
        return new BlockParticleOption(ParticleTypes.BLOCK, b.defaultBlockState());
    }

    // Two overloads so it works whether a SoundEvents constant is a SoundEvent or a Holder.
    public static void sound(ServerLevel l, Vec3 pos, SoundEvent s, float vol, float pitch) {
        l.playSound(null, pos.x, pos.y, pos.z, s, SoundSource.PLAYERS, vol, pitch);
    }

    public static void sound(ServerLevel l, Vec3 pos, Holder<SoundEvent> s, float vol, float pitch) {
        l.playSound(null, pos.x, pos.y, pos.z, s, SoundSource.PLAYERS, vol, pitch);
    }

    public static void damage(ServerLevel l, ServerPlayer owner, LivingEntity target, float amount) {
        target.hurtServer(l, l.damageSources().playerAttack(owner), amount);
    }

    /** Horizontal push + vertical boost, synced to clients. */
    public static void push(LivingEntity e, Vec3 dir, double horizontal, double up) {
        Vec3 d = new Vec3(dir.x, 0, dir.z).normalize().scale(horizontal);
        e.setDeltaMovement(e.getDeltaMovement().add(d.x, up, d.z));
        e.hurtMarked = true;
    }

    public static void effect(LivingEntity e, Holder<MobEffect> eff, int ticks, int amp) {
        e.addEffect(new MobEffectInstance(eff, ticks, amp));
    }

    /** Normalised horizontal direction. */
    public static Vec3 flat(Vec3 v) {
        Vec3 f = new Vec3(v.x, 0, v.z);
        return f.lengthSqr() < 1.0E-6 ? new Vec3(0, 0, 1) : f.normalize();
    }

    /** Living entities (not owner) whose centre is within r of c. */
    public static List<LivingEntity> near(ServerLevel l, Entity owner, Vec3 c, double r) {
        return l.getEntitiesOfClass(LivingEntity.class, new AABB(c.add(-r, -r, -r), c.add(r, r, r)),
                e -> e != owner && e.isAlive() && !e.isSpectator()
                        && e.getBoundingBox().getCenter().distanceTo(c) <= r);
    }

    /** Living entities (not owner) whose bounding box touches a point inflated by r. */
    public static List<LivingEntity> touching(ServerLevel l, Entity owner, Vec3 c, double r) {
        return l.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(r),
                e -> e != owner && e.isAlive() && !e.isSpectator());
    }

    /**
     * Ray from the player's eyes. Returns the end point (block hit, entity hit or max range).
     * If hitOut is not null, hitOut[0] receives the first living entity hit.
     */
    public static Vec3 trace(ServerPlayer p, ServerLevel l, double range, LivingEntity[] hitOut) {
        Vec3 eye = p.getEyePosition();
        Vec3 dir = p.getLookAngle();
        Vec3 end = eye.add(dir.scale(range));
        BlockHitResult br = l.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        if (br.getType() != HitResult.Type.MISS) end = br.getLocation();
        double max = eye.distanceTo(end);
        for (double d = 0.5; d <= max; d += 0.5) {
            Vec3 pos = eye.add(dir.scale(d));
            List<LivingEntity> es = touching(l, p, pos, 0.5);
            if (!es.isEmpty()) {
                if (hitOut != null) hitOut[0] = es.get(0);
                return pos;
            }
        }
        return end;
    }
}
