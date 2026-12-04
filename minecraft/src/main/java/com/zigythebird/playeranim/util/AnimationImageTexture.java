package com.zigythebird.playeranim.util;

import com.mojang.blaze3d.systems.RenderSystem;
import com.zigythebird.playeranim.PalVersionCompat;
import com.zigythebird.playeranimcore.animation.AnimationImage;
import net.minecraft.client.renderer.texture.AbstractTexture;

import java.util.function.Supplier;

/**
 * A texture uploaded from the memory of an animation image, a bone texture or an icon.
 * The memory stays the image's: closing the texture frees only the texture on the GPU.
 */
public abstract class AnimationImageTexture extends AbstractTexture {
    protected AnimationImageTexture() {
    }

    public static AnimationImageTexture create(Supplier<String> label, AnimationImage image) {
        RenderSystem.assertOnRenderThread();
        return PalVersionCompat.INSTANCE.createAnimationImageTexture(label, image);
    }
}
