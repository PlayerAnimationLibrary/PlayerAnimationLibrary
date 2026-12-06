package com.zigythebird.playeranimcore.molang;

import com.google.gson.JsonParser;
import com.zigythebird.playeranimcore.animation.Animation;
import com.zigythebird.playeranimcore.animation.AnimationController;
import com.zigythebird.playeranimcore.animation.AnimationData;
import com.zigythebird.playeranimcore.loading.UniversalAnimLoader;
import com.zigythebird.playeranimtests.framework.TestAnimationController;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.redlance.mocha.runtime.MolangInterpreter;

public class AnimationQueriesTest {
    @Test
    public void frameQueriesReadTheAnimationData() {
        TestAnimationController controller = new TestAnimationController();
        MolangInterpreter<AnimationController> engine = MolangLoader.createNewEngine(controller);

        controller.setupAnim(new AnimationData(1F, 0.25F, false));
        Assertions.assertEquals(0.25F, engine.eval("q.frame_alpha"));
        Assertions.assertEquals(1F, engine.eval("q.is_moving"));

        controller.setupAnim(new AnimationData(0F, 0.75F, false));
        Assertions.assertEquals(0.75F, engine.eval("q.frame_alpha"));
        Assertions.assertEquals(0F, engine.eval("q.is_moving"));
    }

    @Test
    public void firstPersonIsAVariableAndContext() {
        TestAnimationController controller = new TestAnimationController();
        MolangInterpreter<AnimationController> engine = MolangLoader.createNewEngine(controller);

        controller.setupAnim(new AnimationData(0F, 0F, true));
        Assertions.assertEquals(1F, engine.eval("v.is_first_person"));
        Assertions.assertEquals(1F, engine.eval("c.is_first_person"));

        controller.setupAnim(new AnimationData(0F, 0F, false));
        Assertions.assertEquals(0F, engine.eval("variable.is_first_person"));
        Assertions.assertEquals(0F, engine.eval("context.is_first_person"));
    }

    @Test
    public void finishedQueriesTellWhetherTheAnimationPlayedThrough() {
        for (String loop : new String[]{"play_once", "loop", "hold_on_last_frame"}) {
            Animation animation = twoTickAnimation(loop);
            TestAnimationController controller = TestAnimationController.looping(animation);
            MolangInterpreter<AnimationController> engine = MolangLoader.createNewEngine(controller);
            AnimationData data = new AnimationData(0F, 0F, false);

            frame(controller, data);
            Assertions.assertEquals(0F, engine.eval("q.all_animations_finished"), loop);
            Assertions.assertEquals(0F, engine.eval("q.any_animation_finished"), loop);

            for (int tick = 0; tick < 10; tick++) {
                frame(controller, data);
            }
            Assertions.assertEquals(1F, engine.eval("q.all_animations_finished"), loop);
            Assertions.assertEquals(1F, engine.eval("q.any_animation_finished"), loop);

            // started again, it has not played through yet
            controller.triggerAnimation(animation);
            frame(controller, data);
            Assertions.assertEquals(0F, engine.eval("q.all_animations_finished"), loop);
        }
    }

    private static Animation twoTickAnimation(String loop) {
        String json = "{\"format_version\": \"1.8.0\", \"animations\": {\"short\": {\"loop\": \"" + loop + "\", \"animation_length\": 0.1, "
                + "\"bones\": {\"right_arm\": {\"rotation\": {\"0.0\": [0, 0, 0], \"0.1\": [10, 0, 0]}}}}}}";
        return UniversalAnimLoader.loadAnimations(JsonParser.parseString(json).getAsJsonObject()).get("short");
    }

    // the controller notices the end while it sets up a frame, as it does every frame in game
    private static void frame(TestAnimationController controller, AnimationData data) {
        controller.setupAnim(data);
        controller.tick(data);
    }
}
