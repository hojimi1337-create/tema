package dev.artem.playerdog.client;

import dev.artem.playerdog.registry.ModEntities;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

public final class PlayerDogClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        EntityRendererRegistry.register(ModEntities.PLAYER_DOG, PlayerDogRenderer::new);
    }
}
