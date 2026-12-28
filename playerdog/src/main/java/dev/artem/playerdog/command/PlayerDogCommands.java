package dev.artem.playerdog.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.artem.playerdog.entity.PlayerDogEntity;
import dev.artem.playerdog.registry.ModEntities;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public final class PlayerDogCommands {
    private PlayerDogCommands() {
    }

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                registerCommands(dispatcher));
    }

    private static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("tema")
                .then(Commands.literal("wakeup").executes(context -> wakeup(context.getSource())))
                .then(Commands.literal("wake").executes(context -> wakeup(context.getSource())))
                .then(Commands.literal("revive").executes(context -> wakeup(context.getSource())))
                // Brigadier accepts Cyrillic in a quoted string argument:
                // /tema "очнись". Unquoted command literals are ASCII-only.
                .then(Commands.argument("action", StringArgumentType.string())
                        .executes(context -> {
                            String action = StringArgumentType.getString(context, "action");
                            if ("очнись".equalsIgnoreCase(action)) {
                                return wakeup(context.getSource());
                            }
                            context.getSource().sendFailure(Component.literal(
                                    "Напиши /tema wakeup или /tema \"очнись\"."
                            ));
                            return 0;
                        }))
        );

        dispatcher.register(Commands.literal("playerdog")
                .executes(context -> spawn(context.getSource()))
                .then(Commands.literal("spawn").executes(context -> spawn(context.getSource())))
                .then(Commands.literal("follow").executes(context -> setSitting(context.getSource(), false)))
                .then(Commands.literal("sit").executes(context -> setSitting(context.getSource(), true)))
                .then(Commands.literal("revive").executes(context -> wakeup(context.getSource())))
                .then(Commands.literal("remove").executes(context -> remove(context.getSource())))
        );
    }

    private static int wakeup(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        List<PlayerDogEntity> corpses = findOwnedDogs(player, player.serverLevel())
                .stream()
                .filter(PlayerDogEntity::isCorpse)
                .toList();

        if (corpses.isEmpty()) {
            source.sendFailure(Component.literal("Тело Темы не найдено рядом. Он ещё жив или слишком далеко."));
            return 0;
        }

        PlayerDogEntity tema = corpses.get(0);
        if (!tema.reviveTema()) {
            source.sendFailure(Component.literal("Не удалось разбудить Тему."));
            return 0;
        }

        source.sendSuccess(() -> Component.literal("ТЕМА ОЧНУЛСЯ! Он снова идёт за тобой."), false);
        return 1;
    }

    private static int spawn(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ServerLevel level = player.serverLevel();
        PlayerDogEntity existing = findOwnedDog(player, level);

        if (existing != null) {
            if (existing.isCorpse()) {
                source.sendFailure(Component.literal("Тема лежит без сознания. Напиши /tema wakeup, чтобы разбудить его."));
                return 0;
            }
            existing.setOrderedToSit(false);
            source.sendSuccess(() -> Component.literal("Тема уже здесь — он снова идёт за тобой."), false);
            return 1;
        }

        PlayerDogEntity dog = ModEntities.PLAYER_DOG.create(level, EntitySpawnReason.COMMAND);
        if (dog == null) {
            source.sendFailure(Component.literal("Не удалось создать Тему."));
            return 0;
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
        dog.setPersistenceRequired();
        level.addFreshEntity(dog);

        source.sendSuccess(() -> Component.literal("Тема появился! Он приручён и будет следовать за тобой."), false);
        return 1;
    }

    private static int setSitting(CommandSourceStack source, boolean sitting) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        List<PlayerDogEntity> dogs = findOwnedDogs(player, player.serverLevel());
        if (dogs.isEmpty()) {
            source.sendFailure(Component.literal("Сначала призови Тему командой /playerdog."));
            return 0;
        }
        List<PlayerDogEntity> living = dogs.stream().filter(dog -> !dog.isCorpse()).toList();
        if (living.isEmpty()) {
            source.sendFailure(Component.literal("Тема сейчас лежит. Напиши /tema wakeup, чтобы разбудить его."));
            return 0;
        }
        living.forEach(dog -> dog.setOrderedToSit(sitting));
        source.sendSuccess(() -> Component.literal(sitting
                ? "Тема ждёт на месте."
                : "Тема снова следует за тобой."), false);
        return living.size();
    }

    private static int remove(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        List<PlayerDogEntity> dogs = findOwnedDogs(player, player.serverLevel());
        dogs.forEach(PlayerDogEntity::discard);
        source.sendSuccess(() -> Component.literal(dogs.isEmpty()
                ? "Рядом нет Темы."
                : "Тема отправлен домой."), false);
        return dogs.size();
    }

    private static PlayerDogEntity findOwnedDog(ServerPlayer player, ServerLevel level) {
        List<PlayerDogEntity> dogs = findOwnedDogs(player, level);
        return dogs.isEmpty() ? null : dogs.get(0);
    }

    private static List<PlayerDogEntity> findOwnedDogs(ServerPlayer player, ServerLevel level) {
        // Wide enough to find Tema if the player respawned away from his body.
        AABB searchBox = player.getBoundingBox().inflate(1024.0D);
        return level.getEntitiesOfClass(PlayerDogEntity.class, searchBox,
                dog -> dog.getOwner() == player);
    }
}
