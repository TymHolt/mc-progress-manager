package com.tymholt.progressmanager.modules.border;

import java.util.HashMap;
import java.util.Map;

/** Represents a keyframe for the border playback */
record Keyframe(int timeTicks, double x, double z, double diameter, String message) {

    private static final String TIME_TICKS = "timeTicks";
    private static final String X = "x";
    private static final String Z = "z";
    private static final String DIAMETER = "diameter";
    private static final String MESSAGE = "message";

    Map<String, String> toMap() {
        final Map<String, String> mapping = new HashMap<>();
        mapping.put(TIME_TICKS, Integer.toString(timeTicks));
        mapping.put(X, Double.toString(x));
        mapping.put(Z, Double.toString(z));
        mapping.put(DIAMETER, Double.toString(diameter));
        if (message != null)
            mapping.put(MESSAGE, message);
        return mapping;
    }

    static Keyframe fromMap(Map<String, String> mapping) {
        final int timeTicks = Integer.parseInt(mapping.get(TIME_TICKS));
        final double x = Double.parseDouble(mapping.get(X));
        final double z = Double.parseDouble(mapping.get(Z));
        final double diameter = Double.parseDouble(mapping.get(DIAMETER));
        final String message = mapping.getOrDefault(MESSAGE, null);
        return new Keyframe(timeTicks, x, z, diameter, message);
    }
}
