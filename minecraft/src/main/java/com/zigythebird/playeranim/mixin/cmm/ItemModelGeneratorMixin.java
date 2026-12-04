package com.zigythebird.playeranim.mixin.cmm;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.zigythebird.playeranim.animation.cmm.CuboidBoneModel;
import net.minecraft.client.resources.model.ModelDebugName;
import net.minecraft.client.resources.model.cuboid.ItemModelGenerator;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.client.resources.model.sprite.MaterialBaker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ItemModelGenerator.class)
public class ItemModelGeneratorMixin {
    @WrapOperation(
            method = "bake",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/resources/model/sprite/MaterialBaker;get(Lnet/minecraft/client/resources/model/sprite/Material;Lnet/minecraft/client/resources/model/ModelDebugName;)Lnet/minecraft/client/resources/model/sprite/Material$Baked;"
            )
    )
    private static Material.Baked pal$resolveCustomBoneMaterial(MaterialBaker instance, Material material, ModelDebugName name, Operation<Material.Baked> original) {
        if (name instanceof CuboidBoneModel customBone) {
            return customBone.resolveMaterial(material);
        }
        return original.call(instance, material, name);
    }
}
