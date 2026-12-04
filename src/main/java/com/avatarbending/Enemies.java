package com.avatarbending;

import com.avatarbending.fx.Fx;
import com.avatarbending.fx.Tasks;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Consumer;

/**
 * Hostile benders: any Mob carrying the tag "avatarbending_enemy_<element>" shoots that element at its target.
 * (Spawned by temples; you can also use: /summon minecraft:vindicator ~ ~ ~ {Tags:["avatarbending_enemy_fire"]})
 */
public final class Enemies {
    public static final String PREFIX = "avatarbending_enemy_";
    private static final Set<Mob> ENEMIES = new HashSet<>();
    private static final Map<UUID, Integer> NEXT = new HashMap<>();

    private Enemies() {}

    public static Element element(Entity e) {
        for (String t : e.getTags()) {
            if (t.startsWith(PREFIX)) return Element.byId(t.substring(PREFIX.length()));
        }
        return null;
    }

    public static void init() {
        ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if (entity instanceof Mob m && element(m) != null) ENEMIES.add(m);
        });
        ServerEntityEvents.ENTITY_UNLOAD.register((entity, world) -> {
            if (entity instanceof Mob m) ENEMIES.remove(m);
        });
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            Element el = element(entity);
            if (el != null && entity.level() instanceof ServerLevel sl && ThreadLocalRandom.current().nextInt(100) < 25) {
                entity.spawnAtLocation(sl, new ItemStack(ModItems.scroll(el)));
            }
        });
    }

    public static void tick(MinecraftServer server) {
        int now = server.getTickCount();
        for (Mob m : new ArrayList<>(ENEMIES)) {
            if (!m.isAlive() || m.isRemoved()) {
                ENEMIES.remove(m);
                continue;
            }
            LivingEntity t = m.getTarget();
            if (t == null || !(m.level() instanceof ServerLevel l)) continue;
            double dist = m.distanceTo(t);
            if (dist < 3 || dist > 22) continue;
            if (now < NEXT.getOrDefault(m.getUUID(), 0)) continue;
            if (!m.hasLineOfSight(t)) continue;
            NEXT.put(m.getUUID(), now + 50 + ThreadLocalRandom.current().nextInt(30));
            cast(l, m, t, element(m));
        }
    }

    private static void cast(ServerLevel l, Mob m, LivingEntity target, Element el) {
        switch (el) {
            case FIRE -> shoot(l, m, target, ParticleTypes.FLAME, 4f, e -> e.igniteForSeconds(3));
            case WATER -> shoot(l, m, target, ParticleTypes.SPLASH, 4f, e -> Fx.effect(e, MobEffects.SLOWNESS, 50, 1));
            case EARTH -> shoot(l, m, target, Fx.block(Blocks.STONE), 5f, e -> Fx.push(e, e.position().subtract(m.position()), 0.8, 0.25));
            case AIR -> shoot(l, m, target, ParticleTypes.CLOUD, 3f, e -> Fx.push(e, e.position().subtract(m.position()), 1.5, 0.3));
        }
    }

    private static void shoot(ServerLevel l, Mob m, LivingEntity target, ParticleOptions trail, float dmg, Consumer<LivingEntity> extra) {
        Vec3 start = m.getEyePosition();
        Vec3 dir = target.getBoundingBox().getCenter().subtract(start).normalize();
        Fx.sound(l, start, SoundEvents.BLAZE_SHOOT, 1f, 1.2f);
        Tasks.add(new Tasks.Task() {
            Vec3 pos = start;
            int life = 40;

            @Override
            public boolean tick() {
                for (int i = 0; i < 2; i++) {
                    pos = pos.add(dir.scale(0.7));
                    Fx.particles(l, trail, pos, 4, 0.1, 0.01);
                    for (LivingEntity e : Fx.touching(l, m, pos, 0.8)) {
                        if (element(e) != null) continue; // do not hit other bending enemies
                        e.hurtServer(l, l.damageSources().mobAttack(m), dmg);
                        extra.accept(e);
                        Fx.particles(l, trail, pos, 20, 0.4, 0.08);
                        return true;
                    }
                }
                return --life <= 0;
            }
        });
    }
}
