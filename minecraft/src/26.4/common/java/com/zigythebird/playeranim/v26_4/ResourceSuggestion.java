package com.zigythebird.playeranim.v26_4;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.commands.suggestions.SerializableCustomSuggestion;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.NullMarked;

import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

@NullMarked
final class ResourceSuggestion implements SerializableCustomSuggestion {
    private final Supplier<Iterable<Identifier>> resources;
    private final Type<ResourceSuggestion> type;

    ResourceSuggestion(Supplier<Iterable<Identifier>> resources) {
        this.resources = resources;
        this.type = SerializableCustomSuggestion.singletonType(this);
    }

    @Override
    public Type<ResourceSuggestion> type() {
        return this.type;
    }

    @Override
    public CompletableFuture<Suggestions> generate(CommandContext<? extends SuggestionContext> context, SuggestionsBuilder builder) {
        return SuggestionContext.suggestResource(this.resources.get(), builder);
    }
}
