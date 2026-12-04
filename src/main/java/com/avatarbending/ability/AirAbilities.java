package com.avatarbending.ability;

import com.avatarbending.fx.BendProjectile;
import com.avatarbending.fx.Fx;
import com.avatarbending.fx.Tasks;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class AirAbilities {
    private AirAbilities() {}

    static Ability[] create() {
        return new Ability[]{blast(), jet(), tornado(), shield()};
    }

    private static Ability blast() {
        return new Ability(6, 10, (p, l, pw) -> {
            Vec3 dir = p.getLookAngle();
            Vec3 start = p.getEyePosition().add(dir.scale(0.8));
            Fx.sound(l, start, SoundEvents.WIND_CHARGE_THROW, 1f, 1.2f);
            new BendProjectile(l, p, start, dir.scale(1.5), 22, 1.0)
                    .trail(pos -> Fx.particles(l, ParticleTypes.CLOUD, pos, 3, 0.15, 0.01))
                    .onEntity((e, pos) -> {
                        Fx.damage(l, p, e, (float) (2 * pw));
                        Fx.push(e, dir, 1.4, 0.3);
                        Fx.particles(l, ParticleTypes.CLOUD, pos, 20, 0.4, 0.1);
                    })
                    .onBlock(pos -> Fx.particles(l, ParticleTypes.CLOUD, pos, 12, 0.3, 0.05))
                    .launch();
            return true;
        });
    }

    private static Ability jet() {
        return new Ability(15, 40, (p, l, pw) -> {
            Vec3 look = p.getLookAngle();
            p.setDeltaMovement(look.scale(1.7).add(0, 0.3, 0));
            p.hurtMarked = true;
            p.resetFallDistance();
            Fx.effect(p, MobEffects.SLOW_FALLING, 80, 0);
            Fx.sound(l, p.position(), SoundEvents.WIND_CHARGE_THROW, 1f, 0.8f);
            Tasks.timed(14, t -> Fx.particles(l, ParticleTypes.CLOUD, p.position().add(0, 1, 0), 6, 0.35, 0.02));
            return true;
        });
    }

    private static Ability tornado() {
        return new Ability(28, 180, (p, l, pw) -> {
            Vec3 center = Fx.trace(p, l, 14, null);
            Fx.sound(l, center, SoundEvents.WIND_CHARGE_THROW, 1.5f, 0.5f);
            Tasks.timed(100, t -> {
                for (double h = 0; h <= 6; h += 0.75) {
                    double a = t * 0.6 + h * 0.9;
                    double r = 0.6 + h * 0.35;
                    Fx.particles(l, ParticleTypes.CLOUD, center.add(Math.cos(a) * r, h, Math.sin(a) * r), 2, 0.1, 0.0);
                }
                for (LivingEntity e : Fx.near(l, p, center.add(0, 3, 0), 4.5)) {
                    Vec3 to = center.subtract(e.position());
                    Vec3 flat = new Vec3(to.x, 0, to.z);
                    Vec3 swirl = new Vec3(-flat.z, 0, flat.x).normalize().scale(0.25);
                    e.setDeltaMovement(e.getDeltaMovement().scale(0.5).add(flat.scale(0.08)).add(swirl).add(0, 0.12, 0));
                    e.hurtMarked = true;
                    if (t % 20 == 0) Fx.damage(l, p, e, (float) (2 * pw));
                }
            });
            return true;
        });
    }

    private static Ability shield() {
        return new Ability(35, 300, (p, l, pw) -> {
            Fx.effect(p, MobEffects.RESISTANCE, 100, 1);
            Fx.sound(l, p.position(), SoundEvents.WIND_CHARGE_THROW, 1.2f, 0.7f);
            Tasks.timed(100, t -> {
                if (!p.isAlive()) return;
                Vec3 c = p.position().add(0, 1, 0);
                for (int i = 0; i < 12; i++) {
                    double a = t * 0.4 + i * Math.PI / 6;
                    Fx.particles(l, ParticleTypes.CLOUD,
                            c.add(Math.cos(a) * 3, Math.sin(t * 0.2 + i) * 0.8, Math.sin(a) * 3), 1, 0.05, 0);
                }
                for (LivingEntity e : Fx.near(l, p, c, 3.5)) {
                    Fx.push(e, e.position().subtract(p.position()), 0.35, 0.05);
                }
                AABB box = new AABB(c.add(-4, -4, -4), c.add(4, 4, 4));
                for (Projectile pr : l.getEntitiesOfClass(Projectile.class, box)) {
                    if (pr.getOwner() == p) continue;
                    Vec3 v = pr.getDeltaMovement();
                    if (v.dot(c.subtract(pr.position())) > 0 && pr.position().distanceTo(c) < 3.8) {
                        pr.setDeltaMovement(v.scale(-0.8));
                        pr.hurtMarked = true;
                    }
                }
            });
            return true;
        });
    }
}
