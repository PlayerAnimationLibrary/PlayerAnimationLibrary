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
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/**
 * Where the avatar's body and head face, in degrees, and its facing as Bedrock's direction codes:
 * down 0, up 1, north 2, south 3, west 4, east 5, none 6.
 */
@J2ObjCIncompatible
final class RotationQueries {
    private RotationQueries() {
    }

    static void register(AvatarQueries queries) {
        queries.setInterpolated("body_x_rotation", Entity::getViewXRot);
        queries.setInterpolated("body_y_rotation", RotationQueries::bodyYRotation);
        queries.setNumber("cardinal_facing", avatar -> avatar.getDirection().get3DDataValue());
        queries.setNumber("cardinal_facing_2d", RotationQueries::horizontalFacing);
        queries.setNumber("cardinal_player_facing", avatar -> avatar.getDirection().ordinal());
        queries.setInterpolated("head_x_rotation", Entity::getViewXRot);
        queries.setInterpolated("head_y_rotation", Entity::getViewYRot);
        queries.setNumber("sleep_rotation", RotationQueries::sleepRotation);
    }

    // a living entity's body yaw, any other entity's view yaw
    static double bodyYRotation(Entity entity, float partialTick) {
        return entity instanceof LivingEntity living
                ? Mth.lerp(partialTick, living.yBodyRotO, living.yBodyRot)
                : entity.getViewYRot(partialTick);
    }

    private static int horizontalFacing(Avatar avatar) {
        int facing = avatar.getDirection().get3DDataValue();
        return facing < 2 ? 6 : facing;
    }

    private static double sleepRotation(Avatar avatar) {
        Direction bed = avatar.getBedOrientation();
        return bed == null ? 0 : bed.toYRot();
    }
}
