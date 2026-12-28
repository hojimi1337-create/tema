package dev.artem.playerdog.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;

/**
 * Uses Minecraft's player geometry and the normal humanoid render state.
 * This state is intentionally not AvatarRenderState, so the dispatcher keeps
 * using this entity's renderer instead of the real-player Steve/Alex renderer.
 */
public final class PlayerDogModel extends HumanoidModel<HumanoidRenderState> {
    public PlayerDogModel(ModelPart root) {
        super(root);
    }
}
