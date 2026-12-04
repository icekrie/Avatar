package com.avatarbending.client;

import com.avatarbending.AvatarBending;
import com.avatarbending.ModEntities;
import com.avatarbending.Net;
import com.avatarbending.mob.AppaEntity;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.BatRenderer;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.renderer.entity.SheepRenderer;

public class AvatarBendingClient implements ClientModInitializer {
    private static final KeyMapping[] KEYS = new KeyMapping[4];
    private static KeyMapping cycleKey, modeKey, stateKey;

    public static KeyMapping key(int slot) {
        return KEYS[slot];
    }

    private static KeyMapping reg(String name, int code, KeyMapping.Category cat) {
        return KeyMappingHelper.registerKeyMapping(new KeyMapping(name, InputConstants.Type.KEYSYM, code, cat));
    }

    @Override
    public void onInitializeClient() {
        KeyMapping.Category category = KeyMapping.Category.register(AvatarBending.id("main"));
        int[] codes = {InputConstants.KEY_Z, InputConstants.KEY_X, InputConstants.KEY_C, InputConstants.KEY_V};
        for (int i = 0; i < 4; i++) KEYS[i] = reg("key.avatarbending.ability" + (i + 1), codes[i], category);
        cycleKey = reg("key.avatarbending.cycle", InputConstants.KEY_G, category);
        modeKey = reg("key.avatarbending.mode", InputConstants.KEY_R, category);
        stateKey = reg("key.avatarbending.state", InputConstants.KEY_B, category);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null) return;
            for (int i = 0; i < 4; i++) {
                while (KEYS[i].consumeClick()) ClientPlayNetworking.send(new Net.UseAbility(i));
            }
            while (cycleKey.consumeClick()) ClientPlayNetworking.send(new Net.Action(0));
            while (modeKey.consumeClick()) ClientPlayNetworking.send(new Net.Action(1));
            while (stateKey.consumeClick()) ClientPlayNetworking.send(new Net.Action(2));

            // Appa flight input
            if (client.player.getVehicle() instanceof AppaEntity) {
                Minecraft mc = Minecraft.getInstance();
                int f = mc.options.keyUp.isDown() ? 1 : (mc.options.keyDown.isDown() ? -1 : 0);
                int u = mc.options.keyJump.isDown() ? 1 : (mc.options.keySprint.isDown() ? -1 : 0);
                ClientPlayNetworking.send(new Net.FlyInput(f, u));
            }
        });

        ClientPlayNetworking.registerGlobalReceiver(Net.Sync.TYPE, (payload, context) -> ClientState.apply(payload));

        // Placeholder renderers: vanilla sheep (Appa) and bat (Momo). Swap for custom models later.
        EntityRenderers.register(ModEntities.APPA, SheepRenderer::new);
        EntityRenderers.register(ModEntities.MOMO, BatRenderer::new);

        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, AvatarBending.id("hud"), BendingHud::render);
    }
}
