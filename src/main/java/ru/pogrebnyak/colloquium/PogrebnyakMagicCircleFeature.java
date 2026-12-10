package ru.pogrebnyak.colloquium;

import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;

/** Draws the boss's rune halo as a separate translucent, glowing model layer. */
public class PogrebnyakMagicCircleFeature extends FeatureRenderer<PogrebnyakEntity, PogrebnyakModel> {
    private static final Identifier TEXTURE = Identifier.of("pogrebnyak", "textures/entity/magic_circle.png");
    private final ModelPart circle;

    public PogrebnyakMagicCircleFeature(FeatureRendererContext<PogrebnyakEntity, PogrebnyakModel> context,
                                        ModelPart circle) {
        super(context);
        this.circle = circle;
    }

    @Override
    public void render(MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light,
                       PogrebnyakEntity entity, float limbAngle, float limbDistance, float tickDelta,
                       float animationProgress, float headYaw, float headPitch) {
        // The circle is reserved for the invulnerable exam-boss instance.
if (!entity.isBossFight()) return;

        matrices.push();
        // Anchor it to the head transform; this avoids treating the model pivot as the entity's feet.
        getContextModel().applyHeadTransform(matrices);
        matrices.translate(0.0, -0.25, 0.32);
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees((entity.age + tickDelta) * 0.32f));
        matrices.scale(0.75f, 0.75f, 0.75f);

        VertexConsumer vertices = vertexConsumers.getBuffer(RenderLayer.getEntityTranslucent(TEXTURE));
        // Full-bright lighting makes the violet lines glow even in a dark room.
        circle.render(matrices, vertices, LightmapTextureManager.MAX_LIGHT_COORDINATE,
                OverlayTexture.DEFAULT_UV, 0xFFFFFFFF);
        matrices.pop();
    }
}
