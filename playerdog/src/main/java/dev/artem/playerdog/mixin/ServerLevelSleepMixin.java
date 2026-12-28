package dev.artem.playerdog.mixin;

import dev.artem.playerdog.entity.PlayerDogEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.SleepStatus;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Prevent vanilla's sleep-time skip until each sleeping player has Tema
 * asleep in the bed assigned to him.
 */
@Mixin(ServerLevel.class)
public abstract class ServerLevelSleepMixin {
    @Redirect(
            method = "tick",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/server/players/SleepStatus;areEnoughSleeping(I)Z"
            )
    )
    private boolean playerdog$requireTemaToSleep(SleepStatus sleepStatus, int sleepPercentage) {
        if (!sleepStatus.areEnoughSleeping(sleepPercentage)) {
            return false;
        }

        ServerLevel level = (ServerLevel) (Object) this;
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator() || !player.isSleeping()) {
                continue;
            }

            AABB searchBox = player.getBoundingBox().inflate(4096.0D);
            PlayerDogEntity tema = level.getEntitiesOfClass(
                            PlayerDogEntity.class,
                            searchBox,
                            candidate -> candidate.getOwner() == player
                    )
                    .stream()
                    .findFirst()
                    .orElse(null);

            if (tema == null || !tema.isSleepingInAssignedBed()) {
                return false;
            }
        }

        return true;
    }
}
