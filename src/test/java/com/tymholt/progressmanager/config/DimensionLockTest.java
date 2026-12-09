package com.tymholt.progressmanager.config;

import com.tymholt.progressmanager.modules.dimensionlock.Dimension;
import com.tymholt.progressmanager.modules.dimensionlock.DimensionLock;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for the class {@link DimensionLock}.
 */
class DimensionLockTest {

    private boolean netherLocked;
    private boolean endLocked;
    private boolean overworldLocked;

    @BeforeAll
    static void bootstrapMinecraft() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @BeforeEach
    void rememberLockStates() {
        this.netherLocked = DimensionLock.isLocked(Dimension.NETHER);
        this.endLocked = DimensionLock.isLocked(Dimension.END);
        this.overworldLocked = DimensionLock.isLocked(Dimension.OVERWORLD);
    }

    @AfterEach
    void restoreLockStates() {
        DimensionLock.setLocked(Dimension.NETHER, this.netherLocked);
        DimensionLock.setLocked(Dimension.END, this.endLocked);
        DimensionLock.setLocked(Dimension.OVERWORLD, this.overworldLocked);
    }

    /**
     * Test if all tracked dimensions use their expected config keys.
     */
    @Test
    void returnsConfigKeysForTrackedDimensions() {
        DimensionLock.setLocked(Dimension.OVERWORLD, false);
        DimensionLock.setLocked(Dimension.NETHER, false);
        DimensionLock.setLocked(Dimension.END, false);

        final Set<String> keys = Arrays.stream(DimensionLock.getAll())
                .map(DimensionLock::getConfigKey)
                .collect(Collectors.toSet());

        assertEquals(Set.of("dimensions.OVERWORLD.locked", "dimensions.NETHER.locked", "dimensions.END.locked"), keys);
    }

    /**
     * Test if loading a config value updates the lock state.
     */
    @ParameterizedTest
    @CsvSource({"true, true", "false, false", ", false"})
    void loadsLockStateFromConfigValue(String value, boolean locked) {
        DimensionLock.setLocked(Dimension.NETHER, !locked);
        getNetherLock().onLoad(value);

        assertEquals(locked, DimensionLock.isLocked(Dimension.NETHER));
    }

    /**
     * Test if writing a config value returns the current lock state.
     */
    @ParameterizedTest
    @CsvSource({"true, true", "false, false"})
    void writesCurrentLockStateAsConfigValue(boolean locked, String value) {
        DimensionLock.setLocked(Dimension.NETHER, locked);

        assertEquals(value, getNetherLock().onWrite());
    }

    /**
     * Test if the lock state is looked up for the requested dimension.
     */
    @Test
    void returnsLockStateForRequestedDimension() {
        DimensionLock.setLocked(Dimension.NETHER, true);
        DimensionLock.setLocked(Dimension.END, false);
        DimensionLock.setLocked(Dimension.OVERWORLD, false);

        assertTrue(DimensionLock.isLocked(Dimension.NETHER));
        assertFalse(DimensionLock.isLocked(Dimension.END));
        assertFalse(DimensionLock.isLocked(Dimension.OVERWORLD));
    }

    /**
     * Test if Minecraft levels resolve to their matching dimension.
     */
    @Test
    void returnsDimensionForRequestedLevel() {
        assertEquals(Dimension.NETHER, Dimension.getDimensionForLevel(Level.NETHER));
        assertEquals(Dimension.END, Dimension.getDimensionForLevel(Level.END));
        assertEquals(Dimension.OVERWORLD, Dimension.getDimensionForLevel(Level.OVERWORLD));
    }

    private static DimensionLock getNetherLock() {
        return Arrays.stream(DimensionLock.getAll())
                .filter(lock -> lock.getConfigKey().equals("dimensions.NETHER.locked"))
                .findFirst()
                .orElseThrow();
    }
}
