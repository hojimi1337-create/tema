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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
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
                .then(Commands.literal("bed").executes(context -> assignBed(context.getSource())))
                .then(Commands.literal("feed").executes(context -> feed(context.getSource())))
                .then(Commands.literal("follow").executes(context -> follow(context.getSource())))
                .then(Commands.literal("stop").executes(context -> stopOrder(context.getSource())))
                .then(Commands.literal("task")
                        .then(Commands.argument("type", StringArgumentType.word())
                                .executes(context -> setTask(context.getSource(),
                                        StringArgumentType.getString(context, "type")))))
                // /tema "очнись" is provided as a quoted Cyrillic alias.
                .then(Commands.argument("action", StringArgumentType.string())
                        .executes(context -> {
                            String action = StringArgumentType.getString(context, "action");
                            if ("очнись".equalsIgnoreCase(action)) {
                                return wakeup(context.getSource());
                            }
                            context.getSource().sendFailure(Component.literal(
                                    "Команды: /tema wakeup, /tema bed, /tema feed, /tema task wood|food|mine."
                            ));
                            return 0;
                        }))
        );

        dispatcher.register(Commands.literal("playerdog")
                .executes(context -> spawn(context.getSource()))
                .then(Commands.literal("spawn").executes(context -> spawn(context.getSource())))
                .then(Commands.literal("follow").executes(context -> follow(context.getSource())))
                .then(Commands.literal("sit").executes(context -> setSitting(context.getSource(), true)))
                .then(Commands.literal("revive").executes(context -> wakeup(context.getSource())))
                .then(Commands.literal("remove").executes(context -> remove(context.getSource())))
        );
    }

    private static PlayerDogEntity findTema(ServerPlayer player) {
        return player.level().getEntitiesOfClass(PlayerDogEntity.class,
                        player.getBoundingBox().inflate(4096.0D),
                        tema -> tema.getOwner() == player)
                .stream()
                .min(Comparator.comparingDouble(player::distanceToSqr))
                .orElse(null);
    }

    private static int wakeup(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        PlayerDogEntity tema = findTema(player);
        if (tema == null || !tema.isCorpse()) {
            source.sendFailure(Component.literal("Тело Темы не найдено. Он ещё жив или слишком далеко."));
            return 0;
        }
        if (!tema.reviveTema()) {
            source.sendFailure(Component.literal("Не удалось разбудить Тему."));
            return 0;
        }
        source.sendSuccess(() -> Component.literal("ТЕМА ОЧНУЛСЯ! Он снова идёт за тобой."), false);
        return 1;
    }

    private static int assignBed(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        PlayerDogEntity tema = findTema(player);
        if (tema == null || tema.isCorpse()) {
            source.sendFailure(Component.literal("Тема не найден рядом или не может принять приказ."));
            return 0;
        }

        HitResult hit = player.pick(6.0D, 0.0F, false);
        if (hit.getType() != HitResult.Type.BLOCK || !(hit instanceof BlockHitResult blockHit)) {
            source.sendFailure(Component.literal("Посмотри на кровать и нажми кнопку ещё раз."));
            return 0;
        }

        BlockPos pos = blockHit.getBlockPos();
        if (!(player.level().getBlockState(pos).getBlock() instanceof BedBlock)) {
            source.sendFailure(Component.literal("Это не кровать. Посмотри прямо на кровать Темы."));
            return 0;
        }

        tema.assignBed(pos);
        source.sendSuccess(() -> Component.literal("Эта кровать теперь принадлежит Теме. Когда ты ляжешь спать, он тоже пойдёт спать."), false);
        return 1;
    }

    private static int feed(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        PlayerDogEntity tema = findTema(player);
        if (tema == null || tema.isCorpse()) {
            source.sendFailure(Component.literal("Тема не найден или его нельзя покормить."));
            return 0;
        }

        ItemStack held = player.getMainHandItem();
        int food = foodValue(held);
        if (food <= 0 || held.isEmpty()) {
            source.sendFailure(Component.literal("Возьми в руку еду (мясо, хлеб, яблоко, морковь или картофель) и повтори /tema feed."));
            return 0;
        }

        held.shrink(1);
        tema.feedTema(food);
        source.sendSuccess(() -> Component.literal("Ты покормил Тему. Голод: " + tema.getHungerValue() + "/100."), false);
        return 1;
    }

    private static int foodValue(ItemStack stack) {
        if (stack.is(Items.COOKED_BEEF) || stack.is(Items.COOKED_PORKCHOP) || stack.is(Items.COOKED_MUTTON)) return 25;
        if (stack.is(Items.BEEF) || stack.is(Items.PORKCHOP) || stack.is(Items.MUTTON) || stack.is(Items.CHICKEN)
                || stack.is(Items.COOKED_CHICKEN)) return 18;
        if (stack.is(Items.BREAD) || stack.is(Items.BAKED_POTATO)) return 20;
        if (stack.is(Items.APPLE) || stack.is(Items.CARROT) || stack.is(Items.POTATO)
                || stack.is(Items.SWEET_BERRIES)) return 10;
        return 0;
    }

    private static int setTask(CommandSourceStack source, String type) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        PlayerDogEntity tema = findTema(player);
        if (tema == null || tema.isCorpse() || tema.isExhausted()) {
            source.sendFailure(Component.literal("Тема не может сейчас выполнять приказы."));
            return 0;
        }

        int order = switch (type.toLowerCase()) {
            case "wood", "tree", "дерево" -> PlayerDogEntity.orderWood();
            case "food", "еда" -> PlayerDogEntity.orderFood();
            case "mine", "шахта" -> PlayerDogEntity.orderMine();
            default -> 0;
        };
        if (order == 0) {
            source.sendFailure(Component.literal("Выбери: /tema task wood, /tema task food или /tema task mine."));
            return 0;
        }

        tema.setWorkOrder(order);
        String label = switch (order) {
            case 1 -> "добывать дерево";
            case 2 -> "добывать еду";
            default -> "искать и добывать руду";
        };
        source.sendSuccess(() -> Component.literal("Тема отправился " + label + "."), false);
        return 1;
    }

    private static int follow(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        PlayerDogEntity tema = findTema(player);
        if (tema == null || tema.isCorpse() || tema.isExhausted()) {
            source.sendFailure(Component.literal("Тема сейчас не может идти за тобой."));
            return 0;
        }
        tema.setWorkOrder(0);
        tema.setOrderedToSit(false);
        source.sendSuccess(() -> Component.literal("Тема возвращается к тебе."), false);
        return 1;
    }

    private static int stopOrder(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        PlayerDogEntity tema = findTema(player);
        if (tema == null || tema.isCorpse()) {
            source.sendFailure(Component.literal("Тема не найден."));
            return 0;
        }
        tema.setWorkOrder(0);
        tema.getNavigation().stop();
        source.sendSuccess(() -> Component.literal("Тема остановил работу."), false);
        return 1;
    }

    private static int spawn(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ServerLevel level = player.level();
        PlayerDogEntity existing = findTema(player);

        if (existing != null) {
            if (existing.isCorpse()) {
                source.sendFailure(Component.literal("Тема лежит без сознания. Напиши /tema wakeup, чтобы разбудить его."));
                return 0;
            }
            existing.setOrderedToSit(false);
            source.sendSuccess(() -> Component.literal("Тема уже здесь."), false);
            return 1;
        }

        PlayerDogEntity tema = ModEntities.PLAYER_DOG.create(level, EntitySpawnReason.COMMAND);
        if (tema == null) {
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
        tema.snapTo(spawnPos.getX() + 0.5D, spawnPos.getY(), spawnPos.getZ() + 0.5D,
                player.getYRot(), 0.0F);
        tema.tame(player);
        tema.setOrderedToSit(false);
        tema.setPersistenceRequired();
        level.addFreshEntity(tema);

        source.sendSuccess(() -> Component.literal("Тема появился! Он приручён и будет следовать за тобой."), false);
        return 1;
    }

    private static int setSitting(CommandSourceStack source, boolean sitting) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        PlayerDogEntity tema = findTema(player);
        if (tema == null || tema.isCorpse() || tema.isExhausted()) {
            source.sendFailure(Component.literal("Тема не может сейчас ждать."));
            return 0;
        }
        tema.setWorkOrder(0);
        tema.setOrderedToSit(sitting);
        source.sendSuccess(() -> Component.literal(sitting ? "Тема ждёт на месте." : "Тема снова следует за тобой."), false);
        return 1;
    }

    private static int remove(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        PlayerDogEntity tema = findTema(player);
        if (tema == null) {
            source.sendSuccess(() -> Component.literal("Рядом нет Темы."), false);
            return 0;
        }
        tema.discard();
        source.sendSuccess(() -> Component.literal("Тема отправлен домой."), false);
        return 1;
    }
}
