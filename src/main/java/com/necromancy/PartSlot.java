package com.necromancy;

/** As seis posicoes do corpo. A ordem e usada no altar e na entidade. */
public enum PartSlot {
    HEAD(PartKind.HEAD),
    TORSO(PartKind.TORSO),
    RIGHT_ARM(PartKind.ARM),
    LEFT_ARM(PartKind.ARM),
    RIGHT_LEG(PartKind.LEG),
    LEFT_LEG(PartKind.LEG);

    public final PartKind kind;

    PartSlot(PartKind kind) {
        this.kind = kind;
    }
}
