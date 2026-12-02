package com.zigythebird.playeranim.mixin.mc262Plus;

import com.zigythebird.playeranim.mixin.AbstractPalMixinPlugin;

public final class Pal262PlusMixinPlugin extends AbstractPalMixinPlugin {
    private static final boolean ACTIVE = classExists("net/minecraft/client/renderer/extract/LevelExtractor");

    @Override
    protected boolean isVersionActive() {
        return ACTIVE;
    }
}
