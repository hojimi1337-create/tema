package dev.artem.playerdog.entity;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Tema is a tameable wolf with vanilla follow AI and a player-skin renderer.
 * On lethal damage he becomes a persistent, lying-down body until revived.
 */
public final class PlayerDogEntity extends Wolf {
    private static final String CORPSE_TAG = "TemaCorpse";

    public PlayerDogEntity(EntityType<? extends PlayerDogEntity> type, Level level) {
        super(type, level);
        applyTemaName();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Wolf.createAttributes();
    }

    private void applyTemaName() {
        this.setCustomName(Component.literal("Тема"));
        this.setCustomNameVisible(false);
    }

    /**
     * Sleeping pose is used as the synced visual state for the body.
     * Minecraft's living-entity renderer lays sleeping entities on their side.
     */
    public boolean isCorpse() {
        return this.hasPose(Pose.SLEEPING);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        // A body cannot be killed again, burned away, or knocked out of place.
        if (isCorpse()) {
            return false;
        }
        return super.hurtServer(level, source, damage);
    }

    @Override
    public void die(DamageSource source) {
        // Do not call super.die(): that marks the entity as dead, drops loot,
        // starts the removal timer and eventually deletes the entity.
        this.setHealth(1.0F);
        this.setNoAi(true);
        this.setOrderedToSit(false);
        this.stopInPlace();
        this.setPose(Pose.SLEEPING);
        this.refreshDimensions();
        this.setPersistenceRequired();
        applyTemaName();
    }

    public boolean reviveTema() {
        if (!isCorpse()) {
            return false;
        }

        this.setPose(Pose.STANDING);
        this.refreshDimensions();
        this.setNoAi(false);
        this.setHealth(this.getMaxHealth());
        this.setDeltaMovement(0.0D, 0.0D, 0.0D);
        this.getNavigation().stop();
        this.setOrderedToSit(false);
        this.setPersistenceRequired();
        applyTemaName();
        return true;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putBoolean(CORPSE_TAG, isCorpse());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        applyTemaName();

        if (input.getBooleanOr(CORPSE_TAG, false)) {
            this.setHealth(1.0F);
            this.setNoAi(true);
            this.setOrderedToSit(false);
            this.setPose(Pose.SLEEPING);
            this.refreshDimensions();
            this.stopInPlace();
        }
    }
}
