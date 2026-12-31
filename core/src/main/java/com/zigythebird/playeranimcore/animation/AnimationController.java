/*
 * MIT License
 *
 * Copyright (c) 2024 GeckoLib
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */

package com.zigythebird.playeranimcore.animation;

import com.google.j2objc.annotations.AutoreleasePool;
import com.zigythebird.playeranimcore.PlayerAnimLib;
import com.zigythebird.playeranimcore.animation.keyframe.*;
import com.zigythebird.playeranimcore.animation.keyframe.event.CustomKeyFrameEvents;
import com.zigythebird.playeranimcore.animation.keyframe.event.data.CustomInstructionKeyframeData;
import com.zigythebird.playeranimcore.animation.keyframe.event.data.KeyFrameData;
import com.zigythebird.playeranimcore.animation.keyframe.event.data.ParticleKeyframeData;
import com.zigythebird.playeranimcore.animation.keyframe.event.data.SoundKeyframeData;
import com.zigythebird.playeranimcore.animation.layered.AnimationContainer;
import com.zigythebird.playeranimcore.animation.layered.AnimationSnapshot;
import com.zigythebird.playeranimcore.animation.layered.IAnimation;
import com.zigythebird.playeranimcore.animation.layered.modifier.AbstractFadeModifier;
import com.zigythebird.playeranimcore.animation.layered.modifier.AbstractModifier;
import com.zigythebird.playeranimcore.animation.layered.modifier.SpeedModifier;
import com.zigythebird.playeranimcore.api.firstPerson.FirstPersonConfiguration;
import com.zigythebird.playeranimcore.api.firstPerson.FirstPersonMode;
import com.zigythebird.playeranimcore.bones.*;
import com.zigythebird.playeranimcore.easing.EasingType;
import com.zigythebird.playeranimcore.enums.FadeType;
import com.zigythebird.playeranimcore.enums.PlayState;
import com.zigythebird.playeranimcore.enums.State;
import com.zigythebird.playeranimcore.enums.TransformType;
import com.zigythebird.playeranimcore.event.EventResult;
import com.zigythebird.playeranimcore.math.Vec3f;
import com.zigythebird.playeranimcore.molang.MolangLoader;
import com.zigythebird.playeranimcore.util.MatrixUtil;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.redlance.mocha.parser.ast.FloatExpression;
import org.redlance.mocha.runtime.MolangInterpreter;
import org.redlance.mocha.runtime.value.NumberValue;

import java.util.*;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * The actual controller that handles the playing and usage of animations, including their various keyframes and instruction markers
 * <p>
 * Each controller can only play a single animation at a time - for example, you may have one controller to animate walking,
 * one to control attacks, one to control size, etc.
 */
public abstract class AnimationController implements IAnimation {
	public static KeyframeLocation EMPTY_KEYFRAME_LOCATION = new KeyframeLocation(new Keyframe(0), 0);
	public static KeyframeLocation EMPTY_SCALE_KEYFRAME_LOCATION = new KeyframeLocation(new Keyframe(0, Collections.singletonList(FloatExpression.ONE), Collections.singletonList(FloatExpression.ONE)), 0);

	protected final AnimationStateHandler stateHandler;
	protected final Map<String, Vec3f> bonePositions;
	protected final Map<String, AdvancedPlayerAnimBone> bones = new Object2ObjectOpenHashMap<>();
	protected final Map<String, PlayerAnimBone> activeBones = new Object2ObjectOpenHashMap<>();
	protected final Map<String, CustomBone> pivotBones = new Object2ObjectOpenHashMap<>();
	protected Queue<QueuedAnimation> animationQueue = new LinkedList<>();
	protected final MolangInterpreter<AnimationController> molangRuntime;

	protected boolean needsAnimationReload = false;

	protected CustomKeyFrameEvents.CustomKeyFrameHandler<SoundKeyframeData> soundKeyframeHandler = null;
	protected CustomKeyFrameEvents.CustomKeyFrameHandler<ParticleKeyframeData> particleKeyframeHandler = null;
	protected CustomKeyFrameEvents.CustomKeyFrameHandler<CustomInstructionKeyframeData> customKeyframeHandler = null;

	protected RawAnimation triggeredAnimation = null;
	protected boolean handlingTriggeredAnimations = false;

	protected RawAnimation currentRawAnimation;
	protected QueuedAnimation currentAnimation;
	protected int tick;
	protected float startAnimFrom;
	protected State animationState = State.STOPPED;
	protected boolean isLoopStarted = false;
	private boolean playedThrough = false;
	protected Consumer<Function<String, AdvancedPlayerAnimBone>> postAnimationSetupConsumer = function -> {};
	protected Function<AnimationController, EasingType> overrideEasingTypeFunction = controller -> null;
	private final Set<KeyFrameData> executedKeyFrames = new ObjectOpenHashSet<>();

	@Nullable
	protected AnimationData animationData;

	protected Function<AnimationController, FirstPersonMode> firstPersonMode = null;
	protected Function<AnimationController, FirstPersonConfiguration> firstPersonConfiguration = null;
	private boolean firstPersonFollowsCamera = false;
	private int firstPersonTransitionLength = 0;
	private final List<AbstractModifier> modifiers = new ArrayList<>();
	private AbstractFadeModifier fadeOutAnim;

	private final InternalAnimationAccessor internalAnimationAccessor = new InternalAnimationAccessor(this);

	/**
	 * Instantiates a new {@code AnimationController}
	 *
	 * @param animationHandler The {@link AnimationStateHandler} animation state handler responsible for deciding which animations to play
	 * @param bonePositions    Map of bones and their pivots
	 * @param molangRuntime    A function that provides the MoLang runtime engine for this animation controller when applied
	 */
	public AnimationController(AnimationStateHandler animationHandler, Map<String, Vec3f> bonePositions, Function<AnimationController, MolangInterpreter<AnimationController>> molangRuntime) {
		this.stateHandler = animationHandler;
		this.bonePositions = bonePositions;
		this.molangRuntime = molangRuntime.apply(this);

		registerBones();
	}

	public abstract void registerBones();

	/**
	 * Sets whether the first‑person animation should follow the camera.
	 */
	public void setFirstPersonFollowsCamera(boolean followsCamera) {
		this.firstPersonFollowsCamera = followsCamera;
	}

	@Override
	public boolean isFirstPersonFollowsCamera() {
		return this.firstPersonFollowsCamera;
	}

	/**
	 * Sets duration in ticks for how long it takes for the vanilla hand to fully slide down/up the screen when first person animations are playing
	 */
	public void setFirstPersonTransitionLength(int ticks) {
		this.firstPersonTransitionLength = Math.max(0, ticks);
	}

	@Override
	public int getFirstPersonTransitionLength() {
		return this.firstPersonTransitionLength;
	}

