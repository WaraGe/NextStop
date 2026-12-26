// SPDX-License-Identifier: GPL-3.0-only
// NextStop v0.1.3 — type-safe reads from a SharedPreferences snapshot (pure Java, no Android imports).
package dev.warage.nextstop;

import java.util.Map;

/**
 * v0.1.3: typed reads over a {@code SharedPreferences.getAll()} snapshot.
 *
 * <p>{@code SharedPreferences.getInt / getString / getBoolean / getLong} cast the stored value
 * and throw a {@link ClassCastException} when the key holds another type (a corrupted prefs XML,
 * a restored or edited file, a future version that stores a key under a different type). The
 * app already read the alight settings, the stored routes and the ride book via {@code getAll()}
 * + {@link AlightSettings} helpers, but the updater state ({@code UpdateCenter}), the theme
 * choice, the launcher icon choice and the collapsible-section flags still used typed getters —
 * one mismatched value crashed the screen or the update check. {@code getAll()} returns the raw
 * map without casting; each reader here checks the value's type and falls back to the default
 * instead. Pure Java so the desktop JVM tests can exercise every type mismatch.
 */
final class SafePrefs {
  private final Map<String, ?> values;

  private SafePrefs(Map<String, ?> values) {
    this.values = values;
  }

  /** Snapshot wrapper; {@code null} behaves like an empty store. */
  static SafePrefs of(Map<String, ?> values) {
    return new SafePrefs(values);
  }

  /** True when the key is present, whatever its stored type. */
  boolean contains(String key) {
    return values != null && key != null && values.containsKey(key);
  }

  /** The stored String, or {@code def} when absent or stored under another type. */
  String getString(String key, String def) {
    if (values == null || key == null) return def;
    Object v = values.get(key);
    return v instanceof String ? (String) v : def;
  }

  /** The stored int, or {@code def} when absent or stored under another type. */
  int getInt(String key, int def) {
    if (values == null || key == null) return def;
    Object v = values.get(key);
    return v instanceof Integer ? ((Integer) v).intValue() : def;
  }

  /** The stored boolean, or {@code def} when absent or stored under another type. */
  boolean getBoolean(String key, boolean def) {
    if (values == null || key == null) return def;
    Object v = values.get(key);
    return v instanceof Boolean ? ((Boolean) v).booleanValue() : def;
  }

  /** The stored long, or {@code def} when absent or stored under another type. */
  long getLong(String key, long def) {
    if (values == null || key == null) return def;
    Object v = values.get(key);
    return v instanceof Long ? ((Long) v).longValue() : def;
  }
}
