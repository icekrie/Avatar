package com.avatarbending;

import com.avatarbending.mob.AppaEntity;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;

import java.util.List;

public final class ModItems {
    public static Item AIR_SCROLL, WATER_SCROLL, EARTH_SCROLL, FIRE_SCROLL;
    public static Item AVATAR_CRYSTAL, CHI_GLOVES, APPA_WHISTLE;

    private ModItems() {}

    public static Item scroll(Element e) {
        return switch (e) {
            case AIR -> AIR_SCROLL;
            case WATER -> WATER_SCROLL;
            case EARTH -> EARTH_SCROLL;
            case FIRE -> FIRE_SCROLL;
        };
    }

    private static Item reg(String name, int stack) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, AvatarBending.id(name));
        return Registry.register(BuiltInRegistries.ITEM, key, new Item(new Item.Properties().setId(key).stacksTo(stack)));
    }

    public static void init() {
        AIR_SCROLL = reg("air_scroll", 16);
        WATER_SCROLL = reg("water_scroll", 16);
        EARTH_SCROLL = reg("earth_scroll", 16);
        FIRE_SCROLL = reg("fire_scroll", 16);
        AVATAR_CRYSTAL = reg("avatar_crystal", 1);
        CHI_GLOVES = reg("chi_gloves", 1);
        APPA_WHISTLE = reg("appa_whistle", 1);

        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(entries -> {
            entries.accept(AIR_SCROLL);
            entries.accept(WATER_SCROLL);
            entries.accept(EARTH_SCROLL);
            entries.accept(FIRE_SCROLL);
            entries.accept(AVATAR_CRYSTAL);
            entries.accept(CHI_GLOVES);
            entries.accept(APPA_WHISTLE);
        });

        // Scrolls / crystal / whistle: right-click
        UseItemCallback.EVENT.register((player, level, hand) -> {
            ItemStack stack = player.getItemInHand(hand);
            if (level.isClientSide() || !(player instanceof ServerPlayer sp)) return InteractionResult.PASS;

            Element scroll = stack.is(AIR_SCROLL) ? Element.AIR : stack.is(WATER_SCROLL) ? Element.WATER
                    : stack.is(EARTH_SCROLL) ? Element.EARTH : stack.is(FIRE_SCROLL) ? Element.FIRE : null;
            if (scroll != null) {
                BenderData d = BenderManager.get(sp);
                if (d.hasElement()) {
                    sp.sendSystemMessage(Component.translatable("cmd.avatarbending.already"), true);
                    return InteractionResult.FAIL;
                }
                d.element = scroll.ordinal();
                d.mode = 0;
                d.chi = d.maxChi();
                if (!sp.getAbilities().instabuild) stack.shrink(1);
                BenderManager.sync(sp, d);
                sp.sendSystemMessage(Component.translatable("cmd.avatarbending.chosen",
                        Component.translatable("element.avatarbending." + scroll.id)), false);
                return InteractionResult.SUCCESS;
            }

            if (stack.is(AVATAR_CRYSTAL)) {
                BenderData d = BenderManager.get(sp);
                if (!d.hasElement()) {
                    sp.sendSystemMessage(Component.translatable("msg.avatarbending.no_element"), true);
                    return InteractionResult.FAIL;
                }
                if (d.avatar) return InteractionResult.FAIL;
                d.avatar = true;
                d.chi = d.maxChi();
                if (!sp.getAbilities().instabuild) stack.shrink(1);
                BenderManager.sync(sp, d);
                sp.sendSystemMessage(Component.translatable("cmd.avatarbending.avatar_on"), false);
                return InteractionResult.SUCCESS;
            }

            if (stack.is(APPA_WHISTLE) && sp.level() instanceof ServerLevel sl) {
                List<AppaEntity> found = sl.getEntitiesOfClass(AppaEntity.class,
                        new AABB(sp.blockPosition()).inflate(256));
                AppaEntity appa;
                if (!found.isEmpty()) {
                    appa = found.get(0);
                } else {
                    appa = ModEntities.APPA.create(sl, EntitySpawnReason.TRIGGERED);
                    if (appa == null) return InteractionResult.FAIL;
                    sl.addFreshEntity(appa);
                }
                appa.stopRiding();
                appa.teleportTo(sp.getX() + 2, sp.getY(), sp.getZ());
                sp.sendSystemMessage(Component.translatable("msg.avatarbending.appa_called"), true);
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.PASS;
        });

        // Ride Appa
        UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (entity instanceof AppaEntity && hand == InteractionHand.MAIN_HAND && !player.isSecondaryUseActive()) {
                if (!level.isClientSide()) player.startRiding(entity);
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.PASS;
        });

        // Chi-blocking gloves: hitting a target blocks its chi for 10 s
        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (!level.isClientSide() && player.getMainHandItem().is(CHI_GLOVES) && entity instanceof LivingEntity le) {
                le.addEffect(new net.minecraft.world.effect.MobEffectInstance(ModEffects.CHI_BLOCKED, 200, 0));
            }
            return InteractionResult.PASS;
        });
    }
}
