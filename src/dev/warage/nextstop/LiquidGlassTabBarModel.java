// SPDX-License-Identifier: GPL-3.0-only
// NextStop — v0.1.19 pure-Java model of the native liquid glass floating tab bar (no Android imports).
package dev.warage.nextstop;

/**
 * Geometry, motion and glass-tier rules of the floating capsule tab bar — the
 * {@code Kashifstar151/rn-liquid-glass-bottom-tabs} concept ported to plain Java (no external
 * library, no new dependency) so the desktop JVM tests cover every decision:
 *
 * <ul>
 *   <li><b>Concentric geometry</b>: outer capsule 28 dp with 4 dp padding → selection pill
 *       24 dp ({@link UiSpec#BAR_INNER_RADIUS}). The pill is one tab cell wide inside the padded
 *       row; the bar view reserves 4 dp inside its bounds for the outer shadow.</li>
 *   <li><b>Grab &amp; drag</b>: the pill follows the finger while grabbed and grows to
 *       {@link #GRAB_SCALE} = 1.07 (inside the user-requested 1.06–1.08 window); tabs near the
 *       pill flex slightly ({@link #emphasisScale}).</li>
 *   <li><b>Spring snap</b>: on release the pill springs to the nearest tab (stiffness 220,
 *       damping 16, mass 0.8, semi-implicit Euler in 2 ms sub-steps). The dock animation-speed
 *       setting (50–200 %) scales the simulation time.</li>
 *   <li><b>Crisp crystal glass (v0.1.19 steering)</b>: the 12 dp {@code RenderEffect} frost blur
 *       was removed on real-device feedback. The tab bar is a crisp translucent crystal glass
 *       (sharp see-through) with a thin specular rim highlight and a small lens reflection
 *       limited to the bar piece itself. Tiers: {@link #TIER_OPAQUE} (software fallback),
 *       {@link #TIER_CRYSTAL} (hardware translucent) and {@link #TIER_CLEAR} (100 %).</li>
 * </ul>
 */
public final class LiquidGlassTabBarModel {
  private LiquidGlassTabBarModel() {}

  /** Magnify on grab — 1.07, inside the 1.06–1.08 window from the real-device feedback. */
  public static final float GRAB_SCALE = 1.07f;
  public static final float GRAB_SCALE_MIN = 1.06f;
  public static final float GRAB_SCALE_MAX = 1.08f;

  /** Fraction of a tab cell the pill must cross before release targets it — nearest tab. */
  public static final float SNAP_THRESHOLD = 0.5f;

  /**
   * v0.1.23 (PadGuard v0.2.7 / PayCal v0.4.6 cross-patch): minimum gap between two drag boundary
   * ticks (45 ms), so a fast drag across several slots stays a subtle light tick instead of a buzz.
   */
  public static final long BOUNDARY_HAPTIC_MIN_MS = 45L;

  /** Spring defaults of rn-liquid-glass-bottom-tabs (stiffness 220, damping 16, mass 0.8). */
  public static final float SPRING_STIFFNESS = 220f;
  public static final float SPRING_DAMPING = 16f;
  public static final float SPRING_MASS = 0.8f;

  /** Integration step for the semi-implicit Euler spring (seconds). */
  public static final float SPRING_STEP = 0.002f;

  /** Position (tab units) and velocity (tab units/s) under which the pill is considered settled. */
  public static final float SETTLE_POSITION = 0.004f;
  public static final float SETTLE_VELOCITY = 0.05f;

  /** Extra scale a tab icon gains while the pill passes over its centre (elastic reaction). */
  public static final float EMPHASIS_SCALE = 0.06f;

  /** Grab grow / shrink animation base durations (ms) at 1.0× dock speed. */
  public static final int GRAB_GROW_MS = 110;
  public static final int GRAB_SHRINK_MS = 140;

  // ---- 3-tier crisp crystal glass fallback (no blur, no gradient) ----
  /** Tier 0: software rendering — opaque solid surface + 1 dp hairline. */
  public static final int TIER_OPAQUE = UiSpec.GLASS_OPAQUE;
  /** Tier 1: hardware — crisp translucent crystal glass (sharp see-through, no blur). */
  public static final int TIER_CRYSTAL = UiSpec.GLASS_CRYSTAL;
  /** Tier 2: 100 % dock transparency — clear glass, only the rim / lens highlight remains. */
  public static final int TIER_CLEAR = UiSpec.GLASS_CLEAR;

  /** Concentric inner radius of the selection pill: outer − padding (28 − 4 = 24). */
  public static int innerRadiusDp(int outerDp, int paddingDp) {
    return UiSpec.concentric(outerDp, paddingDp);
  }

