package com.tymholt.progressmanager.modules.border;

import net.minecraft.server.level.ServerLevel;

import java.util.List;

final class Playback {

    final ServerLevel level;
    final List<Keyframe> frames;
    int nextIndex = 1;
    int elapsedTicks = -1;

    Playback(ServerLevel level, List<Keyframe> frames) {
        this.level = level;
        this.frames = frames;
    }
}
