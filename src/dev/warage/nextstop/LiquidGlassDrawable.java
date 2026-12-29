// SPDX-License-Identifier: GPL-3.0-only
// NextStop v0.1.19 Liquid Glass drawable — crisp crystal glass per @leem0gi 9 formulas:
// • 0% gradient on the app background and every card: a flat solid tint (no gradient shaders,
//   no sheen/bounce stops).
// • One surface drawable for the floating capsule tab bar, the selected pill, cards and dialogs.
//   Radii come from UiSpec (concentric): capsule 28 dp, selection pill 24 dp (28 − 4), card /
//   dialog 24 dp.
// • Shadow, at most two steps (UiSpec): card 0 dp (flat + 1 dp hairline); floating tab bar and
//   dialog 4 dp (contact + soft layer, clipped outside the glass shape).
// • v0.1.19 steering (real-device feedback): the blurry frost of the tab bar is gone. The capsule is a crisp translucent crystal glass — sharp see-through — with a thin
//   specular rim highlight along the top and a small lens reflection, both limited to the glass
//   piece itself. The selected pill is a solid inverted-ink pill with a crisp rim edge.
// • Transparency sliders still work per channel (GlassOpacity): 0 % opaque, 100 % clear glass
//   (fill alpha 0, rim and lens remain). Dialogs are always fixed opaque.
package dev.warage.nextstop;

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.Interpolator;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Map;

/**
 * One Drawable for every Liquid Glass surface of NextStop (v0.1.19 — flat solid tint + crisp
 * specular rim, no gradient shaders, no blur).
 *
 * <ul>
 *   <li>{@link #card(Context)} — flat solid surface tint + 1 dp hairline, 0 dp shadow, 24 dp
 *       concentric corners (card transparency channel).</li>
 *   <li>{@link #capsule(Context, int, int)} — the floating bottom tab bar: crisp translucent
 *       crystal glass with a specular top rim and lens reflection, 4 dp shadow, 28 dp outer
 *       radius + a 24 dp sliding selected pill (28 − 4). Dock transparency channel.</li>
 *   <li>{@link #dialog(Context)} — always a solid opaque surface with 4 dp shadow, 24 dp corners.
 *       Excluded from both transparency sliders.</li>
 * </ul>
 *
 * <p>Safe on API 28–35: no blur effect / hardware-only shadow layer is used —
 * the crystal glass is a plain translucent solid tint with crisp rim/lens highlights, so it
 * renders identically from Android 9 to Android 15 with no crash path.
 */
public final class LiquidGlassDrawable extends Drawable {

  /** Duration of the sliding tab selection indicator. */
  public static final long INDICATOR_MS = 200L;

  /** Surface styles. */
  public static final int STYLE_CARD = 0;
  public static final int STYLE_CAPSULE = 1;
  public static final int STYLE_DIALOG = 2;

  private static final Interpolator EASE = new AccelerateDecelerateInterpolator();

  /**
   * Live surfaces so the Settings transparency sliders can repaint every visible glass layer in
   * real time while dragging. Weak references only: a discarded screen's drawables are collected.
   */
  private static final ArrayList<WeakReference<LiquidGlassDrawable>> LIVE = new ArrayList<>();

  private final float density;
  private final int style;
  private final boolean dark;
  private final float inset; // outer shadow room inside the view bounds (0 card · 4 dp floating)
  private final float outerRadius;
  private final float borderWidth;
  private final float rimInset;

  private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint rimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint specularPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint lensPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint shadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint indicatorPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint indicatorRimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint indicatorSpecularPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint indicatorLensPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

  private final RectF glass = new RectF();
  private final RectF tmp = new RectF();
  private final RectF indicator = new RectF();
  private final RectF pillInner = new RectF();
  private final RectF shadowRect = new RectF();
  private final RectF lensRect = new RectF();
  private final Path glassPath = new Path();
  private final Path pillPath = new Path();

