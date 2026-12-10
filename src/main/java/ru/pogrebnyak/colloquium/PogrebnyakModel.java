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
import net.minecraft.util.math.RotationAxis;

public class PogrebnyakModel extends EntityModel<PogrebnyakEntity> {
    public static final net.minecraft.client.render.entity.model.EntityModelLayer LAYER =
            new net.minecraft.client.render.entity.model.EntityModelLayer(Identifier.of("pogrebnyak", "teacher"), "main");
    public static final net.minecraft.client.render.entity.model.EntityModelLayer MAGIC_CIRCLE_LAYER =
            new net.minecraft.client.render.entity.model.EntityModelLayer(Identifier.of("pogrebnyak", "magic_circle"), "main");

    private final ModelPart head;
    private final ModelPart hat;
    private final ModelPart body;
    private final ModelPart tie;
    private final ModelPart glowingEyes;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;

    public PogrebnyakModel(ModelPart root) {
        head = root.getChild("head");
        hat = head.getChild("hat");
        glowingEyes = head.getChild("glowing_eyes");
        glowingEyes.visible = false;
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
        // Textured hair is given a raised crown, fringe and side locks outside the skin cube.
        head.addChild("hair_details", ModelPartBuilder.create()
                .uv(32, 0).cuboid(-4.2f, -8.55f, -4.1f, 8.4f, 1.45f, 8.2f, new Dilation(0.1f))
                .uv(40, 0).cuboid(-3.2f, -7.5f, -4.42f, 2.1f, 1.35f, 0.62f)
                .uv(40, 0).cuboid(-1.05f, -7.72f, -4.48f, 2.05f, 1.55f, 0.68f)
                .uv(40, 0).cuboid(1.05f, -7.38f, -4.4f, 1.85f, 1.2f, 0.6f)
                .uv(32, 0).cuboid(-4.25f, -6.65f, -3.8f, 0.7f, 2.7f, 4.2f)
                .uv(32, 0).cuboid(3.55f, -6.65f, -3.8f, 0.7f, 2.7f, 4.2f), ModelTransform.NONE);
        // Low-relief cheekbones and a separate frame make the face read at Minecraft scale.
        head.addChild("cheekbones", ModelPartBuilder.create()
                .uv(8, 8).cuboid(-3.15f, -3.0f, -4.1f, 1.65f, 1.2f, 0.22f)
                .uv(8, 8).cuboid(1.5f, -3.0f, -4.1f, 1.65f, 1.2f, 0.22f), ModelTransform.NONE);
        head.addChild("glasses_frame", ModelPartBuilder.create()
                .uv(32, 0).cuboid(-3.3f, -5.15f, -4.38f, 3.1f, 0.26f, 0.22f)
                .uv(32, 0).cuboid(-3.3f, -3.0f, -4.38f, 3.1f, 0.26f, 0.22f)
                .uv(32, 0).cuboid(-3.3f, -5.15f, -4.38f, 0.25f, 2.4f, 0.22f)
                .uv(32, 0).cuboid(-0.45f, -5.15f, -4.38f, 0.25f, 2.4f, 0.22f)
                .uv(32, 0).cuboid(0.2f, -5.15f, -4.38f, 3.1f, 0.26f, 0.22f)
                .uv(32, 0).cuboid(0.2f, -3.0f, -4.38f, 3.1f, 0.26f, 0.22f)
                .uv(32, 0).cuboid(0.2f, -5.15f, -4.38f, 0.25f, 2.4f, 0.22f)
                .uv(32, 0).cuboid(3.05f, -5.15f, -4.38f, 0.25f, 2.4f, 0.22f)
                .uv(32, 0).cuboid(-0.2f, -4.25f, -4.38f, 0.4f, 0.24f, 0.22f)
                // Arms of the glasses disappear around the sides of the head.
                .uv(32, 0).cuboid(-4.15f, -4.65f, -3.9f, 0.35f, 0.25f, 2.5f)
                .uv(32, 0).cuboid(3.8f, -4.65f, -3.9f, 0.35f, 0.25f, 2.5f), ModelTransform.NONE);
        // Kept hidden during the base model render; a full-bright feature draws it in boss phase.
        head.addChild("glowing_eyes", ModelPartBuilder.create()
                .uv(0, 0).cuboid(-3.0f, -5.0f, -4.3f, 2.75f, 1.9f, 0.08f)
                .uv(4, 0).cuboid(0.25f, -5.0f, -4.3f, 2.75f, 1.9f, 0.08f), ModelTransform.NONE);

        ModelPartData body = root.addChild("body", ModelPartBuilder.create()
                .uv(16, 16).cuboid(-4, 0, -2, 8, 12, 4), ModelTransform.NONE);
        // Hood sits behind the shirt; drawstrings and pockets give the outfit extra depth.
        body.addChild("hood", ModelPartBuilder.create()
                .uv(40, 32).cuboid(-3.6f, -2.2f, 1.4f, 7.2f, 4.4f, 1.3f, new Dilation(0.12f)), ModelTransform.NONE);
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
        body.addChild("hood_drawstrings", ModelPartBuilder.create()
                .uv(40, 16).cuboid(-1.45f, 1.0f, -2.35f, 0.18f, 3.4f, 0.15f)
                .uv(40, 16).cuboid(1.27f, 1.0f, -2.35f, 0.18f, 3.4f, 0.15f), ModelTransform.NONE);
        // The red tie exists only in the boss texture, so it is hidden for ordinary questions.
        body.addChild("tie", ModelPartBuilder.create()
                .uv(23, 21).cuboid(-1, 1, -2.3f, 2, 10, 0.5f)
                .uv(23, 21).cuboid(-0.65f, 0.35f, -2.45f, 1.3f, 1.0f, 0.55f), ModelTransform.NONE);

        ModelPartData rightArm = root.addChild("right_arm", ModelPartBuilder.create()
                .uv(40, 16).cuboid(-2, -2, -2, 4, 12, 4)
                .uv(40, 32).cuboid(-2, -2, -2, 4, 12, 4, new Dilation(0.25f)), ModelTransform.pivot(-5, 2, 0));
        rightArm.addChild("sleeve_cuff", ModelPartBuilder.create()
                .uv(40, 32).cuboid(-2.05f, 8.5f, -2.05f, 4.1f, 1.0f, 4.1f, new Dilation(0.04f)), ModelTransform.NONE);
        ModelPartData leftArm = root.addChild("left_arm", ModelPartBuilder.create()
                .uv(32, 48).cuboid(-2, -2, -2, 4, 12, 4)
                .uv(48, 48).cuboid(-2, -2, -2, 4, 12, 4, new Dilation(0.25f)), ModelTransform.pivot(5, 2, 0));
        leftArm.addChild("sleeve_cuff", ModelPartBuilder.create()
                .uv(48, 48).cuboid(-2.05f, 8.5f, -2.05f, 4.1f, 1.0f, 4.1f, new Dilation(0.04f)), ModelTransform.NONE);
        ModelPartData rightLeg = root.addChild("right_leg", ModelPartBuilder.create()
                .uv(0, 16).cuboid(-2, 0, -2, 4, 12, 4)
                .uv(0, 32).cuboid(-2, 0, -2, 4, 12, 4, new Dilation(0.25f)), ModelTransform.pivot(-2, 12, 0));
        rightLeg.addChild("right_pocket", ModelPartBuilder.create()
                .uv(0, 32).cuboid(-1.45f, 2.0f, -2.2f, 1.1f, 2.0f, 0.22f), ModelTransform.NONE);
        rightLeg.addChild("right_knee_seam", ModelPartBuilder.create()
                .uv(0, 32).cuboid(-1.8f, 6.3f, -2.18f, 3.6f, 0.2f, 0.15f), ModelTransform.NONE);
        ModelPartData leftLeg = root.addChild("left_leg", ModelPartBuilder.create()
                .uv(16, 48).cuboid(-2, 0, -2, 4, 12, 4)
                .uv(0, 48).cuboid(-2, 0, -2, 4, 12, 4, new Dilation(0.25f)), ModelTransform.pivot(2, 12, 0));
        leftLeg.addChild("left_pocket", ModelPartBuilder.create()
                .uv(16, 48).cuboid(0.35f, 2.0f, -2.2f, 1.1f, 2.0f, 0.22f), ModelTransform.NONE);
        leftLeg.addChild("left_knee_seam", ModelPartBuilder.create()
                .uv(0, 48).cuboid(-1.8f, 6.3f, -2.18f, 3.6f, 0.2f, 0.15f), ModelTransform.NONE);
        return TexturedModelData.of(data, 64, 64);
    }

