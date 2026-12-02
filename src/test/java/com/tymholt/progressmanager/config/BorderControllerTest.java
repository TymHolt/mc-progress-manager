package com.tymholt.progressmanager.config;

import com.tymholt.progressmanager.config.BorderController.Keyframe;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for the class {@link BorderController}.
 */
class BorderControllerTest {

    /**
     * Test if removing a time removes all matching keyframes and preserves the others.
     */
    @Test
    void removesAllKeyframesAtTheRequestedTime() {
        final Keyframe first = new Keyframe(0, 0, 0, 4000, null);
        final Keyframe last = new Keyframe(24000, 750, -200, 500, null);
        final BorderController controller = new BorderController();
        controller.addKeyframe(first);
        controller.addKeyframe(new Keyframe(12000, 500, -200, 2000, null));
        controller.addKeyframe(new Keyframe(12000, 500, -200, 1000, null));
        controller.addKeyframe(last);

        controller.removeKeyframes(12000);

        assertEquals(List.of(first, last), controller.getKeyframes());
    }

    /**
     * Test if loading a missing or empty property clears the current keyframes.
     */
    @ParameterizedTest
    @NullAndEmptySource
    void clearsKeyframesWhenLoadingAMissingOrEmptyValue(String value) {
        final BorderController controller = new BorderController();
        controller.addKeyframe(new Keyframe(0, 0, 0, 4000, null));

        controller.onLoad(value);

        assertTrue(controller.getKeyframes().isEmpty());
    }

    /**
     * Test if loading unsorted rows sorts the keyframes and preserves the order of equal times.
     */
    @Test
    void sortsLoadedKeyframesAndPreservesTheOrderOfEqualTimes() {
        final String value = """
                12000,500,-200,2000,First at 12000t
                24000,750,-200,500
                0,0,0,4000
                12000,500,-200,1000,Last at 12000t
                """;
        final BorderController controller = new BorderController();

        controller.onLoad(value);

        assertEquals(List.of(
                new Keyframe(0, 0, 0, 4000, null),
                new Keyframe(12000, 500, -200, 2000, "First at 12000t"),
                new Keyframe(12000, 500, -200, 1000, "Last at 12000t"),
                new Keyframe(24000, 750, -200, 500, null)
        ), controller.getKeyframes());
    }
}
