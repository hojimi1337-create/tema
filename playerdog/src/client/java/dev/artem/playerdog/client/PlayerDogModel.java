package dev.artem.playerdog.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;

/**
 * Player-shaped model with the regular humanoid render state.
 *
 * Do not use AvatarRenderState here: Minecraft reserves that state for real
 * players and dispatches it to the default Steve/Alex renderer.
 */
public final class PlayerDogModel extends HumanoidModel<HumanoidRenderState> {
    private final ModelPart jacket;
    private final ModelPart leftSleeve;
    private final ModelPart rightSleeve;
    private final ModelPart leftPants;
    private final ModelPart rightPants;

    public PlayerDogModel(ModelPart root) {
        super(root);

        // PlayerModel.createMesh nests overlays under their matching body parts.
        this.jacket = body.getChild("jacket");
        this.leftSleeve = leftArm.getChild("left_sleeve");
        this.rightSleeve = rightArm.getChild("right_sleeve");
        this.leftPants = leftLeg.getChild("left_pants");
        this.rightPants = rightLeg.getChild("right_pants");
    }

    @Override
    public void setupAnim(HumanoidRenderState state) {
        super.setupAnim(state);

        // Keep the skin's outer layers aligned with the animated base parts.
        jacket.loadPose(body.storePose());
        leftSleeve.loadPose(leftArm.storePose());
        rightSleeve.loadPose(rightArm.storePose());
        leftPants.loadPose(leftLeg.storePose());
        rightPants.loadPose(rightLeg.storePose());
    }
}
