package com.necromancy;

public enum PartKind {
    HEAD, TORSO, ARM, LEG;

    public String id() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }
}
