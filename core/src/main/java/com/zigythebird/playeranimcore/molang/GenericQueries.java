package com.zigythebird.playeranimcore.molang;

import org.redlance.mocha.runtime.value.Function.Arguments;
import org.redlance.mocha.runtime.value.Value;

import java.util.Objects;

/**
 * Bedrock's queries that don't depend on the game.
 */
final class GenericQueries {
    /**
     * q.approx_eq holds when its arguments are "within 0.0000001 of each other", as Bedrock documents it.
     */
    private static final float APPROX_EQ_TOLERANCE = 0.0000001F;

    private GenericQueries() {
    }

    static <T> void register(QueryBinding<T> queries) {
        queries.setBool("all", (_, args) -> matchesFirst(args, true));
        queries.setBool("any", (_, args) -> matchesFirst(args, false));
        queries.setBool("approx_eq", (_, args) -> approximatelyEqual(args));
        queries.setBool("in_range", (_, args) -> inRange(args));
        queries.setNumber("count", (_, args) -> args.length());
    }

    // whether all, or any, of the arguments after the first equal it; Bedrock wants at least three arguments
    private static boolean matchesFirst(Arguments args, boolean all) {
        if (args.length() < 3) return false;
        Value first = args.next().eval();
        int others = args.length() - 1;
        int equal = 0;
        for (int i = 0; i < others; i++) {
            if (Objects.equals(first, args.next().eval())) equal++;
        }
        return all ? equal == others : equal > 0;
    }

    private static boolean approximatelyEqual(Arguments args) {
        float first = args.next().eval().getAsNumber();
        boolean near = true;
        for (int i = 1; i < args.length(); i++) {
            near &= Math.abs(args.next().eval().getAsNumber() - first) <= APPROX_EQ_TOLERANCE;
        }
        return near;
    }

    // both bounds included
    private static boolean inRange(Arguments args) {
        float value = args.next().eval().getAsNumber();
        float min = args.next().eval().getAsNumber();
        float max = args.next().eval().getAsNumber();
        return value >= min && value <= max;
    }
}
