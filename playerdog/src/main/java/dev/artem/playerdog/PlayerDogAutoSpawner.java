package dev.artem.playerdog;

import dev.artem.playerdog.entity.PlayerDogEntity;
import dev.artem.playerdog.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class PlayerDogAutoSpawner {
    private PlayerDogAutoSpawner() {
    }

    /**
     * Summons the player's companion after they join a world, unless their
     * companion is already nearby. The entity itself is persistent and saved
     * by Minecraft with the world.
     */
    public static void spawnIfMissing(ServerPlayer player) {
        ServerLevel level = player.level();

        boolean alreadyHasCompanion = !level.getEntitiesOfClass(
                PlayerDogEntity.class,
                player.getBoundingBox().inflate(128.0D),
                dog -> dog.getOwner() == player
        ).isEmpty();

        if (alreadyHasCompanion) {
            return;
        }

        PlayerDogEntity dog = ModEntities.PLAYER_DOG.create(level, EntitySpawnReason.COMMAND);
        if (dog == null) {
            return;
        }

        Vec3 look = player.getLookAngle();
        Vec3 flatLook = new Vec3(look.x, 0.0D, look.z);
        if (flatLook.lengthSqr() > 1.0E-4D) {
            flatLook = flatLook.normalize();
        } else {
            flatLook = new Vec3(0.0D, 0.0D, 1.0D);
        }

        BlockPos spawnPos = BlockPos.containing(
                player.getX() - flatLook.x * 1.8D,
                player.getY(),
                player.getZ() - flatLook.z * 1.8D
        );

        dog.snapTo(spawnPos.getX() + 0.5D, spawnPos.getY(), spawnPos.getZ() + 0.5D,
                player.getYRot(), 0.0F);
        dog.tame(player);
        dog.setOrderedToSit(false);
        dog.setCustomName(net.minecraft.network.chat.Component.literal("Компаньон"));
        dog.setCustomNameVisible(true);
        dog.setPersistenceRequired();

        level.addFreshEntity(dog);
        player.displayClientMessage(
                net.minecraft.network.chat.Component.literal("Твой пёс-компаньон появился и следует за тобой!"),
                false
        );
    }
}
