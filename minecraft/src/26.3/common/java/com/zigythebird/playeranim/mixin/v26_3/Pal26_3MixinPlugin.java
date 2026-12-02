package com.zigythebird.playeranim.mixin.v26_3;

import com.zigythebird.playeranim.mixin.AbstractPalMixinPlugin;

public final class Pal26_3MixinPlugin extends AbstractPalMixinPlugin {
    private static final boolean ACTIVE = classExists("net/minecraft/client/player/FirstPersonHandsAndItems");

    @Override
    protected boolean isVersionActive() {
        return ACTIVE;
    }
}
