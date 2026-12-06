package com.zigythebird.playeranim.molang;

import com.google.j2objc.annotations.J2ObjCIncompatible;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import org.redlance.mocha.runtime.value.Function.Argument;
import org.redlance.mocha.runtime.value.Function.Arguments;

import java.util.function.Predicate;

/**
 * Reads the arguments a query takes after its fixed ones, as the names in {@code q.is_name_any('a', 'b')},
 * for queries set through {@link AvatarQueries}.
 */
@J2ObjCIncompatible
public final class QueryArguments {
    private QueryArguments() {
    }

    /**
     * Whether any argument not read yet, as a string, passes the test.
     */
    public static boolean anyString(Arguments args, Predicate<String> test) {
        for (Argument argument = args.next(); argument.expression() != null; argument = args.next()) {
            if (test.test(argument.eval().getAsString())) return true;
        }
        return false;
    }

    /**
     * Whether every argument not read yet, as a string, passes the test.
     */
    public static boolean allStrings(Arguments args, Predicate<String> test) {
        return !anyString(args, test.negate());
    }

    /**
     * Reads a string as a namespaced id, as {@code 'minecraft:pig'}, for the test. A string that is no id fails it.
     */
    public static Predicate<String> asId(Predicate<Identifier> test) {
        return string -> {
            Identifier id = Identifier.tryParse(string);
            return id != null && test.test(id);
        };
    }

    /**
     * Reads a string as the id of a tag in the registry, as {@code 'minecraft:swords'}, for the test.
     * A string that is no id fails it.
     */
    public static <T> Predicate<String> asTag(ResourceKey<? extends Registry<T>> registry, Predicate<TagKey<T>> test) {
        return asId(id -> test.test(TagKey.create(registry, id)));
    }
}
