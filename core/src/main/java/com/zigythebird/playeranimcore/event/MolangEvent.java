package com.zigythebird.playeranimcore.event;

import com.zigythebird.playeranimcore.animation.AnimationController;
import com.zigythebird.playeranimcore.molang.QueryBinding;
import org.redlance.mocha.runtime.MolangInterpreter;

/**
 * Register you own Molang queries and variables.
 */
public class MolangEvent {
    public static final Event<MolangEventInterface> MOLANG_EVENT = new Event<>(listeners -> (controller, engine, queryBinding, variableBinding) -> {
        for (MolangEventInterface listener : listeners) {
            listener.registerMolangQueries(controller, engine, queryBinding, variableBinding);
        }
    });

    @FunctionalInterface
    public interface MolangEventInterface {
        /**
         * @param queryBinding    {@code query}, read-only once every listener has run
         * @param variableBinding {@code variable}, which the scripts write too; a value set here is read when a script reads it
         */
        void registerMolangQueries(AnimationController controller, MolangInterpreter<AnimationController> engine,
                                   QueryBinding<AnimationController> queryBinding, QueryBinding<AnimationController> variableBinding);
    }
}
