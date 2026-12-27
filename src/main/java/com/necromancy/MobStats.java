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

    // Valores base do proprio mob, sem ajustes. Vida, armadura e resistencia vem do torso;
    // dano e recuo vem dos bracos; velocidade das pernas; alcance de visao da cabeca.

    public static double health(String mobId) {
        return attribute(mobId, Attributes.MAX_HEALTH, 20);
    }

    public static double armor(String mobId) {
        return attribute(mobId, Attributes.ARMOR, 0);
    }

    public static double toughness(String mobId) {
        return attribute(mobId, Attributes.ARMOR_TOUGHNESS, 0);
    }

    public static double knockbackResistance(String mobId) {
        return attribute(mobId, Attributes.KNOCKBACK_RESISTANCE, 0);
    }

    /** Mobs que nao atacam (porco, galinha) batem como um soco: 1. */
    public static double damage(String mobId) {
        return attribute(mobId, Attributes.ATTACK_DAMAGE, 1);
    }

    public static double attackKnockback(String mobId) {
        return attribute(mobId, Attributes.ATTACK_KNOCKBACK, 0);
    }

    /** Limitado porque alguns mobs (sapo, aldeao) reduzem o proprio valor na IA e ficariam rapidos demais. */
    public static double speed(String mobId) {
        return Mth.clamp(attribute(mobId, Attributes.MOVEMENT_SPEED, 0.25), 0.1, 0.35);
    }

    public static double followRange(String mobId) {
        return attribute(mobId, Attributes.FOLLOW_RANGE, 16);
    }

    private MobStats() {}
}
