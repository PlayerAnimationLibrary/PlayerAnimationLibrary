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

package com.zigythebird.playeranimcore.molang;

import com.zigythebird.playeranimcore.animation.AnimationController;

/**
 * Queries on the animation controller and the frame it animates.
 */
final class AnimationQueries {
    private AnimationQueries() {
    }

    static void register(QueryBinding<AnimationController> queries) {
        // a controller plays one animation at a time, so any and all of them have played through when it has
        queries.setBool("all_animations_finished", AnimationController::hasPlayedThrough);
        queries.setNumber("anim_time", AnimationController::getAnimationTime);
        queries.setBool("any_animation_finished", AnimationController::hasPlayedThrough);
        queries.setNumber("controller_speed", AnimationController::getAnimationSpeed);
        queries.setNumber("frame_alpha", controller -> controller.getAnimationData().getPartialTick());
        queries.setBool("is_moving", controller -> controller.getAnimationData().isMoving());
    }

    // variable.is_first_person and context.is_first_person: whether the frame is the first-person pass,
    // while query.is_first_person reads the local player's camera
    static void registerFirstPerson(QueryBinding<AnimationController> binding) {
        binding.setBool("is_first_person", controller -> controller.getAnimationData().isFirstPersonPass());
    }
}
