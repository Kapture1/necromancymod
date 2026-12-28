package com.necromancy.entity;

import javax.annotation.Nullable;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.ForgeRegistries;

/** Sons do mob dono da cabeca. Mob sem som parado (golem de ferro, abelha) fica em silencio. */
final class HeadSounds {
    /** O jogo nao usa o mesmo nome de som parado para todos. */
    private static final String[] AMBIENT = {"ambient", "idle", "ambient_land", "idle_air", "ambient_without_item"};

    @Nullable
    static SoundEvent ambient(String mob) {
        for (String action : AMBIENT) {
            SoundEvent sound = find(mob, action);
            if (sound != null) return sound;
        }
        return null;
    }

    @Nullable
    static SoundEvent find(String mob, String action) {
        String name = switch (mob.replace("minecraft:", "")) {
            case "cave_spider" -> "spider";
            case "mooshroom" -> "cow";
            case "trader_llama" -> "llama";
            case "giant" -> "zombie";
            default -> mob.replace("minecraft:", "");
        };
        ResourceLocation id = ResourceLocation.tryParse("minecraft:entity." + name + "." + action);
        return id != null && ForgeRegistries.SOUND_EVENTS.containsKey(id) ? ForgeRegistries.SOUND_EVENTS.getValue(id) : null;
    }

    private HeadSounds() {}
}
