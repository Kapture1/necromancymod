package com.necromancy;

import java.util.Set;
import javax.annotation.Nullable;

/** Quais mobs dao qual habilidade. Usado pelo lacaio e pela descricao dos itens. */
public final class Abilities {
    private static final Set<String> MOUNTS = Set.of("minecraft:horse", "minecraft:donkey", "minecraft:mule",
            "minecraft:skeleton_horse", "minecraft:zombie_horse", "minecraft:camel");
    private static final Set<String> JUMPERS = Set.of("minecraft:rabbit", "minecraft:frog");
    private static final Set<String> CLIMBERS = Set.of("minecraft:spider", "minecraft:cave_spider");
    private static final Set<String> GLIDERS = Set.of("minecraft:chicken", "minecraft:parrot");
    private static final Set<String> SWIMMERS = Set.of("minecraft:drowned", "minecraft:turtle", "minecraft:squid",
            "minecraft:glow_squid", "minecraft:axolotl", "minecraft:frog", "minecraft:dolphin",
            "minecraft:guardian", "minecraft:elder_guardian");

    public static boolean mount(String mob) { return MOUNTS.contains(mob); }
    public static boolean jumper(String mob) { return JUMPERS.contains(mob); }
    public static boolean climber(String mob) { return CLIMBERS.contains(mob); }
    public static boolean glider(String mob) { return GLIDERS.contains(mob); }
    public static boolean swimmer(String mob) { return SWIMMERS.contains(mob); }

    /** Nome da habilidade que esta parte deste mob da, ou null. */
    @Nullable
    public static String of(PartKind kind, String mob) {
        return switch (kind) {
            case HEAD -> switch (mob.replace("minecraft:", "")) {
                case "skeleton", "pillager", "illusioner" -> "arrows";
                case "stray" -> "slow_arrows";
                case "blaze", "ghast" -> "fireball";
                case "snow_golem" -> "snowball";
                case "enderman" -> "teleport";
                case "cave_spider", "bee" -> "poison";
                case "wither_skeleton" -> "wither";
                case "husk" -> "hunger";
                case "creeper" -> "explosion";
                case "warden" -> "sonic_boom";
                case "witch" -> "healing";
                default -> null;
            };
            case TORSO -> mob.equals("minecraft:witch") ? "healing" : MobStats.type(mob).fireImmune() ? "fireproof" : swimmer(mob) ? "water" : null;
            case ARM -> mob.equals("minecraft:iron_golem") ? "launch" : mob.equals("minecraft:evoker") ? "vex" : null;
            case LEG -> mob.equals("minecraft:witch") ? "healing" : climber(mob) ? "climb" : glider(mob) ? "glide" : jumper(mob) ? "jump" : mount(mob) ? "mount" : null;
        };
    }

    private Abilities() {}
}
