package com.zigythebird.playeranimcore.molang;

import com.zigythebird.playeranimcore.animation.AnimationController;
import com.zigythebird.playeranimcore.animation.AnimationData;
import com.zigythebird.playeranimtests.framework.TestAnimationController;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.redlance.mocha.runtime.MolangInterpreter;

public class MolangLoaderTest {
    @Test
    public void variablesCaptureQueryValuesAtAssignment() {
        TestAnimationController controller = new TestAnimationController();
        MolangInterpreter<AnimationController> engine = MolangLoader.createNewEngine(controller);
        String script = "t.alpha = q.frame_alpha; v.saved = q.is_moving ? t.alpha : v.saved; return v.saved;";

        controller.setupAnim(new AnimationData(1F, 0.25F, false));
        Assertions.assertEquals(0.25F, engine.eval(script));

        controller.setupAnim(new AnimationData(0F, 0.75F, false));
        Assertions.assertEquals(0.25F, engine.eval(script));
        Assertions.assertEquals(0.75F, engine.eval("q.frame_alpha"));
    }

    @Test
    public void scriptsKeepTheirOwnVariablesButNotContext() {
        TestAnimationController controller = new TestAnimationController();
        MolangInterpreter<AnimationController> engine = MolangLoader.createNewEngine(controller);
        controller.setupAnim(new AnimationData(0F, 0F, true));

        Assertions.assertEquals(5F, engine.eval("v.speed = 5; return v.speed;"));
        Assertions.assertEquals(5F, engine.eval("v.speed"));
        Assertions.assertEquals(1F, engine.eval("c.is_first_person = 0; return c.is_first_person;"));
    }
}
