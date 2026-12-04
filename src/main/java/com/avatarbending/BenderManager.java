package com.avatarbending;

import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.fx.Fx;
import com.avatarbending.fx.Tasks;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Holds all BenderData, handles ticking, chi regen, ability use, Avatar State, saving. */
public final class BenderManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Map<UUID, BenderData> DATA = new HashMap<>();
    public static final int STATE_DURATION = 400;
    public static final int STATE_COOLDOWN = 1600;

    private BenderManager() {}

    public static void init() {
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayer p = handler.getPlayer();
            BenderData d = load(server, p);
            DATA.put(p.getUUID(), d);
            d.chi = d.maxChi();
            sync(p, d);
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            ServerPlayer p = handler.getPlayer();
            BenderData d = DATA.remove(p.getUUID());
            if (d != null) save(server, p, d);
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            Tasks.cancelAll();
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                BenderData d = DATA.get(p.getUUID());
                if (d != null) save(server, p, d);
            }
        });
        ServerTickEvents.END_SERVER_TICK.register(BenderManager::tick);
    }

    public static BenderData get(ServerPlayer p) {
        return DATA.computeIfAbsent(p.getUUID(), k -> new BenderData());
    }

    // ------------------------------------------------------------ tick

    private static void tick(MinecraftServer server) {
        Tasks.tick();
        Flight.tick(server);
        Enemies.tick(server);
        TempleManager.tick(server);
        int now = server.getTickCount();
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            BenderData d = get(p);
            if (!d.hasElement()) continue;
            for (int i = 0; i < 4; i++) if (d.cooldown[i] > 0) d.cooldown[i]--;
            if (d.stateCooldown > 0) d.stateCooldown--;

            if (d.stateTicks > 0) {
                ServerLevel level = (ServerLevel) p.level();
                d.stateTicks--;
                d.chi = d.maxChi();
                if (now % 20 == 0) {
                    Fx.effect(p, MobEffects.RESISTANCE, 60, 2);
                    Fx.effect(p, MobEffects.STRENGTH, 60, 1);
                    Fx.effect(p, MobEffects.SPEED, 60, 1);
                    Fx.effect(p, MobEffects.GLOWING, 60, 0);
                }
                Fx.particles(level, ParticleTypes.END_ROD, p.position().add(0, 1.0, 0), 4, 0.6, 0.02);
                if (d.stateTicks == 0) {
                    Fx.sound(level, p.position(), SoundEvents.PLAYER_LEVELUP, 1f, 0.5f);
                    msg(p, "msg.avatarbending.state_off");
                }
            }

            int period = d.avatar ? 2 : 4;
            if (now % period == 0 && d.chi < d.maxChi()) d.chi++;
            if (d.chi > d.maxChi()) d.chi = d.maxChi();
            if (now % 5 == 0) sync(p, d);
        }
    }

    // ------------------------------------------------------------ use

    public static void use(ServerPlayer p, int slot) {
        if (slot < 0 || slot > 3) return;
        BenderData d = get(p);
        if (!d.hasElement()) {
            msg(p, "msg.avatarbending.no_element");
            return;
        }
        if (p.hasEffect(ModEffects.CHI_BLOCKED) || p.hasEffect(ModEffects.STUN)) {
            msg(p, "msg.avatarbending.blocked");
            return;
        }
        if (!d.modeAllowed(d.mode)) d.mode = 0;
        int unlock = Abilities.unlock(d.mode, slot);
        if (d.level() < unlock) {
            p.sendSystemMessage(Component.translatable("msg.avatarbending.locked", unlock), true);
            return;
        }
        if (d.cooldown[slot] > 0) return;
        Ability ab = Abilities.get(d.element, d.mode, slot);
        if (ab == null) return;

        boolean state = d.stateTicks > 0;
        int cost = state ? 0 : ab.cost;
        if (d.chi < cost) {
            msg(p, "msg.avatarbending.chi");
            return;
        }

        ServerLevel level = (ServerLevel) p.level();
        double power = 1.0 + (d.level() - 1) * 0.08 + (d.avatar ? 0.25 : 0.0) + (state ? 0.6 : 0.0);
        boolean ok;
        try {
            ok = ab.use.run(p, level, power);
        } catch (Exception ex) {
            AvatarBending.LOGGER.error("Ability failed", ex);
            return;
        }
        if (!ok) return;

        d.chi -= cost;
        d.cooldown[slot] = state ? Math.max(2, ab.cooldown / 3) : ab.cooldown;
        if (d.addXp(Math.max(2, ab.cost / 4))) {
            String id = Abilities.modeId(d.element, 0);
            p.sendSystemMessage(Component.translatable("msg.avatarbending.levelup",
                    Component.translatable("element.avatarbending." + id), d.level()), false);
            Fx.particles(level, ParticleTypes.TOTEM_OF_UNDYING, p.position().add(0, 1, 0), 30, 0.5, 0.3);
            Fx.sound(level, p.position(), SoundEvents.PLAYER_LEVELUP, 1f, 1f);
            if (d.level() == Abilities.SUB_LEVEL && Abilities.modeCount(d.element) > 1) {
                msg(p, "msg.avatarbending.sub_unlocked");
            }
        }
        sync(p, d);
    }

    /** Give xp to a specific element (used by teachers). */
    public static void grantXp(ServerPlayer p, int el, int amount) {
        BenderData d = get(p);
        if (d.addXpTo(el, amount)) {
            ServerLevel level = (ServerLevel) p.level();
            p.sendSystemMessage(Component.translatable("msg.avatarbending.levelup",
                    Component.translatable("element.avatarbending." + Abilities.modeId(el, 0)), d.levels[el]), false);
            Fx.particles(level, ParticleTypes.TOTEM_OF_UNDYING, p.position().add(0, 1, 0), 30, 0.5, 0.3);
            Fx.sound(level, p.position(), SoundEvents.PLAYER_LEVELUP, 1f, 1f);
        }
        sync(p, d);
    }

    // ------------------------------------------------------------ actions

    public static void action(ServerPlayer p, int id) {
        BenderData d = get(p);
        switch (id) {
            case 0 -> cycle(p, d);
            case 1 -> cycleMode(p, d);
            case 2 -> toggleState(p, d);
            default -> {}
        }
    }

    /** Avatar only: cycle through elements. */
    private static void cycle(ServerPlayer p, BenderData d) {
        if (!d.avatar) return;
        d.element = Math.floorMod(d.element + 1, 4);
        d.mode = 0;
        d.chi = Math.min(d.chi, d.maxChi());
        sync(p, d);
        p.sendSystemMessage(Component.translatable("element.avatarbending." + Abilities.modeId(d.element, 0)), true);
    }

    private static void cycleMode(ServerPlayer p, BenderData d) {
        if (!d.hasElement()) return;
        if (Abilities.modeCount(d.element) <= 1) return;
        if (!d.avatar && d.level() < Abilities.SUB_LEVEL) {
            p.sendSystemMessage(Component.translatable("msg.avatarbending.sub_locked", Abilities.SUB_LEVEL), true);
            return;
        }
        d.mode = (d.mode + 1) % Abilities.modeCount(d.element);
        sync(p, d);
        p.sendSystemMessage(Component.translatable("element.avatarbending." + Abilities.modeId(d.element, d.mode)), true);
    }

    private static void toggleState(ServerPlayer p, BenderData d) {
        if (!d.avatar) {
            msg(p, "msg.avatarbending.state_avatar_only");
            return;
        }
        if (d.stateTicks > 0) return;
        if (d.stateCooldown > 0) {
            msg(p, "msg.avatarbending.state_cd");
            return;
        }
        if (d.chi < d.maxChi() * 0.8) {
            msg(p, "msg.avatarbending.state_chi");
            return;
        }
        d.stateTicks = STATE_DURATION;
        d.stateCooldown = STATE_COOLDOWN;
        d.chi = d.maxChi();
        ServerLevel level = (ServerLevel) p.level();
        Fx.sound(level, p.position(), SoundEvents.LIGHTNING_BOLT_THUNDER, 1.5f, 0.6f);
        Fx.particles(level, ParticleTypes.END_ROD, p.position().add(0, 1, 0), 80, 1.0, 0.2);
        msg(p, "msg.avatarbending.state_on");
        sync(p, d);
    }

    private static void msg(ServerPlayer p, String key) {
        p.sendSystemMessage(Component.translatable(key), true);
    }

    // ------------------------------------------------------------ sync

    public static void sync(ServerPlayer p, BenderData d) {
        int lvl = d.level();
        ServerPlayNetworking.send(p, new Net.Sync(d.element, d.mode, d.avatar, lvl, d.xpNow(),
                BenderData.xpNeeded(lvl), d.chi, d.maxChi(), d.stateTicks, d.cooldown.clone()));
    }

    // ------------------------------------------------------------ persistence

    private static Path file(MinecraftServer server, ServerPlayer p) {
        return server.getWorldPath(LevelResource.ROOT).resolve("avatarbending").resolve(p.getUUID() + ".json");
    }

    private static BenderData load(MinecraftServer server, ServerPlayer p) {
        Path f = file(server, p);
        try {
            if (Files.exists(f)) {
                BenderData d = GSON.fromJson(Files.readString(f), BenderData.class);
                if (d != null) return d;
            }
        } catch (Exception e) {
            AvatarBending.LOGGER.error("Could not load bending data for {}", p.getUUID(), e);
        }
        return new BenderData();
    }

    private static void save(MinecraftServer server, ServerPlayer p, BenderData d) {
        Path f = file(server, p);
        try {
            Files.createDirectories(f.getParent());
            Files.writeString(f, GSON.toJson(d));
        } catch (IOException e) {
            AvatarBending.LOGGER.error("Could not save bending data for {}", p.getUUID(), e);
        }
    }
}
