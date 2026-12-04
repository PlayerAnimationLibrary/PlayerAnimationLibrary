package com.zigythebird.playeranim.animation.cmm;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.MissingItemModel;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

final class ItemBoneModel implements BoneModel {
    private final Identifier itemId;
    private final ItemStack stack;
    private final ItemStackRenderState state = new ItemStackRenderState();
    private @Nullable ItemModel cachedModel;

    ItemBoneModel(Identifier itemId) {
        this.itemId = itemId;
        this.stack = BuiltInRegistries.ITEM.getOptional(itemId).map(ItemStack::new).orElse(ItemStack.EMPTY);
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, int overlayCoords, int outlineColor) {
        Minecraft mc = Minecraft.getInstance();
        ItemModel current = mc.getModelManager().getItemModel(this.itemId);
        if (current instanceof MissingItemModel) {
            if (current != this.cachedModel) {
                this.state.clear();
                this.cachedModel = current;
            }
            return;
        }

        if (current != this.cachedModel) {
            this.state.clear();
            current.update(this.state, this.stack, mc.getItemModelResolver(), ItemDisplayContext.NONE, mc.level, null, 0);
            this.cachedModel = current;
        }
        if (this.state.isEmpty()) return;

        poseStack.pushPose();
        try {
            // ItemTransform.NO_TRANSFORM translates by (-0.5, -0.5, -0.5)
            poseStack.translate(0.5F, 0.5F, 0.5F);
            this.state.submit(poseStack, submitNodeCollector, lightCoords, overlayCoords, outlineColor);
        } finally {
            poseStack.popPose();
        }
    }
}
