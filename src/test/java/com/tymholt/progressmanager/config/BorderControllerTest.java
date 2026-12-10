package com.tymholt.progressmanager.config;

import com.tymholt.progressmanager.modules.border.BorderControllerModule;
import com.tymholt.progressmanager.modules.border.BorderControllerModule.Keyframe;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tests for the class {@link BorderControllerModule}.
 */
class BorderControllerTest {

    /**
     * Test if removing a time removes all matching keyframes and preserves the others.
     */
    @Test
    void removesAllKeyframesAtTheRequestedTime() {
        final Keyframe first = new Keyframe(0, 0, 0, 4000, null);
        final Keyframe last = new Keyframe(24000, 750, -200, 500, null);
        final BorderControllerModule controller = new BorderControllerModule();
        controller.addKeyframe(first);
        controller.addKeyframe(new Keyframe(12000, 500, -200, 2000, null));
        controller.addKeyframe(new Keyframe(12000, 500, -200, 1000, null));
        controller.addKeyframe(last);

        controller.removeKeyframes(12000);

        assertEquals(List.of(first, last), controller.getKeyframes());
    }

    /**
     * Test if loading a new property replaces the current keyframes.
     */
    @Test
    void replacesExistingKeyframesWhenLoading() {
        final BorderControllerModule controller = new BorderControllerModule();
        controller.addKeyframe(new Keyframe(0, 0, 0, 4000, null));

        controller.onLoad("timeTicks:12000,x:500,z:-200,diameter:2000");

        assertEquals(List.of(new Keyframe(12000, 500, -200, 2000, null)), controller.getKeyframes());
    }

    /**
     * Test if loading unsorted rows sorts the keyframes and preserves the order of equal times.
     */
    @Test
    void sortsLoadedKeyframesAndPreservesTheOrderOfEqualTimes() {
        final String value = """
                timeTicks:12000,x:500,z:-200,diameter:2000,message:First at 12000t
                timeTicks:24000,x:750,z:-200,diameter:500
                timeTicks:0,x:0,z:0,diameter:4000
                timeTicks:12000,x:500,z:-200,diameter:1000,message:Last at 12000t
                """;
        final BorderControllerModule controller = new BorderControllerModule();

        controller.onLoad(value);

        assertEquals(List.of(
                new Keyframe(0, 0, 0, 4000, null),
                new Keyframe(12000, 500, -200, 2000, "First at 12000t"),
                new Keyframe(12000, 500, -200, 1000, "Last at 12000t"),
                new Keyframe(24000, 750, -200, 500, null)
        ), controller.getKeyframes());
    }
}
