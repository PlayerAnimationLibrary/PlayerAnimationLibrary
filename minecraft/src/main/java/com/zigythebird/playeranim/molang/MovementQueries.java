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
import net.minecraft.SharedConstants;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.redlance.mocha.runtime.value.Function.Arguments;

/**
 * How the avatar moves. ground_speed and vertical_speed are in blocks per second, from the distance it moved in the
 * last tick, as in Bedrock. Axis arguments are 0 x, 1 y, 2 z.
 */
@J2ObjCIncompatible
final class MovementQueries {
    private MovementQueries() {
    }

    static void register(AvatarQueries queries) {
        // the client learns the abilities of the local player alone, and of the others only their game mode
        queries.setBool("can_fly", avatar -> avatar instanceof Player player && (player.getAbilities().mayfly || player.isCreative() || player.isSpectator()));
        queries.setNumber("ground_speed", avatar -> avatar.position().distanceTo(avatar.oldPosition()) * SharedConstants.TICKS_PER_SECOND);
        queries.setBool("has_collision", avatar -> !avatar.noPhysics);
        queries.setBool("has_gravity", avatar -> !avatar.isNoGravity());
        queries.setBool("is_crawling", Entity::isVisuallyCrawling);
        queries.setBool("is_gliding", LivingEntity::isFallFlying);
        queries.setBool("is_levitating", avatar -> avatar.hasEffect(MobEffects.LEVITATION));
        queries.setBool("is_on_ground", Entity::onGround);
        queries.setBool("is_sprinting", Entity::isSprinting);
        queries.setBool("is_swimming", Entity::isSwimming);
        queries.setBool("is_wall_climbing", LivingEntity::onClimbable);
        queries.setInterpolated("limb_swing", MovementQueries::walkPosition);
        queries.setInterpolated("limb_swing_amount", MovementQueries::walkSpeed);
        // Bedrock's vanilla player swings its limbs by these as Java's by the walk animation: cos(distance * 38.17°) * speed
        queries.setInterpolated("modified_distance_moved", MovementQueries::walkPosition);
        queries.setInterpolated("modified_move_speed", MovementQueries::walkSpeed);
        queries.setNumber("movement_direction", MovementQueries::movementDirection);
        queries.setInterpolated("position", (avatar, args, partialTick) -> axis(avatar.getPosition(partialTick), args));
        queries.setNumber("position_delta", (avatar, args) -> axis(avatar.getDeltaMovement(), args));
        queries.setInterpolated("swim_amount", LivingEntity::getSwimAmount);
        queries.setNumber("vertical_speed", avatar -> (avatar.getY() - avatar.yo) * SharedConstants.TICKS_PER_SECOND);
        queries.setNumber("yaw_speed", avatar -> avatar.getYRot() - avatar.yRotO);
    }

    private static double walkPosition(Avatar avatar, float partialTick) {
        return avatar.walkAnimation.position(partialTick);
    }

    private static double walkSpeed(Avatar avatar, float partialTick) {
        return avatar.walkAnimation.speed(partialTick);
    }

    // one axis of the normalized motion, so (0, -1, 0) at rest as gravity pulls
    private static double movementDirection(Avatar avatar, Arguments arguments) {
        return axis(avatar.getDeltaMovement().normalize(), arguments);
    }

    // the component on the axis the argument names
    private static double axis(Vec3 vector, Arguments arguments) {
        return switch ((int) arguments.next().eval().getAsNumber()) {
            case 0 -> vector.x;
            case 1 -> vector.y;
            case 2 -> vector.z;
            default -> 0;
        };
    }
}
