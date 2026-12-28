package dev.artem.playerdog.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.artem.playerdog.PlayerDogMod;
import dev.artem.playerdog.entity.PlayerDogEntity;
import dev.artem.playerdog.registry.ModEntities;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

import java.util.Comparator;

public final class PlayerDogClient implements ClientModInitializer {
    private static final KeyMapping.Category CATEGORY =
            KeyMapping.Category.register(PlayerDogMod.id("controls"));

    private static final KeyMapping STATUS_KEY = KeyBindingHelper.registerKeyBinding(
            new KeyMapping("key.playerdog.status", InputConstants.Type.KEYSYM, InputConstants.KEY_G, CATEGORY));

    private static final KeyMapping ORDERS_KEY = KeyBindingHelper.registerKeyBinding(
            new KeyMapping("key.playerdog.orders", InputConstants.Type.KEYSYM, InputConstants.KEY_R, CATEGORY));

    @Override
    public void onInitializeClient() {
        EntityRendererRegistry.register(ModEntities.PLAYER_DOG, PlayerDogRenderer::new);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (STATUS_KEY.consumeClick()) {
                if (client.player != null && client.screen == null) {
                    client.setScreen(new TemaStatusScreen());
                }
            }
            while (ORDERS_KEY.consumeClick()) {
                if (client.player != null && client.screen == null) {
                    client.setScreen(new TemaOrdersScreen());
                }
            }
        });
    }

    public static PlayerDogEntity findTema() {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null || client.player == null) {
            return null;
        }
        return client.level.getEntitiesOfClass(PlayerDogEntity.class,
                        client.player.getBoundingBox().inflate(4096.0D),
                        tema -> tema.getOwner() == client.player)
                .stream()
                .min(Comparator.comparingDouble(client.player::distanceToSqr))
                .orElse(null);
    }
}