	/**
	 * Applies the given {@link CustomKeyFrameEvents.CustomKeyFrameHandler} to this controller, for handling {@link SoundKeyframeData sound keyframe instructions}
	 */
	public AnimationController setSoundKeyframeHandler(CustomKeyFrameEvents.CustomKeyFrameHandler<SoundKeyframeData> soundHandler) {
		this.soundKeyframeHandler = soundHandler;

		return this;
	}

	/**
	 * Applies the given {@link CustomKeyFrameEvents.CustomKeyFrameHandler} to this controller, for handling {@link ParticleKeyframeData particle keyframe instructions}
	 */
	public AnimationController setParticleKeyframeHandler(CustomKeyFrameEvents.CustomKeyFrameHandler<ParticleKeyframeData> particleHandler) {
		this.particleKeyframeHandler = particleHandler;

		return this;
	}

	/**
	 * Applies the given {@link CustomKeyFrameEvents.CustomKeyFrameHandler} to this controller, for handling {@link CustomInstructionKeyframeData sound keyframe instructions}
	 */
	public AnimationController setCustomInstructionKeyframeHandler(CustomKeyFrameEvents.CustomKeyFrameHandler<CustomInstructionKeyframeData> customInstructionHandler) {
		this.customKeyframeHandler = customInstructionHandler;

		return this;
	}

	/**
	 * Gives you each bone after it has been set up for a new animation.
	 * Useful for disabling certain bone axes, or all of them if you want.
	 */
	public AnimationController setPostAnimationSetupConsumer(Consumer<Function<String, AdvancedPlayerAnimBone>> postAnimationSetupConsumer) {
		this.postAnimationSetupConsumer = postAnimationSetupConsumer;

		return this;
	}

	/**
	 * Sets the controller's {@link EasingType} override for animations
	 * This lets you change all the easings in an animation to your desired easing.
	 * By default, the controller will use whatever {@code EasingType} was defined in the animation json
	 */
	public AnimationController setOverrideEasingType(EasingType easingTypeFunction) {
		return setOverrideEasingTypeFunction(animatable -> easingTypeFunction);
	}

	/**
	 * Sets the controller's {@link EasingType} override function for animations
	 * This lets you change all the easings in an animation to your desired easing.
	 * By default, the controller will use whatever {@code EasingType} was defined in the animation json
	 */
	public AnimationController setOverrideEasingTypeFunction(Function<AnimationController, EasingType> easingType) {
		this.overrideEasingTypeFunction = easingType;

		return this;
	}

	/**
	 * Tells the AnimationController that you want to receive the {@link AnimationController.AnimationStateHandler} while a triggered animation is playing
	 * <p>
	 * This has no effect if no triggered animation has been registered, or one isn't currently playing
	 * <p>
	 * If a triggered animation is playing, it can be checked in your AnimationStateHandler via {@link #isPlayingTriggeredAnimation()}
	 */
	public AnimationController receiveTriggeredAnimations() {
		this.handlingTriggeredAnimations = true;

		return this;
	}

	/**
	 * Gets the currently loaded {@link Animation}, if present
	 * <p>
	 * An animation returned here does not guarantee it is currently playing, just that it is the currently loaded animation for this controller
	 */
	@Nullable
	public QueuedAnimation getCurrentAnimation() {
		return this.currentAnimation;
	}

    @Nullable
    public Animation getCurrentAnimationInstance() {
        QueuedAnimation queuedAnimation = getCurrentAnimation();
        if (queuedAnimation != null) {
            Animation animation = queuedAnimation.animation();
            if (animation != null) {
                return animation;
            }
        }

        RawAnimation rawAnimation = getTriggeredAnimation();
        if (rawAnimation != null) {
            List<RawAnimation.Stage> stages = rawAnimation.getAnimationStages();
            if (!stages.isEmpty()) {
                return stages.getFirst().animation();
            }
        }

        return null;
    }

	/**
	 * Gets the currently playing {@link RawAnimation triggered animation}, if present
	 */
	@Nullable
	public RawAnimation getTriggeredAnimation() {
		return this.triggeredAnimation;
	}

	/**
	 * Returns the current state of this controller.
	 */
	public @NotNull State getAnimationState() {
		return this.animationState;
	}

	/**
	 * Has the animation looped at least once?
	 */
	public boolean isLoopStarted() {
		return this.isLoopStarted;
	}

	/**
	 * Has the current animation played to its end at least once, whether it then loops, holds its last frame or stops?
	 */
	public boolean hasPlayedThrough() {
		return this.playedThrough;
	}

	@Override
	public boolean isActive() {
		return this.animationState.isActive() || this.fadeOutAnim != null;
	}

	@Nullable
	public AnimationData getAnimationData() {
		return this.animationData;
	}

	/**
	 * Marks the controller as needing to reset its animation and state the next time {@link #handleAnimation} is called
	 * <p>
	 * Use this if you have a {@link RawAnimation} with multiple stages and you want it to start again from the first stage, or if you want to reset the currently playing animation to the start
	 */
	public void forceAnimationReset() {
		this.needsAnimationReload = true;
	}

	/**
	 * Tells the controller to stop all animations until told otherwise
	 * <p>
	 * Calling this will prevent the controller from continuing to play the currently loaded animation until
	 * either {@link #forceAnimationReset()} is called, or a different animation is triggered
	 */
	public void stop() {
		this.animationState = State.STOPPED;
		resetEventKeyFrames();
	}

	// TODO Make it so you can set a default easing and transition length, so you don't have to make an abstract fade modifier every time
	/**
	 * Same thing as the method above, but with fade. (duh)
	 * @param fade The fade out modifier, MUST BE A FADE-IN NOT A FADE-OUT.
	 */
	public void stopWithFade(AbstractFadeModifier fade) {
		if (this.animationState.isActive()) {
			if (fade.getFadeType() == FadeType.FADE_OUT)
				throw new IllegalArgumentException("Gave fade-out abstract fade modifier, when fade-in expected in method stopWithFade.");
			this.fadeOutAnim = fade;
			fade.setTransitionAnimation(this.getAnimationSnapshot());
			stop();
		}
	}

	/**
	 * Pauses the current animation
	 */
	public void pause() {
		this.animationState = State.PAUSED;
	}

	/**
	 * Unpauses the current animation if it's paused
	 */
	public void unpause() {
		if (this.animationState == State.PAUSED)
			this.animationState = State.RUNNING;
	}

	/**
	 * Checks whether the last animation that was playing on this controller has finished or not
	 * <p>
	 * This will return true if the controller has had an animation set previously, and it has finished playing
	 * and isn't going to loop or proceed to another animation
	 *
	 * @return Whether the previous animation finished or not
	 */
	public boolean hasAnimationFinished() {
		return this.currentRawAnimation != null && this.animationState == State.STOPPED;
	}

