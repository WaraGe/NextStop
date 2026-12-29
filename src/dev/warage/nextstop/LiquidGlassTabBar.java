// SPDX-License-Identifier: GPL-3.0-only
// NextStop v0.1.19 native liquid glass floating tab bar (pure Android Java, zero dependencies).
package dev.warage.nextstop;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.RippleDrawable;
import android.os.SystemClock;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Floating liquid glass capsule tab bar implementing the
 * {@code Kashifstar151/rn-liquid-glass-bottom-tabs} concept natively (no library, no new
 * permission):
 *
 * <ul>
 *   <li><b>Concentric geometry</b>: outer capsule 28 dp, 4 dp padding → 24 dp selection pill
 *       ({@link UiSpec#BAR_INNER_RADIUS} = 28 − 4); view height 64 dp with a 4 dp shadow pad
 *       inside the bounds so the glass is 56 dp tall → 48 dp pill (48 × 48 touch target).</li>
 *   <li><b>Drag to select</b>: press and drag — the pill follows the finger; tabs near it flex
 *       slightly ({@link LiquidGlassTabBarModel#emphasisScale}).</li>
 *   <li><b>Magnify on grab</b>: the pill scales to 1.07 ({@link LiquidGlassTabBarModel#GRAB_SCALE},
 *       inside the 1.06–1.08 window) with a light haptic tick the moment it is grabbed and shrinks
 *       back when released.</li>
 *   <li><b>Spring snap</b>: on release the pill springs to the nearest tab (stiffness 220,
 *       damping 16, mass 0.8, semi-implicit Euler in 2 ms sub-steps — all in
 *       {@link LiquidGlassTabBarModel}, desktop-tested). The dock animation-speed setting
 *       (50–200 %) scales the simulated time.</li>
 *   <li><b>Crisp crystal glass (v0.1.19 steering)</b>: no frost blur. The
 *       capsule and the selected pill are both translucent crystal glass drawn by
 *       {@link LiquidGlassDrawable} — specular rim + lens highlight on the glass piece only; the
 *       pill is one step clearer (never an opaque inverted pill) and the selected tab's icon /
 *       label switch to the crisp solid ink while others stay at ~55 % alpha.</li>
 * </ul>
 */
final class LiquidGlassTabBar extends FrameLayout {
  /** Called when the user selects a different tab (tap or drag-release). */
  interface Listener {
    void onTabSelected(int index);
  }

  private final Context context;
  private final String[] labels;
  private final int[] icons;
  private final int count;
  private final float density;
  private final float insetPx;
  private final int touchSlop;
  private final int speedPercent;
  private final LiquidGlassDrawable capsule;

  private final LinearLayout row;
  private final ImageView[] iconViews;
  private final TextView[] labelViews;
  private final LinearLayout[] cells;

  private int selectedIndex;
  private Listener listener;

  /** Indicator position in tab units (0 .. count−1). */
  private float pos;
  /** Spring state {position, velocity} for the snap animation. */
  private final float[] spring = new float[2];
  private float springTarget;
  private boolean settling;
  private long lastFrameMs;

  private boolean grabbing;
  private boolean dragging;
  /** v0.1.23: a second finger lifted / gesture cancelled — the remaining UP must not pick a tab. */
  private boolean gestureCancelled;
  /** v0.1.23: last drag boundary haptic time (uptime ms) for the 45 ms throttle. */
  private long lastBoundaryTickMs;
  private float downX;
  private float downY;
  private float grabStartPos;

  private final Runnable frame =
      new Runnable() {
        @Override
        public void run() {
          onFrame();
        }
      };

  /**
   * @param labels tab labels (e.g. 지하철 · 버스 · 연동·설정)
   * @param icons tab icon resources
   * @param selectedIndex the tab that is selected now
   * @param slideFromIndex the tab the pill starts from (previous tab; equals selectedIndex when
   *     no slide-in should run)
   * @param animateIn true when the pill should spring from slideFromIndex to selectedIndex
   * @param speedPercent dock animation-speed setting 50..200 (100 = 1.0×)
   */
  LiquidGlassTabBar(
      Context c,
      String[] labels,
      int[] icons,
      int selectedIndex,
      int slideFromIndex,
      boolean animateIn,
      int speedPercent,
      Listener listener) {
    super(c);
    this.context = c;
    this.labels = labels == null ? new String[0] : labels;
    this.icons = icons == null ? new int[0] : icons;
    this.count = Math.min(this.labels.length, this.icons.length);
    this.density = getResources().getDisplayMetrics().density;
    this.insetPx = LiquidGlassTabBarModel.contentInsetPx(density);
    this.touchSlop = Math.max(1, ViewConfiguration.get(c).getScaledTouchSlop());
    this.speedPercent = Math.max(50, Math.min(200, speedPercent));
    this.listener = listener;
    this.selectedIndex = count <= 0 ? 0 : Math.max(0, Math.min(count - 1, selectedIndex));
    int from = count <= 0 ? 0 : Math.max(0, Math.min(count - 1, slideFromIndex));

    // Crisp crystal capsule; the selection pill is drawn inside the same drawable (28 − 4 = 24 dp).
    this.capsule = LiquidGlassDrawable.capsule(c, Math.max(0, Math.min(count - 1, from)), count);
    setBackground(capsule);
    setClipChildren(false);
    setClipToPadding(false);
    setContentDescription("하단 탭 이동 — 좌우로 끌거나 눌러서 탭 전환");

    row = new LinearLayout(c);
    row.setOrientation(LinearLayout.HORIZONTAL);
    row.setClipChildren(false);
    row.setClipToPadding(false);
    int pad = Math.round(insetPx);
    row.setPadding(pad, pad, pad, pad);
    iconViews = new ImageView[count];
    labelViews = new TextView[count];
    cells = new LinearLayout[count];

    for (int i = 0; i < count; i++) {
      final int index = i;
      LinearLayout cell = new LinearLayout(c);
      cell.setOrientation(LinearLayout.VERTICAL);
      cell.setGravity(Gravity.CENTER);
      cell.setClickable(true);
      cell.setFocusable(true);
      cell.setClipChildren(false);
      cell.setClipToPadding(false);
      cell.setBackground(
          new RippleDrawable(
              ColorStateList.valueOf(0x33FFFFFF),
              null,
              Views.rounded(c, 0xFFFFFFFF, UiSpec.PILL_RADIUS)));
      cell.setOnClickListener(v -> selectFromUser(index));

      ImageView icon = new ImageView(c);
      icon.setImageResource(icons[i]);
      icon.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
      int iconPx = Math.round(UiSpec.ICON_TAB * density);
      cell.addView(icon, new LinearLayout.LayoutParams(iconPx, iconPx));

      TextView label = new TextView(c);
      label.setText(labels[i]);
      Views.cappedText(label, c, UiScale.TAB_LABEL_SP, UiScale.BUTTON_MAX_FONT_SCALE);
      label.setTypeface(Views.medium());
      label.setSingleLine(true);
      label.setEllipsize(TextUtils.TruncateAt.END);
      label.setGravity(Gravity.CENTER);
      label.setIncludeFontPadding(false);
      label.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
      LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(-2, -2);
      tlp.setMargins(0, Math.round(UiSpec.GROUP_GAP * density / 2), 0, 0);
      cell.addView(label, tlp);

      row.addView(cell, new LinearLayout.LayoutParams(0, -1, 1f));
      iconViews[i] = icon;
      labelViews[i] = label;
      cells[i] = cell;
    }
    addView(row, new LayoutParams(-1, -1));

    pos = from;
    spring[0] = pos;
    spring[1] = 0f;
    capsule.setIndicatorPosition(pos, 1f);
    applyTints(selectedIndex);
    if (animateIn && from != selectedIndex) snapTo(selectedIndex);
  }

  void setListener(Listener l) {
    listener = l;
  }

  /** Current selected tab index. */
  int selectedIndex() {
    return selectedIndex;
  }

  /** Current fractional pill position (may be mid-drag or mid-spring). */
  float pillPosition() {
    return pos;
  }

  private float cellWidthPx() {
    return LiquidGlassTabBarModel.cellWidth(getWidth(), insetPx, count);
  }

  private void applyTints(int activeIndex) {
    int selected = context.getColor(R.color.op_tab_selected);
    int unselected = context.getColor(R.color.op_tab_unselected);
    for (int i = 0; i < count; i++) {
      boolean on = i == activeIndex;
      int tint = on ? selected : unselected;
      iconViews[i].setImageTintList(ColorStateList.valueOf(tint));
      labelViews[i].setTextColor(tint);
      labelViews[i].setTypeface(on ? Views.medium() : Typeface.create("sans-serif", Typeface.NORMAL));
      cells[i].setSelected(i == selectedIndex);
      cells[i].setContentDescription(labels[i] + (i == selectedIndex ? " 탭 (선택됨)" : " 탭"));
    }
  }

  private void applyPosition() {
    capsule.setIndicatorPosition(pos, capsule.indicatorScale());
    for (int i = 0; i < count; i++) {
      float scale = (dragging || settling) ? LiquidGlassTabBarModel.emphasisScale(pos, i) : 1f;
      iconViews[i].setScaleX(scale);
      iconViews[i].setScaleY(scale);
    }
  }

  private void cancelSettle() {
    settling = false;
    removeCallbacks(frame);
  }

  private void snapTo(int index) {
    springTarget = Math.max(0, Math.min(count - 1, index));
    spring[0] = pos;
    spring[1] = 0f;
    settling = true;
    lastFrameMs = SystemClock.uptimeMillis();
    removeCallbacks(frame);
    postOnAnimation(frame);
  }

  private void onFrame() {
    if (!settling) return;
    long now = SystemClock.uptimeMillis();
    float dt = Math.max(0.001f, Math.min(0.05f, (now - lastFrameMs) / 1000f));
    lastFrameMs = now;
    LiquidGlassTabBarModel.stepSpring(spring, springTarget, dt, speedPercent);
    pos = LiquidGlassTabBarModel.clampPosition(spring[0], count);
    applyPosition();
    if (LiquidGlassTabBarModel.settled(spring[0], spring[1], springTarget)) {
      pos = springTarget;
      spring[0] = springTarget;
      spring[1] = 0f;
      settling = false;
      applyPosition();
    } else {
      postOnAnimation(frame);
    }
  }

  private void selectFromUser(int index) {
    if (index < 0 || index >= count) return;
    boolean changed = index != selectedIndex;
    selectedIndex = index;
    applyTints(index);
    snapTo(index);
    if (changed && listener != null) listener.onTabSelected(index);
  }

  @Override
  public boolean onInterceptTouchEvent(MotionEvent ev) {
    // The bar owns every touch in its bounds (drag-to-select); cells stay clickable for TalkBack.
    return true;
  }

  @Override
  public boolean onTouchEvent(MotionEvent ev) {
    if (count == 0) return super.onTouchEvent(ev);
    switch (ev.getActionMasked()) {
      case MotionEvent.ACTION_DOWN: {
        cancelSettle();
        downX = ev.getX();
        downY = ev.getY();
        dragging = false;
        gestureCancelled = false;
        lastBoundaryTickMs = 0L;
        // v0.1.23: NaN/infinite coordinates never grab the bar.
        grabbing = !Float.isNaN(downX) && !Float.isNaN(downY)
            && !Float.isInfinite(downX) && !Float.isInfinite(downY);
        grabStartPos = pos;
        spring[0] = pos;
        spring[1] = 0f;
        pos = Math.max(0f, Math.min(count - 1, pos));
        if (grabbing) {
          capsule.animateIndicatorScale(
              LiquidGlassTabBarModel.GRAB_SCALE,
              LiquidGlassTabBarModel.grabDurationMs(true, speedPercent));
          performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
        }
        if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
        return true;
      }
      case MotionEvent.ACTION_MOVE: {
        if (!grabbing || gestureCancelled) return true;
        float x = ev.getX();
        float y = ev.getY();
        if (Float.isNaN(x) || Float.isNaN(y) || Float.isInfinite(x) || Float.isInfinite(y)) return true;
        float dx = x - downX;
        float dy = y - downY;
        boolean wasDragging = dragging;
        if (!dragging
            && LiquidGlassTabBarModel.exceedsSlop(downX, x, touchSlop)
            && Math.abs(dx) >= Math.abs(dy)) {
          dragging = true;
          performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
        }
        if (dragging) {
          float cell = cellWidthPx();
          if (cell > 0f) {
            float prev = pos;
            float next = LiquidGlassTabBarModel.clampPosition(grabStartPos + dx / cell, count);
            if (next != prev) {
              // v0.1.23 (PadGuard v0.2.7 / PayCal v0.4.6 cross-patch): a light CLOCK_TICK only
              // when the dragged pill really crosses into another tab slot (floor change),
              // throttled to 45 ms. Moving inside the same slot no longer fires a tick on every
              // move. The move that starts the drag already ticked once, so the first jump to the
              // finger never adds a second CLOCK_TICK in the same frame (wasDragging).
              if (wasDragging) {
                int crossed = LiquidGlassTabBarModel.crossedBoundary(prev, next);
                long now = SystemClock.uptimeMillis();
                if (crossed >= 1
                    && LiquidGlassTabBarModel.boundaryHapticDue(lastBoundaryTickMs, now)) {
                  performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
                  lastBoundaryTickMs = now;
                }
              }
              pos = next;
              spring[0] = pos;
              spring[1] = 0f;
              applyPosition();
              applyTints(Math.round(pos));
            }
          }
        }
        return true;
      }
      case MotionEvent.ACTION_UP: {
        if (!grabbing) return true;
        grabbing = false;
        capsule.animateIndicatorScale(
            1f, LiquidGlassTabBarModel.grabDurationMs(false, speedPercent));
        int target;
        if (gestureCancelled) {
          // v0.1.23: a second finger lifted earlier (ACTION_POINTER_UP) — change nothing.
          target = selectedIndex;
        } else if (dragging) {
          target = LiquidGlassTabBarModel.nearestIndex(pos, count);
        } else if (LiquidGlassTabBarModel.isTapWithin(
            downX, downY, ev.getX(), ev.getY(), getWidth(), getHeight(), touchSlop)) {
          // v0.1.23: only a press that started AND ended inside the bar within the touch slop
          // selects a tab; releasing outside cancels instead of picking the release-x tab.
          target = LiquidGlassTabBarModel.indexAtX(ev.getX(), getWidth(), insetPx, count);
          if (target < 0) target = selectedIndex;
        } else {
          target = selectedIndex;
        }
        dragging = false;
        gestureCancelled = false;
        if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(false);
        if (target != selectedIndex) {
          selectedIndex = target;
          applyTints(target);
          snapTo(target);
          performHapticFeedback(HapticFeedbackConstants.CONFIRM);
          if (listener != null) listener.onTabSelected(target);
        } else {
          applyTints(selectedIndex);
          snapTo(selectedIndex);
        }
        performClick();
        return true;
      }
      case MotionEvent.ACTION_POINTER_UP: {
        // v0.1.23 cross-patch: a second finger lifting cancels the gesture instead of feeding the
        // remaining finger's coordinates into the tab choice.
        gestureCancelled = true;
        grabbing = false;
        dragging = false;
        capsule.animateIndicatorScale(
            1f, LiquidGlassTabBarModel.grabDurationMs(false, speedPercent));
        if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(false);
        applyTints(selectedIndex);
        snapTo(selectedIndex);
        return true;
      }
      case MotionEvent.ACTION_CANCEL: {
        if (grabbing || dragging) {
          gestureCancelled = true;
          grabbing = false;
          dragging = false;
          capsule.animateIndicatorScale(
              1f, LiquidGlassTabBarModel.grabDurationMs(false, speedPercent));
          if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(false);
          applyTints(selectedIndex);
          snapTo(selectedIndex);
        }
        return true;
      }
      default:
        return true;
    }
  }

  @Override
  public boolean performClick() {
    super.performClick();
    return true;
  }

  @Override
  protected void onDetachedFromWindow() {
    super.onDetachedFromWindow();
    cancelSettle();
  }
}
