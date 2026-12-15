package com.zigythebird.playeranimcore.molang;

import com.zigythebird.playeranimcore.PlayerAnimLib;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.redlance.mocha.parser.ast.Expression;
import org.redlance.mocha.runtime.ExecutionContext;
import org.redlance.mocha.runtime.value.Function;
import org.redlance.mocha.runtime.value.MutableObjectBinding;
import org.redlance.mocha.runtime.value.NumberValue;
import org.redlance.mocha.runtime.value.ObjectProperty;
import org.redlance.mocha.runtime.value.Value;

import java.util.function.BiPredicate;
import java.util.function.Predicate;
import java.util.function.ToDoubleBiFunction;
import java.util.function.ToDoubleFunction;

public class QueryBinding<T> extends MutableObjectBinding implements ExecutionContext<T> {
    private final T entity;

    public QueryBinding(T entity) {
        this.entity = entity;
    }

    /**
     * Sets a query that gives a number about the entity, as {@code q.anim_time}.
     *
     * @return whether it was set: {@code false} once the binding is blocked
     */
    public boolean setNumber(String name, ToDoubleFunction<T> query) {
        return set(name, (Function<T>) (context, _) -> NumberValue.of(query.applyAsDouble(context.entity())));
    }

    /**
     * Sets a query that gives a number from the entity and its arguments, as {@code q.count(1, 2, 3)}.
     *
     * @return whether it was set: {@code false} once the binding is blocked
     */
    public boolean setNumber(String name, ToDoubleBiFunction<T, Function.Arguments> query) {
        return set(name, (Function<T>) (context, arguments) -> NumberValue.of(query.applyAsDouble(context.entity(), arguments)));
    }

    /**
     * Sets a query that tells whether something holds for the entity, as {@code q.is_on_ground}.
     *
     * @return whether it was set: {@code false} once the binding is blocked
     */
    public boolean setBool(String name, Predicate<T> query) {
        return set(name, (Function<T>) (context, _) -> Value.of(query.test(context.entity())));
    }

    /**
     * Sets a query that tells whether something holds for the entity and its arguments, as {@code q.in_range(5, 1, 10)}.
     *
     * @return whether it was set: {@code false} once the binding is blocked
     */
    public boolean setBool(String name, BiPredicate<T, Function.Arguments> query) {
        return set(name, (Function<T>) (context, arguments) -> Value.of(query.test(context.entity(), arguments)));
    }

    @Override
    public boolean set(@NotNull String name, @Nullable Value value) {
        if (blocked()) return false;

        // Capture a bare query's current value. Otherwise v.x = v.x wraps it again on every frame.
        return super.set(name, value instanceof BoundFunction<?> query ? query.evaluateProperty() : value);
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
            } catch (Exception ex) {
                PlayerAnimLib.LOGGER.warn("Failed to evaluate function property '{}'", this.name, ex);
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
