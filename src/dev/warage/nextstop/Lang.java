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
      case "a11y_chip_selected":
        return "%s (선택됨)";
      case "a11y_filter_shortcut":
        return "필터 적용: %s";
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

  /**
   * v0.1.5: {@code {0}} · {@code {1}} … 자리표시자를 <b>단일 패스</b>로 한 번만 치환한다.
   *
   * <p>값을 하나씩 {@code String.replace}로 바꾸면 먼저 넣은 값 안의 {@code {2}}가 다음 치환에서
   * 다시 바뀐다(값이 문구 템플릿처럼 생겼을 때 글자가 뒤바뀐다). 여기서는 템플릿을 앞에서부터 한 번만
   * 훑고, 치환해 넣은 문자열은 다시 보지 않는다. 없는 번호·닫히지 않은 중괄호·숫자가 아닌 표시는 그대로
   * 둔다. null 값은 빈 문자열로 바꾼다.
   */
  static String format(String template, Object... args) {
    if (template == null) return "";
    if (args == null || args.length == 0) return template;
    StringBuilder sb = new StringBuilder(template.length() + 16);
    int i = 0;
    int n = template.length();
    while (i < n) {
      char c = template.charAt(i);
      if (c == '{') {
        int close = template.indexOf('}', i + 1);
        if (close > i + 1 && close - i <= 4) {
          int idx = 0;
          boolean digits = true;
          for (int k = i + 1; k < close; k++) {
            char d = template.charAt(k);
            if (d < '0' || d > '9') {
              digits = false;
              break;
            }
            idx = idx * 10 + (d - '0');
          }
          if (digits && idx < args.length) {
            sb.append(args[idx] == null ? "" : String.valueOf(args[idx]));
            i = close + 1;
            continue;
          }
        }
      }
      sb.append(c);
      i++;
    }
    return sb.toString();
  }
}
