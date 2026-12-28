// SPDX-License-Identifier: GPL-3.0-only
// NextStop — 순수 무채색 배경 팔레트 규칙(순수 Java) + res/values 색과의 일치 검증용 상수.
package dev.warage.nextstop;

/**
 * NextStop의 배경 원칙: 라이트/다크 모두 <b>순수 단색 무채색</b>만 쓴다(그라데이션·오브·색조 배경 금지).
 *
 * <ul>
 *   <li>라이트 배경: {@code #FFFFFF} (v0.1.19 — 순수 화이트)
 *   <li>다크 배경: {@code #000000} (v0.1.19 — 순수 블랙)
 *   <li>표면 단차: {@code #F5F6F8} / {@code #141414}
 * </ul>
 *
 * 값은 res/values/colors.xml, res/values-night/colors.xml의 op_background / op_surface와 같아야
 * 하며, JVM 테스트가 두 곳을 함께 검사한다.
 */
public final class Palette {
  private Palette() {}

  public static final int LIGHT_BG = 0xFFFFFFFF;
  public static final int DARK_BG = 0xFF000000;
  public static final int LIGHT_SURFACE = 0xFFF5F6F8;
  public static final int DARK_SURFACE = 0xFF141414;

  /** 배경으로 허용하는 최대 채널 편차(무채색 판정). 순수 화이트·블랙은 0. */
  public static final int MAX_NEUTRAL_SPREAD = 8;

  public static boolean isOpaque(int argb) {
    return ((argb >>> 24) & 0xff) == 0xff;
  }

  public static int spread(int argb) {
    int r = (argb >> 16) & 0xff, g = (argb >> 8) & 0xff, b = argb & 0xff;
    int max = Math.max(r, Math.max(g, b));
    int min = Math.min(r, Math.min(g, b));
    return max - min;
  }

  /** 단색(알파 255)이면서 무채색에 가까운 배경인지. */
  public static boolean isNeutralBackground(int argb) {
    return isOpaque(argb) && spread(argb) <= MAX_NEUTRAL_SPREAD;
  }

  public static String toHex(int argb) {
    return String.format(java.util.Locale.ROOT, "#%08X", argb);
  }
}
