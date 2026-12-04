package com.avatarbending.client;

import com.avatarbending.Net;

public final class ClientState {
    public static int element = -1, mode = 0;
    public static boolean avatar;
    public static int level = 1, xp, xpNeed = 1, chi, maxChi = 100, state;
    public static int[] cd = new int[4];

    private ClientState() {}

    public static void apply(Net.Sync s) {
        element = s.element();
        mode = s.mode();
        avatar = s.avatar();
        level = s.level();
        xp = s.xp();
        xpNeed = s.xpNeed();
        chi = s.chi();
        maxChi = s.maxChi();
        state = s.state();
        cd = s.cd();
    }
}
