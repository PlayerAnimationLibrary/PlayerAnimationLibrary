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
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Leashable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;
import org.redlance.mocha.runtime.value.Function.Arguments;

import java.util.List;

/**
 * What the avatar rides, its riders and its leash. Rotations are world rotations in degrees, 0 without that entity;
 * a rider is picked by its index, the first one without it. Entity types are namespaced ids, as {@code 'minecraft:boat'}.
 */
@J2ObjCIncompatible
final class RidingQueries {
    private RidingQueries() {
    }

    static void register(AvatarQueries queries) {
        queries.setBool("has_player_rider", avatar -> avatar.hasPassenger(Player.class::isInstance));
        queries.setBool("has_rider", Entity::isVehicle);
        queries.setBool("is_leashed", avatar -> avatar instanceof Leashable leashable && leashable.isLeashed());
        queries.setBool("is_riding", Entity::isPassenger);
        queries.setBool("is_riding_any_entity_of_type", RidingQueries::isRidingAnyEntityOfType);
        queries.setInterpolated("ride_body_x_rotation", (avatar, partialTick) -> bodyXRotation(avatar.getVehicle(), partialTick));
        queries.setInterpolated("ride_body_y_rotation", (avatar, partialTick) -> bodyYRotation(avatar.getVehicle(), partialTick));
        queries.setInterpolated("ride_head_x_rotation", (avatar, partialTick) -> headXRotation(avatar.getVehicle(), partialTick));
        queries.setInterpolated("ride_head_y_rotation", (avatar, partialTick) -> headYRotation(avatar.getVehicle(), partialTick));
        queries.setInterpolated("rider_body_x_rotation", (avatar, args, partialTick) -> bodyXRotation(rider(avatar, args), partialTick));
        queries.setInterpolated("rider_body_y_rotation", (avatar, args, partialTick) -> bodyYRotation(rider(avatar, args), partialTick));
        queries.setInterpolated("rider_head_x_rotation", (avatar, args, partialTick) -> headXRotation(rider(avatar, args), partialTick));
        queries.setInterpolated("rider_head_y_rotation", (avatar, args, partialTick) -> headYRotation(rider(avatar, args), partialTick));
    }

    private static boolean isRidingAnyEntityOfType(Avatar avatar, Arguments args) {
        Entity vehicle = avatar.getVehicle();
        return vehicle != null && QueryArguments.anyString(args, QueryArguments.asId(vehicle.typeHolder()::is));
    }

    private static @Nullable Entity rider(Avatar avatar, Arguments args) {
        List<Entity> riders = avatar.getPassengers();
        int index = (int) args.next().eval().getAsNumber();
        return index >= 0 && index < riders.size() ? riders.get(index) : null;
    }

    // its view pitch, as body_x_rotation reads the avatar's own
    private static double bodyXRotation(@Nullable Entity entity, float partialTick) {
        return entity == null ? 0 : entity.getViewXRot(partialTick);
    }

    private static double bodyYRotation(@Nullable Entity entity, float partialTick) {
        return entity == null ? 0 : RotationQueries.bodyYRotation(entity, partialTick);
    }

    private static double headXRotation(@Nullable Entity entity, float partialTick) {
        return entity instanceof LivingEntity living ? living.getViewXRot(partialTick) : 0;
    }

    private static double headYRotation(@Nullable Entity entity, float partialTick) {
        return entity instanceof LivingEntity living ? living.getViewYRot(partialTick) : 0;
    }
}
