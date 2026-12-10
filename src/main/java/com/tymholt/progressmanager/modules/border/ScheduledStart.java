package com.tymholt.progressmanager.modules.border;

import net.minecraft.resources.Identifier;

import java.time.Instant;

record ScheduledStart(Identifier dimension, Instant time) {

}
