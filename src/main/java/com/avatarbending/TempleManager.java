package com.avatarbending;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.LevelResource;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/**
 * Bending temples: generated on newly created Overworld chunks (no worldgen JSON needed),
 * each with an altar chest, a Bending Master (teacher) and two hostile guardians.
 * Locations are saved to <world>/avatarbending/temples.json (see /bending locate).
 */
public final class TempleManager {
    public static final String MASTER_PREFIX = "avatarbending_master_";
    private static final int CHANCE = 300;          // 1 in N new chunks (before biome/distance checks)
    private static final int MIN_DISTANCE = 450;    // blocks between temples
    private static final int LESSON_COOLDOWN = 1200;

    public static final class Temple {
        public int element, x, y, z;

        public Temple() {}

        Temple(int element, int x, int y, int z) {
            this.element = element;
            this.x = x;
            this.y = y;
            this.z = z;
        }
    }

    private record Pending(ServerLevel level, int cx, int cz) {}

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final List<Temple> TEMPLES = new ArrayList<>();
    private static final Deque<Pending> PENDING = new ArrayDeque<>();
    private static final Map<UUID, Integer> LESSONS = new HashMap<>();

    private TempleManager() {}

    // ------------------------------------------------------------ init

    public static void init() {
        ServerLifecycleEvents.SERVER_STARTED.register(TempleManager::load);
        ServerLifecycleEvents.SERVER_STOPPING.register(TempleManager::save);

        ServerChunkEvents.CHUNK_LOAD.register((level, chunk, generated) -> {
            if (!generated || level.dimension() != Level.OVERWORLD) return;
            int minX = chunk.getPos().getMinBlockX();
            int minZ = chunk.getPos().getMinBlockZ();
            Random r = new Random(level.getSeed() * 31L + minX * 341873128712L + minZ * 132897987541L);
            if (r.nextInt(CHANCE) != 0) return;
            PENDING.add(new Pending(level, minX + 8, minZ + 8));
        });

        // Right-click a Bending Master
        UseEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            Element el = masterElement(entity);
            if (el == null) return InteractionResult.PASS;
            if (!world.isClientSide() && player instanceof ServerPlayer sp) talk(sp, el);
            return InteractionResult.SUCCESS;
        });
    }

    private static Element masterElement(net.minecraft.world.entity.Entity e) {
        for (String t : e.getTags()) {
            if (t.startsWith(MASTER_PREFIX)) return Element.byId(t.substring(MASTER_PREFIX.length()));
        }
        return null;
    }

    private static void talk(ServerPlayer p, Element el) {
        BenderData d = BenderManager.get(p);
        Component name = Component.translatable("element.avatarbending." + el.id);
        if (!d.hasElement()) {
            d.element = el.ordinal();
            d.mode = 0;
            d.chi = d.maxChi();
            BenderManager.sync(p, d);
            p.sendSystemMessage(Component.translatable("cmd.avatarbending.chosen", name), false);
            return;
        }
        if (!d.avatar && d.element != el.ordinal()) {
            p.sendSystemMessage(Component.translatable("msg.avatarbending.master_cant", name), true);
            return;
        }
        int now = p.level().getServer().getTickCount();
        if (now - LESSONS.getOrDefault(p.getUUID(), -LESSON_COOLDOWN) < LESSON_COOLDOWN) {
            p.sendSystemMessage(Component.translatable("msg.avatarbending.master_wait"), true);
            return;
        }
        LESSONS.put(p.getUUID(), now);
        BenderManager.grantXp(p, el.ordinal(), 40);
        p.sendSystemMessage(Component.translatable("msg.avatarbending.master_lesson", name, 40), true);
    }

    // ------------------------------------------------------------ tick / generation

    public static void tick(MinecraftServer server) {
        Pending p = PENDING.poll();
        if (p != null) tryGenerate(p.level(), p.cx(), p.cz());
    }

    private static void tryGenerate(ServerLevel l, int cx, int cz) {
        if (!l.isLoaded(new BlockPos(cx, 64, cz))) return;
        int h = l.getHeight(Heightmap.Types.WORLD_SURFACE_WG, cx, cz);
        BlockPos ground = new BlockPos(cx, h - 1, cz);
        if (h < 62 || h > 220) return;
        if (!l.getBlockState(ground).getFluidState().isEmpty()) return;
        for (Temple t : TEMPLES) {
            double dx = t.x - cx, dz = t.z - cz;
            if (dx * dx + dz * dz < (double) MIN_DISTANCE * MIN_DISTANCE) return;
        }
        Holder<Biome> biome = l.getBiome(ground);
        Element el;
        if (biome.is(BiomeTags.IS_MOUNTAIN)) {
            el = Element.AIR;
        } else {
            float temp = biome.value().getBaseTemperature();
            el = temp <= 0.15f ? Element.WATER : temp >= 1.5f ? Element.FIRE : Element.EARTH;
        }
        build(l, cx, h - 1, cz, el);
    }

    // ------------------------------------------------------------ palette

    private record Palette(BlockState floor, BlockState border, BlockState pillar, BlockState beam, BlockState accent) {}

    private static Palette palette(Element el) {
        return switch (el) {
            case AIR -> new Palette(Blocks.SMOOTH_QUARTZ.defaultBlockState(), Blocks.QUARTZ_BRICKS.defaultBlockState(),
                    Blocks.QUARTZ_PILLAR.defaultBlockState(), Blocks.QUARTZ_SLAB.defaultBlockState(),
                    Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState());
            case WATER -> new Palette(Blocks.PRISMARINE_BRICKS.defaultBlockState(), Blocks.DARK_PRISMARINE.defaultBlockState(),
                    Blocks.PRISMARINE.defaultBlockState(), Blocks.PRISMARINE_SLAB.defaultBlockState(),
                    Blocks.SEA_LANTERN.defaultBlockState());
            case EARTH -> new Palette(Blocks.STONE_BRICKS.defaultBlockState(), Blocks.MOSSY_STONE_BRICKS.defaultBlockState(),
                    Blocks.CHISELED_STONE_BRICKS.defaultBlockState(), Blocks.STONE_BRICK_SLAB.defaultBlockState(),
                    Blocks.MOSSY_COBBLESTONE.defaultBlockState());
            case FIRE -> new Palette(Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState(), Blocks.RED_NETHER_BRICKS.defaultBlockState(),
                    Blocks.RED_NETHER_BRICKS.defaultBlockState(), Blocks.NETHER_BRICK_SLAB.defaultBlockState(),
                    Blocks.NETHER_BRICKS.defaultBlockState());
        };
    }

    // ------------------------------------------------------------ build

    /** Builds a 13x13 temple whose floor is at y0 (the ground block). Public so the command can test it. */
    public static void build(ServerLevel l, int cx, int y0, int cz, Element el) {
        Palette p = palette(el);
        BlockState air = Blocks.AIR.defaultBlockState();

        for (int dx = -6; dx <= 6; dx++) {
            for (int dz = -6; dz <= 6; dz++) {
                BlockPos fl = new BlockPos(cx + dx, y0, cz + dz);
                for (int dy = 1; dy <= 6; dy++) {
                    BlockPos b = fl.below(dy);
                    BlockState s = l.getBlockState(b);
                    if (s.isAir() || s.canBeReplaced() || !s.getFluidState().isEmpty()) l.setBlock(b, p.floor(), 2);
                    else break;
                }
                boolean border = Math.abs(dx) == 6 || Math.abs(dz) == 6;
                l.setBlock(fl, border ? p.border() : p.floor(), 2);
                for (int dy = 1; dy <= 9; dy++) l.setBlock(fl.above(dy), air, 2);
            }
        }

        // pillars, beams, lanterns
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                for (int dy = 1; dy <= 5; dy++) l.setBlock(new BlockPos(cx + sx * 5, y0 + dy, cz + sz * 5), p.pillar(), 2);
                l.setBlock(new BlockPos(cx + sx * 5, y0 + 7, cz + sz * 5), Blocks.LANTERN.defaultBlockState(), 2);
            }
        }
        for (int dx = -5; dx <= 5; dx++) {
            for (int dz = -5; dz <= 5; dz++) {
                if (Math.abs(dx) == 5 || Math.abs(dz) == 5) l.setBlock(new BlockPos(cx + dx, y0 + 6, cz + dz), p.beam(), 2);
            }
        }

        // altar
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) l.setBlock(new BlockPos(cx + dx, y0 + 1, cz + dz), p.accent(), 2);
        }
        BlockPos chestPos = new BlockPos(cx, y0 + 2, cz);
        l.setBlock(chestPos, Blocks.CHEST.defaultBlockState(), 2);
        fillChest(l, chestPos, el);

        // element decorations
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                BlockPos d = new BlockPos(cx + sx * 3, y0, cz + sz * 3);
                if (el == Element.FIRE) l.setBlock(d.above(), Blocks.CAMPFIRE.defaultBlockState(), 2);
                if (el == Element.WATER) l.setBlock(d, Blocks.SEA_LANTERN.defaultBlockState(), 2);
                if (el == Element.AIR) l.setBlock(d.above(), Blocks.LANTERN.defaultBlockState(), 2);
            }
        }

        // master + guardians
        Component elName = Component.translatable("element.avatarbending." + el.id);
        Mob master = EntityType.VILLAGER.create(l, EntitySpawnReason.STRUCTURE);
        if (master != null) {
            master.addTag(MASTER_PREFIX + el.id);
            master.setCustomName(Component.translatable("mob.avatarbending.master", elName));
            master.setCustomNameVisible(true);
            master.setNoAi(true);
            master.setInvulnerable(true);
            master.setPersistenceRequired();
            master.setPos(cx + 0.5, y0 + 1, cz + 3.5);
            l.addFreshEntity(master);
        }
        for (int sx = -1; sx <= 1; sx += 2) {
            Mob g = EntityType.VINDICATOR.create(l, EntitySpawnReason.STRUCTURE);
            if (g == null) continue;
            g.addTag(Enemies.PREFIX + el.id);
            g.setCustomName(Component.translatable("mob.avatarbending.guardian", elName));
            g.setCustomNameVisible(true);
            g.setPersistenceRequired();
            g.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_AXE));
            if (g.getAttribute(Attributes.MAX_HEALTH) != null) {
                g.getAttribute(Attributes.MAX_HEALTH).setBaseValue(40.0);
                g.setHealth(40.0f);
            }
            g.setPos(cx + sx * 3.5 + 0.5, y0 + 1, cz - 3.5);
            l.addFreshEntity(g);
        }

        TEMPLES.add(new Temple(el.ordinal(), cx, y0, cz));
        if (l.getServer() != null) save(l.getServer());
        AvatarBending.LOGGER.info("Generated {} temple at {} {} {}", el.id, cx, y0, cz);
    }

    private static void fillChest(ServerLevel l, BlockPos pos, Element el) {
        BlockEntity be = l.getBlockEntity(pos);
        if (!(be instanceof ChestBlockEntity chest)) return;
        Random r = new Random(pos.asLong());
        chest.setItem(0, new ItemStack(ModItems.scroll(el), 1));
        chest.setItem(1, new ItemStack(Items.DIAMOND, 2 + r.nextInt(3)));
        chest.setItem(2, new ItemStack(Items.GOLD_INGOT, 4 + r.nextInt(5)));
        if (r.nextInt(100) < 35) chest.setItem(3, new ItemStack(ModItems.CHI_GLOVES, 1));
        if (r.nextInt(100) < 20) chest.setItem(4, new ItemStack(ModItems.APPA_WHISTLE, 1));
    }

    // ------------------------------------------------------------ locate / persistence

    public static Temple nearest(Element el, double x, double z) {
        Temple best = null;
        double bd = Double.MAX_VALUE;
        for (Temple t : TEMPLES) {
            if (t.element != el.ordinal()) continue;
            double d = (t.x - x) * (t.x - x) + (t.z - z) * (t.z - z);
            if (d < bd) {
                bd = d;
                best = t;
            }
        }
        return best;
    }

    private static Path file(MinecraftServer s) {
        return s.getWorldPath(LevelResource.ROOT).resolve("avatarbending").resolve("temples.json");
    }

    private static void load(MinecraftServer s) {
        TEMPLES.clear();
        try {
            Path f = file(s);
            if (Files.exists(f)) {
                Temple[] arr = GSON.fromJson(Files.readString(f), Temple[].class);
                if (arr != null) TEMPLES.addAll(List.of(arr));
            }
        } catch (Exception e) {
            AvatarBending.LOGGER.error("Could not load temples", e);
        }
    }

    private static void save(MinecraftServer s) {
        try {
            Path f = file(s);
            Files.createDirectories(f.getParent());
            Files.writeString(f, GSON.toJson(TEMPLES));
        } catch (Exception e) {
            AvatarBending.LOGGER.error("Could not save temples", e);
        }
    }
}