  // Palette (RGB carries the hue; alpha is applied from GlassOpacity at draw time).
  private final int fillRgb;
  private final int rimColor;
  private final int specularColor;
  private final int lensColor;
  private final int indicatorFill;
  private final int indicatorRim;
  private final int indicatorSpecular;
  private final int shadowArgb;

  private int percent;
  private float radius;
  private int indicatorIndex;
  private int indicatorCount;
  private float indicatorPos;
  private float indicatorScale = 1f;
  private ValueAnimator indicatorAnim;
  private ValueAnimator scaleAnim;
  private int alpha = 255;
  private ColorFilter colorFilter;

  private LiquidGlassDrawable(boolean dark, int style, float density, int percent) {
    this.density = density;
    this.style = style;
    this.dark = dark;
    this.percent = GlassOpacity.clamp(percent);
    boolean floating = style != STYLE_CARD;
    this.inset = floating ? dp(UiSpec.BAR_SHADOW_PAD) : 0f;
    int rDp =
        style == STYLE_CAPSULE
            ? UiSpec.BAR_OUTER_RADIUS
            : style == STYLE_DIALOG ? UiSpec.DIALOG_RADIUS : UiSpec.CARD_RADIUS;
    this.outerRadius = dp(rDp);
    // v0.1.19b steering: the capsule rim is a 1.25–1.5 dp specular highlight; cards / dialogs keep
    // the 1 dp hairline.
    this.borderWidth =
        Math.max(1f, dp(style == STYLE_CAPSULE ? UiSpec.SPECULAR_RIM_DP : UiSpec.HAIRLINE_DP));
    this.rimInset = 0f;

    if (dark) {
      // Pure #000000 canvas → surface step #141414, hairline #262626.
      fillRgb = 0x141414;
      rimColor = style == STYLE_CAPSULE ? 0x40FFFFFF : 0x3D262626;
      specularColor = 0xCCFFFFFF;
      lensColor = 0x24FFFFFF;
      // v0.1.19b: the selected pill is translucent crystal glass (0x30–0x42 white) + white rim.
      indicatorFill = UiSpec.DARK_PILL_FILL;
      indicatorRim = UiSpec.PILL_RIM;
      indicatorSpecular = UiSpec.PILL_SPECULAR;
      shadowArgb = 0xFF000000;
    } else {
      // Pure #FFFFFF canvas → surface step #F5F6F8, hairline #E8EAED.
      fillRgb = style == STYLE_CAPSULE ? 0xFFFFFF : 0xF5F6F8;
      rimColor = style == STYLE_CAPSULE ? 0x3312202C : 0x2912202C;
      specularColor = 0xD9FFFFFF;
      lensColor = 0x33FFFFFF;
      // v0.1.19b: the selected pill is translucent crystal glass (0x1A–0x24 black) + white rim.
      indicatorFill = UiSpec.LIGHT_PILL_FILL;
      indicatorRim = UiSpec.PILL_RIM;
      indicatorSpecular = UiSpec.PILL_SPECULAR;
      shadowArgb = 0xFF000000;
    }

    fillPaint.setStyle(Paint.Style.FILL);
    rimPaint.setStyle(Paint.Style.STROKE);
    rimPaint.setStrokeWidth(borderWidth);
    rimPaint.setColor(rimColor);
    specularPaint.setStyle(Paint.Style.STROKE);
    specularPaint.setStrokeWidth(borderWidth);
    specularPaint.setColor(specularColor);
    lensPaint.setStyle(Paint.Style.FILL);
    lensPaint.setColor(lensColor);
    shadowPaint.setStyle(Paint.Style.FILL);
    shadowPaint.setColor(shadowArgb);
    indicatorPaint.setStyle(Paint.Style.FILL);
    indicatorPaint.setColor(indicatorFill);
    indicatorRimPaint.setStyle(Paint.Style.STROKE);
    indicatorRimPaint.setStrokeWidth(Math.max(1f, dp(1f)));
    indicatorRimPaint.setColor(indicatorRim);
    indicatorSpecularPaint.setStyle(Paint.Style.STROKE);
    indicatorSpecularPaint.setStrokeWidth(Math.max(1f, dp(1f)));
    indicatorSpecularPaint.setColor(indicatorSpecular);
    indicatorLensPaint.setStyle(Paint.Style.FILL);
    indicatorLensPaint.setColor(UiSpec.PILL_LENS);

    indicatorPos = -1f;
    LIVE.add(new WeakReference<>(this));
    if (LIVE.size() > 96) pruneLive();
  }

