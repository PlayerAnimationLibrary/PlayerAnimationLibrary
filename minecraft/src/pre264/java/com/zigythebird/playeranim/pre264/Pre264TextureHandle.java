package com.zigythebird.playeranim.pre264;

import com.mojang.blaze3d.systems.RenderSystem;
import com.zigythebird.playeranim.util.AnimationImageTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class Pre264TextureHandle implements AnimationImageTexture {
    private final TextureManager manager;
    private final Identifier id;
    private boolean closed;

    public Pre264TextureHandle(TextureManager manager, Identifier id) {
        this.manager = manager;
        this.id = id;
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
    }
}
