package com.avatarbending.ability;

import com.avatarbending.ModEffects;
import com.avatarbending.fx.Fx;
import com.avatarbending.fx.Tasks;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

final class LightningAbilities {
    private LightningAbilities() {}

    static Ability[] create() {
        return new Ability[]{spark(), strike(), chain(), storm()};
    }

    private static void line(ServerLevel l, Vec3 a, Vec3 b) {
        Vec3 d = b.subtract(a);
        double len = d.length();
        Vec3 n = d.normalize();
        ThreadLocalRandom r = ThreadLocalRandom.current();
        for (double k = 0; k < len; k += 0.6) {
            Vec3 q = a.add(n.scale(k)).add((r.nextDouble() - 0.5) * 0.3, (r.nextDouble() - 0.5) * 0.3, (r.nextDouble() - 0.5) * 0.3);
            Fx.particles(l, ParticleTypes.ELECTRIC_SPARK, q, 2, 0.05, 0.0);
        }
    }

    private static void bolt(ServerLevel l, ServerPlayer p, Vec3 ground, double radius, float dmg) {
        line(l, ground.add(0, 16, 0), ground);
        Fx.particles(l, ParticleTypes.ELECTRIC_SPARK, ground, 40, radius / 2, 0.3);
        Fx.particles(l, ParticleTypes.EXPLOSION, ground, 2, 0.5, 0);
        Fx.sound(l, ground, SoundEvents.LIGHTNING_BOLT_THUNDER, 1.5f, 1.2f);
        for (LivingEntity e : Fx.near(l, p, ground.add(0, 1, 0), radius)) {
            Fx.damage(l, p, e, dmg);
            Fx.effect(e, ModEffects.SHOCKED, 100, 0);
            Fx.effect(e, ModEffects.STUN, 20, 0);
            e.igniteForSeconds(2);
        }
    }

    private static Ability spark() {
        return new Ability(12, 14, (p, l, pw) -> {
            LivingEntity[] hit = new LivingEntity[1];
            Vec3 end = Fx.trace(p, l, 28, hit);
            line(l, p.getEyePosition().add(0, -0.3, 0), end);
            Fx.sound(l, end, SoundEvents.LIGHTNING_BOLT_THUNDER, 0.4f, 2.0f);
            if (hit[0] != null) {
                Fx.damage(l, p, hit[0], (float) (6 * pw));
                Fx.effect(hit[0], ModEffects.SHOCKED, 80, 0);
            }
            return true;
        });
    }

    private static Ability strike() {
        return new Ability(25, 100, (p, l, pw) -> {
            Vec3 end = Fx.trace(p, l, 30, null);
            bolt(l, p, end, 3.5, (float) (12 * pw));
            return true;
        });
    }

    private static Ability chain() {
        return new Ability(30, 160, (p, l, pw) -> {
            LivingEntity[] hit = new LivingEntity[1];
            Fx.trace(p, l, 25, hit);
            if (hit[0] == null) return false;
            LivingEntity cur = hit[0];
            Set<LivingEntity> seen = new HashSet<>();
            seen.add(cur);
            Vec3 prev = p.getEyePosition().add(0, -0.3, 0);
            for (int k = 0; k < 5 && cur != null; k++) {
                Vec3 c = cur.getBoundingBox().getCenter();
                line(l, prev, c);
                Fx.damage(l, p, cur, (float) ((7 - k) * pw * 0.8));
                Fx.effect(cur, ModEffects.SHOCKED, 60, 0);
                prev = c;
                LivingEntity next = null;
                double best = 1e9;
                for (LivingEntity e : Fx.near(l, p, c, 7)) {
                    if (seen.contains(e)) continue;
                    double dd = e.distanceToSqr(cur);
                    if (dd < best) {
                        best = dd;
                        next = e;
                    }
                }
                if (next != null) seen.add(next);
                cur = next;
            }
            Fx.sound(l, prev, SoundEvents.LIGHTNING_BOLT_THUNDER, 0.8f, 1.6f);
            return true;
        });
    }

    private static Ability storm() {
        return new Ability(45, 320, (p, l, pw) -> {
            Vec3 center = Fx.trace(p, l, 25, null);
            Tasks.timed(100, t -> {
                ThreadLocalRandom r = ThreadLocalRandom.current();
                Fx.particles(l, ParticleTypes.ELECTRIC_SPARK, center.add(0, 6, 0), 20, 5, 0.1);
                if (t % 8 == 0) {
                    double a = r.nextDouble() * Math.PI * 2;
                    double d = r.nextDouble() * 8;
                    bolt(l, p, center.add(Math.cos(a) * d, 0, Math.sin(a) * d), 2.5, (float) (7 * pw));
                }
            });
            return true;
        });
    }
}