  /** Card surface: flat solid surface step + 1 dp hairline, 24 dp corners (card channel). */
  public static LiquidGlassDrawable card(Context c) {
    return new LiquidGlassDrawable(
        ThemePreference.dark(c), STYLE_CARD, density(c), currentCardPercent(c));
  }

  /** Floating bottom navigation capsule (28 dp corners) with a 24 dp sliding ink pill (dock channel). */
  public static LiquidGlassDrawable capsule(Context c, int initialIndex, int count) {
    LiquidGlassDrawable d =
        new LiquidGlassDrawable(
            ThemePreference.dark(c), STYLE_CAPSULE, density(c), currentDockPercent(c));
    d.indicatorCount = Math.max(0, count);
    d.indicatorIndex = initialIndex;
    d.indicatorPos = initialIndex;
    return d;
  }

  /**
   * Pop-up dialog surface: always a solid opaque high-contrast surface with 4 dp shadow and 24 dp
   * corners. It is excluded from both transparency sliders — see GlassOpacity.DIALOG_PERCENT.
   */
  public static LiquidGlassDrawable dialog(Context c) {
    return new LiquidGlassDrawable(
        ThemePreference.dark(c), STYLE_DIALOG, density(c), GlassOpacity.DIALOG_PERCENT);
  }

  // ---------------------------------------------------------------- transparency preferences

  private static Map<String, ?> uiPrefs(Context c) {
    // getAll() is type-safe for stored types; v0.1.32 감사: a damaged prefs file that throws from
    // getAll() must not crash a draw — fall back to an empty snapshot (default transparency).
    try {
      SharedPreferences p =
          c.getApplicationContext().getSharedPreferences(GlassOpacity.PREFS, Context.MODE_PRIVATE);
      Map<String, ?> all = p.getAll();
      return all == null ? java.util.Collections.<String, Object>emptyMap() : all;
    } catch (RuntimeException e) {
      return java.util.Collections.emptyMap();
    }
  }

  private static String text(Map<String, ?> all, String key) {
    if (all == null) return null;
    Object v = all.get(key);
    return v == null ? null : String.valueOf(v);
  }

  private static String preset(Map<String, ?> all, String key) {
    if (all == null) return null;
    Object v = all.get(key);
    return v instanceof String ? (String) v : null;
  }

  /** Reads the saved dock transparency 0–100 % (migrating the v1.2 single slider / v1.1 preset). */
  public static int currentDockPercent(Context c) {
    Map<String, ?> all = uiPrefs(c);
    return GlassOpacity.dockFromStored(
        text(all, GlassOpacity.KEY_DOCK),
        text(all, GlassOpacity.LEGACY_KEY),
        preset(all, GlassOpacity.LEGACY_PRESET_KEY));
  }

  /** Reads the saved card transparency 0–100 % (defaults to the readable card value). */
  public static int currentCardPercent(Context c) {
    return GlassOpacity.cardFromStored(text(uiPrefs(c), GlassOpacity.KEY_CARD));
  }

  /** Saves the dock transparency 0–100 % and drops the superseded v1.2 single-slider key. */
  public static void saveDockPercent(Context c, int percent) {
    c.getApplicationContext()
        .getSharedPreferences(GlassOpacity.PREFS, Context.MODE_PRIVATE)
        .edit()
        .putInt(GlassOpacity.KEY_DOCK, GlassOpacity.clamp(percent))
        .remove(GlassOpacity.LEGACY_KEY)
        .apply();
  }

