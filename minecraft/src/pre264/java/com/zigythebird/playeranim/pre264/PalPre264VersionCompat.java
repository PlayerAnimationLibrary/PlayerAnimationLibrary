package com.zigythebird.playeranim.pre264;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.zigythebird.playeranim.PalVersionCompat;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.commands.arguments.UuidArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;

import java.util.UUID;
import java.util.function.Supplier;

public interface PalPre264VersionCompat extends PalVersionCompat {
    @Override
    default ArgumentType<Identifier> identifierArgument() {
        return IdentifierArgument.id();
    }

    @Override
    default ArgumentType<UUID> uuidArgument() {
        return UuidArgument.uuid();
    }

    @Override
    default ArgumentType<Integer> integerArgument(int min, int max) {
        return IntegerArgumentType.integer(min, max);
    }

    @Override
    default int getInteger(CommandContext<?> context, String name) {
        return IntegerArgumentType.getInteger(context, name);
    }

    @Override
    default <T> SuggestionProvider<T> suggestResources(Supplier<Iterable<Identifier>> resources) {
        return (_, builder) -> SharedSuggestionProvider.suggestResource(resources.get(), builder);
    }

    @Override
    default Holder<Biome> getBiome(Level level, BlockPos pos) {
        return level.getBiome(pos);
    }
}
