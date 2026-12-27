package com.necromancy;

import net.minecraftforge.common.ForgeConfigSpec;

public final class Config {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.DoubleValue DROP_CHANCE;
    public static final ForgeConfigSpec.DoubleValue LOOTING_BONUS;
    public static final ForgeConfigSpec.IntValue MAX_MINIONS;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        DROP_CHANCE = b.comment("Chance de cada parte cair (0.10 = 10%)")
                .defineInRange("dropChance", 0.10, 0.0, 1.0);
        LOOTING_BONUS = b.comment("Bonus por nivel de Pilhagem")
                .defineInRange("lootingBonus", 0.01, 0.0, 1.0);
        MAX_MINIONS = b.comment("Maximo de lacaios carregados por jogador")
                .defineInRange("maxMinions", 3, 1, 100);
        SPEC = b.build();
    }

    private Config() {}
}
