package com.zigythebird.playeranim.molang;

import com.google.j2objc.annotations.J2ObjCIncompatible;
import com.zigythebird.playeranim.animation.PlayerAnimationController;
import com.zigythebird.playeranimcore.animation.AnimationController;
import com.zigythebird.playeranimcore.molang.QueryBinding;
import net.minecraft.world.entity.Avatar;
import org.redlance.mocha.runtime.value.Function.Arguments;

import java.util.function.BiPredicate;
import java.util.function.Predicate;
import java.util.function.ToDoubleBiFunction;
import java.util.function.ToDoubleFunction;

/**
 * Sets queries, or the engine's variables, that read the avatar a controller animates, as Bedrock's read the entity.
 * PAL's own are set through it, and an addon can set its own the same way from
 * {@link com.zigythebird.playeranimcore.event.MolangEvent}: {@code new AvatarQueries(queryBinding).setBool(...)}.
 * The binding must belong to a {@link PlayerAnimationController}.
 */
@J2ObjCIncompatible
public final class AvatarQueries {
    private final QueryBinding<AnimationController> binding;

    /**
     * @param binding {@code query} or {@code variable} of a {@link PlayerAnimationController}'s engine, as
     *                {@link com.zigythebird.playeranimcore.event.MolangEvent} passes them
     */
    public AvatarQueries(QueryBinding<AnimationController> binding) {
        this.binding = binding;
    }

    /**
     * Sets PAL's queries and variables on the avatar.
     */
    public static void register(QueryBinding<AnimationController> queryBinding, QueryBinding<AnimationController> variableBinding) {
        AvatarQueries queries = new AvatarQueries(queryBinding);
        WorldQueries.register(queries);
        MovementQueries.register(queries);
        RotationQueries.register(queries);
        StateQueries.register(queries);
        EquipmentQueries.register(queries);
        RidingQueries.register(queries);
        RenderQueries.register(queries);
        PlayerVariables.register(new AvatarQueries(variableBinding));
    }

    /**
     * Sets a query that tells whether something holds for the avatar, as {@code q.is_on_ground}.
     *
     * @return whether it was set: {@code false} once the binding is blocked
     */
    public boolean setBool(String name, Predicate<Avatar> query) {
        return this.binding.setBool(name, controller -> query.test(avatar(controller)));
    }

    /**
     * Sets a query that tells whether something holds for the avatar and its arguments, as {@code q.is_item_equipped('off_hand')}.
     *
     * @return whether it was set: {@code false} once the binding is blocked
     */
    public boolean setBool(String name, BiPredicate<Avatar, Arguments> query) {
        return this.binding.setBool(name, (controller, arguments) -> query.test(avatar(controller), arguments));
    }

    /**
     * Sets a query that gives a number about the avatar, as {@code q.health}.
     *
     * @return whether it was set: {@code false} once the binding is blocked
     */
    public boolean setNumber(String name, ToDoubleFunction<Avatar> query) {
        return this.binding.setNumber(name, controller -> query.applyAsDouble(avatar(controller)));
    }

    /**
     * Sets a query that gives a number from the avatar and its arguments, as {@code q.movement_direction(1)}.
     *
     * @return whether it was set: {@code false} once the binding is blocked
     */
    public boolean setNumber(String name, ToDoubleBiFunction<Avatar, Arguments> query) {
        return this.binding.setNumber(name, (controller, arguments) -> query.applyAsDouble(avatar(controller), arguments));
    }

    /**
     * Sets a query that gives a number moving between game ticks, read at the partial tick of the frame being rendered,
     * as {@code q.head_x_rotation}.
     *
     * @return whether it was set: {@code false} once the binding is blocked
     */
    public boolean setInterpolated(String name, Interpolated query) {
        return this.binding.setNumber(name, controller -> query.get(avatar(controller), controller.getAnimationData().getPartialTick()));
    }

    /**
     * Like {@link #setInterpolated(String, Interpolated)}, for a number that also depends on the query's arguments,
     * as {@code q.position(1)}.
     *
     * @return whether it was set: {@code false} once the binding is blocked
     */
    public boolean setInterpolated(String name, InterpolatedWithArguments query) {
        return this.binding.setNumber(name, (controller, arguments) -> query.get(avatar(controller), arguments, controller.getAnimationData().getPartialTick()));
    }

    // read on every evaluation: the queries are set while the controller is constructed, before it sets its avatar
    private static Avatar avatar(AnimationController controller) {
        return ((PlayerAnimationController) controller).getAvatar();
    }

    /**
     * A query that gives a number about the avatar at the partial tick of the frame being rendered, as
     * {@link com.zigythebird.playeranimcore.animation.AnimationData#getPartialTick()} gives it.
     */
    @FunctionalInterface
    public interface Interpolated {
        double get(Avatar avatar, float partialTick);
    }

    /**
     * Like {@link Interpolated}, for a number that also depends on the query's arguments.
     */
    @FunctionalInterface
    public interface InterpolatedWithArguments {
        double get(Avatar avatar, Arguments arguments, float partialTick);
    }
}
