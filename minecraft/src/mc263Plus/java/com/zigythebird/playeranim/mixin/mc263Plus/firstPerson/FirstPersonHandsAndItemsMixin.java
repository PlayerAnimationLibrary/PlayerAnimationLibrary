package com.zigythebird.playeranim.mixin.mc263Plus.firstPerson;

import com.zigythebird.playeranim.accessors.IAnimatedAvatar;
import com.zigythebird.playeranimcore.api.firstPerson.FirstPersonMode;
import net.minecraft.client.player.FirstPersonHandsAndItems;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FirstPersonHandsAndItems.class)
public class FirstPersonHandsAndItemsMixin {
    @Shadow
    private float mainHandHeight;
    @Shadow
    private float offHandHeight;

    @Inject(method = "tick", at = @At("TAIL"))
    private void firstPersonTransitionLogic(LocalPlayer localPlayer, CallbackInfo ci) {
        if (localPlayer instanceof IAnimatedAvatar player) {
            var manager = player.playerAnimLib$getAnimManager();
            if (manager.getFirstPersonMode() == FirstPersonMode.THIRD_PERSON_MODEL) {
                float progress = 1 - manager.getFirstPersonTransitionProgress();
                progress = 0.4f + (0.6f * progress);

                this.mainHandHeight *= progress;
                this.offHandHeight *= progress;
            }
        }
    }
}
