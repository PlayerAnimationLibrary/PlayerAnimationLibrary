package com.zigythebird.playeranim.v26_1;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.TextureFormat;
import com.zigythebird.playeranim.pre263.AbstractPalPre263Compat;
import com.zigythebird.playeranimcore.animation.AnimationImage;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;

import java.util.function.Supplier;

public final class Pal26_1VersionCompat extends AbstractPalPre263Compat {
    @Override
    public Camera getMainCamera() {
        return Minecraft.getInstance().gameRenderer.getMainCamera();
    }

    @Override
    protected GpuTexture uploadRgbaTexture(GpuDevice device, Supplier<String> label, AnimationImage image) {
        GpuTexture texture = device.createTexture(label, IMAGE_TEXTURE_USAGE, TextureFormat.RGBA8, image.width(), image.height(), 1, 1);
        try {
            device.createCommandEncoder().writeToTexture(texture, image.pixels(), NativeImage.Format.RGBA, 0, 0, 0, 0, image.width(), image.height());
            return texture;
        } catch (Throwable t) {
            texture.close();
            throw t;
        }
    }

    @Override
    public boolean isServiceActive() {
        return isPre263()
                && getClass().getClassLoader().getResource("net/minecraft/client/renderer/extract/LevelExtractor.class") == null;
    }
}
