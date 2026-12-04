package com.avatarbending.ability;

import com.avatarbending.ModEffects;
import com.avatarbending.fx.BendProjectile;
import com.avatarbending.fx.Fx;
import com.avatarbending.fx.Tasks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

final class EarthAbilities {
    private EarthAbilities() {}

    static Ability[] create() {
        return new Ability[]{rock(), wall(), launch(), quake()};
    }

    private static Ability rock() {
        return new Ability(8, 16, (p, l, pw) -> {
            Vec3 dir = p.getLookAngle();
            Vec3 start = p.getEyePosition().add(dir.scale(0.8));
            Fx.sound(l, start, SoundEvents.STONE_BREAK, 1f, 0.8f);
            new BendProjectile(l, p, start, dir.scale(1.2), 40, 0.9)
                    .gravity(0.03)
                    .trail(pos -> Fx.particles(l, Fx.block(Blocks.STONE), pos, 5, 0.15, 0.02))
                    .onEntity((e, pos) -> {
                        Fx.damage(l, p, e, (float) (6 * pw));
                        Fx.push(e, dir, 0.8, 0.25);
                        Fx.particles(l, Fx.block(Blocks.STONE), pos, 30, 0.4, 0.1);
                    })
                    .onBlock(pos -> {
                        Fx.particles(l, Fx.block(Blocks.STONE), pos, 25, 0.4, 0.1);
                        Fx.sound(l, pos, SoundEvents.STONE_BREAK, 1f, 0.7f);
                    })
                    .launch();
            return true;
        });
    }

    private static boolean free(ServerLevel l, BlockPos pos) {
        BlockState s = l.getBlockState(pos);
        return s.isAir() || s.canBeReplaced();
    }

    private static BlockPos findBase(ServerLevel l, BlockPos start) {
        BlockPos b = start;
        for (int k = 0; k < 3 && !free(l, b); k++) b = b.above();
        if (!free(l, b)) return null;
        for (int k = 0; k < 3 && free(l, b.below()); k++) b = b.below();
        return free(l, b.below()) ? null : b;
    }

    private static Ability wall() {
        return new Ability(16, 100, (p, l, pw) -> {
            Vec3 dir = Fx.flat(p.getLookAngle());
            Vec3 perp = new Vec3(-dir.z, 0, dir.x);
            Vec3 c = p.position().add(dir.scale(3.5));
            List<BlockPos> bases = new ArrayList<>();
            for (int i = -2; i <= 2; i++) {
                BlockPos col = BlockPos.containing(c.add(perp.scale(i)).x, p.getBlockY(), c.add(perp.scale(i)).z);
                BlockPos base = findBase(l, col);
                if (base != null) bases.add(base);
            }
            if (bases.isEmpty()) return false;
            Fx.sound(l, c, SoundEvents.STONE_PLACE, 1.2f, 0.6f);

            Map<BlockPos, BlockState> old = new LinkedHashMap<>();
            Tasks.add(new Tasks.Task() {
                int t = 0;

                void place(int layer) {
                    for (BlockPos base : bases) {
                        BlockPos bp = base.above(layer);
                        if (!free(l, bp)) continue;
                        if (!l.getEntitiesOfClass(LivingEntity.class, new AABB(bp)).isEmpty()) continue;
                        old.put(bp.immutable(), l.getBlockState(bp));
                        l.setBlockAndUpdate(bp, Blocks.STONE.defaultBlockState());
                        Fx.particles(l, Fx.block(Blocks.STONE), Vec3.atCenterOf(bp), 8, 0.4, 0.05);
                    }
                }

                void restore() {
                    for (Map.Entry<BlockPos, BlockState> en : old.entrySet()) {
                        if (l.getBlockState(en.getKey()).is(Blocks.STONE)) {
                            l.setBlockAndUpdate(en.getKey(), en.getValue());
                            Fx.particles(l, Fx.block(Blocks.STONE), Vec3.atCenterOf(en.getKey()), 6, 0.3, 0.05);
                        }
                    }
                    old.clear();
                }

                @Override
                public boolean tick() {
                    if (t % 2 == 0 && t / 2 < 3) place(t / 2);
                    if (++t >= 200) {
                        restore();
                        return true;
                    }
                    return false;
                }

                @Override
                public void cancel() {
                    restore();
                }
            });
            return true;
        });
    }

    private static Ability launch() {
        return new Ability(20, 80, (p, l, pw) -> {
            Vec3 dir = Fx.flat(p.getLookAngle());
            p.setDeltaMovement(dir.scale(0.4).add(0, 1.2, 0));
            p.hurtMarked = true;
            p.resetFallDistance();
            Fx.effect(p, MobEffects.SLOW_FALLING, 80, 0);
            for (LivingEntity e : Fx.near(l, p, p.position(), 3.5)) {
                Fx.damage(l, p, e, (float) (3 * pw));
                Fx.push(e, e.position().subtract(p.position()), 0.5, 0.9);
            }
            Fx.particles(l, Fx.block(Blocks.DIRT), p.position(), 60, 0.8, 0.15);
            Fx.sound(l, p.position(), SoundEvents.STONE_BREAK, 1.2f, 0.6f);
            return true;
        });
    }

    private static Ability quake() {
        return new Ability(40, 260, (p, l, pw) -> {
            Vec3 center = p.position();
            Set<LivingEntity> hit = new HashSet<>();
            Fx.sound(l, center, SoundEvents.STONE_BREAK, 2f, 0.4f);
            Tasks.timed(30, t -> {
                double r = 1 + t * 0.4;
                int n = (int) (r * 5);
                for (int i = 0; i < n; i++) {
                    double a = Math.PI * 2 * i / n;
                    Vec3 q = center.add(Math.cos(a) * r, 0.1, Math.sin(a) * r);
                    Fx.particles(l, Fx.block(i % 2 == 0 ? Blocks.STONE : Blocks.DIRT), q, 3, 0.15, 0.05);
                }
                for (LivingEntity e : Fx.near(l, p, center, r + 1.5)) {
                    double dist = Math.hypot(e.getX() - center.x, e.getZ() - center.z);
                    if (Math.abs(dist - r) < 1.6 && hit.add(e)) {
                        Fx.damage(l, p, e, (float) (6 * pw));
                        Fx.effect(e, ModEffects.STUN, 50, 0);
                        Fx.push(e, Vec3.ZERO, 0, 0.6);
                    }
                }
            });
            return true;
        });
    }
}