  /** Saves the card transparency 0–100 %. */
  public static void saveCardPercent(Context c, int percent) {
    c.getApplicationContext()
        .getSharedPreferences(GlassOpacity.PREFS, Context.MODE_PRIVATE)
        .edit()
        .putInt(GlassOpacity.KEY_CARD, GlassOpacity.clamp(percent))
        .apply();
  }

  /**
   * Repaints only the dock surfaces (capsule + selection pill) at {@code percent} immediately
   * while the dock slider is dragged. Card surfaces are untouched. Caller persists the value
   * with {@link #saveDockPercent}.
   */
  public static void previewDockTransparency(int percent) {
    previewTransparency(percent, true);
  }

  /**
   * Repaints only the card surfaces at {@code percent} immediately while the card slider is
   * dragged. The dock capsule and every pop-up dialog are untouched.
   */
  public static void previewCardTransparency(int percent) {
    previewTransparency(percent, false);
  }

  private static void previewTransparency(int percent, boolean dockChannel) {
    int pct = GlassOpacity.clamp(percent);
    pruneLive();
    for (int i = 0; i < LIVE.size(); i++) {
      LiquidGlassDrawable d = LIVE.get(i).get();
      // Dialogs are never preview targets for either slider (GlassOpacity.previewTargets).
      if (d == null || !GlassOpacity.previewTargets(d.isCapsule(), d.style, dockChannel)) continue;
      d.applyPercent(pct);
    }
  }

  /** True when this surface is the floating capsule navigation bar (dock channel). */
  public boolean isCapsule() {
    return style == STYLE_CAPSULE;
  }

  private static void pruneLive() {
    for (int i = LIVE.size() - 1; i >= 0; i--) {
      if (LIVE.get(i).get() == null) LIVE.remove(i);
    }
  }

  /** Current transparency in percent (0..100). */
  public int transparencyPercent() {
    return percent;
  }

  /** Corner radius in px (concentric: capsule 28 dp, card / dialog 24 dp). */
  public float cornerRadiusPx() {
    return outerRadius;
  }

  /** Crystal glass tier of this surface right now: opaque / crystal / clear (see UiSpec). */
  public int glassTier(boolean hardwareAccelerated) {
    if (style == STYLE_DIALOG) return UiSpec.GLASS_OPAQUE;
    return UiSpec.glassTier(hardwareAccelerated, style == STYLE_CAPSULE ? percent : percent);
  }

  private void applyPercent(int pct) {
    // v1.2.2: a dialog surface is fixed opaque and can never be made transparent by a preview.
    if (!GlassOpacity.followsSlider(style)) return;
    int p = GlassOpacity.clamp(pct);
    if (p == percent) return;
    percent = p;
    invalidateSelf();
  }

  private float dp(float v) {
    return v * density;
  }

  private static float density(Context c) {
    return c.getResources().getDisplayMetrics().density;
  }

  private static int withAlpha(int rgb, int alpha) {
    return (Math.max(0, Math.min(255, alpha)) << 24) | (rgb & 0x00FFFFFF);
  }

  /** Multiplies a colour's alpha by this drawable's {@link #setAlpha(int)} factor (255 = unchanged). */
  private int scaled(int argb) {
    if (alpha >= 255) return argb;
    // v0.1.21: the same rounded multiplier as UiSpec.scaleAlpha — never replaces the baked
    // translucent fill/pill alpha with the view alpha (crystal glass stays see-through).
    int na = UiSpec.scaleAlpha(Color.alpha(argb), alpha);
    return (na << 24) | (argb & 0x00FFFFFF);
  }

  // ---------------------------------------------------------------- sliding indicator

  /**
   * Moves the selection indicator to {@code index} of {@code count} slots. With {@code animate}
   * the pill glides from its current position over {@link #INDICATOR_MS} ms (200 ms).
   */
  public void setIndicator(int index, int count, boolean animate) {
    setIndicator(index, count, animate, INDICATOR_MS);
  }

