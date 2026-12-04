package com.avatarbending.ability;

import com.avatarbending.fx.BendProjectile;
import com.avatarbending.fx.Fx;
import com.avatarbending.fx.Tasks;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;

final class FireAbilities {
    private FireAbilities() {}

    static Ability[] create() {
        return new Ability[]{blast(), flamethrower(), wall(), combustion()};
    }

    private static Ability blast() {
        return new Ability(8, 14, (p, l, pw) -> {
            Vec3 dir = p.getLookAngle();
            Vec3 start = p.getEyePosition().add(dir.scale(0.8));
            Fx.sound(l, start, SoundEvents.BLAZE_SHOOT, 1f, 1.2f);
            new BendProjectile(l, p, start, dir.scale(1.3), 32, 0.8)
                    .trail(pos -> {
                        Fx.particles(l, ParticleTypes.FLAME, pos, 5, 0.12, 0.01);
                        Fx.particles(l, ParticleTypes.SMOKE, pos, 1, 0.05, 0.0);
                    })
                    .onEntity((e, pos) -> {
                        Fx.damage(l, p, e, (float) (5 * pw));
                        e.igniteForSeconds(4);
                        Fx.push(e, dir, 0.6, 0.2);
                        Fx.particles(l, ParticleTypes.FLAME, pos, 25, 0.4, 0.08);
                    })
                    .onBlock(pos -> Fx.particles(l, ParticleTypes.FLAME, pos, 18, 0.35, 0.06))
                    .launch();
            return true;
        });
    }

    private static Ability flamethrower() {
        return new Ability(18, 40, (p, l, pw) -> {
            Fx.sound(l, p.position(), SoundEvents.FIRECHARGE_USE, 1f, 0.8f);
            Tasks.timed(24, t -> {
                if (!p.isAlive()) return;
                Vec3 eye = p.getEyePosition().add(0, -0.3, 0);
                Vec3 dir = p.getLookAngle();
                for (int i = 1; i <= 9; i++) {
                    Fx.particles(l, ParticleTypes.FLAME, eye.add(dir.scale(i * 0.9)), 2 + i / 3, 0.05 + i * 0.03, 0.01);
                }
                if (t % 4 == 0) {
                    for (LivingEntity e : Fx.near(l, p, eye.add(dir.scale(4.5)), 5.5)) {
                        Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
                        if (to.length() < 9 && dir.dot(to.normalize()) > 0.8) {
                            Fx.damage(l, p, e, (float) (2 * pw));
                            e.igniteForSeconds(3);
                        }
                    }
                }
            });
            return true;
        });
    }

    private static Ability wall() {
        return new Ability(25, 160, (p, l, pw) -> {
            Vec3 dir = Fx.flat(p.getLookAngle());
            Vec3 perp = new Vec3(-dir.z, 0, dir.x);
            Vec3 center = p.position().add(dir.scale(5));
            Fx.sound(l, center, SoundEvents.FIRECHARGE_USE, 1.2f, 0.6f);
            Tasks.timed(100, t -> {
                Set<LivingEntity> hit = new HashSet<>();
                for (int i = -3; i <= 3; i++) {
                    Vec3 base = center.add(perp.scale(i));
                    for (double y = 0; y <= 2.5; y += 0.5) {
                        Fx.particles(l, ParticleTypes.FLAME, base.add(0, y, 0), 1, 0.15, 0.005);
                    }
                    if (t % 5 == 0) hit.addAll(Fx.near(l, p, base.add(0, 1.2, 0), 1.3));
                }
                for (LivingEntity e : hit) {
                    Fx.damage(l, p, e, (float) (2 * pw));
                    e.igniteForSeconds(5);
                }
            });
            return true;
        });
    }

    private static Ability combustion() {
        return new Ability(40, 220, (p, l, pw) -> {
            Vec3 eye = p.getEyePosition();
            Vec3 end = Fx.trace(p, l, 40, null);
            Vec3 diff = end.subtract(eye);
            double len = diff.length();
            Vec3 n = diff.normalize();
            for (double d = 1; d < len; d += 1.0) {
                Fx.particles(l, ParticleTypes.FLAME, eye.add(n.scale(d)), 2, 0.05, 0.0);
            }
            Fx.particles(l, ParticleTypes.EXPLOSION, end, 8, 1.5, 0);
            Fx.particles(l, ParticleTypes.FLAME, end, 80, 2.0, 0.15);
            Fx.sound(l, end, SoundEvents.GENERIC_EXPLODE, 1.5f, 0.9f);
            for (LivingEntity e : Fx.near(l, p, end, 5)) {
                Fx.damage(l, p, e, (float) (10 * pw));
                e.igniteForSeconds(6);
                Fx.push(e, e.getBoundingBox().getCenter().subtract(end), 1.2, 0.5);
            }
            return true;
        });
    }
}
