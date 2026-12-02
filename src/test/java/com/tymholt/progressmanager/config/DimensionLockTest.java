package com.tymholt.progressmanager.config;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for the class {@link DimensionLock}.
 */
class DimensionLockTest {

    private boolean netherLocked;
    private boolean endLocked;

    @BeforeAll
    static void bootstrapMinecraft() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @BeforeEach
    void rememberLockStates() {
        this.netherLocked = DimensionLock.NETHER.isLocked();
        this.endLocked = DimensionLock.END.isLocked();
    }

    @AfterEach
    void restoreLockStates() {
        DimensionLock.NETHER.setLocked(this.netherLocked);
        DimensionLock.END.setLocked(this.endLocked);
    }

    /**
     * Test if both dimensions use their expected config keys.
     */
    @Test
    void returnsConfigKeysForTrackedDimensions() {
        assertEquals("dimensions.nether.locked", DimensionLock.NETHER.getConfigKey());
        assertEquals("dimensions.end.locked", DimensionLock.END.getConfigKey());
    }

    /**
     * Test if loading a config value updates the lock state.
     */
    @ParameterizedTest
    @CsvSource({"true, true", "false, false", ", false"})
    void loadsLockStateFromConfigValue(String value, boolean locked) {
        final DimensionLock dimension = DimensionLock.NETHER;
        dimension.setLocked(!locked);
        dimension.onLoad(value);

        assertEquals(locked, dimension.isLocked());
    }

    /**
     * Test if writing a config value returns the current lock state.
     */
    @ParameterizedTest
    @CsvSource({"true, true", "false, false"})
    void writesCurrentLockStateAsConfigValue(boolean locked, String value) {
        final DimensionLock dimension = DimensionLock.NETHER;
        dimension.setLocked(locked);

        assertEquals(value, dimension.onWrite());
    }

    /**
     * Test if the lock state is looked up for the requested dimension.
     */
    @Test
    void returnsLockStateForRequestedDimension() {
        DimensionLock.NETHER.setLocked(true);
        DimensionLock.END.setLocked(false);

        assertTrue(DimensionLock.isDimensionLocked(Level.NETHER));
        assertFalse(DimensionLock.isDimensionLocked(Level.END));
        assertFalse(DimensionLock.isDimensionLocked(Level.OVERWORLD));
    }

    /**
     * Test if tracked dimensions use their enum names and other dimensions use their level identifiers.
     */
    @Test
    void returnsDimensionNameForRequestedDimension() {
        assertEquals("NETHER", DimensionLock.getDimensionName(Level.NETHER));
        assertEquals("END", DimensionLock.getDimensionName(Level.END));
        assertEquals("minecraft:overworld", DimensionLock.getDimensionName(Level.OVERWORLD));
    }
}
