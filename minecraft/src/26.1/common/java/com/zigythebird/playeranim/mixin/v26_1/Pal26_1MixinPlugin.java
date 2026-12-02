package com.zigythebird.playeranim.mixin.v26_1;

import com.zigythebird.playeranim.mixin.AbstractPalMixinPlugin;

public final class Pal26_1MixinPlugin extends AbstractPalMixinPlugin {
    private static final boolean ACTIVE = !classExists("net/minecraft/client/renderer/extract/LevelExtractor");

    @Override
    protected boolean isVersionActive() {
        return ACTIVE;
    }
}
