package com.zigythebird.playeranim.v26_1;

import com.zigythebird.playeranim.pre263.AbstractPalPre263Compat;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;

public final class Pal26_1VersionCompat extends AbstractPalPre263Compat {
    @Override
    public Camera getMainCamera() {
        return Minecraft.getInstance().gameRenderer.getMainCamera();
    }

    @Override
    public boolean isServiceActive() {
        return isPre263()
                && getClass().getClassLoader().getResource("net/minecraft/client/renderer/extract/LevelExtractor.class") == null;
    }
}
