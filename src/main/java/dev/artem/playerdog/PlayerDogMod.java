package dev.artem.playerdog;

import dev.artem.playerdog.command.PlayerDogCommands;
import dev.artem.playerdog.registry.ModEntities;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class PlayerDogMod implements ModInitializer {
    public static final String MOD_ID = "playerdog";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        ModEntities.register();
        PlayerDogCommands.register();
        LOGGER.info("Player Dog Companion loaded. Use /playerdog to summon your companion.");
    }
}
