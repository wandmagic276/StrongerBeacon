package com.strongerbeacon.beacon;

/**
 * The single selection made in the right-hand ("secondary") column.
 *
 * <p>Ids are persisted in block entity NBT and in the beacon menu's third
 * data slot, so existing ids must not be renumbered.</p>
 */
public enum RightMode {
    NONE(0, 0),
    REGENERATION(1, 16),
    SATURATION(2, 24),
    AMPLIFIER_II(3, 16),
    AMPLIFIER_III(4, 32);

    private static final RightMode[] VALUES = values();

    private final int id;
    private final int requiredQuarterLevels;

    RightMode(int id, int requiredQuarterLevels) {
        this.id = id;
        this.requiredQuarterLevels = requiredQuarterLevels;
    }

    public int id() {
        return this.id;
    }

    public int requiredQuarterLevels() {
        return this.requiredQuarterLevels;
    }

    public boolean isAmplifier() {
        return this == AMPLIFIER_II || this == AMPLIFIER_III;
    }

    public boolean isIndependent() {
        return this == REGENERATION || this == SATURATION;
    }

    public static RightMode byId(int id) {
        return id >= 0 && id < VALUES.length ? VALUES[id] : NONE;
    }
}
