package com.zigythebird.playeranim.v26_4;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.zigythebird.playeranim.PalVersionCompat;
import com.zigythebird.playeranim.mc263Plus.AbstractPal263PlusCompat;
import com.zigythebird.playeranim.util.AnimationImageTexture;
import com.zigythebird.playeranimcore.animation.AnimationImage;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.commands.arguments.UuidArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import org.jspecify.annotations.NullMarked;

import java.util.UUID;
import java.util.function.Supplier;

@NullMarked
public final class Pal26_4VersionCompat extends AbstractPal263PlusCompat {
    @Override
    public AnimationImageTexture registerAnimationImageTexture(TextureManager manager, Identifier id, AnimationImage image) {
        GpuDevice device = RenderSystem.getDevice();
        GpuTexture texture = uploadRgbaTexture(device, id::toString, image);
        GpuTextureView textureView = null;
        try {
            textureView = device.createTextureView(texture);
            TextureResources resources = new TextureResources(
                    texture, textureView, RenderSystem.getSamplerCache().getRepeat(FilterMode.NEAREST)
            );
            manager.registerProvider(id, new ExternalTextureProvider(resources));
            return new ExternalTextureHandle(manager, id, resources);
        } catch (Throwable t) {
            if (textureView != null) textureView.close();
            texture.close();
            throw t;
        }
    }

    @Override
    public ArgumentType<Identifier> identifierArgument() {
        return IdentifierArgument.id();
    }

    @Override
    public ArgumentType<UUID> uuidArgument() {
        return UuidArgument.uuid();
    }

    @Override
    public ArgumentType<Integer> integerArgument(int min, int max) {
        return IntegerArgument.integer(min, max);
    }

    @Override
    public int getInteger(CommandContext<?> context, String name) {
        return IntegerArgument.getInteger(context, name);
    }

    @Override
    public <T> SuggestionProvider<T> suggestResources(Supplier<Iterable<Identifier>> resources) {
        return new ResourceSuggestion(resources).toBrigadier();
    }

    @Override
    public Holder<Biome> getBiome(Level level, BlockPos pos) {
        return level.getBiome(pos);
    }

    @Override
    public boolean isServiceActive() {
        return PalVersionCompat.is264Plus();
    }

    private static final class ExternalTextureHandle implements AnimationImageTexture {
        private final TextureManager manager;
        private final Identifier id;
        private final TextureResources resources;
        private boolean closed;

        private ExternalTextureHandle(TextureManager manager, Identifier id, TextureResources resources) {
            this.manager = manager;
            this.id = id;
            this.resources = resources;
        }

        @Override
        public Identifier id() {
            return this.id;
        }

        @Override
        public void close() {
            RenderSystem.assertOnRenderThread();
            if (this.closed) return;
            this.closed = true;
            this.manager.release(this.id);
            this.resources.close();
        }
    }
}