  /**
   * Content inset (px) of the tab cells inside the bar view bounds: 4 dp shadow pad + 4 dp
   * capsule padding = 8 dp.
   */
  public static float contentInsetPx(float density) {
    return (UiSpec.BAR_SHADOW_PAD + UiSpec.BAR_PADDING) * Math.max(0f, density);
  }

  /** Width of one tab cell inside the padded capsule (px). */
  public static float cellWidth(int barWidthPx, float insetPx, int count) {
    if (count <= 0) return 0f;
    return Math.max(0f, (barWidthPx - 2f * insetPx) / count);
  }

  /** Selection pill left edge (px) for fractional position {@code pos} in tab units. */
  public static float pillLeft(int barWidthPx, float insetPx, int count, float position) {
    return insetPx + clampPosition(position, count) * cellWidth(barWidthPx, insetPx, count);
  }

  /** Selection pill width (px): one tab cell. */
  public static float pillWidth(int barWidthPx, float insetPx, int count) {
    return cellWidth(barWidthPx, insetPx, count);
  }

  /** Selection pill height (px): view height minus the shadow pad and capsule padding (48 dp). */
  public static float pillHeight(int barHeightPx, float density) {
    return Math.max(0f, barHeightPx - 2f * contentInsetPx(density));
  }

  /** Clamps a pill position (tab units) into 0 .. count−1. */
  public static float clampPosition(float position, int count) {
    if (count <= 0) return 0f;
    if (Float.isNaN(position)) return 0f;
    if (position < 0f) return 0f;
    if (position > count - 1) return count - 1;
    return position;
  }

  /** Nearest tab index for a position in tab units (rounded, clamped). */
  public static int nearestIndex(float position, int count) {
    if (count <= 0) return 0;
    int idx = Math.round(clampPosition(position, count));
    if (idx < 0) return 0;
    if (idx > count - 1) return count - 1;
    return idx;
  }

  /** Fractional pill position for a finger at {@code xPx} (px) — the pill centre follows it. */
  public static float dragPosition(float xPx, int barWidthPx, float insetPx, int count) {
    // v0.1.23 감사: NaN/무한 좌표는 위치 0으로 떨어진다(예전에는 NaN이 그대로 흘러나갔다).
    if (Float.isNaN(xPx) || Float.isInfinite(xPx)) return 0f;
    if (Float.isNaN(insetPx) || Float.isInfinite(insetPx)) return 0f;
    float cell = cellWidth(barWidthPx, insetPx, count);
    if (!(cell > 0f) || Float.isInfinite(cell)) return 0f;
    return clampPosition((xPx - insetPx) / cell - 0.5f, count);
  }

  /**
   * Tab index for a tap at {@code xPx} inside the bar, or −1 when the point falls in the capsule
   * inset (shadow pad + padding) outside any cell.
   */
  public static int indexAtX(float xPx, int barWidthPx, float insetPx, int count) {
    if (count <= 0) return -1;
    // v0.1.23 감사: NaN 좌표는 (int)(NaN/cell)=0으로 0번 탭을 골라 버렸다 → 어느 탭도 아니다.
    if (Float.isNaN(xPx) || Float.isInfinite(xPx)
        || Float.isNaN(insetPx) || Float.isInfinite(insetPx)) return -1;
    float cell = cellWidth(barWidthPx, insetPx, count);
    // v0.1.20 감사: 폭이 여백보다 작아 셀 폭이 0이면 어느 탭 위도 아니다(예전에는 0번 탭으로 오인).
    if (cell <= 0f) return -1;
    if (Float.isInfinite(cell)) return -1;
    float rel = xPx - insetPx;
    if (rel < 0f || rel >= cell * count) return -1;
    int idx = (int) (rel / cell);
    return Math.max(0, Math.min(count - 1, idx));
  }

  /** True when horizontal movement from {@code downX} exceeds the touch slop. NaN/∞ never does. */
  public static boolean exceedsSlop(float downX, float x, float touchSlopPx) {
    if (Float.isNaN(downX) || Float.isNaN(x) || Float.isNaN(touchSlopPx)) return false;
    if (Float.isInfinite(downX) || Float.isInfinite(x) || Float.isInfinite(touchSlopPx)) return false;
    return Math.abs(x - downX) > Math.max(0f, touchSlopPx);
  }

