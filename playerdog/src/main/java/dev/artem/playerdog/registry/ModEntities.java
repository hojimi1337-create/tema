package dev.artem.playerdog.registry;

import dev.artem.playerdog.PlayerDogMod;
import dev.artem.playerdog.entity.PlayerDogEntity;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

public final class ModEntities {
    public static final EntityType<PlayerDogEntity> PLAYER_DOG = Registry.register(
            BuiltInRegistries.ENTITY_TYPE,
            PlayerDogMod.id("player_dog"),
            EntityType.Builder.of(PlayerDogEntity::new, MobCategory.CREATURE)
                    .sized(0.6F, 1.8F)
                    .clientTrackingRange(10)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, PlayerDogMod.id("player_dog")))
    );

    private ModEntities() {
    }

    public static void register() {
        FabricDefaultAttributeRegistry.register(PLAYER_DOG, PlayerDogEntity.createAttributes());
    }
}
