package com.avatarbending.ability;

import com.avatarbending.ModEffects;
import com.avatarbending.fx.BendProjectile;
import com.avatarbending.fx.Fx;
import com.avatarbending.fx.Tasks;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

final class MetalAbilities {
    private MetalAbilities() {}

    static Ability[] create() {
        return new Ability[]{shards(), cable(), armor(), prison()};
    }

    private static Ability shards() {
        return new Ability(10, 16, (p, l, pw) -> {
            Vec3 start = p.getEyePosition().add(p.getLookAngle().scale(0.8));
            Fx.sound(l, start, SoundEvents.ANVIL_LAND, 0.4f, 1.8f);
            for (int i = -1; i <= 1; i++) {
                Vec3 dir = p.getLookAngle().yRot(i * 0.12f);
                new BendProjectile(l, p, start, dir.scale(1.6), 30, 0.7)
                        .trail(pos -> {
                            Fx.particles(l, Fx.block(Blocks.IRON_BLOCK), pos, 2, 0.05, 0.0);
                            Fx.particles(l, ParticleTypes.CRIT, pos, 1, 0.05, 0.0);
                        })
                        .onEntity((e, pos) -> {
                            Fx.damage(l, p, e, (float) (4.5 * pw));
                            Fx.push(e, dir, 0.4, 0.1);
                            Fx.particles(l, Fx.block(Blocks.IRON_BLOCK), pos, 12, 0.3, 0.05);
                        })
                        .onBlock(pos -> Fx.particles(l, ParticleTypes.CRIT, pos, 10, 0.25, 0.1))
                        .launch();
            }
            return true;
        });
    }

    private static Ability cable() {
        return new Ability(15, 60, (p, l, pw) -> {
            LivingEntity[] hit = new LivingEntity[1];
            Vec3 end = Fx.trace(p, l, 30, hit);
            Vec3 eye = p.getEyePosition().add(0, -0.3, 0);
            Vec3 diff = end.subtract(eye);
            double len = diff.length();
            if (len < 2) return false;
            Vec3 n = diff.normalize();
            for (double k = 0; k < len; k += 0.5) {
                Fx.particles(l, Fx.block(Blocks.IRON_BLOCK), eye.add(n.scale(k)), 1, 0.02, 0.0);
            }
            Fx.sound(l, end, SoundEvents.ANVIL_LAND, 0.5f, 1.4f);
            if (hit[0] != null) {
                LivingEntity e = hit[0];
                Vec3 to = p.position().subtract(e.position());
                e.setDeltaMovement(to.normalize().scale(1.4).add(0, 0.3, 0));
                e.hurtMarked = true;
                Fx.damage(l, p, e, (float) (2 * pw));
            } else {
                Tasks.timed(10, t -> {
                    Vec3 to = end.subtract(p.getEyePosition());
                    if (to.length() < 2.0 || !p.isAlive()) return;
                    p.setDeltaMovement(to.normalize().scale(1.2).add(0, 0.1, 0));
                    p.hurtMarked = true;
                    p.resetFallDistance();
                });
            }
            return true;
        });
    }

    private static Ability armor() {
        return new Ability(30, 300, (p, l, pw) -> {
            Fx.effect(p, MobEffects.RESISTANCE, 200, 1);
            Fx.effect(p, MobEffects.ABSORPTION, 200, 2);
            Fx.effect(p, MobEffects.SLOWNESS, 200, 0);
            Fx.sound(l, p.position(), SoundEvents.ANVIL_LAND, 1f, 0.8f);
            Tasks.timed(30, t -> {
                if (!p.isAlive()) return;
                for (int i = 0; i < 8; i++) {
                    double a = t * 0.4 + i * Math.PI / 4;
                    Fx.particles(l, Fx.block(Blocks.IRON_BLOCK), p.position().add(Math.cos(a) * 0.7, t * 0.06, Math.sin(a) * 0.7), 1, 0.02, 0.0);
                }
            });
            return true;
        });
    }

    private static Ability prison() {
        return new Ability(35, 260, (p, l, pw) -> {
            LivingEntity[] hit = new LivingEntity[1];
            Fx.trace(p, l, 16, hit);
            if (hit[0] == null) return false;
            LivingEntity e = hit[0];
            Fx.effect(e, ModEffects.STUN, 100, 0);
            Fx.effect(e, MobEffects.WEAKNESS, 100, 1);
            Fx.sound(l, e.position(), SoundEvents.ANVIL_LAND, 1f, 0.5f);
            Tasks.timed(100, t -> {
                if (!e.isAlive() || t % 4 != 0) return;
                Vec3 c = e.position();
                for (int i = 0; i < 8; i++) {
                    double a = i * Math.PI / 4;
                    for (double y = 0; y <= 2.0; y += 0.5) {
                        Fx.particles(l, Fx.block(Blocks.IRON_BARS), c.add(Math.cos(a) * 0.9, y, Math.sin(a) * 0.9), 1, 0.02, 0.0);
                    }
                }
            });
            return true;
        });
    }
}
