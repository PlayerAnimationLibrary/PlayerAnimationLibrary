package com.zigythebird.playeranim.neoforge.event;

import com.google.j2objc.annotations.J2ObjCIncompatible;
import com.zigythebird.playeranimcore.animation.AnimationController;
import com.zigythebird.playeranimcore.molang.QueryBinding;
import net.neoforged.bus.api.Event;
import org.redlance.mocha.runtime.MolangInterpreter;

/**
 * Register you own Molang queries and variables.
 */
@J2ObjCIncompatible
public class MolangEvent extends Event {
    private final AnimationController controller;
    private final MolangInterpreter<AnimationController> engine;
    private final QueryBinding<AnimationController> queryBinding;
    private final QueryBinding<AnimationController> variableBinding;

    public MolangEvent(AnimationController controller, MolangInterpreter<AnimationController> engine,
                       QueryBinding<AnimationController> queryBinding, QueryBinding<AnimationController> variableBinding) {
        this.controller = controller;
        this.engine = engine;
        this.queryBinding = queryBinding;
        this.variableBinding = variableBinding;
    }

    public AnimationController getAnimationController() {
        return this.controller;
    }

    public MolangInterpreter<AnimationController> getRuntimeBuilder() {
        return this.engine;
    }

    public QueryBinding<AnimationController> getQueryBinding() {
        return this.queryBinding;
    }

    public QueryBinding<AnimationController> getVariableBinding() {
        return this.variableBinding;
    }
}
