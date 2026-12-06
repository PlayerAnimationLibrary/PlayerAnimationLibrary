package com.zigythebird.playeranim;

import com.google.j2objc.annotations.J2ObjCIncompatible;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.zigythebird.playeranim.animation.cmm.BoneModel;
import com.zigythebird.playeranim.util.AnimationImageTexture;
import com.zigythebird.playeranimcore.animation.AnimationImage;
import net.minecraft.client.Camera;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.entity.Avatar;
import org.jetbrains.annotations.ApiStatus;
import org.jspecify.annotations.Nullable;
import org.redlance.common.services.AdvancedService;
import org.redlance.common.services.ServiceUtils;

import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.function.Supplier;

@J2ObjCIncompatible
@ApiStatus.Internal
public interface PalVersionCompat extends AdvancedService {
    PalVersionCompat INSTANCE = ServiceUtils.loadService(PalVersionCompat.class);

    Camera getMainCamera();

    int getInvulnerableTime(Avatar avatar);

    // how far the avatar's arm swing has gone, 0 to 1
    float getSwingAnimation(Avatar avatar, float partialTick);

    void rotateDegrees(PoseStack poseStack, Axis axis, float degrees);

    Map<Identifier, Resource> listResources(ResourceManager manager, String path, Predicate<Identifier> filter);

    AnimationImageTexture createAnimationImageTexture(Supplier<String> label, AnimationImage image);

    @Nullable BoneModel createAtlasQuadsModel(List<BakedQuad> quads);
}
