package com.avatarbending.ability;

import com.avatarbending.fx.BendProjectile;
import com.avatarbending.fx.Fx;
import com.avatarbending.fx.Tasks;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

final class SandAbilities {
    private SandAbilities() {}

    static Ability[] create() {
        return new Ability[]{blast(), storm(), quicksand(), surf()};
    }

    private static Ability blast() {
        return new Ability(8, 12, (p, l, pw) -> {
            Vec3 dir = p.getLookAngle();
            Vec3 start = p.getEyePosition().add(dir.scale(0.8));
            Fx.sound(l, start, SoundEvents.GRAVEL_BREAK, 1f, 1.3f);
            new BendProjectile(l, p, start, dir.scale(1.4), 28, 1.0)
                    .trail(pos -> Fx.particles(l, Fx.block(Blocks.SAND), pos, 8, 0.25, 0.02))
                    .onEntity((e, pos) -> {
                        Fx.damage(l, p, e, (float) (3 * pw));
                        Fx.effect(e, MobEffects.BLINDNESS, 60, 0);
                        Fx.push(e, dir, 0.5, 0.1);
                        Fx.particles(l, Fx.block(Blocks.SAND), pos, 30, 0.5, 0.1);
                    })
                    .onBlock(pos -> Fx.particles(l, Fx.block(Blocks.SAND), pos, 20, 0.4, 0.08))
                    .launch();
            return true;
        });
    }

    private static Ability storm() {
        return new Ability(20, 120, (p, l, pw) -> {
            Fx.effect(p, MobEffects.SPEED, 80, 0);
            Fx.sound(l, p.position(), SoundEvents.GRAVEL_BREAK, 1.2f, 0.5f);
            Tasks.timed(80, t -> {
                if (!p.isAlive()) return;
                ThreadLocalRandom r = ThreadLocalRandom.current();
                Vec3 c = p.position();
                for (int i = 0; i < 12; i++) {
                    double a = r.nextDouble() * Math.PI * 2;
                    double d = r.nextDouble() * 4;
                    Fx.particles(l, Fx.block(Blocks.SAND), c.add(Math.cos(a) * d, r.nextDouble() * 2.5, Math.sin(a) * d), 1, 0.1, 0.02);
                }
                for (LivingEntity e : Fx.near(l, p, c.add(0, 1, 0), 4)) {
                    if (t % 10 == 0) {
                        Fx.effect(e, MobEffects.BLINDNESS, 40, 0);
                        Fx.effect(e, MobEffects.SLOWNESS, 40, 1);
                    }
                    if (t % 20 == 0) Fx.damage(l, p, e, (float) pw);
                }
            });
            return true;
        });
    }

    private static Ability quicksand() {
        return new Ability(25, 160, (p, l, pw) -> {
            Vec3 center = Fx.trace(p, l, 12, null);
            Fx.sound(l, center, SoundEvents.GRAVEL_BREAK, 1f, 0.6f);
            Tasks.timed(80, t -> {
                for (int i = 0; i < 16; i++) {
                    double a = t * 0.3 + i * Math.PI / 8;
                    Fx.particles(l, Fx.block(Blocks.SAND), center.add(Math.cos(a) * 3, 0.1, Math.sin(a) * 3), 1, 0.1, 0.0);
                }
                for (LivingEntity e : Fx.near(l, p, center.add(0, 0.5, 0), 3)) {
                    Vec3 m = e.getDeltaMovement();
                    Vec3 pull = center.subtract(e.position());
                    e.setDeltaMovement(m.x * 0.3 + pull.x * 0.03, Math.min(m.y, -0.15), m.z * 0.3 + pull.z * 0.03);
                    e.hurtMarked = true;
                    Fx.effect(e, MobEffects.SLOWNESS, 20, 4);
                }
            });
            return true;
        });
    }

    private static Ability surf() {
        return new Ability(30, 140, (p, l, pw) -> {
            Set<LivingEntity> hit = new HashSet<>();
            Fx.sound(l, p.position(), SoundEvents.GRAVEL_BREAK, 1.2f, 1.0f);
            Tasks.timed(30, t -> {
                if (!p.isAlive()) return;
                Vec3 d = Fx.flat(p.getLookAngle());
                p.setDeltaMovement(d.x * 0.8, p.getDeltaMovement().y, d.z * 0.8);
                p.hurtMarked = true;
                p.resetFallDistance();
                Fx.particles(l, Fx.block(Blocks.SAND), p.position().add(0, 0.2, 0), 10, 0.4, 0.05);
                for (LivingEntity e : Fx.near(l, p, p.position().add(0, 1, 0), 1.7)) {
                    Fx.push(e, e.position().subtract(p.position()), 0.6, 0.2);
                    if (hit.add(e)) Fx.damage(l, p, e, (float) (2 * pw));
                }
            });
            return true;
        });
    }
}
