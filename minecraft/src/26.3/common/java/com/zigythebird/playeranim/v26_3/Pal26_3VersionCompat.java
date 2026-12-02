package com.zigythebird.playeranim.v26_3;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.zigythebird.playeranim.PalVersionCompat;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.Entity;

import java.util.Map;
import java.util.function.Predicate;

public final class Pal26_3VersionCompat implements PalVersionCompat {
    @Override
    public Camera getMainCamera() {
        return Minecraft.getInstance().gameRenderer.mainCamera();
    }

    @Override
    public int getInvulnerableTime(Avatar avatar) {
        return avatar.getInvulnerableTime();
    }

    @Override
    public void rotateDegrees(PoseStack poseStack, Axis axis, float degrees) {
        poseStack.rotateDegrees(axis, degrees);
    }

    @Override
    public Map<Identifier, Resource> listResources(ResourceManager manager, String path, Predicate<Identifier> filter) {
        return manager.listResources(path, filter::test);
    }

    @Override
    public boolean isServiceActive() {
        try {
            Entity.class.getMethod("getInvulnerableTime");
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }
}
