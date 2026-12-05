package com.zigythebird.playeranimtests;

import com.google.gson.JsonParser;
import com.zigythebird.playeranimcore.animation.Animation;
import com.zigythebird.playeranimcore.animation.AnimationData;
import com.zigythebird.playeranimcore.bones.PlayerAnimBone;
import com.zigythebird.playeranimcore.loading.UniversalAnimLoader;
import com.zigythebird.playeranimtests.framework.TestAnimationController;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Molang keeps NaN and infinities as Bedrock does, so a keyframe can give one, and a bone takes 0 instead.
 */
public class NonFiniteMolangTest {
    @Test
    public void nonFiniteValuesReachTheBoneAsZero() {
        String values = "[\"math.sqrt(-1)\", \"math.exp(1000)\", \"math.ln(0)\"]";
        String json = "{\"format_version\": \"1.8.0\", \"animations\": {\"non_finite\": {\"animation_length\": 1, \"bones\": {\"right_arm\": {"
                + "\"rotation\": {\"0.0\": " + values + "}, \"position\": {\"0.0\": " + values + "}, \"scale\": {\"0.0\": " + values + "}}}}}}";
        Animation animation = UniversalAnimLoader.loadAnimations(JsonParser.parseString(json).getAsJsonObject()).get("non_finite");

        TestAnimationController controller = TestAnimationController.playing(animation);
        controller.setupAnim(new AnimationData(0f, 0f, false));
        PlayerAnimBone bone = controller.get3DTransform("right_arm");

        float[] channels = {
                bone.rotation.x, bone.rotation.y, bone.rotation.z,
                bone.position.x, bone.position.y, bone.position.z,
                bone.scale.x, bone.scale.y, bone.scale.z
        };
        for (int i = 0; i < channels.length; i++) {
            Assertions.assertEquals(0F, channels[i], "channel " + i);
        }
    }
}
