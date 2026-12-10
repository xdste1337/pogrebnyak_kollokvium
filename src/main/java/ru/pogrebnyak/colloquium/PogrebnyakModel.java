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
    private final ModelPart headDetails;
    private final ModelPart eyeGlow;
    private final ModelPart glowingEyes;
    private final ModelPart body;
    private final ModelPart bodyDetails;
    private final ModelPart tieKnot;
    private final ModelPart rightArm;
    private final ModelPart rightArmDetails;
    private final ModelPart leftArm;
    private final ModelPart leftArmDetails;
    private final ModelPart rightLeg;
    private final ModelPart rightLegDetails;
    private final ModelPart leftLeg;
    private final ModelPart leftLegDetails;
    private final ModelPart tie;

    public PogrebnyakModel(ModelPart root) {
        head = root.getChild("head");
        hat = head.getChild("hat");
        headDetails = head.getChild("appearance_head");
        eyeGlow = head.getChild("eye_glow");
        glowingEyes = head.getChild("glowing_eyes");
        body = root.getChild("body");
        bodyDetails = body.getChild("appearance_body");
        tieKnot = bodyDetails.getChild("tie_knot");
        tie = body.getChild("tie");
        rightArm = root.getChild("right_arm");
        rightArmDetails = rightArm.getChild("appearance_arm");
        leftArm = root.getChild("left_arm");
        leftArmDetails = leftArm.getChild("appearance_arm");
        rightLeg = root.getChild("right_leg");
        rightLegDetails = rightLeg.getChild("appearance_leg");
        leftLeg = root.getChild("left_leg");
        leftLegDetails = leftLeg.getChild("appearance_leg");
        // Extra geometry uses its own palette, so it cannot distort the normal skin UV layout.
        headDetails.visible = false;
        eyeGlow.visible = false;
        bodyDetails.visible = false;
        rightArmDetails.visible = false;
        leftArmDetails.visible = false;
        rightLegDetails.visible = false;
        leftLegDetails.visible = false;
        glowingEyes.visible = false;
    }

    public static TexturedModelData getTexturedModelData() {
        // Keep the 64x64 player-skin UVs standard; all sculpted details are rendered separately.
        ModelData data = new ModelData();
        ModelPartData root = data.getRoot();
        ModelPartData head = root.addChild("head", ModelPartBuilder.create()
                .uv(0, 0).cuboid(-4, -8, -4, 8, 8, 8), ModelTransform.NONE);
        head.addChild("hat", ModelPartBuilder.create()
                .uv(32, 0).cuboid(-4, -8, -4, 8, 8, 8, new Dilation(0.25f)), ModelTransform.NONE);
        head.addChild("appearance_head", createHeadDetails(), ModelTransform.NONE);
        head.addChild("eye_glow", ModelPartBuilder.create()
                .uv(0, 8).cuboid(-3.5f, -5.5f, -4.42f, 3.5f, 3.0f, 0.04f)
                .uv(8, 8).cuboid(0.0f, -5.5f, -4.42f, 3.5f, 3.0f, 0.04f), ModelTransform.NONE);
        head.addChild("glowing_eyes", ModelPartBuilder.create()
                .uv(0, 0).cuboid(-3.0f, -5.0f, -4.46f, 3.0f, 2.0f, 0.08f)
                .uv(4, 0).cuboid(0.0f, -5.0f, -4.46f, 3.0f, 2.0f, 0.08f), ModelTransform.NONE);

        ModelPartData body = root.addChild("body", ModelPartBuilder.create()
                .uv(16, 16).cuboid(-4, 0, -2, 8, 12, 4), ModelTransform.NONE);
        ModelPartData bodyDetails = body.addChild("appearance_body", createBodyDetails(), ModelTransform.NONE);
        bodyDetails.addChild("tie_knot", ModelPartBuilder.create()
                .uv(40, 40).cuboid(-0.65f, 0.35f, -2.45f, 1.3f, 1.0f, 0.55f), ModelTransform.NONE);
        // The red tie is part of the original atlas and is only shown during the exam fight.
        body.addChild("tie", ModelPartBuilder.create()
                .uv(23, 21).cuboid(-1, 1, -2.3f, 2, 10, 0.5f), ModelTransform.NONE);

        ModelPartData rightArm = root.addChild("right_arm", ModelPartBuilder.create()
                .uv(40, 16).cuboid(-2, -2, -2, 4, 12, 4)
                .uv(40, 32).cuboid(-2, -2, -2, 4, 12, 4, new Dilation(0.25f)), ModelTransform.pivot(-5, 2, 0));
        rightArm.addChild("appearance_arm", createSleeveDetails(), ModelTransform.NONE);
        ModelPartData leftArm = root.addChild("left_arm", ModelPartBuilder.create()
                .uv(32, 48).cuboid(-2, -2, -2, 4, 12, 4)
                .uv(48, 48).cuboid(-2, -2, -2, 4, 12, 4, new Dilation(0.25f)), ModelTransform.pivot(5, 2, 0));
        leftArm.addChild("appearance_arm", createSleeveDetails(), ModelTransform.NONE);
        ModelPartData rightLeg = root.addChild("right_leg", ModelPartBuilder.create()
                .uv(0, 16).cuboid(-2, 0, -2, 4, 12, 4)
                .uv(0, 32).cuboid(-2, 0, -2, 4, 12, 4, new Dilation(0.25f)), ModelTransform.pivot(-2, 12, 0));
        rightLeg.addChild("appearance_leg", createTrouserDetails(false), ModelTransform.NONE);
        ModelPartData leftLeg = root.addChild("left_leg", ModelPartBuilder.create()
                .uv(16, 48).cuboid(-2, 0, -2, 4, 12, 4)
                .uv(0, 48).cuboid(-2, 0, -2, 4, 12, 4, new Dilation(0.25f)), ModelTransform.pivot(2, 12, 0));
        leftLeg.addChild("appearance_leg", createTrouserDetails(true), ModelTransform.NONE);
        return TexturedModelData.of(data, 64, 64);
    }

    private static ModelPartBuilder createHeadDetails() {
        ModelPartBuilder details = ModelPartBuilder.create()
                // Raised crown and three swept locks extend beyond the default player head.
                .uv(0, 0).cuboid(-4.2f, -8.55f, -4.1f, 8.4f, 1.45f, 8.2f, new Dilation(0.1f))
                .uv(0, 0).cuboid(-3.2f, -7.5f, -4.42f, 2.1f, 1.35f, 0.62f)
                .uv(0, 0).cuboid(-1.05f, -7.72f, -4.48f, 2.05f, 1.55f, 0.68f)
                .uv(0, 0).cuboid(1.05f, -7.38f, -4.4f, 1.85f, 1.2f, 0.6f)
                .uv(0, 0).cuboid(-4.25f, -6.65f, -3.8f, 0.7f, 2.7f, 4.2f)
                .uv(0, 0).cuboid(3.55f, -6.65f, -3.8f, 0.7f, 2.7f, 4.2f)
                // Low-relief cheekbones use a dedicated skin-tone patch.
                .uv(32, 0).cuboid(-3.15f, -3.0f, -4.1f, 1.65f, 1.2f, 0.22f)
                .uv(32, 0).cuboid(1.5f, -3.0f, -4.1f, 1.65f, 1.2f, 0.22f);
        addGlassesFrame(details);
        return details;
    }

    private static void addGlassesFrame(ModelPartBuilder details) {
        // Dark rims, bridge and side arms sit around the glowing lens surfaces.
        for (float left : new float[]{-3.3f, 0.2f}) {
            details.uv(16, 0).cuboid(left, -5.15f, -4.38f, 3.1f, 0.26f, 0.22f)
                    .uv(16, 0).cuboid(left, -3.0f, -4.38f, 3.1f, 0.26f, 0.22f)
                    .uv(16, 0).cuboid(left, -5.15f, -4.38f, 0.25f, 2.4f, 0.22f)
                    .uv(16, 0).cuboid(left + 2.85f, -5.15f, -4.38f, 0.25f, 2.4f, 0.22f);
        }
        details.uv(16, 0).cuboid(-0.2f, -4.25f, -4.38f, 0.4f, 0.24f, 0.22f)
                .uv(16, 0).cuboid(-4.15f, -4.65f, -3.9f, 0.35f, 0.25f, 2.5f)
                .uv(16, 0).cuboid(3.8f, -4.65f, -3.9f, 0.35f, 0.25f, 2.5f);
    }

    private static ModelPartBuilder createBodyDetails() {
        return ModelPartBuilder.create()
                // A hood at the back and raised front panels make the coat read as a hoodie over a shirt.
                .uv(0, 16).cuboid(-3.72f, -2.32f, 1.35f, 7.44f, 4.64f, 1.47f, new Dilation(0.12f))
                // Shirt collar, light drawstrings, lapels and the tie knot use their own clean palette.
                .uv(16, 16).cuboid(-1.5f, 0.15f, -2.42f, 3.0f, 1.5f, 0.3f)
                .uv(24, 16).cuboid(-1.45f, 1.0f, -2.38f, 0.18f, 3.4f, 0.15f)
                .uv(24, 16).cuboid(1.27f, 1.0f, -2.38f, 0.18f, 3.4f, 0.15f)
                .uv(32, 16).cuboid(-3.2f, 1.1f, -2.4f, 1.8f, 4.7f, 0.2f)
                .uv(32, 16).cuboid(1.4f, 1.1f, -2.4f, 1.8f, 4.7f, 0.2f);
    }

    private static ModelPartBuilder createSleeveDetails() {
        return ModelPartBuilder.create()
                .uv(0, 16).cuboid(-2.05f, 8.5f, -2.05f, 4.1f, 1.0f, 4.1f, new Dilation(0.04f));
    }

    private static ModelPartBuilder createTrouserDetails(boolean left) {
        float pocketX = left ? 0.35f : -1.45f;
        return ModelPartBuilder.create()
                .uv(16, 32).cuboid(pocketX, 2.0f, -2.2f, 1.1f, 2.0f, 0.22f)
                .uv(24, 32).cuboid(-1.8f, 6.3f, -2.18f, 3.6f, 0.2f, 0.15f);
    }

    /** Separate flat model part; the feature renderer attaches it to the head transform. */
    public static TexturedModelData getMagicCircleModelData() {
        ModelData data = new ModelData();
        data.getRoot().addChild("circle", ModelPartBuilder.create()
                .uv(0, 0).cuboid(-16, -16, 0, 32, 32, 0.05f), ModelTransform.NONE);
        return TexturedModelData.of(data, 32, 32);
    }

    public void renderGlowingEyes(MatrixStack matrices, VertexConsumer vertices, int light, int overlay) {
        renderAttached(head, eyeGlow, matrices, vertices, light, overlay);
        renderAttached(head, glowingEyes, matrices, vertices, light, overlay);
    }

    /** Renders extra shapes with a separate palette to keep the 64x64 skin atlas undisturbed. */
    public void renderAppearance(MatrixStack matrices, VertexConsumer vertices, int light, int overlay, boolean boss) {
        renderAttached(head, headDetails, matrices, vertices, light, overlay);
        renderAttached(body, bodyDetails, matrices, vertices, light, overlay);
        // Draw the knot over the red tie only for the re-examination boss.
        tieKnot.visible = boss;
        renderAttached(rightArm, rightArmDetails, matrices, vertices, light, overlay);
        renderAttached(leftArm, leftArmDetails, matrices, vertices, light, overlay);
        renderAttached(rightLeg, rightLegDetails, matrices, vertices, light, overlay);
        renderAttached(leftLeg, leftLegDetails, matrices, vertices, light, overlay);
    }

    private static void renderAttached(ModelPart parent, ModelPart details, MatrixStack matrices,
                                       VertexConsumer vertices, int light, int overlay) {
        matrices.push();
        applyTransform(parent, matrices);
        details.visible = true;
        details.render(matrices, vertices, light, overlay, 0xFFFFFFFF);
        details.visible = false;
        matrices.pop();
    }

    public void applyHeadTransform(MatrixStack matrices) {
        applyTransform(head, matrices);
    }

    private static void applyTransform(ModelPart part, MatrixStack matrices) {
        matrices.translate(part.pivotX / 16.0f, part.pivotY / 16.0f, part.pivotZ / 16.0f);
        if (part.roll != 0.0f) matrices.multiply(RotationAxis.POSITIVE_Z.rotation(part.roll));
        if (part.yaw != 0.0f) matrices.multiply(RotationAxis.POSITIVE_Y.rotation(part.yaw));
        if (part.pitch != 0.0f) matrices.multiply(RotationAxis.POSITIVE_X.rotation(part.pitch));
    }

    @Override
    public void setAngles(PogrebnyakEntity entity, float limbAngle, float limbDistance, float animationProgress,
                          float headYaw, float headPitch) {
        head.yaw = headYaw * MathHelper.RADIANS_PER_DEGREE;
        head.pitch = headPitch * MathHelper.RADIANS_PER_DEGREE;
        tie.visible = entity.isBossFight();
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
