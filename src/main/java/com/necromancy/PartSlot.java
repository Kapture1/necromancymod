package com.necromancy;

/** As cinco posicoes do corpo. A ordem e usada no altar e na entidade. */
public enum PartSlot {
    HEAD(PartKind.HEAD),
    TORSO(PartKind.TORSO),
    RIGHT_ARM(PartKind.ARM),
    LEFT_ARM(PartKind.ARM),
    /** Um item so, com todas as patas do mob. */
    LEGS(PartKind.LEG);

    public final PartKind kind;

    PartSlot(PartKind kind) {
        this.kind = kind;
    }
}
