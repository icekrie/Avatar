package com.avatarbending;

import com.avatarbending.ability.Abilities;

/** Per-player bending state. Persisted as JSON (transient fields are runtime only). */
public class BenderData {
    public static final int MAX_LEVEL = 20;

    public int element = -1;
    /** 0 = base element, 1.. = sub-element (ice, sand, metal, lightning) */
    public int mode = 0;
    public boolean avatar = false;
    public int[] levels = {1, 1, 1, 1};
    public int[] xp = new int[4];

    public transient int chi;
    public transient int stateTicks;
    public transient int stateCooldown;
    public transient int[] cooldown = new int[4];

    public boolean modeAllowed(int m) {
        if (element < 0) return false;
        return m == 0 || (m < Abilities.modeCount(element) && (avatar || level() >= Abilities.SUB_LEVEL));
    }

    public boolean hasElement() {
        return element >= 0;
    }

    public int level() {
        return element < 0 ? 1 : levels[element];
    }

    public int maxChi() {
        return 100 + 5 * (level() - 1) + (avatar ? 50 : 0);
    }

    public static int xpNeeded(int level) {
        return 40 + level * 20;
    }

    public int xpNow() {
        return element < 0 ? 0 : xp[element];
    }

    /** @return true if the player levelled up */
    public boolean addXp(int amount) {
        return addXpTo(element, amount);
    }

    public boolean addXpTo(int el, int amount) {
        if (el < 0 || el > 3 || levels[el] >= MAX_LEVEL) return false;
        xp[el] += amount;
        boolean up = false;
        while (levels[el] < MAX_LEVEL && xp[el] >= xpNeeded(levels[el])) {
            xp[el] -= xpNeeded(levels[el]);
            levels[el]++;
            up = true;
        }
        return up;
    }
}
