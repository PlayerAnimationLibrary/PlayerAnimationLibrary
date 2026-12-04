package com.zigythebird.playeranim.animation.cmm;

import com.mojang.blaze3d.vertex.PoseStack;
import com.zigythebird.playeranim.util.RenderUtil;
import com.zigythebird.playeranimcore.animation.CustomModelBone;
import com.zigythebird.playeranimcore.animation.layered.IAnimation;
import com.zigythebird.playeranimcore.bones.CustomBone;
import com.zigythebird.playeranimcore.bones.PlayerAnimBone;
import com.zigythebird.playeranimcore.math.Vec3f;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.renderer.SubmitNodeCollector;
import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.function.Function;

public class MinecraftCustomBone extends CustomBone {
    private static final Map<String, Function<HumanoidModel<?>, ModelPart>> PARTS = Map.of(
            "body", HumanoidModel::root,
            "head", model -> model.head,
            "torso", model -> model.body,
            "right_arm", model -> model.rightArm,
            "left_arm", model -> model.leftArm,
            "right_leg", model -> model.rightLeg,
            "left_leg", model -> model.leftLeg
    );
    /**
     * The part each layer draws on.
     */
    private static final Map<String, String> LAYER_BONES = Map.of(
            "right_item", "right_arm",
            "left_item", "left_arm",
            "cape", "torso",
            "elytra", "torso"
    );

    private final BoneModel model;
    private final PlayerAnimBone pose;
    private final @Nullable Function<HumanoidModel<?>, ModelPart> basePart;
    private final @Nullable LayerBone layerBone;

    public MinecraftCustomBone(String name, CustomModelBone data, @Nullable String baseParent, Function<String, Vec3f> bonePositions, BoneModel model) {
        super(name, data, baseParent);
        this.pose = new PlayerAnimBone(name);
        this.basePart = baseParent == null ? null : PARTS.get(LAYER_BONES.getOrDefault(baseParent, baseParent));
        // A part already moves by its bone's pose
        this.layerBone = baseParent == null || PARTS.containsKey(baseParent) ? null : new LayerBone(new PlayerAnimBone(baseParent), bonePositions.apply(baseParent));
        this.model = model;
    }

    /**
     * @param stack poses the layer the bone is drawn on (item, cape, elytra), as the layer draws it
     * @param owner poses the bone
     */
    public void translateToBone(PoseStack poseStack, HumanoidModel<?> model, IAnimation stack, IAnimation owner) {
        // As translateToHand
        ModelPart root = model.root();
        root.translateAndRotate(poseStack);
        if (this.basePart != null) {
            ModelPart part = this.basePart.apply(model);
            if (part != root) part.translateAndRotate(poseStack);
            // The elements are placed for the part at rest
            PartPose initialPose = part.getInitialPose();
            poseStack.translate(-initialPose.x() / 16, -initialPose.y() / 16, -initialPose.z() / 16);
        }

        poseStack.translate(0, -EntityModel.MODEL_Y_OFFSET, 0);
        // Right-handed flip into model space (+x right, +y up, +z back); determinant +1 preserves winding and lighting
        poseStack.scale(-1.0F, -1.0F, 1.0F);

        if (this.layerBone != null) {
            Vec3f pivot = this.layerBone.pivot();
            applyPose(poseStack, stack, this.layerBone.pose(), pivot.x(), pivot.y(), pivot.z());
        }
        Vec3f pivot = getPivot();
        applyPose(poseStack, owner, this.pose, pivot.x(), pivot.y(), pivot.z());
        poseStack.translate(-0.5f, 0, -0.5f);
    }

    private static void applyPose(PoseStack poseStack, IAnimation animation, PlayerAnimBone bone, float pivotX, float pivotY, float pivotZ) {
        bone.setToInitialPose();
        animation.get3DTransform(bone);
        poseStack.translate((pivotX - bone.position.x()) / 16, (pivotY + bone.position.y()) / 16, (pivotZ + bone.position.z()) / 16);
        bone.rotation.x *= -1;
        bone.rotation.y *= -1;
        RenderUtil.applyBoneRotationScale(poseStack, bone);
        poseStack.translate(-pivotX / 16, -pivotY / 16, -pivotZ / 16);
    }

    public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, int overlayCoords, int outlineColor) {
        if (RenderUtil.isDegenerateScale(poseStack.last().pose())) return;
        this.model.submit(poseStack, submitNodeCollector, lightCoords, overlayCoords, outlineColor);
    }

    @Override
    public void close() {
        this.model.close();
    }

    private record LayerBone(PlayerAnimBone pose, Vec3f pivot) {
    }
}