    /** Separate flat model part so the boss can use a translucent, full-bright rune texture. */
    public static TexturedModelData getMagicCircleModelData() {
        ModelData data = new ModelData();
        data.getRoot().addChild("circle", ModelPartBuilder.create()
                .uv(0, 0).cuboid(-16, -16, 0, 32, 32, 0.05f), ModelTransform.NONE);
        return TexturedModelData.of(data, 32, 32);
    }

    public void renderGlowingEyes(MatrixStack matrices, VertexConsumer vertices, int light, int overlay) {
        matrices.push();
        // Mirror the head's transform so the detached full-bright pass follows head turns.
        matrices.translate(head.pivotX / 16.0f, head.pivotY / 16.0f, head.pivotZ / 16.0f);
        if (head.roll != 0.0f) matrices.multiply(RotationAxis.POSITIVE_Z.rotation(head.roll));
        if (head.yaw != 0.0f) matrices.multiply(RotationAxis.POSITIVE_Y.rotation(head.yaw));
        if (head.pitch != 0.0f) matrices.multiply(RotationAxis.POSITIVE_X.rotation(head.pitch));
        glowingEyes.visible = true;
        glowingEyes.render(matrices, vertices, light, overlay, 0xFFFFFFFF);
        glowingEyes.visible = false;
        matrices.pop();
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
