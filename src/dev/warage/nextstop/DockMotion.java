// SPDX-License-Identifier: GPL-3.0-only
// NextStop v0.1.11 — 하단 독 자동 숨김·애니메이션 속도 규칙(순수 Java, Android 의존 없음).
package dev.warage.nextstop;

import java.util.Locale;
import java.util.Map;

/**
 * NextStop의 플로팅 하단 독(Liquid Glass 캡슐 바) 동작 규칙:
 *
 * <ul>
 *   <li>{@link #autoHideFrom(Map)} — 스크롤할 때 하단 독을 아래로 숨길지 여부(공유 {@code ui}
 *       저장소의 {@link #P_AUTOHIDE}, 기본 ON — 지금까지의 동작을 그대로 유지);
 *   <li>{@link #speedFrom(Map)} — 애니메이션 속도 백분율(50~200, 기본 100 = 1.0×);
 *   <li>{@link #hideDurationMs(int)} / {@link #showDurationMs(int)} /
 *       {@link #indicatorDurationMs(int)} — 기준 170 / 215 / 200 ms를 속도에 맞춰 늘이거나 줄인다
 *       (2.0×는 절반 시간, 0.5×는 두 배 시간);
 *   <li>{@link #shouldHide(boolean, boolean, int, float, boolean, int, boolean)} — 스크롤에 따른
 *       숨김 판정(자동 숨김 OFF·TalkBack 터치 탐색 ON이면 절대 숨기지 않는다).
 * </ul>
 */
public final class DockMotion {
  private DockMotion() {}

  /** 공유 {@code ui} 저장소 키: "1" = 자동 숨김 ON, "0" = 항상 표시. */
  public static final String P_AUTOHIDE = "dock_autohide";
  /** 공유 {@code ui} 저장소 키: 속도 백분율(50..200). */
  public static final String P_SPEED = "dock_speed";

  public static final int MIN_SPEED = 50;
  public static final int MAX_SPEED = 200;
  public static final int DEFAULT_SPEED = 100;
  public static final int SPEED_STEP = 10;
  /** 슬라이더 최댓값: 50%에서 200%까지 10%씩 15칸. */
  public static final int SLIDER_MAX = (MAX_SPEED - MIN_SPEED) / SPEED_STEP;

  public static final int HIDE_BASE_MS = 170;
  public static final int SHOW_BASE_MS = 215;
  public static final int INDICATOR_BASE_MS = 200;
  /** 가장 빠른 설정(2.0×)이 만드는 최소 지속 시간. */
  public static final int MIN_DURATION_MS = 40;

  /** 저장값 문자열의 자동 숨김 여부: null·깨진 값·"1"/true/on → true, "0"/false/off → false. */
  public static boolean autoHideFromRaw(String raw) {
    if (raw == null) return true;
    String t = raw.trim().toLowerCase(Locale.ROOT);
    if ("0".equals(t) || "false".equals(t) || "off".equals(t) || "no".equals(t)) return false;
    if ("1".equals(t) || "true".equals(t) || "on".equals(t) || "yes".equals(t)) return true;
    return true;
  }

  /** {@code SharedPreferences.getAll()} 스냅샷에서 자동 숨김 여부를 읽는다(타입이 어긋나도 안전). */
  public static boolean autoHideFrom(Map<String, ?> all) {
    if (all == null) return true;
    Object v = all.get(P_AUTOHIDE);
    if (v == null) return true;
    if (v instanceof Boolean) return ((Boolean) v).booleanValue();
    return autoHideFromRaw(String.valueOf(v));
  }

  /** 저장할 문자열: 자동 숨김 ON → "1", OFF → "0". */
  public static String storeAutoHide(boolean on) {
    return on ? "1" : "0";
  }

