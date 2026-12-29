package com.zigythebird.playeranimtests;

import com.google.gson.JsonParser;
import com.zigythebird.playeranimcore.animation.Animation;
import com.zigythebird.playeranimcore.animation.AnimationController;
import com.zigythebird.playeranimcore.animation.AnimationData;
import com.zigythebird.playeranimcore.animation.HumanoidAnimationController;
import com.zigythebird.playeranimcore.animation.RawAnimation;
import com.zigythebird.playeranimcore.enums.PlayState;
import com.zigythebird.playeranimcore.event.EventResult;
import com.zigythebird.playeranimcore.loading.UniversalAnimLoader;
import com.zigythebird.playeranimcore.molang.MolangLoader;
import com.zigythebird.playeranimtests.framework.TestAnimationController;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

/**
 * An animation keeps time with the clock through its wraps and from one stage to the next, whatever part of a tick
 * the frames fall on.
 */
class LoopTimingTest {
    private static final float EPSILON = 0.01f;

    @ParameterizedTest(name = "a frame every {0} ticks")
    @ValueSource(floats = {0.083f, 0.139f, 1 / 3f, 0.7f, 1.9f, 23.4f})
    void loopKeepsTimeWithTheClock(float frame) {
        Animation turn = turn("turn", 10, 0, 90);
        AnimationController controller = playing(RawAnimation.begin().thenLoop(turn));
        Clock clock = new Clock(controller);
        for (int i = 0; i * frame < 400; i++) {
            clock.drawAt(i * frame);
            assertOnTime(i * frame % 10, 10, controller);
        }
    }

    @ParameterizedTest(name = "a frame every {0} ticks")
    @ValueSource(floats = {0.083f, 0.139f, 1 / 3f, 0.7f, 1.9f, 23.4f})
    void loopReturningToATickKeepsTimeWithTheClock(float frame) {
        Animation turn = turn("turn", 10, 0, 90);
        AnimationController controller = playing(RawAnimation.begin().then(turn, Animation.LoopType.returnToTickLoop(4)));
        Clock clock = new Clock(controller);
        for (int i = 0; i * frame < 400; i++) {
            float time = i * frame;
            clock.drawAt(time);
            assertOnTime(time < 10 ? time : 4 + (time - 10) % 6, 6, controller);
        }
    }

    @Test
    void loopReturningToItsOwnEndStaysThere() {
        Animation turn = turn("turn", 10, 0, 90);
        AnimationController controller = playing(RawAnimation.begin().then(turn, Animation.LoopType.returnToTickLoop(10)));
        Clock clock = new Clock(controller);
        for (float time = 0; time < 30; time += 0.7f) clock.drawAt(time);
        Assertions.assertEquals(90, headYaw(controller), EPSILON);
    }

    @Test
    void nextStageTakesOverWhereTheClockIs() {
        AnimationController controller = playing(RawAnimation.begin().thenPlay(turn("first", 5, 10, 20)).thenPlay(turn("second", 20, 50, 90)));
        List<String> heard = heardFrom(controller);
        Clock clock = new Clock(controller);
        clock.drawAt(4.4f);
        Assertions.assertEquals(18.8f, headYaw(controller), EPSILON);
        clock.drawAt(5.4f);
        Assertions.assertEquals(50.8f, headYaw(controller), EPSILON);
        clock.drawAt(6.4f);
        Assertions.assertEquals(52.8f, headYaw(controller), EPSILON);
        Assertions.assertEquals(List.of("first", "second"), heard);
    }

    @Test
    void stageShorterThanWhatIsCarriedIntoItKeepsTheTime() {
        AnimationController controller = playing(RawAnimation.begin().thenPlay(turn("first", 5, 10, 20)).thenWait(0).thenPlay(turn("second", 20, 50, 90)));
        Clock clock = new Clock(controller);
        clock.drawAt(4.4f);
        clock.drawAt(5.4f);
        Assertions.assertEquals(50.8f, headYaw(controller), EPSILON);
        clock.drawAt(6.4f);
        Assertions.assertEquals(52.8f, headYaw(controller), EPSILON);
    }

    @Test
    void loopEnteredPastItsEndIsWhereTheClockIsAndIsHeardOnce() {
        AnimationController controller = playing(RawAnimation.begin().thenPlay(turn("first", 5, 10, 20)).thenLoop(turn("second", 10, 0, 90)));
        List<String> heard = heardFrom(controller);
        Clock clock = new Clock(controller);
        clock.drawAt(0);
        clock.drawAt(23.4f);
        Assertions.assertEquals(75.6f, headYaw(controller), EPSILON);
        clock.drawAt(23.5f);
        Assertions.assertEquals(76.5f, headYaw(controller), EPSILON);
        Assertions.assertEquals(List.of("first", "second"), heard);
    }

    @Test
    void animationChosenBetweenTicksStartsFromItsStart() {
        AtomicReference<RawAnimation> chosen = new AtomicReference<>(RawAnimation.begin().thenLoop(turn("long", 40, 0, 90)));
        AnimationController controller = choosing(chosen);
        Clock clock = new Clock(controller);
        clock.drawAt(15.4f);

        chosen.set(RawAnimation.begin().thenLoop(turn("short", 10, 0, 90)));
        clock.drawAt(15.6f);
        Assertions.assertEquals(0, headYaw(controller), EPSILON);
        clock.drawAt(15.8f);
        Assertions.assertEquals(1.8f, headYaw(controller), EPSILON);
    }

