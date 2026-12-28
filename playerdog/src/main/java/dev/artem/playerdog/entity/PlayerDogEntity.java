package dev.artem.playerdog.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.level.Level;

/**
 * A tameable wolf with vanilla wolf AI and persistence, rendered as a player avatar.
 */
public final class PlayerDogEntity extends Wolf {
    public PlayerDogEntity(EntityType<? extends PlayerDogEntity> type, Level level) {
        super(type, level);
    }

    /**
     * Wolf.createAttributes already defines max health, movement speed,
     * attack damage and follow range through its animal base builder.
     * Adding those attributes a second time can abort mod initialization.
     */
    public static AttributeSupplier.Builder createAttributes() {
        return Wolf.createAttributes();
    }
}