  /** 속도 백분율을 50..200 안으로 자르고 10% 슬라이더 칸에 맞춘다. */
  public static int clampSpeed(int speed) {
    int c = Math.max(MIN_SPEED, Math.min(MAX_SPEED, speed));
    int snapped = MIN_SPEED + Math.round((c - MIN_SPEED) / (float) SPEED_STEP) * SPEED_STEP;
    return Math.max(MIN_SPEED, Math.min(MAX_SPEED, snapped));
  }

  /** 저장값 문자열의 속도(백분율). 없는 값·깨진 값은 100(1.0×). */
  public static int speedFromRaw(String raw) {
    if (raw == null) return DEFAULT_SPEED;
    String t = raw.trim();
    if (t.isEmpty() || t.length() > 9) return DEFAULT_SPEED;
    int start = t.charAt(0) == '-' ? 1 : 0;
    if (start == t.length()) return DEFAULT_SPEED;
    for (int i = start; i < t.length(); i++) {
      char c = t.charAt(i);
      if (c < '0' || c > '9') return DEFAULT_SPEED;
    }
    try {
      return clampSpeed(Integer.parseInt(t));
    } catch (RuntimeException e) {
      return DEFAULT_SPEED;
    }
  }

  /** {@code SharedPreferences.getAll()} 스냅샷에서 속도를 읽는다(타입이 어긋나도 안전). */
  public static int speedFrom(Map<String, ?> all) {
    if (all == null) return DEFAULT_SPEED;
    Object v = all.get(P_SPEED);
    if (v == null) return DEFAULT_SPEED;
    if (v instanceof Number) return clampSpeed(((Number) v).intValue());
    return speedFromRaw(String.valueOf(v));
  }

  /** 저장할 문자열(정규화된 50..200 정수). */
  public static String storeSpeed(int speed) {
    return String.valueOf(clampSpeed(speed));
  }

  /** 슬라이더 진행값 0..{@link #SLIDER_MAX} → 속도 백분율 50..200. */
  public static int sliderToSpeed(int progress) {
    int p = Math.max(0, Math.min(SLIDER_MAX, progress));
    return MIN_SPEED + p * SPEED_STEP;
  }

  /** 속도 백분율 → 가장 가까운 슬라이더 진행값 0..{@link #SLIDER_MAX}. */
  public static int speedToSlider(int speed) {
    int c = clampSpeed(speed);
    return Math.max(0, Math.min(SLIDER_MAX, (c - MIN_SPEED) / SPEED_STEP));
  }

  /** × 기호 없는 배율 표기: 100 → "1.0", 150 → "1.5". */
  public static String speedLabel(int speed) {
    return String.format(Locale.ROOT, "%.1f", clampSpeed(speed) / 100.0);
  }

  public static int hideDurationMs(int speed) {
    return scale(HIDE_BASE_MS, speed);
  }

  public static int showDurationMs(int speed) {
    return scale(SHOW_BASE_MS, speed);
  }

  public static int indicatorDurationMs(int speed) {
    return scale(INDICATOR_BASE_MS, speed);
  }

  private static int scale(int baseMs, int speed) {
    int s = clampSpeed(speed);
    long ms = Math.round(baseMs * 100.0 / s);
    return (int) Math.max(MIN_DURATION_MS, ms);
  }

  /**
   * 스크롤에 따른 하단 독 숨김 판정(기존 GlassDock 임계값 그대로): 자동 숨김 ON, 터치 탐색
   * (TalkBack) OFF, 페이지가 24dp 넘게 스크롤됐고 더 내릴 수 있으며, 누적 이동량이 임계값
   * (보일 때 14dp, 숨은 뒤 다시 보일 때 -6dp)을 넘을 때만 숨긴다.
   */
  public static boolean shouldHide(
      boolean autoHide,
      boolean touchExploration,
      int scrollY,
      float density,
      boolean canScrollDown,
      int travel,
      boolean hidden) {
    if (!autoHide || touchExploration) return false;
    if (scrollY <= 24 * density) return false;
    if (!canScrollDown) return false;
    float threshold = (hidden ? -6f : 14f) * density;
    return travel > threshold;
  }
}
