package ru.pogrebnyak.colloquium;

import net.minecraft.client.model.Dilation;
import net.minecraft.client.model.ModelData;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.model.ModelPartBuilder;
import net.minecraft.client.model.ModelPartData;
import net.minecraft.client.model.ModelTransform;
import net.minecraft.client.model.TexturedModelData;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;

public class PogrebnyakModel extends EntityModel<PogrebnyakEntity> {
    public static final net.minecraft.client.render.entity.model.EntityModelLayer LAYER =
            new net.minecraft.client.render.entity.model.EntityModelLayer(Identifier.of("pogrebnyak", "teacher"), "main");
    public static final net.minecraft.client.render.entity.model.EntityModelLayer MAGIC_CIRCLE_LAYER =
            new net.minecraft.client.render.entity.model.EntityModelLayer(Identifier.of("pogrebnyak", "magic_circle"), "main");

    private final ModelPart head;
    private final ModelPart hat;
    private final ModelPart body;
    private final ModelPart tie;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;

    public PogrebnyakModel(ModelPart root) {
        head = root.getChild("head");
        hat = head.getChild("hat");
        body = root.getChild("body");
        tie = body.getChild("tie");
        rightArm = root.getChild("right_arm");
        leftArm = root.getChild("left_arm");
        rightLeg = root.getChild("right_leg");
        leftLeg = root.getChild("left_leg");
    }

    public static TexturedModelData getTexturedModelData() {
        // These cubes use the same 64x64 skin atlas as the editable Blockbench project.
        ModelData data = new ModelData();
        ModelPartData root = data.getRoot();
        ModelPartData head = root.addChild("head", ModelPartBuilder.create()
                .uv(0, 0).cuboid(-4, -8, -4, 8, 8, 8), ModelTransform.NONE);
        head.addChild("hat", ModelPartBuilder.create()
                .uv(32, 0).cuboid(-4, -8, -4, 8, 8, 8, new Dilation(0.25f)), ModelTransform.NONE);

        ModelPartData body = root.addChild("body", ModelPartBuilder.create()
                .uv(16, 16).cuboid(-4, 0, -2, 8, 12, 4), ModelTransform.NONE);
        // A slightly raised jacket shell gives the boss costume a clearer silhouette.
        // It is inserted before the tie so the tie remains visible above the coat.
        body.addChild("jacket", ModelPartBuilder.create()
                .uv(16, 32).cuboid(-4, 0, -2, 8, 12, 4, new Dilation(0.12f)), ModelTransform.NONE);
        // Raised collar and lapels add depth to the suit instead of relying only on pixels.
        body.addChild("collar", ModelPartBuilder.create()
                .uv(16, 16).cuboid(-1.5f, 0.15f, -2.42f, 3, 1.5f, 0.3f), ModelTransform.NONE);
        body.addChild("left_lapel", ModelPartBuilder.create()
                .uv(16, 32).cuboid(-3.2f, 1.1f, -2.37f, 1.8f, 4.7f, 0.2f), ModelTransform.NONE);
        body.addChild("right_lapel", ModelPartBuilder.create()
                .uv(20, 32).cuboid(1.4f, 1.1f, -2.37f, 1.8f, 4.7f, 0.2f), ModelTransform.NONE);
        // The red tie exists only in the boss texture, so it is hidden for ordinary questions.
        body.addChild("tie", ModelPartBuilder.create()
                .uv(23, 21).cuboid(-1, 1, -2.3f, 2, 10, 0.5f), ModelTransform.NONE);

        root.addChild("right_arm", ModelPartBuilder.create()
                .uv(40, 16).cuboid(-2, -2, -2, 4, 12, 4)
                .uv(40, 32).cuboid(-2, -2, -2, 4, 12, 4, new Dilation(0.25f)), ModelTransform.pivot(-5, 2, 0));
        root.addChild("left_arm", ModelPartBuilder.create()
                .uv(32, 48).cuboid(-2, -2, -2, 4, 12, 4)
                .uv(48, 48).cuboid(-2, -2, -2, 4, 12, 4, new Dilation(0.25f)), ModelTransform.pivot(5, 2, 0));
        root.addChild("right_leg", ModelPartBuilder.create()
                .uv(0, 16).cuboid(-2, 0, -2, 4, 12, 4)
                .uv(0, 32).cuboid(-2, 0, -2, 4, 12, 4, new Dilation(0.25f)), ModelTransform.pivot(-2, 12, 0));
        root.addChild("left_leg", ModelPartBuilder.create()
                .uv(16, 48).cuboid(-2, 0, -2, 4, 12, 4)
                .uv(0, 48).cuboid(-2, 0, -2, 4, 12, 4, new Dilation(0.25f)), ModelTransform.pivot(2, 12, 0));
        return TexturedModelData.of(data, 64, 64);
    }

    /** Separate flat model part so the boss can use a translucent, full-bright rune texture. */
    public static TexturedModelData getMagicCircleModelData() {
        ModelData data = new ModelData();
        data.getRoot().addChild("circle", ModelPartBuilder.create()
                .uv(0, 0).cuboid(-16, -16, 0, 32, 32, 0.05f), ModelTransform.NONE);
        return TexturedModelData.of(data, 32, 32);
    }

    @Override
    public void setAngles(PogrebnyakEntity entity, float limbAngle, float limbDistance, float animationProgress,
                          float headYaw, float headPitch) {
        head.yaw = headYaw * MathHelper.RADIANS_PER_DEGREE;
        head.pitch = headPitch * MathHelper.RADIANS_PER_DEGREE;
        tie.visible = entity.isInvulnerable();
        rightArm.pitch = MathHelper.cos(limbAngle * 0.6662f + MathHelper.PI) * 2.0f * limbDistance * 0.5f;
        leftArm.pitch = MathHelper.cos(limbAngle * 0.6662f) * 2.0f * limbDistance * 0.5f;
        rightLeg.pitch = MathHelper.cos(limbAngle * 0.6662f) * 1.4f * limbDistance;
        leftLeg.pitch = MathHelper.cos(limbAngle * 0.6662f + MathHelper.PI) * 1.4f * limbDistance;
    }

    @Override
    public void render(MatrixStack matrices, VertexConsumer vertices, int light, int overlay, int color) {
        head.render(matrices, vertices, light, overlay, color);
        body.render(matrices, vertices, light, overlay, color);
        rightArm.render(matrices, vertices, light, overlay, color);
        leftArm.render(matrices, vertices, light, overlay, color);
        rightLeg.render(matrices, vertices, light, overlay, color);
        leftLeg.render(matrices, vertices, light, overlay, color);
    }
}
