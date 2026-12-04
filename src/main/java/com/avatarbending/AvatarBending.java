package com.avatarbending;

import com.avatarbending.command.BendingCommand;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AvatarBending implements ModInitializer {
    public static final String MOD_ID = "avatarbending";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        ModEffects.init();
        ModEntities.init();
        ModItems.init();
        Net.init();
        BenderManager.init();
        TempleManager.init();
        Enemies.init();
        BendingCommand.init();
        LOGGER.info("Avatar Bending loaded");
    }
}
