package com.avatarbending;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** Custom status effects. */
public final class ModEffects {
    public static Holder<MobEffect> STUN;
    public static Holder<MobEffect> FROSTBITE;
    public static Holder<MobEffect> SHOCKED;
    public static Holder<MobEffect> CHI_BLOCKED;

    private ModEffects() {}

    public static void init() {
        // Stun: cannot walk or jump
        STUN = reg("stun", new MobEffect(MobEffectCategory.HARMFUL, 0xF2D13A) {}
                .addAttributeModifier(Attributes.MOVEMENT_SPEED, AvatarBending.id("effect.stun_speed"),
                        -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
                .addAttributeModifier(Attributes.JUMP_STRENGTH, AvatarBending.id("effect.stun_jump"),
                        -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));

        // Frostbite: slow + freeze damage every second
        FROSTBITE = reg("frostbite", new Frostbite()
                .addAttributeModifier(Attributes.MOVEMENT_SPEED, AvatarBending.id("effect.frostbite_speed"),
                        -0.3, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));

        // Shocked: periodic electric damage + slower attacks
        SHOCKED = reg("shocked", new Shocked()
                .addAttributeModifier(Attributes.ATTACK_SPEED, AvatarBending.id("effect.shocked_attack"),
                        -0.4, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));

        // Chi blocked: bending disabled (checked in BenderManager)
        CHI_BLOCKED = reg("chi_blocked", new MobEffect(MobEffectCategory.HARMFUL, 0x888888) {});
    }

    private static Holder<MobEffect> reg(String name, MobEffect effect) {
        return Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT, AvatarBending.id(name), effect);
    }

    private static class Frostbite extends MobEffect {
        Frostbite() {
            super(MobEffectCategory.HARMFUL, 0x9FE8FF);
        }

        @Override
        public boolean applyEffectTick(ServerLevel level, LivingEntity entity, int amplifier) {
            entity.hurtServer(level, level.damageSources().freeze(), 1.0F + amplifier);
            return true;
        }

        @Override
        public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
            return duration % 20 == 0;
        }
    }

    private static class Shocked extends MobEffect {
        Shocked() {
            super(MobEffectCategory.HARMFUL, 0xB48CFF);
        }

        @Override
        public boolean applyEffectTick(ServerLevel level, LivingEntity entity, int amplifier) {
            entity.hurtServer(level, level.damageSources().magic(), 1.0F + amplifier);
            return true;
        }

        @Override
        public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
            return duration % 15 == 0;
        }
    }
}
