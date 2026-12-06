package com.zigythebird.playeranimcore.molang;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.redlance.mocha.runtime.MolangInterpreter;

/**
 * Bedrock's queries that don't depend on the game, with the results of a Bedrock 1.26.60 client
 * (PAL probe add-on, 2026-12-05).
 */
public class GenericQueriesTest {
    private static final MolangInterpreter<?> ENGINE = MolangLoader.createNewEngine();

    @Test
    public void allMatchesTheFirst() {
        Assertions.assertEquals(1F, ENGINE.eval("q.all(1, 1, 1)"));
        Assertions.assertEquals(0F, ENGINE.eval("q.all(1, 1, 2)"));
        Assertions.assertEquals(0F, ENGINE.eval("q.all(1, 1)"));
        Assertions.assertEquals(1F, ENGINE.eval("q.all('a', 'a', 'a')"));
    }

    @Test
    public void anyMatchesTheFirst() {
        Assertions.assertEquals(1F, ENGINE.eval("q.any(1, 2, 1)"));
        Assertions.assertEquals(0F, ENGINE.eval("q.any(1, 2, 3)"));
        Assertions.assertEquals(0F, ENGINE.eval("q.any(1, 1)"));
        Assertions.assertEquals(1F, ENGINE.eval("q.any('a', 'b', 'a')"));
    }

    @Test
    public void approxEqHasATinyTolerance() {
        Assertions.assertEquals(0F, ENGINE.eval("q.approx_eq(1, 1.0000001)"));
        Assertions.assertEquals(0F, ENGINE.eval("q.approx_eq(1, 1.00001)"));
        Assertions.assertEquals(0F, ENGINE.eval("q.approx_eq(1, 1.001)"));
        Assertions.assertEquals(1F, ENGINE.eval("q.approx_eq(0.1 + 0.2, 0.3)"));
        Assertions.assertEquals(1F, ENGINE.eval("q.approx_eq(1, 1, 1)"));
        Assertions.assertEquals(0F, ENGINE.eval("q.approx_eq(1, 1, 1.1)"));
    }

    @Test
    public void inRangeIncludesBothBounds() {
        Assertions.assertEquals(1F, ENGINE.eval("q.in_range(5, 1, 10)"));
        Assertions.assertEquals(1F, ENGINE.eval("q.in_range(1, 1, 10)"));
        Assertions.assertEquals(1F, ENGINE.eval("q.in_range(10, 1, 10)"));
        Assertions.assertEquals(0F, ENGINE.eval("q.in_range(11, 1, 10)"));
        Assertions.assertEquals(0F, ENGINE.eval("q.in_range(5, 10, 1)"));
    }

    @Test
    public void countCountsTheArguments() {
        Assertions.assertEquals(3F, ENGINE.eval("q.count(1, 2, 3)"));
        Assertions.assertEquals(1F, ENGINE.eval("q.count(5)"));
    }
}
