package com.necromancy;

public enum MinionMode {
    FOLLOW, STAY, GUARD;

    public MinionMode next() {
        return values()[(ordinal() + 1) % values().length];
    }

    public String key() {
        return "mode.necromancy." + name().toLowerCase(java.util.Locale.ROOT);
    }

    public static MinionMode byId(int id) {
        return id >= 0 && id < values().length ? values()[id] : FOLLOW;
    }
}