  /**
   * v0.1.23 (PadGuard v0.2.7 / PayCal v0.4.6 cross-patch): a plain tap must start AND end inside
   * the bar and stay within the touch slop. Pressing the bar and dragging off it (up/down or past
   * the slop) used to still pick the tab under the release x — the old ACTION_UP path only looked
   * at ev.getX(). NaN / infinite coordinates never count as a tap.
   */
  public static boolean isTapWithin(
      float downX, float downY, float upX, float upY, int widthPx, int heightPx, float touchSlopPx) {
    if (widthPx <= 0 || heightPx <= 0) return false;
    if (Float.isNaN(downX) || Float.isNaN(downY) || Float.isNaN(upX) || Float.isNaN(upY)) {
      return false;
    }
    if (Float.isInfinite(downX) || Float.isInfinite(downY)
        || Float.isInfinite(upX) || Float.isInfinite(upY)) {
      return false;
    }
    if (upX < 0f || upX > widthPx || upY < 0f || upY > heightPx) return false;
    float slop = Math.max(0f, touchSlopPx);
    return Math.abs(upX - downX) <= slop && Math.abs(upY - downY) <= slop;
  }

  /**
   * v0.1.23 (PadGuard v0.2.7 / PayCal v0.4.6 cross-patch): grows the rect [left, top, right, bottom]
   * in {@code rect[0..3]} around its centre by {@code scale} and clamps it inside the capsule box
   * [minLeft, minTop, maxRight, maxBottom], in place with no allocation. Keeps the 1.07× grabbed
   * selection pill from spilling outside the glass capsule. A NaN / &lt; 1 scale behaves as 1 and an
   * inverted / NaN rect never grows into garbage.
   */
  public static void scaleRectInside(
      float[] rect, float scale, float minLeft, float minTop, float maxRight, float maxBottom) {
    if (rect == null || rect.length < 4) return;
    float s = (Float.isNaN(scale) || scale < 1f) ? 1f : scale;
    float l0 = rect[0];
    float t0 = rect[1];
    float r0 = rect[2];
    float b0 = rect[3];
    if (Float.isNaN(l0) || Float.isNaN(t0) || Float.isNaN(r0) || Float.isNaN(b0)) {
      rect[0] = minLeft;
      rect[1] = minTop;
      rect[2] = Math.max(minLeft, maxRight);
      rect[3] = Math.max(minTop, maxBottom);
      return;
    }
    float cx = (l0 + r0) / 2f;
    float cy = (t0 + b0) / 2f;
    float hw = Math.max(0f, r0 - l0) * s / 2f;
    float hh = Math.max(0f, b0 - t0) * s / 2f;
    float l = cx - hw;
    float r = cx + hw;
    float t = cy - hh;
    float b = cy + hh;
    if (l < minLeft) l = minLeft;
    if (r > maxRight) r = maxRight;
    if (t < minTop) t = minTop;
    if (b > maxBottom) b = maxBottom;
    rect[0] = l;
    rect[1] = t;
    rect[2] = Math.max(l, r);
    rect[3] = Math.max(t, b);
  }

  /**
   * v0.1.23 (PadGuard v0.2.7 cross-patch): the slot boundary a dragged pill crossed from
   * {@code prevPos} to {@code nextPos}, or -1 when no boundary was crossed. Only an actual slot
   * change counts (floor(prevPos) != floor(nextPos)) — a move inside the same slot k (k >= 1),
   * e.g. 1.1 → 1.9, must not fire a CLOCK_TICK on every move. NaN / infinite / equal → -1.
   */
  public static int crossedBoundary(float prevPos, float nextPos) {
    if (Float.isNaN(prevPos) || Float.isNaN(nextPos) || prevPos == nextPos) return -1;
    if (Float.isInfinite(prevPos) || Float.isInfinite(nextPos)) return -1;
    int a = (int) Math.floor(prevPos);
    int b = (int) Math.floor(nextPos);
    if (a == b) return -1;
    int boundary = Math.max(a, b);
    return boundary >= 1 ? boundary : -1;
  }

  /**
   * v0.1.23: true when a boundary tick may fire now — the first tick of a gesture (lastMs 0) or at
   * least {@link #BOUNDARY_HAPTIC_MIN_MS} after the previous one. A clock that moved backwards
   * never fires twice in a row.
   * v0.1.25 (SmoothOS v0.4.3 / PadCTS v1.3.4 cross-patch): compare before subtracting so an event
   * time that moved backwards (now < last, including Long.MIN_VALUE where now − last overflows to
   * a positive number) is never "due".
   */
  public static boolean boundaryHapticDue(long lastTickMs, long nowMs) {
    if (lastTickMs <= 0L) return true;
    if (nowMs < lastTickMs) return false;
    return nowMs - lastTickMs >= BOUNDARY_HAPTIC_MIN_MS;
  }

  /** Magnified pill scale while grabbed (1.07), 1.0 otherwise. */
  public static float grabScale(boolean grabbed) {
    return grabbed ? GRAB_SCALE : 1f;
  }

  /** True when {@code scale} is inside the 1.06–1.08 grab window. */
  public static boolean grabScaleInRange(float scale) {
    return scale >= GRAB_SCALE_MIN && scale <= GRAB_SCALE_MAX;
  }

