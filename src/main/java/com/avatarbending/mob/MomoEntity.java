package com.avatarbending.mob;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.level.Level;

/** Momo, the winged lemur. Uses the vanilla bat model as a placeholder. */
public class MomoEntity extends Bat {
    public MomoEntity(EntityType<? extends MomoEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createMomoAttributes() {
        return Bat.createAttributes().add(Attributes.MAX_HEALTH, 12.0);
    }
}
