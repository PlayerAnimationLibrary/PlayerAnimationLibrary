package com.zigythebird.playeranim.util;

import com.mojang.blaze3d.systems.RenderSystem;
import com.zigythebird.playeranim.PalVersionCompat;
import com.zigythebird.playeranimcore.animation.AnimationImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;

/**
 * Handle to an {@link AnimationImage} texture registered with Minecraft's {@link TextureManager},
 * uploaded directly from memory. The memory stays the image's: closing frees only the texture on the GPU.
 */
public interface AnimationImageTexture extends AutoCloseable {
    Identifier id();

    @Override
    void close();

    static AnimationImageTexture register(Identifier id, AnimationImage image) {
        return register(Minecraft.getInstance().getTextureManager(), id, image);
    }

    static AnimationImageTexture register(TextureManager manager, Identifier id, AnimationImage image) {
        RenderSystem.assertOnRenderThread();
        return PalVersionCompat.INSTANCE.registerAnimationImageTexture(manager, id, image);
    }
}
