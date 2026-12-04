package com.avatarbending.ability;

import com.avatarbending.fx.BendProjectile;
import com.avatarbending.fx.Fx;
import com.avatarbending.fx.Tasks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;

final class WaterAbilities {
    private WaterAbilities() {}

    static Ability[] create() {
        return new Ability[]{whip(), bullet(), heal(), wave()};
    }

    private static Ability whip() {
        return new Ability(8, 12, (p, l, pw) -> {
            LivingEntity[] hit = new LivingEntity[1];
            Vec3 end = Fx.trace(p, l, 9, hit);
            Vec3 eye = p.getEyePosition().add(0, -0.3, 0);
            Vec3 diff = end.subtract(eye);
            double len = diff.length();
            Vec3 n = diff.normalize();
            for (double k = 0; k < len; k += 0.4) {
                Fx.particles(l, ParticleTypes.SPLASH, eye.add(n.scale(k)), 3, 0.08, 0.1);
            }
            Fx.sound(l, end, SoundEvents.GENERIC_SPLASH, 1f, 1.2f);
            if (hit[0] != null) {
                Fx.damage(l, p, hit[0], (float) (4 * pw));
                Fx.push(hit[0], n, 0.9, 0.25);
                Fx.effect(hit[0], MobEffects.SLOWNESS, 40, 0);
                hit[0].clearFire();
            }
            return true;
        });
    }

    private static Ability bullet() {
        return new Ability(14, 25, (p, l, pw) -> {
            Vec3 dir = p.getLookAngle();
            Vec3 start = p.getEyePosition().add(dir.scale(0.8));
            Fx.sound(l, start, SoundEvents.GENERIC_SPLASH, 1f, 0.9f);
            new BendProjectile(l, p, start, dir.scale(1.4), 36, 0.9)
                    .gravity(0.02)
                    .trail(pos -> {
                        Fx.particles(l, ParticleTypes.BUBBLE, pos, 4, 0.15, 0.01);
                        Fx.particles(l, ParticleTypes.SPLASH, pos, 3, 0.15, 0.01);
                    })
                    .onEntity((e, pos) -> {
                        Fx.damage(l, p, e, (float) (5 * pw));
                        Fx.push(e, dir, 0.7, 0.2);
                        Fx.effect(e, MobEffects.SLOWNESS, 50, 1);
                        e.clearFire();
                        Fx.particles(l, ParticleTypes.SPLASH, pos, 30, 0.5, 0.2);
                    })
                    .onBlock(pos -> Fx.particles(l, ParticleTypes.SPLASH, pos, 20, 0.4, 0.15))
                    .launch();
            return true;
        });
    }

    private static Ability heal() {
        return new Ability(30, 200, (p, l, pw) -> {
            p.heal((float) (6 + 2 * pw));
            Fx.effect(p, MobEffects.REGENERATION, 100, 1);
            p.clearFire();
            p.removeEffect(MobEffects.POISON);
            p.removeEffect(MobEffects.WITHER);
            Fx.sound(l, p.position(), SoundEvents.GENERIC_SPLASH, 1f, 1.5f);
            Tasks.timed(30, t -> {
                if (!p.isAlive()) return;
                for (int i = 0; i < 3; i++) {
                    double a = t * 0.5 + i * 2.09;
                    Vec3 q = p.position().add(Math.cos(a), t * 0.07, Math.sin(a));
                    Fx.particles(l, ParticleTypes.HAPPY_VILLAGER, q, 1, 0.02, 0);
                    Fx.particles(l, ParticleTypes.SPLASH, q, 2, 0.05, 0);
                }
            });
            return true;
        });
    }

    private static Ability wave() {
        return new Ability(40, 240, (p, l, pw) -> {
            Vec3 dir = Fx.flat(p.getLookAngle());
            Vec3 perp = new Vec3(-dir.z, 0, dir.x);
            Vec3 origin = p.position().add(dir.scale(2));
            Set<LivingEntity> hit = new HashSet<>();
            Fx.sound(l, origin, SoundEvents.GENERIC_SPLASH, 1.5f, 0.5f);
            Tasks.timed(32, t -> {
                Vec3 c = origin.add(dir.scale(t * 0.9));
                BlockPos bp = BlockPos.containing(c.add(0, 1, 0));
                if (!l.getBlockState(bp).getCollisionShape(l, bp).isEmpty()) return;
                for (int i = -4; i <= 4; i++) {
                    for (double y = 0; y <= 2; y += 0.7) {
                        Fx.particles(l, ParticleTypes.BUBBLE, c.add(perp.scale(i)).add(0, y, 0), 2, 0.2, 0.05);
                    }
                }
                for (LivingEntity e : Fx.near(l, p, c.add(0, 1, 0), 4.2)) {
                    if (hit.add(e)) Fx.damage(l, p, e, (float) (5 * pw));
                    Fx.push(e, dir, 0.9, 0.3);
                    e.clearFire();
                }
            });
            return true;
        });
    }
}
