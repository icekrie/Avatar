package com.avatarbending.ability;

import com.avatarbending.ModEffects;
import com.avatarbending.fx.BendProjectile;
import com.avatarbending.fx.Fx;
import com.avatarbending.fx.Tasks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

final class IceAbilities {
    private IceAbilities() {}

    static Ability[] create() {
        return new Ability[]{shards(), freeze(), spikes(), blizzard()};
    }

    private static Ability shards() {
        return new Ability(12, 20, (p, l, pw) -> {
            Vec3 start = p.getEyePosition().add(p.getLookAngle().scale(0.8));
            Fx.sound(l, start, SoundEvents.GLASS_BREAK, 0.8f, 1.6f);
            for (int i = -1; i <= 1; i++) {
                Vec3 dir = p.getLookAngle().yRot(i * 0.15f);
                new BendProjectile(l, p, start, dir.scale(1.5), 28, 0.7)
                        .trail(pos -> {
                            Fx.particles(l, ParticleTypes.SNOWFLAKE, pos, 3, 0.08, 0.0);
                            Fx.particles(l, Fx.block(Blocks.ICE), pos, 1, 0.05, 0.0);
                        })
                        .onEntity((e, pos) -> {
                            Fx.damage(l, p, e, (float) (3.5 * pw));
                            Fx.effect(e, ModEffects.FROSTBITE, 80, 0);
                            Fx.push(e, dir, 0.4, 0.1);
                            Fx.particles(l, ParticleTypes.SNOWFLAKE, pos, 15, 0.3, 0.05);
                        })
                        .onBlock(pos -> Fx.particles(l, Fx.block(Blocks.ICE), pos, 10, 0.25, 0.05))
                        .launch();
            }
            return true;
        });
    }

    private static Ability freeze() {
        return new Ability(18, 80, (p, l, pw) -> {
            LivingEntity[] hit = new LivingEntity[1];
            Vec3 end = Fx.trace(p, l, 15, hit);
            if (hit[0] == null) return false;
            LivingEntity e = hit[0];
            Fx.damage(l, p, e, (float) (3 * pw));
            Fx.effect(e, ModEffects.STUN, 60, 0);
            Fx.effect(e, ModEffects.FROSTBITE, 120, 0);
            e.clearFire();
            Vec3 c = e.getBoundingBox().getCenter();
            Fx.particles(l, ParticleTypes.SNOWFLAKE, c, 50, 0.6, 0.05);
            Fx.particles(l, Fx.block(Blocks.ICE), c, 40, 0.5, 0.05);
            Fx.sound(l, c, SoundEvents.GLASS_BREAK, 1.2f, 0.7f);
            return true;
        });
    }

    private static Ability spikes() {
        return new Ability(25, 140, (p, l, pw) -> {
            Vec3 dir = Fx.flat(p.getLookAngle());
            Vec3 origin = p.position();
            Set<LivingEntity> hit = new HashSet<>();
            Fx.sound(l, origin, SoundEvents.GLASS_BREAK, 1.2f, 0.5f);
            Tasks.timed(16, t -> {
                Vec3 c = origin.add(dir.scale(1.5 + t * 0.8));
                BlockPos bp = BlockPos.containing(c.add(0, 0.5, 0));
                if (!l.getBlockState(bp).getCollisionShape(l, bp).isEmpty()) return;
                for (double y = 0; y <= 2.0; y += 0.5) {
                    Fx.particles(l, Fx.block(Blocks.PACKED_ICE), c.add(0, y, 0), 4, 0.25 * (1 - y / 2.5), 0.02);
                    Fx.particles(l, ParticleTypes.SNOWFLAKE, c.add(0, y, 0), 1, 0.1, 0.0);
                }
                for (LivingEntity e : Fx.near(l, p, c.add(0, 1, 0), 1.6)) {
                    if (hit.add(e)) {
                        Fx.damage(l, p, e, (float) (5 * pw));
                        Fx.effect(e, ModEffects.STUN, 20, 0);
                        Fx.effect(e, ModEffects.FROSTBITE, 100, 0);
                        Fx.push(e, Vec3.ZERO, 0, 0.7);
                    }
                }
            });
            return true;
        });
    }

    private static Ability blizzard() {
        return new Ability(40, 300, (p, l, pw) -> {
            Vec3 center = Fx.trace(p, l, 12, null);
            Fx.sound(l, center, SoundEvents.GLASS_BREAK, 1f, 0.4f);
            Tasks.timed(120, t -> {
                ThreadLocalRandom r = ThreadLocalRandom.current();
                for (int i = 0; i < 14; i++) {
                    double a = r.nextDouble() * Math.PI * 2;
                    double d = r.nextDouble() * 7;
                    Fx.particles(l, ParticleTypes.SNOWFLAKE,
                            center.add(Math.cos(a) * d, r.nextDouble() * 4, Math.sin(a) * d), 1, 0.1, 0.02);
                }
                for (LivingEntity e : Fx.near(l, p, center.add(0, 1.5, 0), 7)) {
                    if (t % 10 == 0) {
                        Fx.effect(e, MobEffects.SLOWNESS, 40, 1);
                        Fx.effect(e, ModEffects.FROSTBITE, 60, 0);
                    }
                    if (t % 20 == 0) Fx.damage(l, p, e, (float) (1.5 * pw));
                }
            });
            return true;
        });
    }
}
