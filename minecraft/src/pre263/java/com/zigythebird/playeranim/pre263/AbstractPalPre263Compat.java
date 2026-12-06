package com.zigythebird.playeranim.pre263;

import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.zigythebird.playeranim.PalVersionCompat;
import com.zigythebird.playeranim.animation.cmm.BoneModel;
import com.zigythebird.playeranim.util.AnimationImageTexture;
import com.zigythebird.playeranimcore.animation.AnimationImage;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemDisplayContext;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.function.Supplier;

public abstract class AbstractPalPre263Compat implements PalVersionCompat {
    protected static final int IMAGE_TEXTURE_USAGE = GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING;

    @Override
    public int getInvulnerableTime(Avatar avatar) {
        return avatar.invulnerableTime;
    }

    @Override
    public float getSwingAnimation(Avatar avatar, float partialTick) {
        return avatar.getAttackAnim(partialTick);
    }

    @Override
    public void rotateDegrees(PoseStack poseStack, Axis axis, float degrees) {
        poseStack.mulPose(axis.rotationDegrees(degrees));
    }

    @Override
    public Map<Identifier, Resource> listResources(ResourceManager manager, String path, Predicate<Identifier> filter) {
        return manager.listResources(path, filter);
    }

    @Override
    public AnimationImageTexture createAnimationImageTexture(Supplier<String> label, AnimationImage image) {
        GpuDevice device = RenderSystem.getDevice();
        return new Pre263Texture(device, uploadRgbaTexture(device, label, image));
    }

    protected abstract GpuTexture uploadRgbaTexture(GpuDevice device, Supplier<String> label, AnimationImage image);

    @Override
    public @Nullable BoneModel createAtlasQuadsModel(List<BakedQuad> quads) {
        if (quads.isEmpty()) return null;
        return (poseStack, submitNodeCollector, lightCoords, overlayCoords, outlineColor) -> submitNodeCollector.submitItem(
                poseStack, ItemDisplayContext.NONE, lightCoords, overlayCoords, outlineColor,
                BlockModelRenderState.EMPTY_TINTS, quads, ItemStackRenderState.FoilType.NONE
        );
    }

    protected static boolean isPre263() {
        try {
            Entity.class.getMethod("getInvulnerableTime");
            return false;
        } catch (NoSuchMethodException ignored) {
            return true;
        }
    }

    private static final class Pre263Texture extends AnimationImageTexture {
        private Pre263Texture(GpuDevice device, GpuTexture texture) {
            this.texture = texture;
            try {
                this.sampler = RenderSystem.getSamplerCache().getRepeat(FilterMode.NEAREST);
                this.textureView = device.createTextureView(texture);
            } catch (Throwable t) {
                close();
                throw t;
            }
        }
    }
}
