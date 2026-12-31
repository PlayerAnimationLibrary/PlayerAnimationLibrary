package com.zigythebird.playeranim.commands;

import com.google.j2objc.annotations.J2ObjCIncompatible;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.zigythebird.playeranim.PalVersionCompat;
import com.zigythebird.playeranim.PlayerAnimLibMod;
import com.zigythebird.playeranim.animation.PlayerAnimResources;
import com.zigythebird.playeranim.api.PlayerAnimationAccess;
import com.zigythebird.playeranimcore.animation.Animation;
import com.zigythebird.playeranimcore.animation.AnimationController;
import com.zigythebird.playeranimcore.animation.RawAnimation;
import com.zigythebird.playeranimcore.animation.layered.modifier.AbstractFadeModifier;
import com.zigythebird.playeranimcore.easing.EasingType;
import com.zigythebird.playeranimcore.network.AnimationBinary;
import com.zigythebird.playeranimcore.network.LegacyAnimationBinary;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.commands.arguments.UuidArgument;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Avatar;

import java.io.IOException;
import java.util.Objects;

@J2ObjCIncompatible
@SuppressWarnings({"unchecked", "unused"})
public class PlayerAnimCommands {
    public static <T> void register(CommandDispatcher<T> dispatcher, CommandBuildContext registryAccess) {
        SuggestionProvider<CommandSourceStack> suggestions = PalVersionCompat.INSTANCE.suggestResources(
                () -> PlayerAnimResources.getAnimations().keySet()
        );
        dispatcher.register((LiteralArgumentBuilder<T>) Commands.literal("testPlayerAnimation")
                .then(Commands.argument("animationID", PalVersionCompat.INSTANCE.identifierArgument())
                        .suggests(suggestions)
                        .executes(PlayerAnimCommands::execute)
                )
        );
        dispatcher.register((LiteralArgumentBuilder<T>) Commands.literal("testLegacyAnimationBinary")
                .then(Commands.argument("animationID", PalVersionCompat.INSTANCE.identifierArgument())
                        .suggests(suggestions)
                        .then(Commands.argument("version", PalVersionCompat.INSTANCE.integerArgument(1, LegacyAnimationBinary.getCurrentVersion()))
                                .executes(PlayerAnimCommands::executeLegacy)
                        )
                )
        );
        dispatcher.register((LiteralArgumentBuilder<T>) Commands.literal("testAnimationBinary")
                .then(Commands.argument("animationID", PalVersionCompat.INSTANCE.identifierArgument())
                        .suggests(suggestions)
                        .then(Commands.argument("version", PalVersionCompat.INSTANCE.integerArgument(1, AnimationBinary.getCurrentVersion()))
                                .executes(PlayerAnimCommands::executeBinary)
                        )
                )
        );
        dispatcher.register((LiteralArgumentBuilder<T>) Commands.literal("stopTestPlayerAnimation")
                .executes(PlayerAnimCommands::stopAnimation)
        );
        dispatcher.register((LiteralArgumentBuilder<T>) Commands.literal("stopTestPlayerAnimationWithFade")
                .executes(PlayerAnimCommands::stopAnimationWithFade)
        );
        dispatcher.register((LiteralArgumentBuilder<T>) Commands.literal("testMannequin")
                .then(Commands.argument("animationID", PalVersionCompat.INSTANCE.identifierArgument())
                        .suggests(suggestions)
                        .then(Commands.argument("mannequin", PalVersionCompat.INSTANCE.uuidArgument())
                                .executes(PlayerAnimCommands::executeMannequin)
                        )
                )
        );
    }

    private static int execute(CommandContext<CommandSourceStack> context) {
        Identifier animation = IdentifierArgument.getId(context, "animationID");
        return playAnimation(PlayerAnimResources.getAnimation(animation));
    }

    private static int executeLegacy(CommandContext<CommandSourceStack> context) {
        Animation animation = Objects.requireNonNull(PlayerAnimResources.getAnimation(IdentifierArgument.getId(context, "animationID")));
        int version = PalVersionCompat.INSTANCE.getInteger(context, "version");

        ByteBuf byteBuffer = Unpooled.buffer(LegacyAnimationBinary.calculateSize(animation, version));
        LegacyAnimationBinary.write(animation, byteBuffer, version);

        try {
            return playAnimation(LegacyAnimationBinary.read(byteBuffer, version));
        } catch (IOException e) {
            throw new RuntimeException(e);
        } finally {
            byteBuffer.release();
        }
    }

    private static int executeBinary(CommandContext<CommandSourceStack> context) {
        Animation animation = Objects.requireNonNull(PlayerAnimResources.getAnimation(IdentifierArgument.getId(context, "animationID")));
        int version = PalVersionCompat.INSTANCE.getInteger(context, "version");

        ByteBuf byteBuf = Unpooled.buffer();
        AnimationBinary.write(byteBuf, version, animation);

        return playAnimation(AnimationBinary.read(byteBuf, version));
    }

    private static int playAnimation(Animation animation) {
        AnimationController controller = (AnimationController) PlayerAnimationAccess.getPlayerAnimationLayer(
                Objects.requireNonNull(Minecraft.getInstance().player), PlayerAnimLibMod.ANIMATION_LAYER_ID
        );
        if (controller == null) return 0;
        controller.triggerAnimation(RawAnimation.begin().thenPlay(animation));
        return 1;
    }

    private static int stopAnimation(CommandContext<CommandSourceStack> context) {
        AnimationController controller = (AnimationController) PlayerAnimationAccess.getPlayerAnimationLayer(
                Objects.requireNonNull(Minecraft.getInstance().player), PlayerAnimLibMod.ANIMATION_LAYER_ID
        );
        if (controller == null) return 0;
        controller.stop();
        return 1;
    }

    private static int stopAnimationWithFade(CommandContext<CommandSourceStack> context) {
        AnimationController controller = (AnimationController) PlayerAnimationAccess.getPlayerAnimationLayer(
                Objects.requireNonNull(Minecraft.getInstance().player), PlayerAnimLibMod.ANIMATION_LAYER_ID
        );
        if (controller == null) return 0;
        controller.stopWithFade(AbstractFadeModifier.standardFadeIn(20, EasingType.EASE_IN_OUT_SINE));
        return 1;
    }

    private static int executeMannequin(CommandContext<CommandSourceStack> context) {
        Animation animation = Objects.requireNonNull(PlayerAnimResources.getAnimation(IdentifierArgument.getId(context, "animationID")));
        Avatar avatar = (Avatar) Objects.requireNonNull(Minecraft.getInstance().level.getEntity(UuidArgument.getUuid(context, "mannequin")));

        AnimationController controller = (AnimationController) PlayerAnimationAccess.getPlayerAnimationLayer(
                avatar, PlayerAnimLibMod.ANIMATION_LAYER_ID
        );
        if (controller == null) return 0;
        controller.triggerAnimation(RawAnimation.begin().thenPlay(animation));
        return 1;
    }
}
