package ru.pogrebnyak.colloquium;

import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;

/** Draws raised hair, glasses, cheekbones and garment details from a separate clean UV atlas. */
public class PogrebnyakAppearanceFeature extends FeatureRenderer<PogrebnyakEntity, PogrebnyakModel> {
    private static final Identifier TEACHER_TEXTURE = Identifier.of("pogrebnyak", "textures/entity/pogrebnyak_appearance.png");
    private static final Identifier BOSS_TEXTURE = Identifier.of("pogrebnyak", "textures/entity/pogrebnyak_boss_appearance.png");

    public PogrebnyakAppearanceFeature(FeatureRendererContext<PogrebnyakEntity, PogrebnyakModel> context) {
        super(context);
    }

    @Override
    public void render(MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light,
                       PogrebnyakEntity entity, float limbAngle, float limbDistance, float tickDelta,
                       float animationProgress, float headYaw, float headPitch) {
        boolean boss = entity.isBossFight();
        VertexConsumer vertices = vertexConsumers.getBuffer(RenderLayer.getEntityCutout(boss ? BOSS_TEXTURE : TEACHER_TEXTURE));
        getContextModel().renderAppearance(matrices, vertices, light, 0, boss);
    }
}