	/**
	 * Returns the currently cached {@link RawAnimation}
	 * <p>
	 * This animation may or may not still be playing, but it is the last one to be set in {@link #handleAnimation}
	 */
	public RawAnimation getCurrentRawAnimation() {
		return this.currentRawAnimation;
	}

	/**
	 * Used for custom handling if {@link #receiveTriggeredAnimations()} was marked
	 */
	public boolean isPlayingTriggeredAnimation() {
		return this.triggeredAnimation != null && !hasAnimationFinished();
	}

	/**
	 * Use {@link #triggerAnimation(RawAnimation)} ()} instead if outside state handler.
	 * Sets the currently loaded animation to the one provided
	 * <p>
	 * This method may be safely called every render frame, as passing the same builder that is already loaded will do nothing
	 * <p>
	 * Pass null to this method to tell the controller to stop
	 * <p>
	 * If {@link #forceAnimationReset()} has been called prior to this, the controller will reload the animation regardless of whether it matches the currently loaded one or not
	 *
	 * @param startAnimFrom Where to start the animation from in ticks
	 */
	@AutoreleasePool
	protected void setAnimation(RawAnimation rawAnimation, float startAnimFrom) {
		if (rawAnimation == null || rawAnimation.getAnimationStages().isEmpty()) {
			stop();

			return;
		}

		if (this.needsAnimationReload || !rawAnimation.equals(this.currentRawAnimation)) {
			Queue<QueuedAnimation> animations = getQueuedAnimations(rawAnimation);

			if (animations != null) {
				this.animationQueue = animations;
				this.currentRawAnimation = rawAnimation;
				this.startAnimFrom = startAnimFrom;
				this.tick = 0;
				this.animationState = State.RUNNING;
				this.currentAnimation = this.animationQueue.poll();
				setupNewAnimation();
				this.needsAnimationReload = false;
				this.fadeOutAnim = null;

				return;
			}

			stop();
		}
	}

	protected void setAnimation(RawAnimation rawAnimation) {
		setAnimation(rawAnimation, 0);
	}

	protected Queue<QueuedAnimation> getQueuedAnimations(RawAnimation rawAnimation) {
		LinkedList<QueuedAnimation> animations = new LinkedList<>();
		for (RawAnimation.Stage stage : rawAnimation.getAnimationStages()) {
			Animation animation = stage.animation();
			if (animation != null) animations.add(new QueuedAnimation(animation, stage.loopType()));
		}
		return animations;
	}

	/**
	 * Main method used to set the currently playing animation.
	 * @param newAnimation The animation you want to play.
	 * @param startAnimFrom Where to start the animation from in ticks.
	 */
	public void triggerAnimation(RawAnimation newAnimation, float startAnimFrom) {
		if (newAnimation == null)
			return;

		stop();
		this.triggeredAnimation = newAnimation;

		this.needsAnimationReload = true;
		this.animationState = State.RUNNING;
		this.tick = 0;
		this.startAnimFrom = startAnimFrom;
	}

	public void triggerAnimation(RawAnimation newAnimation) {
		triggerAnimation(newAnimation, 0);
	}

	public void triggerAnimation(Animation newAnimation, float startAnimFrom) {
		triggerAnimation(RawAnimation.begin().then(newAnimation, Animation.LoopType.DEFAULT), startAnimFrom);
	}

	public void triggerAnimation(Animation newAnimation) {
		triggerAnimation(RawAnimation.begin().then(newAnimation, Animation.LoopType.DEFAULT), 0);
	}

	/**
	 * Fade out from current to a new animation.
	 * Repeating a fade in the same direction before its first tick keeps the original pose.
	 * @param fadeModifier    Fade modifier, use {@link AbstractFadeModifier#standardFadeIn(int, EasingType)} for simple fade.
	 * @param newAnimation    The animation you want to play.
	 * @param fadeFromNothing Do fade even if we go from nothing. (for KeyframeAnimation, it can be false by default)
	 */
	public void replaceAnimationWithFade(@NotNull AbstractFadeModifier fadeModifier, @Nullable RawAnimation newAnimation, boolean fadeFromNothing) {
		if (fadeModifier.getFadeType() == FadeType.FADE_OUT)
			throw new IllegalArgumentException("Gave fade-out abstract fade modifier, when fade-in expected in method replaceAnimationWithFade.");

		if (fadeFromNothing || this.isActive()) {
			if (this.isActive()) {
				// TODO Account for begin and end tick.
				IAnimation transitionAnim;

				if (this.fadeOutAnim != null) {
					transitionAnim = AbstractFadeModifier.fadeToConst(this.fadeOutAnim, this.activeBones.keySet());
					this.fadeOutAnim = null;
				}
				else
					transitionAnim = this.getAnimationSnapshot();

				fadeModifier.internalSetTransitionAnim(this.modifiers, transitionAnim, this.activeBones.keySet());
			}
			fadeModifier.setAddedByParent();
			addModifierLast(fadeModifier);
		}
		this.triggerAnimation(newAnimation);
	}

	public void replaceAnimationWithFade(@NotNull AbstractFadeModifier fadeModifier, @Nullable RawAnimation newAnimation) {
		replaceAnimationWithFade(fadeModifier, newAnimation, true);
	}

	public void replaceAnimationWithFade(@NotNull AbstractFadeModifier fadeModifier, @Nullable Animation newAnimation, boolean fadeFromNothing) {
		replaceAnimationWithFade(fadeModifier, RawAnimation.begin().then(newAnimation, Animation.LoopType.DEFAULT), fadeFromNothing);
	}

	public void replaceAnimationWithFade(@NotNull AbstractFadeModifier fadeModifier, @Nullable Animation newAnimation) {
		replaceAnimationWithFade(fadeModifier, newAnimation, true);
	}

	@Nullable
	public PlayerAnimBone getBoneSnapshot(String bone) {
		if (this.activeBones.containsKey(bone))
			return new AdvancedPlayerAnimBone(this.activeBones.get(bone));
		if (this.pivotBones.containsKey(bone))
			return new PlayerAnimBone(this.pivotBones.get(bone));
		return null;
	}

	public AnimationSnapshot getAnimationSnapshot() {
		Map<String, PlayerAnimBone> snapshots = new HashMap<>();
		QueuedAnimation queuedAnimation = this.currentAnimation;
		if (queuedAnimation != null) {
			if (doingBeginTickFade(queuedAnimation)) {
				for (String bone : this.activeBones.keySet()) {
					if (this.bones.containsKey(bone))
						snapshots.put(bone, new PlayerAnimBoneWithPerValueConstLerp(this.bones.get(bone), this.getAnimationTicks(), null));
				}
			} else if (doingEndTickFade(queuedAnimation)) {
				for (String bone : this.activeBones.keySet()) {
					if (this.bones.containsKey(bone))
						snapshots.put(bone, new PlayerAnimBoneWithPerValueConstLerp(this.bones.get(bone), this.getAnimationTicks() - queuedAnimation.animation().data().<Float>get(ExtraAnimationData.END_TICK_KEY).get(), queuedAnimation.animation()));
				}
			}
		}

		if (snapshots.isEmpty()) {
			for (String bone : this.activeBones.keySet()) {
				if (this.bones.containsKey(bone))
					snapshots.put(bone, new ToggleablePlayerAnimBone(this.bones.get(bone)));
			}
		}

		return new AnimationSnapshot(snapshots);
	}

