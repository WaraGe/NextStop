// SPDX-License-Identifier: GPL-3.0-only
// NextStop — v0.1.19 pure-Java design tokens for the @leem0gi 9 formulas (no Android imports).
package dev.warage.nextstop;

/**
 * v0.1.19 — the 9 UI/UX formulas from the two {@code @leem0gi} reels, kept pure Java so the
 * desktop JVM tests can verify every token and formula:
 *
 * <h3>Reel 1 — 4 formulas</h3>
 * <ol>
 *   <li><b>Concentric corners</b>: a box nested inside an outer rounded box uses
 *       {@code inner = outer − padding}. Card 24 dp with 16 dp padding → inner 8 dp; the floating
 *       liquid glass tab bar 28 dp with 4 dp padding → selection pill 24 dp; dialog 24 dp with
 *       16 dp padding → inner 8 dp; button 12 dp with 4 dp inset → ripple 8 dp.</li>
 *   <li><b>Shadow, at most two steps</b>: {@code 0 dp} (flat card + 1 dp hairline) and
 *       {@code 4 dp} (floating tab bar / dialog only).</li>
 *   <li><b>One accent colour</b>: a filled accent CTA appears in one place per screen
 *       ({@code Views.primaryButton}); selected options use the outlined selected style and the
 *       tab bar's selected pill is the single solid inverted-ink piece.</li>
 *   <li><b>One icon set</b>: one 24 dp icon grid with role sizes (tab 24, button 24, inline 20,
 *       hint 16).</li>
 * </ol>
 *
 * <h3>Reel 2 — 5 spacing formulas</h3>
 * <ol>
 *   <li>Margins/paddings only use <b>8 · 16 · 24 dp</b> ({@link #ONE}, {@link #TWO}, {@link #THREE}).</li>
 *   <li>Items in the same group sit {@code 8 dp} apart ({@link #GROUP_GAP}); groups/sections sit
 *       {@code 24 dp} apart ({@link #SECTION_GAP}).</li>
 *   <li>One left start line: every column starts at the card content edge (no extra row indent).</li>
 *   <li>Touch targets are at least {@code 48 × 48 dp} ({@link #TOUCH_MIN}).</li>
 *   <li>Adjacent buttons keep at least {@code 8 dp} between them ({@link #BUTTON_GAP}).</li>
 * </ol>
 *
 * <h3>v0.1.19 steering — crisp crystal tab bar (no frost blur)</h3>
 * Per the user's real-device feedback on PayCal v0.4.1, the floating tab bar does <b>not</b> use
 * a blurry {@code RenderEffect} frost. It is a crisp translucent crystal glass with a thin
 * specular rim highlight and a small lens reflection limited to the bar piece itself — the app
 * background and the cards stay pure solid with 0 % gradient. {@link #glassTier} therefore has
 * three states without a blur tier: opaque solid fallback (software rendering), crisp translucent
 * crystal (hardware) and 100 % clear glass (rim only).
 */
public final class UiSpec {
  private UiSpec() {}

  // ---- Spacing scale (8 · 16 · 24 dp only) ----
  public static final int ONE = 8;
  public static final int TWO = 16;
  public static final int THREE = 24;
  public static final int[] SPACING_SCALE = {ONE, TWO, THREE};

  /** Same-group gap (8 dp). */
  public static final int GROUP_GAP = ONE;
  /** Gap between two groups / sections / cards (24 dp). */
  public static final int SECTION_GAP = THREE;

  /** Page side padding on narrow windows (16 dp) and on wide screens (24 dp). */
  public static final int PAGE_SIDE_NARROW = ONE * 2;
  public static final int PAGE_SIDE_WIDE = THREE;

  // ---- Radii (concentric: inner = outer − padding) ----
  public static final int CARD_RADIUS = THREE; // 24
  public static final int CARD_PADDING = TWO; // 16
  public static final int INNER_RADIUS = CARD_RADIUS - CARD_PADDING; // 8

  public static final int DIALOG_RADIUS = CARD_RADIUS; // 24
  public static final int DIALOG_PADDING = CARD_PADDING; // 16
  public static final int DIALOG_INNER_RADIUS = DIALOG_RADIUS - DIALOG_PADDING; // 8

  public static final int BUTTON_RADIUS = 12;
  public static final int BUTTON_INSET = 4;
  public static final int BUTTON_INNER_RADIUS = BUTTON_RADIUS - BUTTON_INSET; // 8

