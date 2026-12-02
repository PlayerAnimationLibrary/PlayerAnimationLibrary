package com.zigythebird.playeranim.pre263;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.zigythebird.playeranim.PalVersionCompat;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.Entity;

import java.util.Map;
import java.util.function.Predicate;

public abstract class AbstractPalPre263Compat implements PalVersionCompat {
    @Override
    public int getInvulnerableTime(Avatar avatar) {
        return avatar.invulnerableTime;
    }

    @Override
    public void rotateDegrees(PoseStack poseStack, Axis axis, float degrees) {
        poseStack.mulPose(axis.rotationDegrees(degrees));
    }

    @Override
    public Map<Identifier, Resource> listResources(ResourceManager manager, String path, Predicate<Identifier> filter) {
        return manager.listResources(path, filter);
    }

    protected static boolean isPre263() {
        try {
            Entity.class.getMethod("getInvulnerableTime");
            return false;
        } catch (Throwable ignored) {
            return true;
        }
    }
}
