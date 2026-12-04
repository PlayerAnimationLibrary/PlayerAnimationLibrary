package com.zigythebird.playeranimtests.framework;

import com.zigythebird.playeranimcore.animation.Animation;
import com.zigythebird.playeranimcore.animation.AnimationData;
import com.zigythebird.playeranimcore.animation.ExtraAnimationData;
import com.zigythebird.playeranimcore.animation.HumanoidAnimationController;
import com.zigythebird.playeranimcore.animation.RawAnimation;
import com.zigythebird.playeranimcore.animation.layered.IAnimation;
import com.zigythebird.playeranimcore.bones.PlayerAnimBone;
import com.zigythebird.playeranimcore.enums.PlayState;
import com.zigythebird.playeranimcore.enums.TransformType;
import com.zigythebird.playeranimcore.molang.MolangLoader;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;

/**
 * Test-only subclass of {@link HumanoidAnimationController} that drives the
 * controller through an animation and collects per-tick bone transforms,
 * mirroring how {@code PlayerAnimationController} in the Minecraft module
 * extends {@code HumanoidAnimationController} with its own integration hooks.
 * <p>
 * {@code activeBones} is {@code protected} on the parent, so the capture logic
 * lives here — there's no need to expose the field through a getter.
 */
public class TestAnimationController extends HumanoidAnimationController {
    /**
     * {@link HumanoidAnimationController#top_bones} - the bones a torso bend is propagated onto when
     * {@link ExtraAnimationData#APPLY_BEND_TO_OTHER_BONES_KEY} is set - is {@code protected} on the parent.
     */
    public static final List<String> TOP_BONES = new TestAnimationController().top_bones;

    public TestAnimationController() {
        super((_, _, _) -> PlayState.STOP, MolangLoader::createNewEngine);
    }

    /**
     * Non-looping playback of {@code animation}.
     * Strips the begin/end-tick lerp metadata so the controller stays in parity with {@code KeyframeAnimationPlayer} (which has no equivalent).
     */
    public static TestAnimationController playing(Animation animation) {
        HashMap<String, Object> extra = new HashMap<>(animation.data().data());
        extra.remove(ExtraAnimationData.BEGIN_TICK_KEY);

        float length = animation.length();
        if (extra.containsKey(ExtraAnimationData.END_TICK_KEY)) {
            length = (float) extra.remove(ExtraAnimationData.END_TICK_KEY);
        }

        Animation stripped = new Animation(
                new ExtraAnimationData(extra), length, animation.loopType(),
                animation.boneAnimations(), animation.keyFrames(), animation.bones(), animation.parents()
        );
        TestAnimationController controller = new TestAnimationController();
        controller.triggerAnimation(RawAnimation.begin().then(stripped, Animation.LoopType.PLAY_ONCE));
        return controller;
    }

    /**
     * Playback of {@code animation} with its own loop type, so a loop wraps as it does in game.
     * Strips the begin-tick lerp metadata for the same parity reason as {@link #playing}.
     */
    public static TestAnimationController looping(Animation animation) {
        HashMap<String, Object> extra = new HashMap<>(animation.data().data());
        extra.remove(ExtraAnimationData.BEGIN_TICK_KEY);

        Animation stripped = new Animation(
                new ExtraAnimationData(extra), animation.length(), animation.loopType(),
                animation.boneAnimations(), animation.keyFrames(), animation.bones(), animation.parents()
        );
        TestAnimationController controller = new TestAnimationController();
        controller.triggerAnimation(RawAnimation.begin().then(stripped, Animation.LoopType.DEFAULT));
        return controller;
    }

    /**
     * Tick this controller and {@code target} in lockstep until the current
     * animation's natural end, asserting per-tick that every bone this
     * controller considers active matches the transform produced by the target.
     */
    public void captureAgainst(IAnimation target, String label, EnumSet<TransformType> toAssert) {
        // AnimationLoader.calculateAnimationLength returns Float.MAX_VALUE for
        // animations without temporally-distributed keyframes (e.g. static bends
        // on bend_test.json: one keyframe at t=0 → keyframe deltas sum to 0);
        // LegacyAnimationBinary narrows this to ~Integer.MAX_VALUE through its
        // int cast on write. Treat either sentinel as "no natural end" — a
        // single tick is enough to verify the static pose is preserved.
        float length = this.getCurrentAnimationInstance().length();
        captureAgainst(target, label, toAssert, length >= Integer.MAX_VALUE ? 1f : length, Snapshots.DEFAULT_EPSILON);
    }

    /**
     * Like {@link #captureAgainst(IAnimation, String, EnumSet)}, for {@code ticks} ticks and within
     * {@code epsilon}, which lets a looping animation be compared across its wraps.
     */
    public void captureAgainst(IAnimation target, String label, EnumSet<TransformType> toAssert, float ticks, float epsilon) {
        AnimationData data = new AnimationData(0f, 0f, false);
        for (float tick = 0f; tick < ticks; tick += 1f) {
            this.setupAnim(data);
            target.setupAnim(data);

            for (String name : this.activeBones.keySet()) {
                PlayerAnimBone expected = this.get3DTransform(name);
                PlayerAnimBone actual = target.get3DTransform(name);
                Snapshots.assertBonesEqual(expected, actual, epsilon, label, tick, toAssert);
            }

            this.tick(data);
            target.tick(data);
        }
    }
}
