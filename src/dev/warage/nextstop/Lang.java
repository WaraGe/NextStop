// SPDX-License-Identifier: GPL-3.0-only
// NextStop — 접근성 안내 문구(Views 공용). NextStop v0.0.1은 한국어 단일.
package dev.warage.nextstop;

final class Lang {
  private Lang() {}

  static String t(String key) {
    if (key == null) return "";
    switch (key) {
      case "a11y_refresh":
        return "새로 고침";
      case "a11y_icon_selected":
        return "%s 아이콘 (선택됨)";
      case "a11y_icon_unselected":
        return "%s 아이콘";
      case "a11y_lang_selected":
        return "%s (선택됨)";
      case "a11y_lang_unselected":
        return "%s";
      case "a11y_expanded":
        return "%s 펼쳐짐";
      case "a11y_collapsed":
        return "%s 접힘";
      case "a11y_check_row":
        return "%s: %s. 눌러서 다시 확인";
      default:
        return key;
    }
  }

  static String f(String key, Object... args) {
    String fmt = t(key);
    try {
      return String.format(java.util.Locale.KOREA, fmt, args);
    } catch (RuntimeException e) {
      return fmt;
    }
  }
}
