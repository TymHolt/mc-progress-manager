package com.tymholt.progressmanager.config;

/** A setting that can be written to and loaded from a properties file. */
public interface IConfigurable {

    /**
     * The key to store the property values with.
     *
     * @return A {@link String} containing the key.
     */
    String getConfigKey();

    /**
     * Return the current property value of this setting. Called by {@link ModConfig} before writing.
     *
     * @return A {@link String} containing the property value.
     */
    String onWrite();

    /**
     * Set the property value. Called by {@link ModConfig} after loading.
     *
     * @param value The new value.
     */
    void onLoad(String value);
}
