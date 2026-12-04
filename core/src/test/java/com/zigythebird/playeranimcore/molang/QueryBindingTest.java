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
