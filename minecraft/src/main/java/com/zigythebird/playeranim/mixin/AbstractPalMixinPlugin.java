package com.zigythebird.playeranim.mixin;

import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;
import org.spongepowered.asm.service.MixinService;

import java.io.InputStream;
import java.util.List;
import java.util.Set;

/**
 * Base {@link IMixinConfigPlugin} for version-gated mixin configs in multi-version universal JARs.
 * Uses {@link MixinService#getResourceAsStream} so version detection never loads Minecraft classes prematurely.
 */
public abstract class AbstractPalMixinPlugin implements IMixinConfigPlugin {
    protected static boolean classExists(String internalName) {
        try (InputStream stream = MixinService.getService().getResourceAsStream(internalName + ".class")) {
            return stream != null;
        } catch (Throwable ignored) {
            return false;
        }
    }

    protected abstract boolean isVersionActive();

    @Override
    public void onLoad(String mixinPackage) {
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        return isVersionActive();
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }
}
