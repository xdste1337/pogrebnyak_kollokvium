package ru.pogrebnyak.colloquium;

import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;

/** Adds visibly emissive violet lenses only while Pogrebnyak is the exam boss. */
public class PogrebnyakBossEyesFeature extends FeatureRenderer<PogrebnyakEntity, PogrebnyakModel> {
    private static final Identifier TEXTURE = Identifier.of("pogrebnyak", "textures/entity/pogrebnyak_boss_eyes.png");

    public PogrebnyakBossEyesFeature(FeatureRendererContext<PogrebnyakEntity, PogrebnyakModel> context) {
        super(context);
    }

    @Override
    public void render(MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light,
                       PogrebnyakEntity entity, float limbAngle, float limbDistance, float tickDelta,
                       float animationProgress, float headYaw, float headPitch) {
        if (!entity.isInvulnerable()) return;

        VertexConsumer vertices = vertexConsumers.getBuffer(RenderLayer.getEntityTranslucent(TEXTURE));
        // The separate texture is full-bright, so the boss's purple eyes stay obvious at night.
        getContextModel().renderGlowingEyes(matrices, vertices, LightmapTextureManager.MAX_LIGHT_COORDINATE,
                OverlayTexture.DEFAULT_UV);
    }
}
