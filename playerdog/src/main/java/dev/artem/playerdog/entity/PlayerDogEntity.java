package dev.artem.playerdog.entity;

import dev.artem.playerdog.PlayerDogMod;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.chicken.Chicken;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.Comparator;
import java.util.Optional;

/**
 * Tema: a player-skinned wolf companion with survival needs, orders and a bed.
 * Hunger and energy each drain from full to empty over 36,000 game ticks
 * (one and a half Minecraft days).
 */
public final class PlayerDogEntity extends Wolf {
    private static final String CORPSE_TAG = "TemaCorpse";
    private static final String EXHAUSTED_TAG = "TemaExhausted";
    private static final String HUNGER_TAG = "TemaHunger";
    private static final String ENERGY_TAG = "TemaEnergy";
    private static final String ORDER_TAG = "TemaOrder";
    private static final String ORDER_REMAINING_TAG = "TemaOrderRemaining";
    private static final String BED_TAG = "TemaBed";

    private static final int ORDER_NONE = 0;
    private static final int ORDER_WOOD = 1;
    private static final int ORDER_FOOD = 2;
    private static final int ORDER_MINE = 3;

    private static final EntityDataAccessor<Integer> DATA_HUNGER =
            SynchedEntityData.defineId(PlayerDogEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_ENERGY =
            SynchedEntityData.defineId(PlayerDogEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_ORDER =
            SynchedEntityData.defineId(PlayerDogEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_CORPSE =
            SynchedEntityData.defineId(PlayerDogEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_EXHAUSTED =
            SynchedEntityData.defineId(PlayerDogEntity.class, EntityDataSerializers.BOOLEAN);

    private BlockPos assignedBed;
    private BlockPos workTarget;
    private Animal foodTarget;
    private int orderRemaining;
    private int ticksAtBed;
    private int lastWorkMessageTick;

    public PlayerDogEntity(EntityType<? extends PlayerDogEntity> type, Level level) {
        super(type, level);
        applyTemaName();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_HUNGER, 100);
        builder.define(DATA_ENERGY, 100);
        builder.define(DATA_ORDER, ORDER_NONE);
        builder.define(DATA_CORPSE, false);
        builder.define(DATA_EXHAUSTED, false);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Wolf.createAttributes();
    }

    private void applyTemaName() {
        this.setCustomName(Component.literal("Тема"));
        this.setCustomNameVisible(false);
    }

    public int getHungerValue() {
        return this.entityData.get(DATA_HUNGER);
    }

    public int getEnergyValue() {
        return this.entityData.get(DATA_ENERGY);
    }

    public int getWorkOrder() {
        return this.entityData.get(DATA_ORDER);
    }

    public String getWorkOrderName() {
        return switch (getWorkOrder()) {
            case ORDER_WOOD -> "Добудь дерево";
            case ORDER_FOOD -> "Добудь еды";
            case ORDER_MINE -> "Сходи в шахту";
            default -> "Следует за тобой";
        };
    }

    public boolean isCorpse() {
        return this.entityData.get(DATA_CORPSE);
    }

    public boolean isExhausted() {
        return this.entityData.get(DATA_EXHAUSTED);
    }

    public BlockPos getAssignedBed() {
        return assignedBed;
    }

    public boolean isSleepingInAssignedBed() {
        if (assignedBed == null || !this.isSleeping()) {
            return false;
        }
        Optional<BlockPos> sleepingAt = this.getSleepingPos();
        return sleepingAt.isPresent()
                && sleepingAt.get().equals(assignedBed)
                && this.level().getBlockState(assignedBed).getBlock() instanceof BedBlock;
    }

    public void assignBed(BlockPos pos) {
        this.assignedBed = pos.immutable();
        this.setPersistenceRequired();
    }

    public void setWorkOrder(int order) {
        if (isCorpse() || isExhausted()) {
            return;
        }
        this.entityData.set(DATA_ORDER, order);
        this.workTarget = null;
        this.foodTarget = null;
        this.orderRemaining = switch (order) {
            case ORDER_WOOD -> 3;
            case ORDER_FOOD -> 2;
            case ORDER_MINE -> 3;
            default -> 0;
        };
        this.setOrderedToSit(false);
        this.getNavigation().stop();
        this.setPersistenceRequired();
    }

    public static int orderWood() {
        return ORDER_WOOD;
    }

    public static int orderFood() {
        return ORDER_FOOD;
    }

    public static int orderMine() {
        return ORDER_MINE;
    }

    public void feedTema(int amount) {
        if (isCorpse()) {
            return;
        }
        this.entityData.set(DATA_HUNGER, Math.min(100, getHungerValue() + Math.max(0, amount)));
        tryRecoverFromExhaustion();
    }

    private void setEnergy(int value) {
        this.entityData.set(DATA_ENERGY, Math.max(0, Math.min(100, value)));
        tryRecoverFromExhaustion();
    }

    private void setHunger(int value) {
        this.entityData.set(DATA_HUNGER, Math.max(0, Math.min(100, value)));
        tryRecoverFromExhaustion();
    }

    private void tryRecoverFromExhaustion() {
        if (isExhausted() && getHungerValue() >= 10 && getEnergyValue() >= 10 && !isCorpse()) {
            this.entityData.set(DATA_EXHAUSTED, false);
            this.setNoAi(false);
            if (this.isSleeping() && !isSleepingInAssignedBed()) {
                this.stopSleeping();
            }
            if (this.hasPose(Pose.SLEEPING) && !isSleepingInAssignedBed()) {
                this.setPose(Pose.STANDING);
            }
            this.setOrderedToSit(false);
        }
    }

    private void enterExhaustion() {
        if (isExhausted() || isCorpse()) {
            return;
        }
        this.entityData.set(DATA_EXHAUSTED, true);
        this.entityData.set(DATA_ORDER, ORDER_NONE);
        this.workTarget = null;
        this.setNoAi(true);
        this.setOrderedToSit(false);
        this.getNavigation().stop();
        if (this.isSleeping()) {
            this.stopSleeping();
        }
        this.setPose(Pose.SLEEPING);
        this.setPersistenceRequired();
        if (this.getOwner() instanceof ServerPlayer owner) {
            owner.displayClientMessage(Component.literal("Тема обессилел! Покорми его и дай ему поспать."), false);
        }
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (isCorpse()) {
            return false;
        }
        return super.hurtServer(level, source, damage);
    }

    @Override
    public void die(DamageSource source) {
        this.entityData.set(DATA_CORPSE, true);
        this.entityData.set(DATA_EXHAUSTED, false);
        this.entityData.set(DATA_ORDER, ORDER_NONE);
        this.setHealth(1.0F);
        this.setNoAi(true);
        this.setOrderedToSit(false);
        this.getNavigation().stop();
        this.workTarget = null;
        if (this.isSleeping()) {
            this.stopSleeping();
        }
        this.setPose(Pose.SLEEPING);
        this.setPersistenceRequired();
        applyTemaName();
    }

    public boolean reviveTema() {
        if (!isCorpse()) {
            return false;
        }

        if (this.isSleeping()) {
            this.stopSleeping();
        }
        this.entityData.set(DATA_CORPSE, false);
        this.entityData.set(DATA_EXHAUSTED, false);
        this.setNoAi(false);
        this.setPose(Pose.STANDING);
        this.setHealth(this.getMaxHealth());
        setHunger(50);
        setEnergy(50);
        this.setDeltaMovement(0.0D, 0.0D, 0.0D);
        this.getNavigation().stop();
        this.setOrderedToSit(false);
        this.setPersistenceRequired();
        applyTemaName();
        return true;
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide() && this.level() instanceof ServerLevel serverLevel && !isCorpse()) {
            tickTema(serverLevel);
        }
    }

    private void tickTema(ServerLevel level) {
        ServerPlayer owner = this.getOwner() instanceof ServerPlayer serverPlayer ? serverPlayer : null;

        // If the player sleeps, Tema walks to his assigned bed and sleeps too.
        if (owner != null && owner.isSleeping() && assignedBed != null
                && level.getBlockState(assignedBed).getBlock() instanceof BedBlock) {
            if (!isSleepingInAssignedBed()) {
                if (this.isSleeping()) {
                    this.stopSleeping();
                }
                if (this.hasPose(Pose.SLEEPING)) {
                    this.setPose(Pose.STANDING);
                }
                this.setNoAi(false);
                this.setOrderedToSit(false);

                double bedX = assignedBed.getX() + 0.5D;
                double bedY = assignedBed.getY();
                double bedZ = assignedBed.getZ() + 0.5D;
                if (this.distanceToSqr(bedX, bedY, bedZ) > 2.25D) {
                    if (this.tickCount % 10 == 0) {
                        this.getNavigation().moveTo(bedX, bedY, bedZ, 1.0D);
                    }
                } else {
                    this.getNavigation().stop();
                    this.startSleeping(assignedBed);
                    this.setNoAi(true);
                    ticksAtBed = 0;
                }
            } else {
                this.setNoAi(true);
                ticksAtBed++;
            }
        } else if (isSleepingInAssignedBed()) {
            // A full night ends when the owner wakes after the world reaches morning.
            boolean restedThroughNight = ticksAtBed >= 100 && (level.getDayTime() % 24000L) < 12000L;
            this.stopSleeping();
            this.setNoAi(false);
            ticksAtBed = 0;
            if (restedThroughNight) {
                setEnergy(100);
                setHunger(getHungerValue() - 5);
                if (owner != null) {
                    owner.displayClientMessage(Component.literal("Тема выспался. Энергия восстановлена."), false);
                }
            }
        }

        if (!isSleepingInAssignedBed() && !isCorpse()) {
            // 100 points drain over 36,000 ticks = 1.5 Minecraft days.
            if (this.tickCount % 360 == 0) {
                setHunger(getHungerValue() - 1);
                setEnergy(getEnergyValue() - 1);
            }

            if (getHungerValue() <= 0 || getEnergyValue() <= 0) {
                enterExhaustion();
                if (this.tickCount % 1200 == 0) {
                    this.hurtServer(level, this.damageSources().starve(), 1.0F);
                }
            }
        }

        if (isExhausted()) {
            // He remains down while resting in bed; otherwise he can only move
            // when his owner is asleep and an assigned bed is available.
            if (owner != null && owner.isSleeping() && isSleepingInAssignedBed()) {
                this.setNoAi(true);
                return;
            }
            if (owner != null && owner.isSleeping() && assignedBed != null
                    && level.getBlockState(assignedBed).getBlock() instanceof BedBlock) {
                this.setNoAi(false);
            } else {
                return;
            }
        }

        if (owner != null && getWorkOrder() != ORDER_NONE) {
            tickWorkOrder(level, owner);
        }
    }

    private void tickWorkOrder(ServerLevel level, ServerPlayer owner) {
        if (isSleepingInAssignedBed() || isExhausted()) {
            return;
        }

        int order = getWorkOrder();
        if (orderRemaining <= 0) {
            finishOrder(owner, "Приказ выполнен!");
            return;
        }

        if (order == ORDER_FOOD) {
            if (foodTarget == null || !foodTarget.isAlive()) {
                if (this.tickCount % 20 != 0) {
                    return;
                }
                foodTarget = level.getEntitiesOfClass(Animal.class, this.getBoundingBox().inflate(12.0D),
                                candidate -> candidate.isAlive()
                                        && (candidate instanceof Cow || candidate instanceof Pig
                                        || candidate instanceof Sheep || candidate instanceof Chicken))
                        .stream()
                        .min(Comparator.comparingDouble(this::distanceToSqr))
                        .orElse(null);
            }

            if (foodTarget == null) {
                noResources(owner, "Рядом нет животных, чтобы добыть еду.");
                return;
            }

            if (this.distanceToSqr(foodTarget) > 3.0D) {
                this.getNavigation().moveTo(foodTarget, 1.05D);
                return;
            }
            if (this.tickCount % 10 != 0) {
                return;
            }

            ItemStack meat = meatFor(foodTarget);
            foodTarget.discard();
            foodTarget = null;
            giveToOwner(level, owner, meat);
            orderRemaining--;
            if (orderRemaining <= 0) {
                finishOrder(owner, "Тема добыл еду и принёс её тебе.");
            }
            return;
        }

        if (workTarget == null || !isWantedBlock(level.getBlockState(workTarget), order)) {
            if (this.tickCount % 20 != 0) {
                return;
            }
            workTarget = findWorkBlock(level, order);
        }
        if (workTarget == null) {
            noResources(owner, order == ORDER_WOOD
                    ? "Рядом нет брёвен. Подведи Тему к лесу."
                    : "Рядом нет руды. Подведи Тему к шахте.");
            return;
        }

        double tx = workTarget.getX() + 0.5D;
        double ty = workTarget.getY();
        double tz = workTarget.getZ() + 0.5D;
        if (this.distanceToSqr(tx, ty, tz) > 5.0D) {
            this.getNavigation().moveTo(tx, ty, tz, 1.0D);
            return;
        }
        if (this.tickCount % 10 != 0) {
            return;
        }

        BlockState block = level.getBlockState(workTarget);
        ItemStack reward = rewardForBlock(block, order);
        if (level.destroyBlock(workTarget, false, this)) {
            giveToOwner(level, owner, reward);
            orderRemaining--;
        }
        workTarget = null;

        if (orderRemaining <= 0) {
            finishOrder(owner, order == ORDER_WOOD
                    ? "Тема добыл дерево и принёс его тебе."
                    : "Тема добыл руду и принёс её тебе.");
        }
    }

    private BlockPos findWorkBlock(ServerLevel level, int order) {
        BlockPos origin = this.blockPosition();
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        int horizontalRadius = order == ORDER_MINE ? 12 : 8;
        int minY = order == ORDER_MINE ? -16 : -4;
        int maxY = 4;
        for (int dx = -horizontalRadius; dx <= horizontalRadius; dx++) {
            for (int dy = minY; dy <= maxY; dy++) {
                for (int dz = -horizontalRadius; dz <= horizontalRadius; dz++) {
                    BlockPos pos = origin.offset(dx, dy, dz);
                    if (!level.hasChunkAt(pos) || !isWantedBlock(level.getBlockState(pos), order)) {
                        continue;
                    }
                    double distance = this.distanceToSqr(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
                    if (distance < bestDistance) {
                        bestDistance = distance;
                        best = pos.immutable();
                    }
                }
            }
        }
        return best;
    }

    private static boolean isWantedBlock(BlockState state, int order) {
        if (order == ORDER_WOOD) {
            return state.is(BlockTags.LOGS);
        }
        return state.is(BlockTags.COAL_ORES) || state.is(BlockTags.IRON_ORES)
                || state.is(BlockTags.COPPER_ORES) || state.is(BlockTags.GOLD_ORES)
                || state.is(BlockTags.DIAMOND_ORES);
    }

    private static ItemStack rewardForBlock(BlockState state, int order) {
        if (order == ORDER_WOOD) {
            return new ItemStack(Items.OAK_LOG, 2);
        }
        if (state.is(BlockTags.COAL_ORES)) {
            return new ItemStack(Items.COAL, 2);
        }
        if (state.is(BlockTags.IRON_ORES)) {
            return new ItemStack(Items.RAW_IRON, 1);
        }
        if (state.is(BlockTags.COPPER_ORES)) {
            return new ItemStack(Items.RAW_COPPER, 2);
        }
        if (state.is(BlockTags.GOLD_ORES)) {
            return new ItemStack(Items.RAW_GOLD, 1);
        }
        return new ItemStack(Items.DIAMOND, 1);
    }

    private static ItemStack meatFor(Animal animal) {
        if (animal instanceof Cow) {
            return new ItemStack(Items.BEEF, 2);
        }
        if (animal instanceof Pig) {
            return new ItemStack(Items.PORKCHOP, 2);
        }
        if (animal instanceof Sheep) {
            return new ItemStack(Items.MUTTON, 2);
        }
        return new ItemStack(Items.CHICKEN, 2);
    }

    private static void giveToOwner(ServerLevel level, ServerPlayer owner, ItemStack stack) {
        if (!owner.getInventory().add(stack)) {
            ItemEntity drop = new ItemEntity(level, owner.getX(), owner.getY() + 0.5D, owner.getZ(), stack);
            level.addFreshEntity(drop);
        }
        owner.getInventory().setChanged();
    }

    private void finishOrder(ServerPlayer owner, String message) {
        this.entityData.set(DATA_ORDER, ORDER_NONE);
        this.orderRemaining = 0;
        this.workTarget = null;
        this.foodTarget = null;
        this.getNavigation().stop();
        owner.displayClientMessage(Component.literal(message), false);
    }

    private void noResources(ServerPlayer owner, String message) {
        if (this.tickCount - lastWorkMessageTick < 100) {
            return;
        }
        lastWorkMessageTick = this.tickCount;
        finishOrder(owner, message);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putBoolean(CORPSE_TAG, isCorpse());
        output.putBoolean(EXHAUSTED_TAG, isExhausted());
        output.putInt(HUNGER_TAG, getHungerValue());
        output.putInt(ENERGY_TAG, getEnergyValue());
        output.putInt(ORDER_TAG, getWorkOrder());
        output.putInt(ORDER_REMAINING_TAG, orderRemaining);
        if (assignedBed != null) {
            output.store(BED_TAG, BlockPos.CODEC, assignedBed);
        }
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        applyTemaName();

        this.entityData.set(DATA_HUNGER, input.getIntOr(HUNGER_TAG, 100));
        this.entityData.set(DATA_ENERGY, input.getIntOr(ENERGY_TAG, 100));
        this.entityData.set(DATA_ORDER, input.getIntOr(ORDER_TAG, ORDER_NONE));
        this.orderRemaining = input.getIntOr(ORDER_REMAINING_TAG, 0);
        this.assignedBed = input.read(BED_TAG, BlockPos.CODEC).orElse(null);
        this.entityData.set(DATA_CORPSE, input.getBooleanOr(CORPSE_TAG, false));
        this.entityData.set(DATA_EXHAUSTED, input.getBooleanOr(EXHAUSTED_TAG, false));

        if (isCorpse()) {
            this.setHealth(1.0F);
            this.setNoAi(true);
            this.setPose(Pose.SLEEPING);
        } else if (isExhausted()) {
            this.setNoAi(true);
            this.setPose(Pose.SLEEPING);
        }
    }
}
