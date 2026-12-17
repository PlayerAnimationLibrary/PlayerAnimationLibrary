package com.zigythebird.playeranim;

import com.google.j2objc.annotations.J2ObjCIncompatible;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.math.Axis;
import com.zigythebird.playeranim.animation.cmm.BoneModel;
import com.zigythebird.playeranim.util.AnimationImageTexture;
import com.zigythebird.playeranimcore.animation.AnimationImage;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import org.jetbrains.annotations.ApiStatus;
import org.jspecify.annotations.Nullable;
import org.redlance.common.services.AdvancedService;
import org.redlance.common.services.ServiceUtils;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.function.Supplier;

@J2ObjCIncompatible
@ApiStatus.Internal
public interface PalVersionCompat extends AdvancedService {
    PalVersionCompat INSTANCE = ServiceUtils.loadService(PalVersionCompat.class);

    private static boolean hasClass(String resource) {
        return PalVersionCompat.class.getClassLoader().getResource(resource) != null;
    }

    static boolean is262Plus() {
        return hasClass("net/minecraft/server/MinecraftServer$MultiplayerScope.class");
    }

    static boolean is263Plus() {
        return hasClass("net/minecraft/core/PositionAndRotation.class");
    }

    static boolean is264Plus() {
        return hasClass("net/minecraft/commands/CommandBox.class");
    }

    Camera getMainCamera();

    int getInvulnerableTime(Avatar avatar);

    // how far the avatar's arm swing has gone, 0 to 1
    float getSwingAnimation(Avatar avatar, float partialTick);

    void rotateDegrees(PoseStack poseStack, Axis axis, float degrees);

    Map<Identifier, Resource> listResources(ResourceManager manager, String path, Predicate<Identifier> filter);

    AnimationImageTexture registerAnimationImageTexture(TextureManager manager, Identifier id, AnimationImage image);

    ArgumentType<Identifier> identifierArgument();

    ArgumentType<UUID> uuidArgument();

    ArgumentType<Integer> integerArgument(int min, int max);

    int getInteger(CommandContext<?> context, String name);

    <T> SuggestionProvider<T> suggestResources(Supplier<Iterable<Identifier>> resources);

    Holder<Biome> getBiome(Level level, BlockPos pos);

    @Nullable BoneModel createAtlasQuadsModel(List<BakedQuad> quads);
}