  /**
   * Same slide over {@code durationMs} ms — the dock animation-speed setting
   * ({@link DockMotion#indicatorDurationMs(int)}) scales the 200 ms baseline.
   */
  public void setIndicator(int index, int count, boolean animate, long durationMs) {
    if (count <= 0) {
      indicatorCount = 0;
      indicatorPos = -1f;
      return;
    }
    int target = Math.max(0, Math.min(count - 1, index));
    indicatorCount = count;
    indicatorIndex = target;
    if (indicatorAnim != null) {
      indicatorAnim.cancel();
      indicatorAnim = null;
    }
    if (!animate || indicatorPos < 0f || indicatorPos == target) {
      indicatorPos = target;
      invalidateSelf();
      return;
    }
    final float from = indicatorPos;
    final float to = target;
    ValueAnimator anim = ValueAnimator.ofFloat(from, to);
    anim.setDuration(Math.max(1L, durationMs));
    anim.setInterpolator(EASE);
    anim.addUpdateListener(
        new ValueAnimator.AnimatorUpdateListener() {
          @Override
          public void onAnimationUpdate(ValueAnimator a) {
            indicatorPos = ((Float) a.getAnimatedValue()).floatValue();
            invalidateSelf();
          }
        });
    indicatorAnim = anim;
    anim.start();
  }

  /**
   * v0.1.19: live drag control from {@code LiquidGlassTabBar} — moves the pill to a fractional
   * slot position (tab units, 0..count−1) and sets its grab scale (1.0 idle, 1.07 grabbed).
   * Cancels any running slide so the finger owns the pill.
   */
  public void setIndicatorPosition(float pos, float scale) {
    if (indicatorAnim != null) {
      indicatorAnim.cancel();
      indicatorAnim = null;
    }
    float s = Float.isNaN(scale) ? 1f : Math.max(1f, Math.min(LiquidGlassTabBarModel.GRAB_SCALE, scale));
    float p = LiquidGlassTabBarModel.clampPosition(pos, indicatorCount);
    if (p == indicatorPos && s == indicatorScale) return;
    indicatorPos = p;
    indicatorScale = s;
    invalidateSelf();
  }

  /** Animates the pill scale (grab 1.07 ↔ release 1.0) over {@code durationMs} ms. */
  public void animateIndicatorScale(float target, long durationMs) {
    float to = Float.isNaN(target) ? 1f : Math.max(1f, Math.min(LiquidGlassTabBarModel.GRAB_SCALE, target));
    if (scaleAnim != null) {
      scaleAnim.cancel();
      scaleAnim = null;
    }
    final float from = indicatorScale;
    if (Math.abs(from - to) < 0.001f) {
      indicatorScale = to;
      invalidateSelf();
      return;
    }
    ValueAnimator anim = ValueAnimator.ofFloat(from, to);
    anim.setDuration(Math.max(1L, durationMs));
    anim.setInterpolator(EASE);
    anim.addUpdateListener(
        new ValueAnimator.AnimatorUpdateListener() {
          @Override
          public void onAnimationUpdate(ValueAnimator a) {
            indicatorScale = ((Float) a.getAnimatedValue()).floatValue();
            invalidateSelf();
          }
        });
    scaleAnim = anim;
    anim.start();
  }

  /** Current indicator slot index (target while animating). */
  public int indicatorIndex() {
    return indicatorIndex;
  }

  /** Current (possibly mid-animation / mid-drag) indicator position in slot units. */
  public float indicatorPosition() {
    return indicatorPos;
  }

  /** Current pill scale (1.0 idle, up to 1.07 while grabbed). */
  public float indicatorScale() {
    return indicatorScale;
  }

