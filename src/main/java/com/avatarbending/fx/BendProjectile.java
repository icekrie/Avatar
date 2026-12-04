package com.avatarbending.fx;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/** A bending projectile simulated purely on the server (particles only, no entity registration). */
public final class BendProjectile implements Tasks.Task {
    private final ServerLevel level;
    private final ServerPlayer owner;
    private Vec3 pos;
    private Vec3 vel;
    private int life;
    private final double radius;
    private double gravity = 0;
    private Consumer<Vec3> trail = p -> {};
    private BiConsumer<LivingEntity, Vec3> onEntity = (e, p) -> {};
    private Consumer<Vec3> onBlock = p -> {};

    public BendProjectile(ServerLevel level, ServerPlayer owner, Vec3 start, Vec3 vel, int life, double radius) {
        this.level = level;
        this.owner = owner;
        this.pos = start;
        this.vel = vel;
        this.life = life;
        this.radius = radius;
    }

    public BendProjectile gravity(double g) { this.gravity = g; return this; }
    public BendProjectile trail(Consumer<Vec3> t) { this.trail = t; return this; }
    public BendProjectile onEntity(BiConsumer<LivingEntity, Vec3> c) { this.onEntity = c; return this; }
    public BendProjectile onBlock(Consumer<Vec3> c) { this.onBlock = c; return this; }

    public void launch() { Tasks.add(this); }

    @Override
    public boolean tick() {
        for (int i = 0; i < 2; i++) {
            Vec3 step = vel.scale(0.5);
            Vec3 next = pos.add(step);
            BlockPos bp = BlockPos.containing(next);
            if (!level.isLoaded(bp)) return true;
            if (!level.getBlockState(bp).getCollisionShape(level, bp).isEmpty()) {
                onBlock.accept(pos);
                return true;
            }
            pos = next;
            List<LivingEntity> hit = Fx.touching(level, owner, pos, radius);
            if (!hit.isEmpty()) {
                onEntity.accept(hit.get(0), pos);
                return true;
            }
            trail.accept(pos);
        }
        vel = vel.add(0, -gravity, 0);
        return --life <= 0;
    }
}