	/**
	 * Stops and removes a previously triggered animation, effectively ending it immediately.
	 *
	 * @return true if a triggered animation was stopped
	 */
	public boolean stopTriggeredAnimation() {
		if (this.triggeredAnimation == null)
			return false;

		if (this.currentRawAnimation == this.triggeredAnimation) {
			this.currentAnimation = null;
			this.currentRawAnimation = null;
		}

		this.triggeredAnimation = null;
		this.needsAnimationReload = true;

		return true;
	}

	protected PlayState handleAnimation(AnimationData state) {
		if (this.triggeredAnimation != null) {
			if (this.currentRawAnimation != this.triggeredAnimation)
				this.currentAnimation = null;

			setAnimation(this.triggeredAnimation, startAnimFrom);

			if (!hasAnimationFinished() && !this.handlingTriggeredAnimations)
				return PlayState.CONTINUE;

			this.triggeredAnimation = null;
			this.needsAnimationReload = true;
		}

		return this.stateHandler.handle(this, state, (animation, startTick) -> {
			this.setAnimation(animation, startTick - state.getPartialTick());
			return PlayState.CONTINUE;
		});
	}

	/**
	 * This method is called every frame in order to populate the animation point
	 * queues, and process animation state logic
	 *
	 * @param state                 The animation test state
	 */
	@AutoreleasePool
	public void process(AnimationData state) {
		PlayState playState = handleAnimation(state);

		// The handler may have triggered another animation, whose tick is not that of the loaded one
		if (playState != PlayState.STOP && this.triggeredAnimation != null) setAnimation(this.triggeredAnimation, this.startAnimFrom);

		if (playState == PlayState.STOP || (this.currentAnimation == null && this.animationQueue.isEmpty())) {
			this.animationState = State.STOPPED;

			return;
		}

		if (getAnimationState() == State.RUNNING) {
			processCurrentAnimation(Math.max(0.0F, state.getPartialTick() + this.startAnimFrom + this.tick), state);
		}
	}

	/**
	 * Gets the current animation speed modifier
	 * <p>
	 * This modifier defines the relative speed in which animations will be played based on the current state of the game
	 *
	 * @return The computed current animation speed modifier
	 */
	public float getAnimationSpeed() {
		float speed = 1;
		for (AbstractModifier modifier : modifiers) {
			if (modifier instanceof SpeedModifier speedModifier)
				speed *= speedModifier.speed;
		}
		return speed;
	}

	/**
	 * Handle the current animation's state modifications and translations
	 *
	 * @param adjustedTick The controller-adjusted tick for animation purposes
	 */
	@AutoreleasePool
	private void processCurrentAnimation(float adjustedTick, @NotNull AnimationData animationData) {
		QueuedAnimation queued = this.currentAnimation;
		if (queued == null) {
			this.animationState = State.STOPPED;
			return;
		}
		Animation animation = queued.animation();

		while (adjustedTick >= animation.length()) {
			this.playedThrough = true;
			if (queued.loopType().shouldPlayAgain(this, animation)) {
				if (this.animationState != State.PAUSED) {
					this.tick = 0;
					adjustedTick = getTickAfterWrap(adjustedTick, animation.length(), queued.loopType().restartFromTick(this, animation));
					this.startAnimFrom = adjustedTick - animationData.getPartialTick();
					resetEventKeyFrames();
					this.isLoopStarted = true;
				}
				break; // A loop returning to its own end stays there
			} else {
				QueuedAnimation nextAnimation = this.animationQueue.peek();

				resetEventKeyFrames();

				if (nextAnimation == null) {
					this.animationState = State.STOPPED;
					this.currentAnimation = null;
					for (AdvancedPlayerAnimBone bone : this.bones.values()) {
						bone.setToInitialPose();
					}
					for (PlayerAnimBone bone : this.pivotBones.values()) {
						bone.setToInitialPose();
					}

					return;
				} else {
					this.animationState = State.RUNNING;
					adjustedTick -= animation.length();
					this.tick = 0;
					this.startAnimFrom = adjustedTick - animationData.getPartialTick();
					this.currentAnimation = this.animationQueue.poll();
					queued = this.currentAnimation;
					setupNewAnimation();
					if (queued == null) return;
					animation = queued.animation();
				}
			}
		}

		for (PlayerAnimBone bone : this.bones.values()) {
			bone.setToInitialPose();
		}
		for (PlayerAnimBone bone : this.pivotBones.values()) {
			bone.setToInitialPose();
		}

		for (Map.Entry<String, BoneAnimation> entry : animation.boneAnimations().entrySet()) {
			PlayerAnimBone bone = this.bones.getOrDefault(entry.getKey(), null);
			boolean isAdvancedBone = false;
			AdvancedPlayerAnimBone advancedBone = null;
			if (bone == null) bone = this.pivotBones.getOrDefault(entry.getKey(), null);
			else {
				advancedBone = (AdvancedPlayerAnimBone) bone;
				isAdvancedBone = true;
			}
			if (bone == null) continue;

			BoneAnimation boneAnimation = entry.getValue();
			KeyframeStack rotationKeyFrames = boneAnimation.rotationKeyFrames();
			KeyframeStack positionKeyFrames = boneAnimation.positionKeyFrames();
			KeyframeStack scaleKeyFrames = boneAnimation.scaleKeyFrames();
			List<Keyframe> bendKeyFrames = boneAnimation.bendKeyFrames();
			EasingType easingOverride = this.overrideEasingTypeFunction.apply(this);

			bone.rotation.x = computeAnimValue(queued, rotationKeyFrames.xKeyframes(), adjustedTick, TransformType.ROTATION, easingOverride, isAdvancedBone ? advancedBone::setRotXTransitionLength : null);
			bone.rotation.y = computeAnimValue(queued, rotationKeyFrames.yKeyframes(), adjustedTick, TransformType.ROTATION, easingOverride, isAdvancedBone ? advancedBone::setRotYTransitionLength : null);
			bone.rotation.z = computeAnimValue(queued, rotationKeyFrames.zKeyframes(), adjustedTick, TransformType.ROTATION, easingOverride, isAdvancedBone ? advancedBone::setRotZTransitionLength : null);

			bone.position.x = computeAnimValue(queued, positionKeyFrames.xKeyframes(), adjustedTick, TransformType.POSITION, easingOverride, isAdvancedBone ? advancedBone::setPositionXTransitionLength : null);
			bone.position.y = computeAnimValue(queued, positionKeyFrames.yKeyframes(), adjustedTick, TransformType.POSITION, easingOverride, isAdvancedBone ? advancedBone::setPositionYTransitionLength : null);
			bone.position.z = computeAnimValue(queued, positionKeyFrames.zKeyframes(), adjustedTick, TransformType.POSITION, easingOverride, isAdvancedBone ? advancedBone::setPositionZTransitionLength : null);

			bone.scale.x = computeAnimValue(queued, scaleKeyFrames.xKeyframes(), adjustedTick, TransformType.SCALE, easingOverride, isAdvancedBone ? advancedBone::setScaleXTransitionLength : null);
			bone.scale.y = computeAnimValue(queued, scaleKeyFrames.yKeyframes(), adjustedTick, TransformType.SCALE, easingOverride, isAdvancedBone ? advancedBone::setScaleYTransitionLength : null);
			bone.scale.z = computeAnimValue(queued, scaleKeyFrames.zKeyframes(), adjustedTick, TransformType.SCALE, easingOverride, isAdvancedBone ? advancedBone::setScaleZTransitionLength : null);

			bone.bend = computeAnimValue(queued, bendKeyFrames, adjustedTick, TransformType.BEND, easingOverride, isAdvancedBone ? advancedBone::setBendTransitionLength : null);
        }

		applyCustomPivotPoints();

		handleCustomKeyframe(
				animation.keyFrames().sounds(),
				this.soundKeyframeHandler, CustomKeyFrameEvents.SOUND_KEYFRAME_EVENT.invoker(),
				adjustedTick, animationData
		);

		handleCustomKeyframe(
				animation.keyFrames().particles(),
				this.particleKeyframeHandler, CustomKeyFrameEvents.PARTICLE_KEYFRAME_EVENT.invoker(),
				adjustedTick, animationData
		);

		handleCustomKeyframe(
				animation.keyFrames().customInstructions(),
				this.customKeyframeHandler, CustomKeyFrameEvents.CUSTOM_INSTRUCTION_KEYFRAME_EVENT.invoker(),
				adjustedTick, animationData
		);
	}

