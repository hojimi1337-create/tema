package dev.artem.playerdog.client;

import dev.artem.playerdog.PlayerDogMod;
import dev.artem.playerdog.entity.PlayerDogEntity;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.Identifier;

/** Renders the companion as a player avatar using the bundled custom skin. */
public final class PlayerDogRenderer extends MobRenderer<PlayerDogEntity, HumanoidRenderState, PlayerDogModel> {
    private static final Identifier TEXTURE = PlayerDogMod.id("textures/entity/playerdog.png");

    public PlayerDogRenderer(EntityRendererProvider.Context context) {
        super(context, new PlayerDogModel(context.bakeLayer(ModelLayers.PLAYER)), 0.35F);
    }

    @Override
    public HumanoidRenderState createRenderState() {
        return new HumanoidRenderState();
    }

    @Override
    public void extractRenderState(PlayerDogEntity entity, HumanoidRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
    }

    @Override
    public Identifier getTextureLocation(HumanoidRenderState state) {
        return TEXTURE;
    }

    @Override
    protected boolean shouldShowName(PlayerDogEntity entity, double distanceToCameraSq) {
        return false;
    }
}