  /** Floating liquid glass tab bar: outer 28 dp − padding 4 dp = pill 24 dp. */
  public static final int BAR_OUTER_RADIUS = 28;
  public static final int BAR_PADDING = 4;
  public static final int BAR_INNER_RADIUS = BAR_OUTER_RADIUS - BAR_PADDING; // 24
  // ---- Touch & button rules ----
  public static final int TOUCH_MIN = 48;
  public static final int BUTTON_HEIGHT = 48;
  public static final int BUTTON_GAP = ONE;
  public static final int ICON_BUTTON_SIZE = TOUCH_MIN; // 48 × 48 touch area

  /** Room reserved inside the bar view for the 4 dp outer shadow (glass = height − 2 × pad). */
  public static final int BAR_SHADOW_PAD = 4;
  /** View height: 4 dp shadow + 4 dp padding + 48 dp pill + 4 dp padding + 4 dp shadow = 64 dp. */
  public static final int BAR_HEIGHT = BAR_SHADOW_PAD * 2 + BAR_PADDING * 2 + TOUCH_MIN;
  /** Layout margin of the floating bar from the screen edges (16 dp; 4 × 4 dp grid). */
  public static final int BAR_MARGIN_H = TWO;
  public static final int BAR_MARGIN_BOTTOM = TWO;
  public static final int BAR_MAX_WIDTH = 440;
  public static final int BAR_MIN_WIDTH = 240;

  /** Fully rounded pill / capsule radius. */
  public static final int PILL_RADIUS = 999;

  // ---- Shadow: only two levels (0 dp / 4 dp) ----
  public static final int ELEVATION_FLAT_DP = 0;
  public static final int ELEVATION_FLOATING_DP = 4;

  // ---- Icon set (one 24 dp set, consistent role sizes) ----
  public static final int ICON_TAB = 24;
  public static final int ICON_BUTTON = 24;
  public static final int ICON_INLINE = 20;
  public static final int ICON_HINT = 16;

  /** Scroll content bottom padding: 5 × 24 dp (bar 64 + margin 16 + breathing room 40). */
  public static final int PAGE_BOTTOM_PADDING = THREE * 5;

  // ---- Typography (v0.1.19 hero-first screen redesign) ----
  /** Hero number (remaining stops / ETA): 36–44 sp range, default 40 sp Bold. */
  public static final float HERO_SP = 40f;
  public static final float HERO_MIN_SP = 36f;
  public static final float HERO_MAX_SP = 44f;
  /** Hero number letter spacing (−0.02em) and tabular numerals feature. */
  public static final float HERO_LETTER_SPACING = -0.02f;
  public static final String TABULAR_FEATURES = "tnum";

  // ---- Glass tiers (v0.1.19: crisp crystal, no frost blur) ----
  /** Tier 0: software rendering fallback — opaque solid surface + 1 dp hairline. */
  public static final int GLASS_OPAQUE = 0;
  /** Tier 1: hardware — crisp translucent crystal glass (sharp see-through, no blur). */
  public static final int GLASS_CRYSTAL = 1;
  /** Tier 2: 100 % dock transparency — clear glass, only the rim / lens highlight remains. */
  public static final int GLASS_CLEAR = 2;
  /** Specular rim hairline width (dp) of the crystal capsule — 1.25~1.5 dp (steering). */
  public static final float SPECULAR_RIM_DP = 1.5f;
  /** Card / dialog hairline width (dp). */
  public static final int HAIRLINE_DP = 1;

  // ---- v0.1.19b steering: the selection pill is translucent crystal glass too ----
  /** Light selected pill fill alpha range: 0x1A000000..0x24000000 (one step clearer glass). */
  public static final int LIGHT_PILL_FILL = 0x20000000;
  /** Dark selected pill fill: 0x30FFFFFF..0x42FFFFFF + white rim + top lens highlight. */
  public static final int DARK_PILL_FILL = 0x3AFFFFFF;
  /** Pill rim / specular highlight (white light on both themes). */
  public static final int PILL_RIM = 0x99FFFFFF;
  public static final int PILL_SPECULAR = 0xCCFFFFFF;
  public static final int PILL_LENS = 0x55FFFFFF;
  /** Selected tab ink (crisp solid): light #111111, dark #FFFFFF. */
  public static final int LIGHT_TAB_SELECTED = 0xFF111111;
  public static final int DARK_TAB_SELECTED = 0xFFFFFFFF;
  /** Unselected tab ink: 50–60 % alpha of the selected ink (0x8C ≈ 55 %). */
  public static final int LIGHT_TAB_UNSELECTED = 0x8C111111;
  public static final int DARK_TAB_UNSELECTED = 0x8CFFFFFF;

