package com.tymholt.progressmanager.modules.border;

import net.minecraft.resources.Identifier;

import java.time.Instant;

/**
 * Represents a scheduled start for the border playback.
 *
 * @param dimension The dimension to start the playback in.
 * @param time      The time to start the playback at.
 */
record ScheduledStart(Identifier dimension, Instant time) {

}
