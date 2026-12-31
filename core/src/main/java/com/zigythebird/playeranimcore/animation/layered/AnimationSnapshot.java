package com.zigythebird.playeranimcore.animation.layered;

import com.zigythebird.playeranimcore.bones.PlayerAnimBone;
import com.zigythebird.playeranimcore.bones.PlayerAnimBoneWithPerValueConstLerp;
import org.jetbrains.annotations.NotNull;

import java.util.Map;

public record AnimationSnapshot(Map<String, PlayerAnimBone> snapshots) implements IAnimation {
    @Override
    public boolean isActive() {
        return true;
    }

    @Override
    public void get3DTransform(@NotNull PlayerAnimBone bone) {
        if (snapshots.containsKey(bone.getName())) {
            PlayerAnimBone snapshot = snapshots.get(bone.getName());
            if (snapshot instanceof PlayerAnimBoneWithPerValueConstLerp lerpBone)
                lerpBone.applyLerpToBone(bone);
            else
                bone.copyOtherBoneIfNotDisabled(snapshot);
        }
    }

    @Override
    public @NotNull String toString() {
        return "AnimationSnapshot{" +
                "snapshots=" + snapshots +
                '}';
    }
}