  /** True when the pill fill sits in the steering range (light 0x1A..0x24 black · dark 0x30..0x42 white). */
  public static boolean pillFillInRange(boolean dark, int argb) {
    int a = (argb >>> 24) & 0xFF;
    int rgb = argb & 0x00FFFFFF;
    if (dark) return rgb == 0xFFFFFF && a >= 0x30 && a <= 0x42;
    return rgb == 0x000000 && a >= 0x1A && a <= 0x24;
  }

  /** Concentric corner formula: radius of a box nested inside a rounded box with {@code paddingDp}. */
  public static int concentric(int outerDp, int paddingDp) {
    return Math.max(0, outerDp - paddingDp);
  }

  /** True when {@code outer}, {@code padding}, {@code inner} satisfy the concentric formula. */
  public static boolean isConcentric(int outerDp, int paddingDp, int innerDp) {
    return outerDp >= 0 && paddingDp >= 0 && innerDp == concentric(outerDp, paddingDp);
  }

  /** True when {@code dp} is one of the three spacing steps (8, 16, 24). */
  public static boolean isSpacing(int dp) {
    return dp == ONE || dp == TWO || dp == THREE;
  }

  /** Snaps a dp value to the nearest spacing step (ties round up: 12 → 16, 20 → 24). */
  public static int snapSpacing(int dp) {
    if (dp < (ONE + TWO) / 2) return ONE;
    if (dp < (TWO + THREE) / 2) return TWO;
    return THREE;
  }

  /** True when {@code dp} sits on the 8 dp grid (0 included). */
  public static boolean onGrid(int dp) {
    return dp >= 0 && dp % ONE == 0;
  }

  /** Shadow distance in dp for a surface role: "floating" (tab bar, dialog) = 4, else 0. */
  public static int elevationDp(String role) {
    return "floating".equals(role) ? ELEVATION_FLOATING_DP : ELEVATION_FLAT_DP;
  }

  /**
   * Crystal glass tier: software rendering falls back to an opaque solid surface; hardware draws
   * the crisp translucent glass; 100 % dock transparency is clear glass (rim only). No blur.
   */
  public static int glassTier(boolean hardwareAccelerated, int percent) {
    if (!hardwareAccelerated) return GLASS_OPAQUE;
    return percent >= GlassOpacity.MAX ? GLASS_CLEAR : GLASS_CRYSTAL;
  }

  /** Name of a glass tier (diagnostics / tests). */
  public static String glassTierName(int tier) {
    if (tier == GLASS_CRYSTAL) return "crystal";
    if (tier == GLASS_CLEAR) return "clear";
    return "opaque";
  }

  /** Fill alpha of the crystal glass at {@code percent} (dock channel): 255 at 0 % → 0 at 100 %. */
  public static int crystalFillAlpha(int percent) {
    return GlassOpacity.fillAlpha(GlassOpacity.STYLE_CAPSULE, percent);
  }

  /**
   * v0.1.20 감사: 선택 알약은 절대 불투명 잉크가 아니라 한 단계 또렷한 반투명 유리다 — 그 실제 알파
   * (라이트 0x20 = 32, 다크 0x3A = 58). 예전 헬퍼는 255(불투명)를 돌려줘 이름과 설명이 코드와 반대였다.
   */
  public static int pillFillAlpha(boolean dark) {
    return ((dark ? DARK_PILL_FILL : LIGHT_PILL_FILL) >>> 24) & 0xFF;
  }

  /** Tab bar width in dp for a screen: screen − 2 × 16 dp margin, clamped to 240..440 dp. */
  public static int barWidthDp(int screenWidthDp) {
    int w = screenWidthDp - 2 * BAR_MARGIN_H;
    return Math.max(BAR_MIN_WIDTH, Math.min(BAR_MAX_WIDTH, w));
  }

  /**
   * v0.1.21 (cross-patch PadCTS v1.2.8): multiplies an 8-bit alpha by an 8-bit drawable-alpha
   * factor (rounded) and clamps to 0..255. Used by {@code LiquidGlassDrawable.setAlpha} so a
   * view-level alpha scales the translucent crystal fill, rim, lens and pill instead of
   * replacing their per-percent alpha.
   */
  public static int scaleAlpha(int baseAlpha, int drawableAlpha) {
    int a = Math.max(0, Math.min(255, baseAlpha));
    int f = Math.max(0, Math.min(255, drawableAlpha));
    return (a * f + 127) / 255;
  }
}
