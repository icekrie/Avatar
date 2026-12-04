package com.avatarbending.client;

import com.avatarbending.Element;
import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

public final class BendingHud {
    private BendingHud() {}

    public static void render(GuiGraphicsExtractor g, DeltaTracker dt) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        int h = mc.getWindow().getGuiScaledHeight();
        int x = 8;

        Element el = Element.byIndex(ClientState.element);
        if (el == null) {
            g.text(mc.font, Component.translatable("hud.avatarbending.choose"), x, h - 30, 0xFFFFFFFF, true);
            return;
        }
        int mode = Math.min(ClientState.mode, Abilities.modeCount(el.ordinal()) - 1);
        String modeId = Abilities.modeId(el.ordinal(), mode);
        int col = 0xFF000000 | el.color;
        int y0 = h - 112;

        MutableComponent title = Component.translatable("element.avatarbending." + modeId)
                .append(Component.literal("  Lv." + ClientState.level + (ClientState.avatar ? " ★" : "")));
        g.text(mc.font, title, x, y0, col, true);
        if (ClientState.state > 0) {
            g.text(mc.font, Component.translatable("hud.avatarbending.state", (ClientState.state + 19) / 20),
                    x, y0 - 11, 0xFFFFD700, true);
        }

        for (int i = 0; i < 4; i++) {
            Ability ab = Abilities.get(el.ordinal(), mode, i);
            int unlock = Abilities.unlock(mode, i);
            boolean unlocked = ClientState.level >= unlock;
            int cd = ClientState.cd[i];
            int color;
            String tail;
            if (!unlocked) {
                color = 0xFF777777;
                tail = " Lv." + unlock;
            } else if (cd > 0) {
                color = 0xFFFF5555;
                tail = " " + ((cd + 19) / 20) + "s";
            } else if (ClientState.state <= 0 && ClientState.chi < ab.cost) {
                color = 0xFFFFAA00;
                tail = " (" + ab.cost + ")";
            } else {
                color = 0xFFFFFFFF;
                tail = ClientState.state > 0 ? "" : " (" + ab.cost + ")";
            }
            MutableComponent line = Component.literal("[")
                    .append(AvatarBendingClient.key(i).getTranslatedKeyMessage())
                    .append("] ")
                    .append(Component.translatable("ability.avatarbending." + modeId + "." + (i + 1)))
                    .append(tail);
            g.text(mc.font, line, x, y0 + 12 + i * 11, color, true);
        }

        int by = y0 + 12 + 4 * 11 + 3;
        int w = 110;
        g.fill(x, by, x + w, by + 6, 0xAA000000);
        int fill = ClientState.maxChi <= 0 ? 0 : w * ClientState.chi / ClientState.maxChi;
        g.fill(x, by, x + fill, by + 6, ClientState.state > 0 ? 0xFFFFD700 : col);
        int xw = ClientState.xpNeed <= 0 ? 0 : w * ClientState.xp / ClientState.xpNeed;
        g.fill(x, by + 8, x + w, by + 10, 0xAA000000);
        g.fill(x, by + 8, x + xw, by + 10, 0xFFFFFF55);
    }
}
