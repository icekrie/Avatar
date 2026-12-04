package com.avatarbending.ability;

/**
 * 4 abilities per mode. Mode 0 = base element, further modes = sub-elements.
 * Element index: 0 air, 1 water, 2 earth, 3 fire.
 */
public final class Abilities {
    public static final int[] UNLOCK = {1, 2, 4, 7};
    public static final int[] SUB_UNLOCK = {10, 12, 15, 18};
    public static final int SUB_LEVEL = 10;

    private static final String[][] IDS = {
            {"air"},
            {"water", "ice"},
            {"earth", "sand", "metal"},
            {"fire", "lightning"}
    };
    private static final Ability[][][] TABLE = new Ability[4][][];

    static {
        TABLE[0] = new Ability[][]{AirAbilities.create()};
        TABLE[1] = new Ability[][]{WaterAbilities.create(), IceAbilities.create()};
        TABLE[2] = new Ability[][]{EarthAbilities.create(), SandAbilities.create(), MetalAbilities.create()};
        TABLE[3] = new Ability[][]{FireAbilities.create(), LightningAbilities.create()};
    }

    private Abilities() {}

    public static int modeCount(int element) {
        return element < 0 || element > 3 ? 1 : IDS[element].length;
    }

    public static String modeId(int element, int mode) {
        return IDS[element][mode];
    }

    public static int unlock(int mode, int slot) {
        return mode == 0 ? UNLOCK[slot] : SUB_UNLOCK[slot];
    }

    public static Ability get(int element, int mode, int slot) {
        if (element < 0 || element > 3 || slot < 0 || slot > 3) return null;
        if (mode < 0 || mode >= TABLE[element].length) return null;
        return TABLE[element][mode][slot];
    }
}
