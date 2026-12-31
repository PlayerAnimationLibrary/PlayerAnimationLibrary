package com.zigythebird.playeranimcore.bones;

import com.zigythebird.playeranimcore.animation.Animation;
import com.zigythebird.playeranimcore.easing.EasingType;
import com.zigythebird.playeranimcore.enums.Axis;
import com.zigythebird.playeranimcore.enums.TransformType;
import org.redlance.mocha.runtime.standard.MochaMath;

// Truly a class name of all time
public class PlayerAnimBoneWithPerValueConstLerp extends PlayerAnimBone {
    public Float scaleXLerpAlpha = null;
    public Float scaleYLerpAlpha = null;
    public Float scaleZLerpAlpha = null;

    public Float positionXLerpAlpha = null;
    public Float positionYLerpAlpha = null;
    public Float positionZLerpAlpha = null;

    public Float rotXLerpAlpha = null;
    public Float rotYLerpAlpha = null;
    public Float rotZLerpAlpha = null;

    @Deprecated(forRemoval = true)
    public Float bendLerpAlpha = null;

    public PlayerAnimBoneWithPerValueConstLerp(AdvancedPlayerAnimBone bone, float animTime, Animation animation) {
        super(bone);

        if (bone.scaleXEnabled)
            this.scaleXLerpAlpha = getLerpAlpha(bone.scaleXTransitionLength, animTime, animation, TransformType.SCALE, Axis.X);
        if (bone.scaleYEnabled)
            this.scaleYLerpAlpha = getLerpAlpha(bone.scaleYTransitionLength, animTime, animation, TransformType.SCALE, Axis.Y);
        if (bone.scaleZEnabled)
            this.scaleZLerpAlpha = getLerpAlpha(bone.scaleZTransitionLength, animTime, animation, TransformType.SCALE, Axis.Z);

        if (bone.positionXEnabled)
            this.positionXLerpAlpha = getLerpAlpha(bone.positionXTransitionLength, animTime, animation, TransformType.POSITION, Axis.X);
        if (bone.positionYEnabled)
            this.positionYLerpAlpha = getLerpAlpha(bone.positionYTransitionLength, animTime, animation, TransformType.POSITION, Axis.Y);
        if (bone.positionZEnabled)
            this.positionZLerpAlpha = getLerpAlpha(bone.positionZTransitionLength, animTime, animation, TransformType.POSITION, Axis.Z);

        if (bone.rotXEnabled)
            this.rotXLerpAlpha = getLerpAlpha(bone.rotXTransitionLength, animTime, animation, TransformType.ROTATION, Axis.X);
        if (bone.rotYEnabled)
            this.rotYLerpAlpha = getLerpAlpha(bone.rotYTransitionLength, animTime, animation, TransformType.ROTATION, Axis.Y);
        if (bone.rotZEnabled)
            this.rotZLerpAlpha = getLerpAlpha(bone.rotZTransitionLength, animTime, animation, TransformType.ROTATION, Axis.Z);

        if (bone.bendEnabled)
            this.bend = getLerpAlpha(bone.bendTransitionLength, animTime, animation, TransformType.BEND, Axis.Y);
    }
    
    private Float getLerpAlpha(Float transitionLength, float animTime, Animation animation, TransformType type, Axis axis) {
        EasingType easingType = EasingType.EASE_IN_OUT_SINE;
        float alpha;
        if (animation != null) {
            transitionLength = getBeginOrEndTickTransitionLength(transitionLength, animation);
            easingType = getBeginOrEndTickEasingType(animation, type, axis);
        }

        if (transitionLength != null)
            alpha = easingType.apply(0, 1, animTime / transitionLength);
        else return 1.0F;

        if (animation != null) {
            alpha = 1 - alpha;
        }

        return alpha;
    }

    public void applyLerpToBone(PlayerAnimBone bone) {
        if (this.scaleXLerpAlpha != null)
            bone.scale.x = MochaMath.lerp(bone.scale.x, this.scale.x, this.scaleXLerpAlpha);
        if (this.scaleYLerpAlpha != null)
            bone.scale.y = MochaMath.lerp(bone.scale.y, this.scale.y, this.scaleYLerpAlpha);
        if (this.scaleZLerpAlpha != null)
            bone.scale.z = MochaMath.lerp(bone.scale.z, this.scale.z, this.scaleZLerpAlpha);

        if (this.positionXLerpAlpha != null)
            bone.position.x = MochaMath.lerp(bone.position.x, this.position.x, this.positionXLerpAlpha);
        if (this.positionYLerpAlpha != null)
            bone.position.y = MochaMath.lerp(bone.position.y, this.position.y, this.positionYLerpAlpha);
        if (this.positionZLerpAlpha != null)
            bone.position.z = MochaMath.lerp(bone.position.z, this.position.z, this.positionZLerpAlpha);

        if (this.rotXLerpAlpha != null)
            bone.rotation.x = MochaMath.lerp(bone.rotation.x, this.rotation.x, this.rotXLerpAlpha);
        if (this.rotYLerpAlpha != null)
            bone.rotation.y = MochaMath.lerp(bone.rotation.y, this.rotation.y, this.rotYLerpAlpha);
        if (this.rotZLerpAlpha != null)
            bone.rotation.z = MochaMath.lerp(bone.rotation.z, this.rotation.z, this.rotZLerpAlpha);

        if (this.bendLerpAlpha != null)
            bone.bend = MochaMath.lerp(bone.bend, this.bend, this.bend);
    }
}
