package com.zigythebird.playeranim;

import com.google.j2objc.annotations.J2ObjCIncompatible;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Camera;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.entity.Avatar;
import org.jetbrains.annotations.ApiStatus;
import org.redlance.common.services.AdvancedService;
import org.redlance.common.services.ServiceUtils;

import java.util.Map;
import java.util.function.Predicate;

@J2ObjCIncompatible
@ApiStatus.Internal
public interface PalVersionCompat extends AdvancedService {
    PalVersionCompat INSTANCE = ServiceUtils.loadService(PalVersionCompat.class);

    Camera getMainCamera();

    int getInvulnerableTime(Avatar avatar);

    void rotateDegrees(PoseStack poseStack, Axis axis, float degrees);

    Map<Identifier, Resource> listResources(ResourceManager manager, String path, Predicate<Identifier> filter);
}
