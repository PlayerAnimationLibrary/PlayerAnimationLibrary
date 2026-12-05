package com.zigythebird.playeranim.fabric;

import com.google.j2objc.annotations.J2ObjCIncompatible;
import com.zigythebird.playeranim.PlayerAnimLibService;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;

import java.util.Optional;

@J2ObjCIncompatible
public final class PlayerAnimLibServiceImpl implements PlayerAnimLibService {
    @Override
    public boolean isServiceActive() {
        try {
            Class.forName("net.fabricmc.loader.api.FabricLoader");
            return true;
        } catch (Exception th) {
            return false;
        }
    }

    @Override
    public boolean isModLoaded(String id) {
        return FabricLoader.getInstance().isModLoaded(id);
    }

    @Override
    public Optional<String> getContainingModId(String id) {
        return FabricLoader.getInstance().getModContainer(id)
                .flatMap(ModContainer::getContainingMod)
                .map(mod -> mod.getMetadata().getId());
    }
}
