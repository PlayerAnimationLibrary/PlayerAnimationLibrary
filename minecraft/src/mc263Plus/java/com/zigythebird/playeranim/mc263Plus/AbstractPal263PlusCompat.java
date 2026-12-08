package com.zigythebird.playeranim.mc263Plus;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.zigythebird.playeranim.PalVersionCompat;
import com.zigythebird.playeranim.animation.cmm.BoneModel;
import com.zigythebird.playeranimcore.animation.AnimationImage;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.ItemQuads;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.item.ItemDisplayContext;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.function.Supplier;

public abstract class AbstractPal263PlusCompat implements PalVersionCompat {
    protected static GpuTexture uploadRgbaTexture(GpuDevice device, Supplier<String> label, AnimationImage image) {
        GpuTexture texture = device.createTexture(
                label,
                GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING,
                GpuFormat.RGBA8_UNORM,
                image.width(),
                image.height(),
                1,
                1
        );
        try {
            device.createCommandEncoder().writeToTexture(texture, image.pixels(), 0, 0, 0, 0, image.width(), image.height());
            return texture;
        } catch (Throwable t) {
            texture.close();
            throw t;
        }
    }

    @Override
    public Camera getMainCamera() {
        return Minecraft.getInstance().gameRenderer.mainCamera();
    }

    @Override
    public int getInvulnerableTime(Avatar avatar) {
        return avatar.getInvulnerableTime();
    }

    @Override
    public float getSwingAnimation(Avatar avatar, float partialTick) {
        return avatar.getSwingAnimation(partialTick);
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
    public @Nullable BoneModel createAtlasQuadsModel(List<BakedQuad> quads) {
        ItemQuads itemQuads = ItemQuads.split(quads);
        if (itemQuads.isEmpty()) return null;
        return (poseStack, submitNodeCollector, lightCoords, overlayCoords, outlineColor) -> submitNodeCollector.submitItem(
                poseStack, ItemDisplayContext.NONE, lightCoords, overlayCoords, outlineColor,
                BlockModelRenderState.EMPTY_TINTS, itemQuads, ItemStackRenderState.FoilType.NONE
        );
    }
}
