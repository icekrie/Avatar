package com.avatarbending.ability;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

public final class Ability {
    @FunctionalInterface
    public interface Use {
        /** @return true if the ability was actually used (costs chi / starts cooldown) */
        boolean run(ServerPlayer p, ServerLevel level, double power);
    }

    public final int cost;
    public final int cooldown;
    public final Use use;

    public Ability(int cost, int cooldown, Use use) {
        this.cost = cost;
        this.cooldown = cooldown;
        this.use = use;
    }
}