  @Override
  protected void onBoundsChange(android.graphics.Rect bounds) {
    super.onBoundsChange(bounds);
    // Reserve the shadow room inside the view bounds (0 for flat cards, 4 dp for floating).
    glass.set(
        bounds.left + inset, bounds.top + inset, bounds.right - inset, bounds.bottom - inset);
    if (glass.width() <= 0f || glass.height() <= 0f) {
      glass.set(bounds);
    }
    float maxR = Math.min(glass.width(), glass.height()) / 2f;
    radius = Math.max(0f, Math.min(outerRadius, maxR));
    glassPath.reset();
    glassPath.addRoundRect(glass, radius, radius, Path.Direction.CW);
    // Lens reflection: a small solid highlight oval near the top-left inside the glass piece.
    float lw = Math.max(dp(16f), glass.width() * 0.22f);
    float lh = Math.max(dp(6f), glass.height() * 0.20f);
    lensRect.set(glass.left + dp(14f), glass.top + dp(6f), glass.left + dp(14f) + lw, glass.top + dp(6f) + lh);
  }

  @Override
  public void draw(Canvas canvas) {
    onDraw(canvas);
  }

  // No allocations here: every Paint, RectF and Path is created in the constructor / onBoundsChange.
  void onDraw(Canvas canvas) {
    if (glass.width() <= 0f || glass.height() <= 0f) return;
    final float d = density;
    final boolean floating = style != STYLE_CARD;
    final int fillAlpha = GlassOpacity.fillAlpha(style, percent);
    // Apply the view-alpha factor to every layer without losing the baked rim/lens colours.
    fillPaint.setColor(scaled(withAlpha(fillRgb, fillAlpha)));
    rimPaint.setColor(scaled(rimColor));
    specularPaint.setColor(scaled(specularColor));
    lensPaint.setColor(scaled(lensColor));
    indicatorPaint.setColor(scaled(indicatorFill));
    indicatorRimPaint.setColor(scaled(indicatorRim));
    indicatorSpecularPaint.setColor(scaled(indicatorSpecular));
    indicatorLensPaint.setColor(scaled(UiSpec.PILL_LENS));

    // 1) Shadow — at most two cheap solid layers, clipped OUT of the glass shape so the shadow
    //    never tints the crystal interior. Flat cards draw no shadow (0 dp + 1 dp hairline).
    if (floating) {
      canvas.save();
      canvas.clipOutPath(glassPath);
      float grow = d * 4f;
      shadowRect.set(
          glass.left - grow * 0.2f, glass.top + d * 3f, glass.right + grow * 0.2f,
          glass.bottom + d * 3f + grow * 0.4f);
      shadowPaint.setAlpha(Math.round(10 * alpha / 255f));
      canvas.drawRoundRect(shadowRect, radius + grow * 0.5f, radius + grow * 0.5f, shadowPaint);
      shadowRect.set(glass.left, glass.top + d * 0.8f, glass.right, glass.bottom + d * 0.8f);
      shadowPaint.setAlpha(Math.round(22 * alpha / 255f));
      canvas.drawRoundRect(shadowRect, radius, radius, shadowPaint);
      canvas.restore();
    }

    // 2) Flat solid fill (no gradient, no blur). At 100 % the dock alpha is 0 — truly clear.
    if (fillAlpha > 0) {
      canvas.drawRoundRect(glass, radius, radius, fillPaint);
    }

    // 3) Lens reflection — inside the tab bar glass piece only (clipped inside its outline).
    if (style == STYLE_CAPSULE) {
      canvas.save();
      canvas.clipPath(glassPath);
      canvas.drawOval(lensRect, lensPaint);
      canvas.restore();
    }

    // 4) Specular top rim highlight — a bright solid rim along the upper half of the crystal
    //    capsule (iPhone UIGlassEffect-like edge light), tab bar piece only.
    float half = borderWidth / 2f;
    tmp.set(glass.left + half, glass.top + half, glass.right - half, glass.bottom - half);
    float rr = Math.max(0f, radius - half);
    if (style == STYLE_CAPSULE) {
      canvas.save();
      canvas.clipRect(glass.left, glass.top, glass.right, glass.top + glass.height() * 0.46f);
      canvas.drawRoundRect(tmp, rr, rr, specularPaint);
      canvas.restore();
    }

    // 5) Base rim — 1 dp solid hairline kept at every transparency (the clear glass edge).
    canvas.drawRoundRect(tmp, rr, rr, rimPaint);

    // 6) Sliding selection pill (floating capsule only): solid inverted-ink pill, 24 dp concentric
    //    radius (28 − 4), scaled around its centre while grabbed (1.07) with a crisp rim edge.
    if (style == STYLE_CAPSULE && indicatorCount > 0 && indicatorPos >= 0f) {
      float pad = dp(UiSpec.BAR_PADDING);
      float usable = glass.width() - pad * 2f;
      if (usable > 0f) {
        float slotW = usable / indicatorCount;
        float left = glass.left + pad + indicatorPos * slotW;
        float right = left + slotW;
        float top = glass.top + pad;
        float bottom = glass.bottom - pad;
        if (right > left && bottom > top) {
          // v0.1.23 cross-patch (scaleRectInside): grow the grabbed pill around its centre but clamp
          // it inside the capsule's padded area so the 1.07× pill never spills outside the glass.
          float safeScale = Float.isNaN(indicatorScale) || indicatorScale < 1f ? 1f : indicatorScale;
          float[] pillBox = {left, top, right, bottom};
          LiquidGlassTabBarModel.scaleRectInside(
              pillBox, safeScale, glass.left + pad, glass.top + pad, glass.right - pad, glass.bottom - pad);
          float pillR = Math.min(
              dp(UiSpec.BAR_INNER_RADIUS),
              Math.min((pillBox[2] - pillBox[0]) / 2f, (pillBox[3] - pillBox[1]) / 2f));
          indicator.set(pillBox[0], pillBox[1], pillBox[2], pillBox[3]);
          pillPath.reset();
          pillPath.addRoundRect(indicator, pillR, pillR, Path.Direction.CW);
          canvas.drawPath(pillPath, indicatorPaint);
          // Top specular arc inside the pill (crisp edge light) + small lens dot at top-left.
          canvas.save();
          canvas.clipRect(indicator.left, indicator.top, indicator.right, indicator.top + indicator.height() * 0.45f);
          canvas.drawPath(pillPath, indicatorSpecularPaint);
          canvas.restore();
          float lw = indicator.width() * 0.30f;
          float lh = Math.max(dp(2f), indicator.height() * 0.18f);
          tmp.set(indicator.left + dp(6f), indicator.top + dp(4f), indicator.left + dp(6f) + lw, indicator.top + dp(4f) + lh);
          canvas.save();
          canvas.clipPath(pillPath);
          canvas.drawOval(tmp, indicatorLensPaint);
          canvas.restore();
          // Crisp rim edge.
          float ih = indicatorRimPaint.getStrokeWidth() / 2f;
          pillInner.set(
              indicator.left + ih, indicator.top + ih, indicator.right - ih, indicator.bottom - ih);
          float ir = Math.max(0f, pillR - ih);
          tmp.set(pillInner);
          canvas.drawRoundRect(tmp, ir, ir, indicatorRimPaint);
        }
      }
    }
  }

  @Override
  public void setAlpha(int value) {
    int a = Math.max(0, Math.min(255, value));
    if (a == alpha) return;
    alpha = a;
    invalidateSelf();
  }

  @Override
  public int getAlpha() {
    return alpha;
  }

  @Override
  public void setColorFilter(ColorFilter cf) {
    colorFilter = cf;
    fillPaint.setColorFilter(cf);
    rimPaint.setColorFilter(cf);
    specularPaint.setColorFilter(cf);
    lensPaint.setColorFilter(cf);
    shadowPaint.setColorFilter(cf);
    indicatorPaint.setColorFilter(cf);
    indicatorRimPaint.setColorFilter(cf);
    indicatorSpecularPaint.setColorFilter(cf);
    indicatorLensPaint.setColorFilter(cf);
    invalidateSelf();
  }

  @Override
  public ColorFilter getColorFilter() {
    return colorFilter;
  }

  @Override
  public int getOpacity() {
    return PixelFormat.TRANSLUCENT;
  }
}
