package com.zigythebird.playeranim.animation.cmm;

import com.mojang.blaze3d.vertex.PoseStack;
import com.zigythebird.playeranimcore.PlayerAnimLib;
import com.zigythebird.playeranimcore.animation.CustomModelBone;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.MissingItemModel;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import org.jspecify.annotations.Nullable;

import java.io.Closeable;
import java.util.Optional;

public interface BoneModel extends Closeable {
    void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, int overlayCoords, int outlineColor);

    @Override
    default void close() {
    }

    static @Nullable BoneModel load(String boneName, CustomModelBone data) {
        boolean hasElements = data.elements() != null && !data.elements().isEmpty();
        Identifier parentId = data.parent() != null ? Identifier.tryParse(data.parent()) : null;
        if (data.parent() != null && parentId == null) {
            PlayerAnimLib.LOGGER.warn("Invalid parent model id '{}' on custom bone '{}'", data.parent(), boneName);
        }

        if (!hasElements && data.texture() == null && parentId != null) {
            if (!(Minecraft.getInstance().getModelManager().getItemModel(parentId) instanceof MissingItemModel)) {
                return new ItemBoneModel(parentId);
            }
            Optional<Block> block = BuiltInRegistries.BLOCK.getOptional(parentId);
            if (block.isPresent()) {
                return new BlockBoneModel(block.get().defaultBlockState());
            }
        }

        if (!hasElements && parentId == null) return null;
        return CuboidBoneModel.create(boneName, data, parentId);
    }
}
