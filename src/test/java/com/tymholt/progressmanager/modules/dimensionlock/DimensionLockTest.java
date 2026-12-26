package com.tymholt.progressmanager.modules.dimensionlock;

import com.tymholt.progressmanager.config.ModConfig;
import com.tymholt.progressmanager.config.ModConfigTestSupport;
import com.tymholt.progressmanager.game.Dimension;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for the class {@link DimensionLockModule}.
 */
class DimensionLockTest {

    @TempDir
    Path temp;

    private boolean netherLocked;
    private boolean endLocked;
    private boolean overworldLocked;
    private boolean allowOps;

    @BeforeAll
    static void bootstrapMinecraft(@TempDir Path configDirectory) throws ReflectiveOperationException {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        ModConfigTestSupport.initializeLogging(configDirectory);
    }

    @BeforeEach
    void rememberLockStates() {
        this.netherLocked = DimensionLockModule.isLocked(Dimension.NETHER);
        this.endLocked = DimensionLockModule.isLocked(Dimension.END);
        this.overworldLocked = DimensionLockModule.isLocked(Dimension.OVERWORLD);
        this.allowOps = DimensionLockModule.allowsOps();
    }

    @AfterEach
    void restoreLockStates() {
        DimensionLockModule.setLocked(Dimension.NETHER, this.netherLocked);
        DimensionLockModule.setLocked(Dimension.END, this.endLocked);
        DimensionLockModule.setLocked(Dimension.OVERWORLD, this.overworldLocked);
        DimensionLockModule.setAllowOps(this.allowOps);
    }

    /**
     * Test if all tracked dimensions use their expected config keys.
     */
    @Test
    void writesConfigKeysForTrackedDimensions() {
        final ModConfig config = ModConfigTestSupport.createConfig(temp.resolve("mod.properties"));
        DimensionLockModule.setLocked(Dimension.OVERWORLD, true);
        DimensionLockModule.setLocked(Dimension.NETHER, true);
        DimensionLockModule.setLocked(Dimension.END, true);

        DimensionLockModule.getInstance().writeToConfig(config);

        assertTrue(config.getBoolean("dimensions.OVERWORLD.locked", false));
        assertTrue(config.getBoolean("dimensions.NETHER.locked", false));
        assertTrue(config.getBoolean("dimensions.END.locked", false));
    }

    /**
     * Test if loading a config value updates the lock state.
     */
    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void loadsLockStateFromConfigValue(boolean locked) {
        final ModConfig config = ModConfigTestSupport.createConfig(temp.resolve("mod.properties"));
        config.setBoolean("dimensions.allowOps", false);
        config.setBoolean("dimensions.OVERWORLD.locked", false);
        config.setBoolean("dimensions.NETHER.locked", locked);
        config.setBoolean("dimensions.END.locked", false);
        DimensionLockModule.setLocked(Dimension.NETHER, !locked);

        DimensionLockModule.getInstance().loadFromConfig(config);

        assertEquals(locked, DimensionLockModule.isLocked(Dimension.NETHER));
    }

    /**
     * Test if writing a config value returns the current lock state.
     */
    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void writesCurrentLockStateAsConfigValue(boolean locked) {
        final ModConfig config = ModConfigTestSupport.createConfig(temp.resolve("mod.properties"));
        DimensionLockModule.setLocked(Dimension.NETHER, locked);
        DimensionLockModule.getInstance().writeToConfig(config);

        assertEquals(locked, config.getBoolean("dimensions.NETHER.locked", !locked));
    }

    /** Test if the operator bypass is loaded from the config. */
    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void loadsOperatorBypassFromConfig(boolean allowOps) {
        final ModConfig config = ModConfigTestSupport.createConfig(temp.resolve("mod.properties"));
        config.setBoolean("dimensions.OVERWORLD.locked", false);
        config.setBoolean("dimensions.NETHER.locked", false);
        config.setBoolean("dimensions.END.locked", false);
        config.setBoolean("dimensions.allowOps", allowOps);
        DimensionLockModule.setAllowOps(!allowOps);

        DimensionLockModule.getInstance().loadFromConfig(config);

        assertEquals(allowOps, DimensionLockModule.allowsOps());
    }

    /** Test if the current operator bypass state is written to the config. */
    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void writesOperatorBypassToConfig(boolean allowOps) {
        final ModConfig config = ModConfigTestSupport.createConfig(temp.resolve("mod.properties"));
        DimensionLockModule.setAllowOps(allowOps);

        DimensionLockModule.getInstance().writeToConfig(config);

        assertEquals(allowOps, config.getBoolean("dimensions.allowOps", !allowOps));
    }

    /** Test if a missing operator bypass setting disables the bypass. */
    @Test
    void defaultsToDisabledOperatorBypass() {
        final ModConfig config = ModConfigTestSupport.createConfig(temp.resolve("mod.properties"));
        config.setBoolean("dimensions.OVERWORLD.locked", false);
        config.setBoolean("dimensions.NETHER.locked", false);
        config.setBoolean("dimensions.END.locked", false);
        DimensionLockModule.setAllowOps(true);

        DimensionLockModule.getInstance().loadFromConfig(config);

        assertFalse(DimensionLockModule.allowsOps());
    }

    /**
     * Test if the lock state is looked up for the requested dimension.
     */
    @Test
    void returnsLockStateForRequestedDimension() {
        DimensionLockModule.setLocked(Dimension.NETHER, true);
        DimensionLockModule.setLocked(Dimension.END, false);
        DimensionLockModule.setLocked(Dimension.OVERWORLD, false);

        assertTrue(DimensionLockModule.isLocked(Dimension.NETHER));
        assertFalse(DimensionLockModule.isLocked(Dimension.END));
        assertFalse(DimensionLockModule.isLocked(Dimension.OVERWORLD));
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
}
