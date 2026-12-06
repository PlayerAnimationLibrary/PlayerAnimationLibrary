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
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.ClientAvatarEntity;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.LivingEntity;
import org.redlance.mocha.runtime.value.Function.Arguments;

/**
 * How the avatar is seen: the camera, the client and the model. Distances are in blocks, the camera's rotations in
 * degrees by axis: 0 x, 1 y.
 */
@J2ObjCIncompatible
final class RenderQueries {
    private RenderQueries() {
    }

    static void register(AvatarQueries queries) {
        queries.setNumber("actor_count", _ -> Minecraft.getInstance().levelRenderer.levelRenderState.entityRenderStates.size());
        queries.setInterpolated("camera_distance_range_lerp", RenderQueries::cameraDistanceProgress);
        queries.setNumber("camera_rotation", (_, args) -> cameraRotation(args));
        queries.setNumber("client_max_render_distance", _ -> Minecraft.getInstance().options.renderDistance().get());
        queries.setNumber("delta_time", _ -> Minecraft.getInstance().getDeltaTracker().getRealtimeDeltaTicks() / SharedConstants.TICKS_PER_SECOND);
        queries.setInterpolated("distance_from_camera", RenderQueries::distanceFromCamera);
        queries.setBool("has_cape", avatar -> avatar instanceof ClientAvatarEntity client && client.getSkin().cape() != null);
        // the local player's camera, while variable and context.is_first_person read the first-person render pass
        queries.setBool("is_first_person", avatar -> isLocalPlayer(avatar) && Minecraft.getInstance().options.getCameraType() == CameraType.FIRST_PERSON);
        queries.setBool("is_local_player", RenderQueries::isLocalPlayer);
        queries.setInterpolated("lod_index", RenderQueries::lodIndex);
        queries.setNumber("model_scale", LivingEntity::getScale);
        queries.setNumber("scale", LivingEntity::getScale);
    }

    private static boolean isLocalPlayer(Avatar avatar) {
        return avatar instanceof AbstractClientPlayer player && player.isLocalPlayer();
    }

    // the camera and the avatar, both at the frame's partial tick
    private static double distanceFromCamera(Avatar avatar, float partialTick) {
        return PalVersionCompat.INSTANCE.getMainCamera().position().distanceTo(avatar.getPosition(partialTick));
    }

    // from 0 at the first distance to 1 at the second, clamped; the order counts, so (20, 10) is 0 at 20 and beyond
    private static double cameraDistanceProgress(Avatar avatar, Arguments args, float partialTick) {
        float from = args.next().eval().getAsNumber();
        float to = args.next().eval().getAsNumber();
        return Mth.clampedMap(distanceFromCamera(avatar, partialTick), from, to, 0, 1);
    }

    private static double cameraRotation(Arguments args) {
        Camera camera = PalVersionCompat.INSTANCE.getMainCamera();
        return switch ((int) args.next().eval().getAsNumber()) {
            case 0 -> camera.xRot();
            case 1 -> camera.yRot();
            default -> 0;
        };
    }

    // how many of the distances, nearest first, the avatar is at or beyond: the index of its band
    private static double lodIndex(Avatar avatar, Arguments args, float partialTick) {
        double distance = distanceFromCamera(avatar, partialTick);
        int band = 0;
        while (band < args.length() && distance >= args.next().eval().getAsNumber()) {
            band++;
        }
        return band;
    }
}
