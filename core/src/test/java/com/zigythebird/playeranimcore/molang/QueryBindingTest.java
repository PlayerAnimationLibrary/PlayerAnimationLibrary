package com.zigythebird.playeranimcore.molang;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.redlance.mocha.parser.MolangParser;
import org.redlance.mocha.runtime.MolangInterpreter;
import org.redlance.mocha.runtime.value.Function;
import org.redlance.mocha.runtime.value.StringValue;
import org.redlance.mocha.runtime.value.Value;

import java.io.IOException;

public class QueryBindingTest {

    @Test
    public void queryFunctionSupportsBareAccessAndArguments() throws IOException {
        boolean[] hands = new boolean[]{true, false};
        MolangInterpreter<boolean[]> engine = MolangLoader.createBaseEngine(hands);
        QueryBinding<boolean[]> query = new QueryBinding<>(hands);
        query.set("is_item_equipped", (Function<boolean[]>) (ctx, args) -> {
            if (args.length() == 0) {
                return Value.of(ctx.entity()[0]);
            }
            Value slot = args.next().eval();
            if (slot instanceof StringValue s) {
                return Value.of(switch (s.value()) {
                    case "main_hand", "slot.weapon.mainhand" -> ctx.entity()[0];
                    case "off_hand", "slot.weapon.offhand" -> ctx.entity()[1];
                    default -> false;
                });
            }
            int idx = slot == null ? 0 : (int) slot.getAsNumber();
            return Value.of(idx >= 0 && idx < ctx.entity().length && ctx.entity()[idx]);
        });
        query.block();
        engine.scope().set("q", query);
        engine.scope().set("query", query);

        Assertions.assertEquals(1.0F, eval(engine, "q.is_item_equipped"));
        Assertions.assertEquals(1.0F, eval(engine, "q.is_item_equipped()"));
        Assertions.assertEquals(1.0F, eval(engine, "q.is_item_equipped(0)"));
        Assertions.assertEquals(1.0F, eval(engine, "q.is_item_equipped('main_hand')"));
        Assertions.assertEquals(0.0F, eval(engine, "q.is_item_equipped(1)"));
        Assertions.assertEquals(0.0F, eval(engine, "q.is_item_equipped('off_hand')"));
        Assertions.assertEquals(0.0F, eval(engine, "q.is_item_equipped ? 0 : 1"));

        hands[0] = false;
        hands[1] = true;
        Assertions.assertEquals(0.0F, eval(engine, "q.is_item_equipped"));
        Assertions.assertEquals(1.0F, eval(engine, "q.is_item_equipped ? 0 : 1"));
        Assertions.assertEquals(1.0F, eval(engine, "query.is_item_equipped(1)"));
        Assertions.assertEquals(1.0F, eval(engine, "query.is_item_equipped('off_hand')"));
    }

    @Test
    public void typedSettersReadTheEntityAndTheArguments() throws IOException {
        float[] speed = new float[]{2.5F};
        MolangInterpreter<float[]> engine = MolangLoader.createBaseEngine(speed);
        QueryBinding<float[]> query = new QueryBinding<>(speed);
        query.setNumber("speed", entity -> entity[0]);
        query.setNumber("scaled_speed", (entity, args) -> entity[0] * args.next().eval().getAsNumber());
        query.setBool("is_fast", entity -> entity[0] > 2);
        query.setBool("is_faster_than", (entity, args) -> entity[0] > args.next().eval().getAsNumber());
        query.block();
        engine.scope().set("q", query);

        Assertions.assertEquals(2.5F, eval(engine, "q.speed"));
        Assertions.assertEquals(5.0F, eval(engine, "q.scaled_speed(2)"));
        Assertions.assertEquals(1.0F, eval(engine, "q.is_fast"));
        Assertions.assertEquals(0.0F, eval(engine, "q.is_faster_than(3)"));

        speed[0] = 4;
        Assertions.assertEquals(4.0F, eval(engine, "q.speed()"));
        Assertions.assertEquals(1.0F, eval(engine, "q.is_faster_than(3)"));
    }

    @Test
    public void typedSettersReportABlockedBinding() {
        QueryBinding<float[]> query = new QueryBinding<>(new float[]{1F});
        Assertions.assertTrue(query.setNumber("speed", entity -> entity[0]));
        Assertions.assertTrue(query.setNumber("scaled_speed", (entity, args) -> entity[0] * args.length()));
        Assertions.assertTrue(query.setBool("is_fast", entity -> entity[0] > 2));
        Assertions.assertTrue(query.setBool("is_faster_than", (entity, args) -> entity[0] > args.length()));

        query.block();
        Assertions.assertFalse(query.setNumber("speed", _ -> 2));
        Assertions.assertFalse(query.setNumber("scaled_speed", (_, _) -> 2));
        Assertions.assertFalse(query.setBool("is_fast", _ -> true));
        Assertions.assertFalse(query.setBool("is_faster_than", (_, _) -> true));
    }

    @Test
    public void queryBindingHandlesErrorsNullStringsConstantsAndUnknown() throws IOException {
        MolangInterpreter<String> engine = MolangLoader.createBaseEngine("sword");
        QueryBinding<String> query = new QueryBinding<>("sword");
        query.set("failing", (Function<String>) (ctx, args) -> {
            throw new IllegalStateException("boom");
        });
        query.set("null_val", (Function<String>) (ctx, args) -> null);
        query.set("item_name", (Function<String>) (ctx, args) -> Value.of(ctx.entity()));
        query.set("const_num", Value.of(42.0F));
        query.block();
        engine.scope().set("q", query);

        Assertions.assertEquals(0.0F, eval(engine, "q.failing"));
        Assertions.assertEquals(0.0F, eval(engine, "q.failing(1)"));
        Assertions.assertEquals(0.0F, eval(engine, "q.null_val"));
        Assertions.assertEquals(1.0F, eval(engine, "q.item_name == 'sword'"));
        Assertions.assertEquals(42.0F, eval(engine, "q.const_num"));
        Assertions.assertNull(query.getProperty("does_not_exist"));
    }

    private static float eval(MolangInterpreter<?> engine, String expr) throws IOException {
        try (MolangParser parser = MolangParser.parser(expr)) {
            return engine.eval(parser.parseAll());
        }
    }
}
