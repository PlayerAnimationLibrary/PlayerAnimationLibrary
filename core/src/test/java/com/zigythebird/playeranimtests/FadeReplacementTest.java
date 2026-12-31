package com.zigythebird.playeranimtests;

import com.google.gson.JsonParser;
import com.zigythebird.playeranimcore.animation.Animation;
import com.zigythebird.playeranimcore.animation.AnimationData;
import com.zigythebird.playeranimcore.animation.layered.ModifierLayer;
import com.zigythebird.playeranimcore.animation.layered.modifier.AbstractFadeModifier;
import com.zigythebird.playeranimcore.easing.EasingType;
import com.zigythebird.playeranimcore.loading.UniversalAnimLoader;
import com.zigythebird.playeranimtests.framework.TestAnimationController;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class FadeReplacementTest {
    @Test
    void repeatedRenderFramesKeepTheOriginalPoseUntilTicksResume() {
        AnimationData frame = new AnimationData(0, 0.0f, false);
        AnimationData frame2 = new AnimationData(0, 0.5f, false);
        TestAnimationController controller = TestAnimationController.looping(pose(10));
        var fadeOut = AbstractFadeModifier.standardFadeOut(4, EasingType.LINEAR);
        controller.addModifierLast(fadeOut);
        controller.setupAnim(frame);
        controller.setupAnim(frame2);

        // A paused replay still renders the player and can request the same transition every frame.
        Animation target = pose(90);
        for (int i = 0; i < 100; i++) {
            controller.replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(8, EasingType.LINEAR), target);
            // The reason for these two lines, is that the fade modifier now takes the first tick delta value it gets as the starting point.
            // So if you just give it tick delta 0.5, and nothing else, it will consider that 0.
            if (i == 0)
                controller.setupAnim(frame);
            controller.setupAnim(frame2);
            Assertions.assertEquals(Math.toRadians(15), controller.get3DTransform("head").rotation.y, 1e-5);
        }
        Assertions.assertEquals(2, controller.getModifierCount());

        for (int i = 0; i <= 8; i++) controller.tick(frame);
        controller.setupAnim(frame);
        Assertions.assertEquals(Math.toRadians(90), controller.get3DTransform("head").rotation.y, 1e-5);
        Assertions.assertEquals(1, controller.getModifierCount());
        Assertions.assertSame(fadeOut, controller.getModifier(0));
    }

    @Test
    void replacingAfterATickKeepsTheBlendAlreadyInProgress() {
        AnimationData frame = new AnimationData(0, 0, false);
        TestAnimationController controller = new TestAnimationController();
        controller.replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(4, EasingType.LINEAR), pose(10), false);
        controller.setupAnim(frame);
        controller.replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(4, EasingType.LINEAR), pose(90));
        // The reason for this setupAnim call, is that the fade modifier now takes the first tick/setupAnim call it gets as the starting point
        // So if you just call the tick method without there being a tick/setupAnim call before it, you start at zero.
        controller.setupAnim(frame);
        controller.tick(frame);
        controller.setupAnim(frame);
        Assertions.assertEquals(Math.toRadians(30), controller.get3DTransform("head").rotation.y, 1e-5);

        controller.replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(4, EasingType.LINEAR), pose(60));
        controller.setupAnim(frame);
        Assertions.assertEquals(Math.toRadians(30), controller.get3DTransform("head").rotation.y, 1e-5);
    }

    @Test
    void layerFadesFromTheOriginalAnimationToTheLastTarget() {
        AnimationData frame = new AnimationData(0, 0, false);
        var layer = new ModifierLayer<>(TestAnimationController.looping(pose(40)));
        layer.replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(8, EasingType.LINEAR),
                TestAnimationController.looping(pose(90)));
        layer.tick(frame);
        layer.tick(frame);
        layer.tick(frame);
        layer.setupAnim(frame);
        Assertions.assertEquals(Math.toRadians(52.5), layer.get3DTransform("head").rotation.y, 1e-5);
        layer.replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(2, EasingType.LINEAR), null);
        layer.tick(frame);
        layer.tick(frame);
        layer.setupAnim(frame);
        Assertions.assertEquals(Math.toRadians(26.25), layer.get3DTransform("head").rotation.y, 1e-5);
        layer.tick(frame);
        Assertions.assertFalse(layer.isActive());
    }

    @Test
    void ignoresAnimationThatNeverFadedPastZero() {
        AnimationData frame = new AnimationData(0, 0, false);
        var layer = new ModifierLayer<>(TestAnimationController.looping(pose(40)));
        // This one should be ignored, since it never ticked the alpha is zero, so it has no impact.
        layer.replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(8, EasingType.LINEAR),
                TestAnimationController.looping(pose(90)));
        layer.replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(2, EasingType.LINEAR), TestAnimationController.looping(pose(80)));
        layer.tick(frame);
        layer.tick(frame);
        layer.setupAnim(frame);
        Assertions.assertEquals(Math.toRadians(60), layer.get3DTransform("head").rotation.y, 1e-5);
    }

    private static Animation pose(int yaw) {
        String json = """
                {"animations": {"pose": {
                  "loop": true, "animation_length": 5,
                  "bones": {"head": {"rotation": {"0.0": [0, %d, 0]}}}
                }}}
                """.formatted(yaw);
        return UniversalAnimLoader.loadAnimations(JsonParser.parseString(json).getAsJsonObject()).get("pose");
    }
}
