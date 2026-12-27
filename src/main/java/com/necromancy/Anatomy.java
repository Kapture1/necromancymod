package com.necromancy;

import java.util.Collections;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Quais partes cada mob pode dropar. Para incluir um mob, basta uma linha aqui:
 * H = cabeca, T = torso, A = braco, L = perna.
 */
public final class Anatomy {
    private static final Map<String, Set<PartKind>> MOBS = new LinkedHashMap<>();

    static {
        add("HTAL",
                // mortos-vivos e humanoides
                "zombie", "husk", "drowned", "zombie_villager", "giant",
                "skeleton", "stray", "wither_skeleton", "enderman",
                "piglin", "piglin_brute", "zombified_piglin",
                "villager", "wandering_trader", "witch",
                "pillager", "vindicator", "evoker", "illusioner",
                "iron_golem", "warden", "creeper",
                // animais
                "pig", "cow", "mooshroom", "sheep", "chicken", "rabbit",
                "wolf", "cat", "ocelot", "fox", "polar_bear", "panda", "goat",
                "horse", "donkey", "mule", "skeleton_horse", "zombie_horse",
                "llama", "trader_llama", "camel", "sniffer",
                "hoglin", "zoglin", "ravager", "turtle", "frog", "parrot",
                "spider", "cave_spider");
        add("HTA", "snow_golem", "allay", "vex");
        add("HTAL", "squid", "glow_squid");
        add("TL", "strider");
        add("HT", "dolphin", "bee", "axolotl", "phantom");
        add("H", "blaze", "ghast", "guardian", "elder_guardian", "shulker");
        add("T", "slime", "magma_cube");
    }

    private static void add(String kinds, String... names) {
        Set<PartKind> set = EnumSet.noneOf(PartKind.class);
        if (kinds.contains("H")) set.add(PartKind.HEAD);
        if (kinds.contains("T")) set.add(PartKind.TORSO);
        if (kinds.contains("A")) set.add(PartKind.ARM);
        if (kinds.contains("L")) set.add(PartKind.LEG);
        for (String name : names) MOBS.put("minecraft:" + name, set);
    }

    public static Set<PartKind> partsOf(EntityType<?> type) {
        ResourceLocation id = ForgeRegistries.ENTITY_TYPES.getKey(type);
        if (id == null) return Collections.emptySet();
        return MOBS.getOrDefault(id.toString(), Collections.emptySet());
    }

    public static Map<String, Set<PartKind>> all() {
        return Collections.unmodifiableMap(MOBS);
    }

    private Anatomy() {}
}