    @Test
    void queueChosenBetweenTicksPlaysItsFirstStage() {
        AtomicReference<RawAnimation> chosen = new AtomicReference<>(RawAnimation.begin().thenLoop(turn("long", 40, 0, 90)));
        AnimationController controller = choosing(chosen);
        Clock clock = new Clock(controller);
        clock.drawAt(15.4f);

        chosen.set(RawAnimation.begin().thenPlay(turn("first", 10, 10, 20)).thenLoop(turn("second", 20, 50, 90)));
        clock.drawAt(15.6f);
        Assertions.assertEquals(10, headYaw(controller), EPSILON);
        clock.drawAt(20.6f);
        Assertions.assertEquals(15, headYaw(controller), EPSILON);
        clock.drawAt(26.6f);
        Assertions.assertEquals(52, headYaw(controller), EPSILON);
    }

    /**
     * Triggered in the handler, an animation plays as one triggered between two frames: from the part of a tick the frame falls on.
     */
    @ParameterizedTest(name = "from tick {0}")
    @ValueSource(ints = {0, 30})
    void animationTriggeredByTheHandlerPlaysAtOnce(int startTick) {
        AtomicReference<RawAnimation> triggered = new AtomicReference<>();
        RawAnimation loop = RawAnimation.begin().thenLoop(turn("loop", 10, -90, 0));
        AnimationController controller = new HumanoidAnimationController((host, _, setter) -> {
            RawAnimation next = triggered.getAndSet(null);
            if (next == null) return setter.setAnimation(loop);
            host.triggerAnimation(next, startTick);
            return PlayState.CONTINUE;
        }, MolangLoader::createNewEngine);
        Clock clock = new Clock(controller);
        clock.drawAt(15.4f);

        triggered.set(RawAnimation.begin().thenLoop(turn("next", 45, 0, 90)));
        clock.drawAt(15.6f);
        Assertions.assertEquals((startTick + 0.6f) * 2, headYaw(controller), EPSILON);
        clock.drawAt(17.6f);
        Assertions.assertEquals((startTick + 2.6f) * 2, headYaw(controller), EPSILON);
    }

    @Test
    void animationTriggeredByTheHandlerOfAnIdleControllerPlaysAtOnce() {
        RawAnimation next = RawAnimation.begin().thenLoop(turn("next", 45, 0, 90));
        AnimationController controller = new HumanoidAnimationController((host, _, _) -> {
            host.triggerAnimation(next);
            return PlayState.CONTINUE;
        }, MolangLoader::createNewEngine);
        new Clock(controller).drawAt(0.6f);
        Assertions.assertEquals(1.2f, headYaw(controller), EPSILON);
    }

    @Test
    void queueClearedWhileItsStageEndsStopsTheController() {
        AtomicBoolean cleared = new AtomicBoolean();
        AnimationController controller = new TestAnimationController() {
            @Override
            protected void resetEventKeyFrames() {
                super.resetEventKeyFrames();
                if (cleared.get()) this.animationQueue.clear();
            }
        };
        controller.triggerAnimation(RawAnimation.begin().thenPlay(turn("first", 5, 10, 20)).thenPlay(turn("second", 20, 50, 90)));
        Clock clock = new Clock(controller);
        clock.drawAt(4.4f);

        cleared.set(true);
        clock.drawAt(5.4f);
        clock.drawAt(5.6f);
        Assertions.assertFalse(controller.isActive());
    }

    /**
     * Ticks and draws the controller as the game does: 20 ticks a second, and frames wherever they fall between them.
     */
    private static class Clock {
        private final AnimationController controller;
        private int ticks;

        private Clock(AnimationController controller) {
            this.controller = controller;
        }

        private void drawAt(float time) {
            for (; this.ticks < (int) time; this.ticks++) this.controller.tick(new AnimationData(0, 0, false));
            this.controller.setupAnim(new AnimationData(0, time - this.ticks, false));
        }
    }

    private static AnimationController playing(RawAnimation animation) {
        AnimationController controller = new TestAnimationController();
        controller.triggerAnimation(animation);
        return controller;
    }

    private static List<String> heardFrom(AnimationController controller) {
        List<String> heard = new ArrayList<>();
        controller.setSoundKeyframeHandler((_, _, sound, _) -> {
            heard.add(sound.getSound());
            return EventResult.PASS;
        });
        return heard;
    }

    private static AnimationController choosing(AtomicReference<RawAnimation> chosen) {
        return new HumanoidAnimationController((_, _, setter) -> setter.setAnimation(chosen.get()), MolangLoader::createNewEngine);
    }

    /**
     * @param loopLength the end of a loop and its start are the same moment, whichever side of it rounding puts a frame
     */
    private static void assertOnTime(float expectedTick, float loopLength, AnimationController controller) {
        float played = headYaw(controller) / 9;
        Assertions.assertEquals(0, Math.IEEEremainder(played - expectedTick, loopLength), EPSILON,
                () -> "at tick " + played + " instead of " + expectedTick);
    }

    private static float headYaw(AnimationController controller) {
        return (float) Math.toDegrees(controller.get3DTransform("head").rotation.y);
    }

    /**
     * The head turning evenly, with a sound of the animation's own name at its start.
     */
    private static Animation turn(String name, int ticks, int fromYaw, int toYaw) {
        float seconds = ticks / 20f;
        String json = """
                {"animations": {"%1$s": {
                  "animation_length": %2$s,
                  "sound_effects": {"0.0": {"effect": "%1$s"}},
                  "bones": {"head": {"rotation": {"0.0": [0, %3$d, 0], "%2$s": [0, %4$d, 0]}}}
                }}}
                """.formatted(name, seconds, fromYaw, toYaw);
        return UniversalAnimLoader.loadAnimations(JsonParser.parseString(json).getAsJsonObject()).get(name);
    }
}
