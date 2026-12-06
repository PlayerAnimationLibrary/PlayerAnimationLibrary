package com.zigythebird.playeranimcore.molang;

import com.zigythebird.playeranimcore.animation.AnimationController;
import com.zigythebird.playeranimcore.animation.AnimationData;
import com.zigythebird.playeranimtests.framework.TestAnimationController;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.redlance.mocha.runtime.MolangInterpreter;

public class MolangLoaderTest {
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
