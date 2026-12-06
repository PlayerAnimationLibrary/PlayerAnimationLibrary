package com.zigythebird.playeranim.molang;

import com.google.j2objc.annotations.J2ObjCIncompatible;
import com.zigythebird.playeranim.PalVersionCompat;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemUseAnimation;

/**
 * The variables Bedrock's engine sets on a player, as {@code variable.attack_time}: its vanilla player scripts read
 * them and never assign them. Each matches what Java's player model reads for the same motion.
 */
@J2ObjCIncompatible
final class PlayerVariables {
    private PlayerVariables() {
    }

    static void register(AvatarQueries variables) {
        // Java swings the body by sin(sqrt(t) * 2π), Bedrock's vanilla player by sin(360° * sqrt(variable.attack_time))
        variables.setInterpolated("attack_time", PalVersionCompat.INSTANCE::getSwingAnimation);
        // Java divides the limb swing by its speedValue, Bedrock's vanilla player by this
        variables.setNumber("gliding_speed_value", PlayerVariables::glidingSpeedValue);
        // Bedrock calls the trident a spear
        variables.setBool("is_brandishing_spear", avatar -> isUsing(avatar, ItemUseAnimation.TRIDENT));
        variables.setBool("is_holding_left", avatar -> !avatar.getItemHeldByArm(HumanoidArm.LEFT).isEmpty());
        variables.setBool("is_holding_right", avatar -> !avatar.getItemHeldByArm(HumanoidArm.RIGHT).isEmpty());
        variables.setBool("is_holding_spyglass", avatar -> isUsing(avatar, ItemUseAnimation.SPYGLASS));
        variables.setBool("is_tooting_goat_horn", avatar -> isUsing(avatar, ItemUseAnimation.TOOT_HORN));
        variables.setBool("is_using_brush", avatar -> isUsing(avatar, ItemUseAnimation.BRUSH));
        variables.setInterpolated("player_x_rotation", Entity::getViewXRot);
        variables.setInterpolated("swim_amount", LivingEntity::getSwimAmount);
    }

    // Java's speedValue: 1, or while gliding the cube of the squared speed over 0.2, at least 1
    private static double glidingSpeedValue(Avatar avatar) {
        if (!avatar.isFallFlying()) return 1;
        float value = (float) avatar.getDeltaMovement().lengthSqr() / 0.2F;
        return Math.max(1, value * value * value);
    }

    private static boolean isUsing(Avatar avatar, ItemUseAnimation animation) {
        return avatar.isUsingItem() && avatar.getUseItem().getUseAnimation() == animation;
    }
}
