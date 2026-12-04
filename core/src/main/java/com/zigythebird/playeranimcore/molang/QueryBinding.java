package com.zigythebird.playeranimcore.molang;

import com.zigythebird.playeranimcore.PlayerAnimLib;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.redlance.mocha.parser.ast.Expression;
import org.redlance.mocha.runtime.ExecutionContext;
import org.redlance.mocha.runtime.value.Function;
import org.redlance.mocha.runtime.value.MutableObjectBinding;
import org.redlance.mocha.runtime.value.ObjectProperty;
import org.redlance.mocha.runtime.value.Value;

public class QueryBinding<T> extends MutableObjectBinding implements ExecutionContext<T> {
    private final T entity;

    public QueryBinding(T entity) {
        this.entity = entity;
    }

    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public @Nullable ObjectProperty getProperty(@NotNull String name) {
        ObjectProperty property = super.getProperty(name);
        if (property == null) return null;

        if (property.value() instanceof Function function && !property.constant()) {
            return ObjectProperty.property(new BoundFunction<>(this, function, name), false);
        }

        return property;
    }

    @Override
    public T entity() {
        return this.entity;
    }

    @Override
    public @Nullable Value eval(@NotNull Expression expression) {
        throw new UnsupportedOperationException();
    }

    @Override
    public @Nullable Object flag() {
        throw new UnsupportedOperationException();
    }

    @Override
    public void flag(@Nullable Object flag) {
        throw new UnsupportedOperationException();
    }

    /**
     * Wraps a query {@link Function} so it can be both invoked with arguments ({@code q.is_item_equipped('off_hand')})
     * and read as a bare property without parentheses ({@code q.is_item_equipped}), matching Bedrock Molang.
     */
    private record BoundFunction<T>(QueryBinding<T> binding, Function<T> delegate, String name) implements Function<T> {
        @Override
        public @Nullable Value evaluate(@NotNull ExecutionContext<T> context, @NotNull Arguments arguments) {
            try {
                return this.delegate.evaluate(context, arguments);
            } catch (Throwable th) {
                PlayerAnimLib.LOGGER.warn("Failed to evaluate function property '{}'", this.name, th);
                return Value.nil();
            }
        }

        private Value evaluateProperty() {
            Value result = evaluate(this.binding, Arguments.empty());
            return result == null ? Value.nil() : result;
        }

        @Override
        public float getAsNumber() {
            return evaluateProperty().getAsNumber();
        }

        @Override
        public boolean getAsBoolean() {
            return evaluateProperty().getAsBoolean();
        }

        @Override
        public @NotNull String getAsString() {
            return evaluateProperty().getAsString();
        }
    }
}
