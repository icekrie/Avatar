package com.avatarbending;

import com.avatarbending.mob.AppaEntity;
import com.avatarbending.mob.MomoEntity;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

public final class ModEntities {
    public static EntityType<AppaEntity> APPA;
    public static EntityType<MomoEntity> MOMO;

    private ModEntities() {}

    public static void init() {
        APPA = register("appa", EntityType.Builder.<AppaEntity>of(AppaEntity::new, MobCategory.CREATURE)
                .sized(1.3f, 1.6f).clientTrackingRange(10));
        FabricDefaultAttributeRegistry.register(APPA, AppaEntity.createAppaAttributes());

        MOMO = register("momo", EntityType.Builder.<MomoEntity>of(MomoEntity::new, MobCategory.CREATURE)
                .sized(0.5f, 0.9f).clientTrackingRange(8));
        FabricDefaultAttributeRegistry.register(MOMO, MomoEntity.createMomoAttributes());
    }

    private static <T extends Entity> EntityType<T> register(String name, EntityType.Builder<T> builder) {
        ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, AvatarBending.id(name));
        return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, builder.build(key));
    }
}
