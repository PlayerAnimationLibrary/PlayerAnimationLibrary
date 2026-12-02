package com.zigythebird.playeranim.mixin.pre263;

import com.zigythebird.playeranim.mixin.AbstractPalMixinPlugin;

public final class PalPre263MixinPlugin extends AbstractPalMixinPlugin {
    private static final boolean ACTIVE = !classExists("net/minecraft/client/player/FirstPersonHandsAndItems");

    @Override
    protected boolean isVersionActive() {
        return ACTIVE;
    }
}