	/**
	 * What a frame ran past the end belongs to the next pass, or the loop falls behind the clock at every wrap
	 */
	private static float getTickAfterWrap(float tick, float length, float returnToTick) {
		float loopLength = length - returnToTick;
		return loopLength > 0 ? returnToTick + (tick - length) % loopLength : returnToTick;
	}

	protected void applyCustomPivotPoints() {
		if (this.currentAnimation == null) return;
		Map<String, String> parentsMap = this.currentAnimation.animation().parents();
		if (parentsMap.isEmpty()) return;

		Set<String> processedBones = new HashSet<>();
		// Before the custom bones above them take their parents' poses
		for (CustomBone bone : this.pivotBones.values()) {
			if (bone.getBaseParent() != null) processDrawnBone(bone, parentsMap, processedBones);
		}
		for (PlayerAnimBone bone : this.bones.values()) {
			processBoneHierarchy(bone, parentsMap, processedBones);
		}
		for (PlayerAnimBone bone : this.pivotBones.values()) {
			processBoneHierarchy(bone, parentsMap, processedBones);
		}
	}

	private void processBoneHierarchy(PlayerAnimBone bone, Map<String, String> parentsMap, Set<String> processedBones) {
		String boneName = bone.getName();
		// Marked before its parents, so looping parents stop here
		if (!processedBones.add(boneName)) return;

		String parentName = parentsMap.get(boneName);
		if (parentName == null) return;

		CustomBone customParent = this.pivotBones.get(parentName);
		PlayerAnimBone parent = customParent != null ? customParent : this.bones.get(parentName);
		if (parent == null) {
			PlayerAnimLib.LOGGER.error("Parent {} not found for {}", parentName, boneName);
			return;
		}

		processBoneHierarchy(parent, parentsMap, processedBones);

		this.activeBones.put(boneName, bone);
		if (customParent == null || customParent.getBaseParent() == null) {
			MatrixUtil.applyParentsToChild(bone, Collections.singletonList(parent), this::getBonePosition);
		} else {
			// A drawn parent leaves its base parent out
			PlayerAnimBone baseParent = this.bones.get(customParent.getBaseParent());
			processBoneHierarchy(baseParent, parentsMap, processedBones);
			MatrixUtil.applyParentsToChild(bone, List.of(baseParent, parent), this::getBonePosition);
		}
	}

	/**
	 * The parents of a bone with a base parent lead to it, so they hold no loop.
	 */
	private void processDrawnBone(CustomBone bone, Map<String, String> parentsMap, Set<String> processedBones) {
		if (!processedBones.add(bone.getName())) return;
		this.activeBones.put(bone.getName(), bone);
		if (!this.pivotBones.containsKey(parentsMap.get(bone.getName()))) return;

		List<PlayerAnimBone> parents = new ArrayList<>();
		collectCustomParents(bone.getName(), parentsMap, processedBones, parents);
		MatrixUtil.applyParentsToChild(bone, parents, this::getBonePosition);
	}

	/**
	 * Topmost first, up to the base parent or to a drawn bone, which already holds the poses above it.
	 */
	private void collectCustomParents(String boneName, Map<String, String> parentsMap, Set<String> processedBones, List<PlayerAnimBone> parents) {
		String parentName = parentsMap.get(boneName);
		CustomBone parent = parentName == null ? null : this.pivotBones.get(parentName);
		if (parent == null) return;

		if (parent.getBaseParent() != null) processDrawnBone(parent, parentsMap, processedBones);
		else collectCustomParents(parentName, parentsMap, processedBones, parents);
		parents.add(parent);
	}

	protected  <T extends KeyFrameData> void handleCustomKeyframe(T[] keyframes, @Nullable CustomKeyFrameEvents.CustomKeyFrameHandler<T> main, CustomKeyFrameEvents.CustomKeyFrameHandler<T> event, float animationTick, AnimationData animationData) {
		for (T keyframeData : keyframes) {
			if (animationTick >= keyframeData.getStartTick() && this.executedKeyFrames.add(keyframeData)) {
				try {
					EventResult result = main == null ? EventResult.PASS : main.handle(animationTick, this, keyframeData, animationData);
					if (result == EventResult.PASS) result = event.handle(animationTick, this, keyframeData, animationData);
					if (result == EventResult.FAIL) return;
				} catch (Exception ex) {
					PlayerAnimLib.LOGGER.error("Failed to handle event {} from {}!", keyframeData, this, ex);
				}
			}
		}
	}

