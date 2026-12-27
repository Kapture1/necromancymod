package com.necromancy;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraftforge.registries.ForgeRegistries;

/** Atributos tirados do proprio mob de origem. */
public final class MobStats {
    public static EntityType<?> type(String mobId) {
        ResourceLocation id = ResourceLocation.tryParse(mobId);
        if (id == null || !ForgeRegistries.ENTITY_TYPES.containsKey(id)) return EntityType.ZOMBIE;
        return ForgeRegistries.ENTITY_TYPES.getValue(id);
    }

    @SuppressWarnings("unchecked")
    private static double attribute(String mobId, Attribute attribute, double fallback) {
        EntityType<?> type = type(mobId);
        if (!DefaultAttributes.hasSupplier(type)) return fallback;
        AttributeSupplier supplier = DefaultAttributes.getSupplier((EntityType<? extends LivingEntity>) type);
        return supplier.hasAttribute(attribute) ? supplier.getValue(attribute) : fallback;
    }

    /** Vida maxima dada pelo torso. */
    public static double health(String mobId) {
        return Mth.clamp(attribute(mobId, Attributes.MAX_HEALTH, 20), 8, 150);
    }

    /** Dano dado por um braco. */
    public static double armDamage(String mobId) {
        return Mth.clamp(attribute(mobId, Attributes.ATTACK_DAMAGE, 1.5) * 0.6, 1, 10);
    }

    /** Velocidade dada por uma perna. */
    public static double legSpeed(String mobId) {
        return Mth.clamp(attribute(mobId, Attributes.MOVEMENT_SPEED, 0.25), 0.2, 0.35);
    }

    private MobStats() {}
}
