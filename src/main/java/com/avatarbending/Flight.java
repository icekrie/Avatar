package com.avatarbending;

import com.avatarbending.mob.AppaEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Server-side flight control for players riding Appa. */
public final class Flight {
    private static final Map<UUID, int[]> INPUT = new HashMap<>();

    private Flight() {}

    public static void set(ServerPlayer p, int forward, int up) {
        int tick = p.level().getServer().getTickCount();
        INPUT.put(p.getUUID(), new int[]{Integer.signum(forward), Integer.signum(up), tick});
    }

    public static void tick(MinecraftServer server) {
        int now = server.getTickCount();
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (!(p.getVehicle() instanceof AppaEntity appa)) continue;
            int[] in = INPUT.get(p.getUUID());
            boolean fresh = in != null && now - in[2] <= 3;
            int f = fresh ? in[0] : 0;
            int u = fresh ? in[1] : 0;
            Vec3 target = p.getLookAngle().scale(f * 0.85).add(0, u * 0.45, 0);
            appa.setDeltaMovement(appa.getDeltaMovement().lerp(target, 0.2));
            appa.hurtMarked = true;
            appa.setYRot(p.getYRot());
            appa.resetFallDistance();
        }
    }
}
