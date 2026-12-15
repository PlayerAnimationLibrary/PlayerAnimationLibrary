/*
 * MIT License
 *
 * Copyright (c) 2024 GeckoLib
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */

package com.zigythebird.playeranim.molang;

import com.google.j2objc.annotations.J2ObjCIncompatible;
import com.zigythebird.playeranim.PalVersionCompat;
import net.minecraft.SharedConstants;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.attribute.EnvironmentAttributeReader;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.dimension.DimensionType;

/**
 * The time of day and the moon, as Bedrock counts them: from midnight, while Minecraft's day clock starts at sunrise.
 * And the biome the avatar stands in, named and tagged by namespaced ids, as {@code 'minecraft:plains'}.
 */
@J2ObjCIncompatible
final class WorldQueries {
    // the day clock reads 0 at sunrise, a quarter day after midnight
    private static final int MIDNIGHT_TO_SUNRISE = SharedConstants.TICKS_PER_GAME_DAY / 4;

    private WorldQueries() {
    }

    static void register(AvatarQueries queries) {
        queries.setNumber("day", avatar -> (double) clockFromMidnight(avatar) / SharedConstants.TICKS_PER_GAME_DAY);
        queries.setBool("entity_biome_has_all_tags", (avatar, args) -> QueryArguments.allStrings(args, QueryArguments.asTag(Registries.BIOME, biome(avatar)::is)));
        queries.setBool("entity_biome_has_any_identifier", (avatar, args) -> QueryArguments.anyString(args, QueryArguments.asId(biome(avatar)::is)));
        queries.setBool("entity_biome_has_any_tags", (avatar, args) -> QueryArguments.anyString(args, QueryArguments.asTag(Registries.BIOME, biome(avatar)::is)));
        queries.setNumber("moon_brightness", avatar -> DimensionType.MOON_BRIGHTNESS_PER_PHASE[moonPhase(avatar)]);
        queries.setNumber("moon_phase", WorldQueries::moonPhase);
        queries.setNumber("time_of_day", avatar -> (double) Math.floorMod(clockFromMidnight(avatar), SharedConstants.TICKS_PER_GAME_DAY) / SharedConstants.TICKS_PER_GAME_DAY);
        queries.setNumber("time_stamp", avatar -> avatar.level().getGameTime());
    }

    private static long clockFromMidnight(Avatar avatar) {
        return avatar.level().getDefaultClockTime() + MIDNIGHT_TO_SUNRISE;
    }

    private static int moonPhase(Avatar avatar) {
        // Preview levels can skip the ClientLevel constructor that initializes the attributes.
        EnvironmentAttributeReader attributes = avatar.level().environmentAttributes();
        if (attributes == null) attributes = EnvironmentAttributeReader.EMPTY;
        return attributes.getValue(EnvironmentAttributes.MOON_PHASE, avatar.position()).index();
    }

    private static Holder<Biome> biome(Avatar avatar) {
        return PalVersionCompat.INSTANCE.getBiome(avatar.level(), avatar.blockPosition());
    }
}
