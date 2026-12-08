package com.zigythebird.playeranim.v26_3;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.zigythebird.playeranim.PalVersionCompat;
import com.zigythebird.playeranim.mc263Plus.AbstractPal263PlusCompat;
import com.zigythebird.playeranim.pre264.PalPre264VersionCompat;
import com.zigythebird.playeranim.pre264.Pre264TextureHandle;
import com.zigythebird.playeranim.util.AnimationImageTexture;
import com.zigythebird.playeranimcore.animation.AnimationImage;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;

import java.util.function.Supplier;

public final class Pal26_3VersionCompat extends AbstractPal263PlusCompat implements PalPre264VersionCompat {
    @Override
    public AnimationImageTexture registerAnimationImageTexture(TextureManager manager, Identifier id, AnimationImage image) {
        manager.register(id, new Texture(id::toString, image));
        return new Pre264TextureHandle(manager, id);
    }

    @Override
    public boolean isServiceActive() {
        return PalVersionCompat.is263Plus() && !PalVersionCompat.is264Plus();
    }

    private static final class Texture extends AbstractTexture {
        private Texture(Supplier<String> label, AnimationImage image) {
            GpuDevice device = RenderSystem.getDevice();
            this.texture = uploadRgbaTexture(device, label, image);
            try {
                this.sampler = RenderSystem.getSamplerCache().getRepeat(FilterMode.NEAREST);
                this.textureView = device.createTextureView(this.texture);
            } catch (Throwable t) {
                close();
                throw t;
            }
        }
    }
}
