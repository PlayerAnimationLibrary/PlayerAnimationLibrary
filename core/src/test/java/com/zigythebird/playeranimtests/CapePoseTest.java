package com.zigythebird.playeranimtests;

import com.google.gson.JsonParser;
import com.zigythebird.playeranimcore.animation.Animation;
import com.zigythebird.playeranimcore.animation.AnimationData;
import com.zigythebird.playeranimcore.bones.PlayerAnimBone;
import com.zigythebird.playeranimcore.loading.UniversalAnimLoader;
import com.zigythebird.playeranimtests.framework.TestAnimationController;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The cape's pivot is 2 px behind the body's centre (z = 2), so it is posed wrongly when a parented or bent bone's z is
 * read back from its pivot wrongly.
 */
public class CapePoseTest {
    @Test
    @DisplayName("The cape keeps its place under a parent at rest")
    public void parentAtRest() {
        String json = """
                {
                  "parents": {"cape": "torso"},
                  "animations": {"cape_parented": {
                    "loop": true,
                    "bones": {"torso": {"rotation": {"0.0": [0, 0, 0]}}}
                  }}
                }
                """;
        PlayerAnimBone cape = capeOf(UniversalAnimLoader.loadAnimations(JsonParser.parseString(json).getAsJsonObject()).get("cape_parented"));
        assertPosition(cape, 0, 0, 0);
    }

    @Test
    @DisplayName("The cape turns with a torso bend about the axis the head and arms turn about")
    public void torsoBend() {
        // Before version 3, PlayerAnimator files apply the torso bend to the top bones
        String json = """
                {
                  "name": "cape_under_torso_bend",
                  "emote": {
                    "beginTick": 0, "endTick": 10, "stopTick": 11, "isLoop": "false", "degrees": false,
                    "moves": [
                      {"tick": 0, "easing": "LINEAR", "torso": {"bend": 1.5707964}},
                      {"tick": 10, "easing": "LINEAR", "torso": {"bend": 1.5707964}}
                    ]
                  }
                }
                """;
        PlayerAnimBone cape = capeOf(UniversalAnimLoader.loadAnimations(JsonParser.parseString(json).getAsJsonObject()).values().iterator().next());
        // The pivot is 6 px above the bend's axis at y = 18 and 2 px behind it; a quarter turn takes it 4 px down and 8 px forward
        assertPosition(cape, 0, -4, -8);
    }

    private static PlayerAnimBone capeOf(Animation animation) {
        TestAnimationController controller = TestAnimationController.looping(animation);
        controller.setupAnim(new AnimationData(0, 0, false));
        return controller.get3DTransform("cape");
    }

    private static void assertPosition(PlayerAnimBone bone, float x, float y, float z) {
        Assertions.assertEquals(x, bone.position.x, 1e-3f, "position.x");
        Assertions.assertEquals(y, bone.position.y, 1e-3f, "position.y");
        Assertions.assertEquals(z, bone.position.z, 1e-3f, "position.z");
    }
}
