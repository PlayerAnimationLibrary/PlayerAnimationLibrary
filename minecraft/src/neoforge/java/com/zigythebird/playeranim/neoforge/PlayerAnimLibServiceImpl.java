package com.zigythebird.playeranim.neoforge;

import com.google.j2objc.annotations.J2ObjCIncompatible;
import com.zigythebird.playeranim.PlayerAnimLibService;
import net.neoforged.fml.loading.FMLLoader;
import net.neoforged.neoforgespi.locating.IModFile;

import java.util.Optional;

@J2ObjCIncompatible
public final class PlayerAnimLibServiceImpl implements PlayerAnimLibService {
    @Override
    public boolean isServiceActive() {
        try {
            Class.forName("net.neoforged.fml.loading.FMLLoader");
            return true;
        } catch (Exception th) {
            return false;
        }
    }

    @Override
    public boolean isModLoaded(String id) {
        return FMLLoader.getCurrent().getLoadingModList().getModFileById(id) != null;
    }

    @Override
    public Optional<String> getContainingModId(String id) {
        return Optional.ofNullable(FMLLoader.getCurrent().getLoadingModList().getModFileById(id))
                .map(info -> info.getFile().getDiscoveryAttributes().parent())
                .map(IModFile::getId);
    }
}