	/**
	 * Duration of the animation spent in seconds
	 */
	public float getAnimationTime() {
		return getAnimationTicks() / 20;
	}

	/**
	 * Duration of the animation spent in ticks
	 * tick + tick delta
	 */
	public float getAnimationTicks() {
		if (this.animationData == null) return 0F;
		return this.tick + this.startAnimFrom + this.animationData.getPartialTick();
	}

	public boolean hasBeginTick() {
		return this.currentAnimation.animation().data().has(ExtraAnimationData.BEGIN_TICK_KEY);
	}

	public boolean hasEndTick() {
		Animation animation = this.currentAnimation.animation();
		return !animation.loopType().shouldPlayAgain(null, animation) && animation.data().has(ExtraAnimationData.END_TICK_KEY);
	}

	public boolean isDisableAxisIfNotModified() {
		return this.currentAnimation != null && this.currentAnimation.animation().data().isDisableAxisIfNotModified();
	}

	public boolean isAnimationPlayerAnimatorFormat() {
		return this.currentAnimation != null && this.currentAnimation.animation().data().isAnimationPlayerAnimatorFormat();
	}

	@AutoreleasePool
	protected void setupNewAnimation() {
		this.isLoopStarted = false;
		this.playedThrough = false;
		if (currentAnimation == null) return;
		this.activeBones.clear();
		resetEventKeyFrames();

		for (CustomBone bone : this.pivotBones.values()) {
			bone.close();
		}
		this.pivotBones.clear();
		for (Map.Entry<String, CustomModelBone> entry : currentAnimation.animation().bones().entrySet()) {
			String baseParent = entry.getValue().hasModelData() ? findBaseParent(entry.getKey(), new HashSet<>()) : null;
			this.pivotBones.put(entry.getKey(), createCustomBone(entry.getKey(), entry.getValue(), baseParent));
		}

		for (AdvancedPlayerAnimBone bone : bones.values()) {
			bone.setEnabled(currentAnimation.animation().getBone(bone.getName()) != null);
		}
		for (Map.Entry<String, BoneAnimation> entry : currentAnimation.animation().boneAnimations().entrySet()) {
			if (bones.containsKey(entry.getKey())) {
				AdvancedPlayerAnimBone bone = bones.get(entry.getKey());
				this.activeBones.put(entry.getKey(), bone);
				if (this.currentAnimation.isDisableAxisIfNotModified()) {
					BoneAnimation boneAnimation = entry.getValue();
					bone.positionXEnabled = !boneAnimation.positionKeyFrames().xKeyframes().isEmpty();
					bone.positionYEnabled = !boneAnimation.positionKeyFrames().yKeyframes().isEmpty();
					bone.positionZEnabled = !boneAnimation.positionKeyFrames().zKeyframes().isEmpty();

					bone.rotXEnabled = !boneAnimation.rotationKeyFrames().xKeyframes().isEmpty();
					bone.rotYEnabled = !boneAnimation.rotationKeyFrames().yKeyframes().isEmpty();
					bone.rotZEnabled = !boneAnimation.rotationKeyFrames().zKeyframes().isEmpty();

					bone.scaleXEnabled = !boneAnimation.scaleKeyFrames().xKeyframes().isEmpty();
					bone.scaleYEnabled = !boneAnimation.scaleKeyFrames().yKeyframes().isEmpty();
					bone.scaleZEnabled = !boneAnimation.scaleKeyFrames().zKeyframes().isEmpty();

					bone.bendEnabled = !boneAnimation.bendKeyFrames().isEmpty();
				} else bone.setEnabled(true);
			}
			else if (pivotBones.containsKey(entry.getKey()))
				this.activeBones.put(entry.getKey(), this.pivotBones.get(entry.getKey()));
		}

		for (String entry : currentAnimation.animation().parents().keySet()) {
			if (this.bones.containsKey(entry)) this.bones.get(entry).setEnabled(true);
		}

		this.postAnimationSetupConsumer.accept(this.bones::get);
	}

	private @Nullable String findBaseParent(String boneName, Set<String> passedBones) {
		if (!passedBones.add(boneName)) return null;

		Animation animation = this.currentAnimation.animation();
		String parent = animation.parents().get(boneName);
		if (parent == null) return null;
		if (animation.bones().containsKey(parent)) return findBaseParent(parent, passedBones);
		return this.bones.containsKey(parent) ? parent : null;
	}

	protected CustomBone createCustomBone(String name, CustomModelBone data, @Nullable String baseParent) {
		return new CustomBone(name, data, baseParent);
	}

	@Override
	public void collectModels(BiConsumer<IAnimation, CustomBone> consumer) {
		for (CustomBone customBone : this.pivotBones.values()) {
			if (!customBone.getData().hasModelData()) continue;
			consumer.accept(this, customBone);
		}
	}

	/**
	 * Compute animation value for the given keyframes at the specified tick
	 */
	private float computeAnimValue(QueuedAnimation queued, List<Keyframe> frames, float tick, TransformType type, @Nullable EasingType easingOverride, Consumer<Float> transitionLengthSetter) {
		Animation animation = queued.animation();
		ExtraAnimationData extraData = animation.data();
		float endTick = extraData.<Float>get(ExtraAnimationData.END_TICK_KEY).orElse(animation.length()-1);

		KeyframeLocation location = getCurrentKeyFrameLocation(frames, tick, type, queued.isAnimationPlayerAnimatorFormat() && queued.loopType().shouldPlayAgain(null, animation), animation.length(), queued.loopType().restartFromTick(null, animation), extraData.isEasingBefore());
		Keyframe currentFrame = location.keyframe();
		float startValue = this.molangRuntime.eval(currentFrame.startValue());
		float endValue = this.molangRuntime.eval(currentFrame.endValue());

		if (type == TransformType.ROTATION || type == TransformType.BEND) {
			if (!MolangLoader.isConstant(currentFrame.startValue())) {
				startValue = (float) Math.toRadians(startValue);
			}
			if (!MolangLoader.isConstant(currentFrame.endValue())) {
				endValue = (float) Math.toRadians(endValue);
			}
		}

		if (transitionLengthSetter != null) {
			if (queued.hasBeginTick() && !frames.isEmpty() && currentFrame == frames.getFirst() && extraData.<Float>get(ExtraAnimationData.BEGIN_TICK_KEY).get() > tick) {
				startValue = endValue;
				transitionLengthSetter.accept(currentFrame.length());
			} else if (queued.hasEndTick() && !frames.isEmpty() && currentFrame == frames.getLast() && endTick <= tick) {
				transitionLengthSetter.accept(animation.length() - endTick);
			} else transitionLengthSetter.accept(null);
		}


		float lerpValue = currentFrame.length() > 0 ? location.startTick() / currentFrame.length() : 0;
		// Molang keeps NaN and infinities as Bedrock does, a bone takes 0 instead
		return NumberValue.normalize(EasingType.lerpWithOverride(this.molangRuntime, startValue, endValue, currentFrame.length(), lerpValue, currentFrame.easingArgs(), currentFrame.easingType(), easingOverride));
	}

