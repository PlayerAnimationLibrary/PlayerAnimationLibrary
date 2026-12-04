package com.zigythebird.playeranim.animation.cmm;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.block.model.BlockModel;
import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

final class BlockBoneModel implements BoneModel {
    private static final BlockDisplayContext DISPLAY_CONTEXT = BlockDisplayContext.create();

    private final BlockState blockState;
    private final BlockModelRenderState state = new BlockModelRenderState();
    private @Nullable BlockModel cachedModel;

    BlockBoneModel(BlockState blockState) {
        this.blockState = blockState;
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, int overlayCoords, int outlineColor) {
        ModelManager models = Minecraft.getInstance().getModelManager();
        BlockModel current = models.getBlockModelSet().get(this.blockState);
        if (current != this.cachedModel) {
            new BlockModelResolver(models).update(this.state, this.blockState, DISPLAY_CONTEXT);
            this.cachedModel = current;
        }
        if (this.state.isEmpty()) return;

        this.state.submit(poseStack, submitNodeCollector, lightCoords, overlayCoords, outlineColor);
    }
}
