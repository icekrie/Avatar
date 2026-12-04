package com.avatarbending.mob;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.Level;

/**
 * Appa, the flying sky bison. Uses the vanilla sheep model (always white) as a placeholder.
 * Right-click to ride, hold W to fly where you look, Space = up, Sprint = down, Shift = dismount.
 */
public class AppaEntity extends Sheep {
    public AppaEntity(EntityType<? extends AppaEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAppaAttributes() {
        return Sheep.createAttributes()
                .add(Attributes.MAX_HEALTH, 60.0)
                .add(Attributes.MOVEMENT_SPEED, 0.2);
    }

    @Override
    public void tick() {
        super.tick();
        if (getColor() != DyeColor.WHITE) setColor(DyeColor.WHITE);
        // hover while a player is on board, otherwise fall back to the ground
        setNoGravity(getFirstPassenger() instanceof Player);
    }
}