	/**
	 * Returns the {@link Keyframe} relevant to the current tick time
	 *
	 * @param frames The list of {@code KeyFrames} to filter through
	 * @param ageInTicks The current tick time
	 * @return A new {@code KeyFrameLocation} containing the current {@code KeyFrame} and the tick time used to find it
	 */
	private KeyframeLocation getCurrentKeyFrameLocation(List<Keyframe> frames, float ageInTicks, TransformType type, boolean isPlayerAnimatorLoop, float animTime, float returnToTick, boolean easeBefore) {
		if (frames.isEmpty()) return type == TransformType.SCALE ? EMPTY_SCALE_KEYFRAME_LOCATION : EMPTY_KEYFRAME_LOCATION;

		Keyframe firstFrame = isPlayerAnimatorLoop ? Keyframe.getKeyframeAtTime(frames, returnToTick) : null;
		float firstFrameEnd = 0;
		float loopLength = animTime - returnToTick;
		float totalFrameTime = 0;

		for (Keyframe frame : frames) {
			totalFrameTime += frame.length();
			if (frame == firstFrame) firstFrameEnd = totalFrameTime;

			if (totalFrameTime > ageInTicks) {
				if (isPlayerAnimatorLoop && isLoopStarted() && frame == firstFrame) {
					return getLoopSeamLocation(frames, firstFrame, firstFrameEnd + loopLength, ageInTicks + loopLength, animTime, easeBefore);
				}
				return new KeyframeLocation(frame, ageInTicks - (totalFrameTime - frame.length()));
			}
		}

		if (isPlayerAnimatorLoop) {
			return getLoopSeamLocation(frames, firstFrame, firstFrameEnd + loopLength, ageInTicks, animTime, easeBefore);
		}

		return new KeyframeLocation(frames.getLast(), ageInTicks);
	}

	/**
	 * PlayerAnimator blends a loop from its last keyframe, across the wrap, into the keyframe the restart tick falls in.
	 * {@code end} and {@code tick} run on past the wrap instead of starting over from the restart tick.
	 */
	private static KeyframeLocation getLoopSeamLocation(List<Keyframe> frames, Keyframe firstFrame, float end, float tick, float animTime, boolean easeBefore) {
		Keyframe lastFrame = frames.getLast();
		// The loop never plays past its end, not even the 0.001 tick keyframe that carries the last easing
		float start = Math.min(Keyframe.getLastKeyframeTime(frames), animTime);
		Keyframe easing = easeBefore ? firstFrame : lastFrame;
		return new KeyframeLocation(new Keyframe(end - start, lastFrame.endValue(), firstFrame.endValue(), easing.easingType(), easing.easingArgs()), tick - start);
	}

	/**
	 * Clear the {@link KeyFrameData} cache in preparation for the next animation
	 */
	protected void resetEventKeyFrames() {
		if (!this.executedKeyFrames.isEmpty()) {
			CustomKeyFrameEvents.RESET_KEYFRAMES_EVENT.invoker().handle(this, this.executedKeyFrames);
		}
		this.executedKeyFrames.clear();
	}

	// TODO Make this return void on the next update with breaking changes
	public PlayerAnimBone get3DTransformRaw(@NotNull PlayerAnimBone bone) {
		if (!this.animationState.isActive() && this.fadeOutAnim != null) {
			this.fadeOutAnim.get3DTransform(bone);
			return bone;
		}

		if (activeBones.containsKey(bone.getName())) {
			PlayerAnimBone bone1 = activeBones.get(bone.getName());
			QueuedAnimation queued = this.currentAnimation;
			if (queued != null && bone1 instanceof AdvancedPlayerAnimBone advancedBone) {
				ExtraAnimationData extraData = queued.animation().data();
				if (doingBeginTickFade(queued)) {
					bone.beginOrEndTickLerp(advancedBone, this.getAnimationTicks(), null);
				} else if (doingEndTickFade(queued)) {
					bone.beginOrEndTickLerp(advancedBone, this.getAnimationTicks() - extraData.<Float>get(ExtraAnimationData.END_TICK_KEY).get(), queued.animation());
				}
				else bone.copyOtherBoneIfNotDisabled(bone1);
			}
			else bone.copyOtherBoneIfNotDisabled(bone1);
		}
		return bone;
	}

	@Override
	public void get3DTransform(@NotNull PlayerAnimBone bone) {
		if (!modifiers.isEmpty()) {
			modifiers.getFirst().get3DTransform(bone);
			return;
		}
		get3DTransformRaw(bone);
	}

	public boolean doingBeginTickFade(@NotNull QueuedAnimation queuedAnimation) {
        return queuedAnimation.hasBeginTick() && queuedAnimation.animation().data().<Float>get(ExtraAnimationData.BEGIN_TICK_KEY).get() > this.getAnimationTicks();
	}

	public boolean doingEndTickFade(@NotNull QueuedAnimation queuedAnimation) {
		return queuedAnimation.hasEndTick() && queuedAnimation.animation().data().<Float>get(ExtraAnimationData.END_TICK_KEY).get() <= this.getAnimationTicks();
	}

	@Override
	public @NotNull FirstPersonMode getFirstPersonMode() {
		if (firstPersonMode != null) return firstPersonMode.apply(this);
		return FirstPersonMode.NONE;
	}

	@Override
	public @NotNull FirstPersonConfiguration getFirstPersonConfiguration() {
		if (firstPersonConfiguration != null) return firstPersonConfiguration.apply(this);
		return IAnimation.DEFAULT_FIRST_PERSON_CONFIG;
	}

	public AnimationController setFirstPersonMode(FirstPersonMode mode) {
		firstPersonMode = (controller) -> mode;

		return this;
	}

	public AnimationController setFirstPersonModeHandler(Function<AnimationController, FirstPersonMode> modeHandler) {
		firstPersonMode = modeHandler;

		return this;
	}

	public AnimationController setFirstPersonConfiguration(FirstPersonConfiguration config) {
		firstPersonConfiguration = (controller) -> config;

		return this;
	}

	public AnimationController setFirstPersonConfigurationHandler(Function<AnimationController, FirstPersonConfiguration> configHandler) {
		firstPersonConfiguration = configHandler;

		return this;
	}