  /** Elastic emphasis scale for tab {@code tabIndex} at fractional {@code pillPos} (max +6 %). */
  public static float emphasisScale(float pillPos, int tabIndex) {
    // v0.1.23 감사: NaN·∞ 위치가 아이콘 scale을 NaN으로 만들지 않게 한다.
    if (Float.isNaN(pillPos) || Float.isInfinite(pillPos)) return 1f;
    float d = Math.abs(pillPos - tabIndex);
    if (Float.isNaN(d) || d >= 1f) return 1f;
    float t = 1f - d;
    float eased = t * t * (3f - 2f * t);
    return 1f + EMPHASIS_SCALE * eased;
  }

  /**
   * Crisp crystal glass tier for the tab bar: software rendering → opaque fallback; hardware →
   * translucent crystal; 100 % transparency → clear rim only. There is no blur tier (v0.1.19
   * steering removed the RenderEffect frost).
   */
  public static int tierFor(boolean hardwareAccelerated, int percent) {
    return UiSpec.glassTier(hardwareAccelerated, percent);
  }

  /** Name of a tier for diagnostics and tests: "opaque" / "crystal" / "clear". */
  public static String tierName(int tier) {
    return UiSpec.glassTierName(tier);
  }

  /**
   * Advances the spring state {position, velocity} toward {@code target} by {@code dtSeconds}
   * using semi-implicit Euler in 2 ms sub-steps. {@code speedPercent} (50..200, 100 = 1.0×) is
   * the dock animation-speed setting; it scales the simulated time so a faster setting snaps
   * sooner.
   */
  public static void stepSpring(float[] state, float target, float dtSeconds, int speedPercent) {
    if (state == null || state.length < 2) return;
    float speed = Math.max(50, Math.min(200, speedPercent)) / 100f;
    float dt = dtSeconds * speed;
    if (dt < 0.001f) dt = 0.001f;
    if (dt > 0.05f) dt = 0.05f;
    float remaining = dt;
    while (remaining > 0f) {
      float h = Math.min(SPRING_STEP, remaining);
      float accel =
          (SPRING_STIFFNESS * (target - state[0]) - SPRING_DAMPING * state[1]) / SPRING_MASS;
      state[1] += accel * h;
      state[0] += state[1] * h;
      remaining -= h;
    }
  }

  /** Advances the spring at 1.0× speed. */
  public static void stepSpring(float[] state, float target, float dtSeconds) {
    stepSpring(state, target, dtSeconds, 100);
  }

  /** True when the spring has come to rest on {@code target}. */
  public static boolean settled(float position, float velocity, float target) {
    return Math.abs(position - target) <= SETTLE_POSITION
        && Math.abs(velocity) <= SETTLE_VELOCITY;
  }

  /** Frames (at 60 fps) a spring started from rest at {@code distance} tabs takes to settle. */
  public static int settleFrames(float distance, int speedPercent) {
    float[] st = {0f, 0f};
    int frames = 0;
    while (frames < 240 && !settled(st[0], st[1], distance)) {
      stepSpring(st, distance, 1f / 60f, speedPercent);
      frames++;
    }
    return frames;
  }

  /** Approximate settle duration in ms at the given speed setting. */
  public static int settleDurationMs(float distance, int speedPercent) {
    return Math.round(settleFrames(distance, speedPercent) * 1000f / 60f);
  }

  /** Grab grow/shrink duration (ms) scaled by the dock speed setting (floor 40 ms). */
  public static int grabDurationMs(boolean grabbed, int speedPercent) {
    int speed = Math.max(50, Math.min(200, speedPercent));
    int base = grabbed ? GRAB_GROW_MS : GRAB_SHRINK_MS;
    return Math.max(40, Math.round(base * 100f / speed));
  }

  /** Tab bar width in dp for a screen width (screen − 2 × 16 dp, clamped to 240..440 dp). */
  public static int barWidthDp(int screenWidthDp) {
    return UiSpec.barWidthDp(screenWidthDp);
  }

  /** Slot width in dp for {@code count} tabs on a {@code screenWidthDp} screen (360dp phone ≥ 72dp). */
  public static float slotWidthDp(int screenWidthDp, int count) {
    if (count <= 0) return 0f;
    int bar = barWidthDp(screenWidthDp);
    float inset = UiSpec.BAR_SHADOW_PAD + UiSpec.BAR_PADDING; // 8 dp
    return (bar - 2f * inset) / count;
  }

  /** 360dp 폰에서 3탭 라벨이 한 줄에 넉넉히 들어가는지(슬롯 ≥ 72dp · 터치 48dp 이상). */
  public static boolean labelsFitAt360() {
    return slotWidthDp(360, 3) >= 72f;
  }
}
