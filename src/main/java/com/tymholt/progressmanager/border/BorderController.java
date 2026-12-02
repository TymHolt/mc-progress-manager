package com.tymholt.progressmanager.border;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Stores world border keyframes in order.
 */
public final class BorderController {

    public record Keyframe(int timeTicks, double x, double z, double diameter) {}

    private final List<Keyframe> keyframes = new ArrayList<>();

    /**
     * Add the given {@link Keyframe}.
     */
    public void addKeyframe(Keyframe keyframe) {
        this.keyframes.add(keyframe);
        this.keyframes.sort(Comparator.comparingInt(Keyframe::timeTicks));
    }

    /**
     * @return A copy of the {@link List} that contains all {@link Keyframe}.
     */
    public List<Keyframe> getKeyframes() {
        return List.copyOf(this.keyframes);
    }
}