	@Override
	@AutoreleasePool
	public void tick(AnimationData state) {
		this.animationData = state;

		if (this.fadeOutAnim != null)
			this.fadeOutAnim.tick(state);

		if (!modifiers.isEmpty())
			modifiers.getFirst().tick(state);
		else {
			handleAnimation(state);
			if (this.animationState == State.RUNNING) {
				tick += 1;
			}
		}

		removeFinishedModifiers();

		// Not in process(), which a stopped controller no longer gets
		if (this.animationState == State.STOPPED && !this.pivotBones.isEmpty()) {
			for (CustomBone bone : this.pivotBones.values()) bone.close();
			this.pivotBones.clear();
		}
	}

	@Override
	public void setupAnim(AnimationData state) {
		this.animationData = state;

		if (this.fadeOutAnim != null) {
			boolean canRemoveFadeOutAnim = this.fadeOutAnim.calculateProgress(null) >= 1;

			// Even if the fade out is finished, a fade in modifier might not be done fading into the faded out result!
            if (canRemoveFadeOutAnim) {
                for (int i = modifiers.size() - 1; i >= 0; i--) {
                    if (modifiers.get(i) instanceof AbstractFadeModifier previous
                            && previous.isAddedByParent()) {
                        canRemoveFadeOutAnim = false;
                        break;
                    }
                }
			}

			if (canRemoveFadeOutAnim)
				this.fadeOutAnim = null;
			else
				this.fadeOutAnim.setupAnim(state);
		}

		if (!modifiers.isEmpty())
			modifiers.getFirst().setupAnim(state);
		else process(state);

		removeFinishedModifiers();
	}

	public void removeFinishedModifiers() {
		for (int i = 0; i < modifiers.size(); i++) {
			if (modifiers.get(i).canRemove()) {
				removeModifier(i--);
			}
		}
	}

	public Vec3f getBonePosition(String name) {
		if (bonePositions.containsKey(name)) return bonePositions.get(name);
		if (pivotBones.containsKey(name)) return pivotBones.get(name).getPivot();
		return Vec3f.ZERO;
	}

	/**
	 * PLEASE DON'T USE THIS UNLESS YOU KNOW WHAT YOU'RE DOING.
	 * THE {@link AnimationController#linkModifiers()} METHOD MUST BE CALLED EVERYTIME ANYTHING IN THE MODIFIER LIST IS CHANGED.
	 */
	@ApiStatus.Internal
	public List<AbstractModifier> getModifiers() {
		return modifiers;
	}

	public AnimationController addModifier(@NotNull AbstractModifier modifier, int idx) {
		modifier.setHost(this);
		modifiers.add(idx, modifier);
		linkModifiers();
		return this;
	}

	public AnimationController addModifierBefore(@NotNull AbstractModifier modifier) {
		this.addModifier(modifier, 0);
		return this;
	}

	public AnimationController addModifierLast(@NotNull AbstractModifier modifier) {
		this.addModifier(modifier, modifiers.size());
		return this;
	}

	public AnimationController removeModifier(int idx) {
		modifiers.remove(idx);
		linkModifiers();
		return this;
	}

	public AnimationController removeAllModifiers() {
		modifiers.clear();
		return this;
	}

	public int getModifierCount() {
		return modifiers.size();
	}

	public @Nullable AbstractModifier getModifier(int idx) {
		try {
			return modifiers.get(idx);
		} catch (IndexOutOfBoundsException e) {
			return null;
		}
	}

	public boolean removeModifierIf(Predicate<? super AbstractModifier> predicate) {
		boolean success = modifiers.removeIf(predicate);
		linkModifiers();
		return success;
	}

	protected void linkModifiers() {
		Iterator<AbstractModifier> modifierIterator = modifiers.iterator();
		if (modifierIterator.hasNext()) {
			AbstractModifier tmp = modifierIterator.next();
			while (modifierIterator.hasNext()) {
				AbstractModifier tmp2 = modifierIterator.next();
				tmp.setAnim(tmp2);
				tmp = tmp2;
			}
			tmp.setAnim(internalAnimationAccessor);
		}
	}

	public AdvancedPlayerAnimBone registerPlayerAnimBone(String name) {
		return registerPlayerAnimBone(new AdvancedPlayerAnimBone(name));
	}

	/**
	 * Adds the given bone to the bones list for this controller
	 * <p>
	 * This is normally handled automatically by the mod
	 */
	public AdvancedPlayerAnimBone registerPlayerAnimBone(AdvancedPlayerAnimBone bone) {
		this.bones.put(bone.getName(), bone);
		return bone;
	}

	/**
	 * Allows you to get a bone from the controller.
	 * This is used so you can disable/enable bone axes mid-animation,
	 * and you probably shouldn't touch anything other than that.
	 *
	 * @param name Name of the bone you want to get.
	 * @return The requested bone.
	 */
	public @Nullable AdvancedPlayerAnimBone getBone(String name) {
		return this.bones.get(name);
	}

	/**
	 * Every render frame, the {@code AnimationController} will call this handler for <u>each</u> animatable that is being rendered
	 * <p>
	 * This handler defines which animation should be currently playing, and returning a {@link PlayState} to tell the controller what to do next
	 * <p>
	 * Example Usage:
	 * <pre>{@code
	 * AnimationFrameHandler myIdleWalkHandler = state -> {
	 *	if (state.isMoving()) {
	 *		return animationSetter.apply(myWalkAnimation);
	 *	}
	 *  return animationSetter.apply(myIdleAnimation);
	 *};}</pre>
	 */
	@FunctionalInterface
	public interface AnimationStateHandler {
		/**
		 * The handling method, called each frame
		 * <p>
		 * Return {@link PlayState#CONTINUE} to tell the controller to continue animating,
		 * or return {@link PlayState#STOP} to tell it to stop playing all animations and wait for the next {@link PlayState#CONTINUE} return.
		 */
		PlayState handle(AnimationController controller, AnimationData state, AnimationSetter animationSetter);
	}

	@FunctionalInterface
	public interface AnimationSetter {
		default PlayState setAnimation(RawAnimation animation) {
			return setAnimation(animation, 0);
		}
		PlayState setAnimation(RawAnimation animation, int startFromTick);
	}

	@SuppressWarnings("ConstantConditions")
	private static class InternalAnimationAccessor extends AnimationContainer<AnimationController> {
		private InternalAnimationAccessor(AnimationController controller) {
			super(controller);
		}

		@Override
		public void tick(AnimationData state) {
			this.anim.handleAnimation(state);
			if (this.anim.animationState == State.RUNNING) this.anim.tick += 1;
		}

		@Override
		public void setupAnim(AnimationData state) {
			this.anim.process(state);
		}

		@Override
		public void get3DTransform(@NotNull PlayerAnimBone bone) {
			this.anim.get3DTransformRaw(bone);
		}
	}

    @Override
    public String toString() {
        return "AnimationController{" +
                "currentAnimation=" + getCurrentAnimationInstance() +
                ", tick=" + getAnimationTicks() +
                ", modifiers=" + modifiers +
                '}';
    }
}
