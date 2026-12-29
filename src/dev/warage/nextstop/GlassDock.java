// SPDX-License-Identifier: GPL-3.0-only
package dev.warage.nextstop;

import android.view.View;
import android.widget.FrameLayout;
import android.widget.ScrollView;

/**
 * Floating dock wrapper for the Liquid Glass capsule tab bar.
 *
 * <p>v0.1.19 (real-device feedback): the 12 dp frost blur and its backdrop capture were removed.
 * The tab bar is now a <b>crisp translucent crystal glass</b> — what is behind the capsule shows
 * through sharp (no blur) — so this wrapper only adds the scroll-driven auto-hide translation
 * ({@link DockMotion}) around the bar. No blur effect, no bitmap capture, no per-scroll redraw.
 *
 * <p>v0.1.19b: the auto-hide rules are unchanged — auto-hide OFF or TalkBack touch exploration
 * ON keeps the bar visible; the animation speed setting (50–200 %) scales the hide/show travel.
 */
final class GlassDock {
  private GlassDock() {}

  /**
   * Wraps the tab bar in a dock container that slides it away on scroll (see {@link DockScroll}).
   * {@code insetDp} is kept for source compatibility with the old shadow-inset parameter; the
   * crystal capsule reserves its own 4 dp shadow pad inside its drawable ({@link UiSpec}).
   */
  static View wrap(ScrollView page, View bar, int insetDp) {
    FrameLayout dock = new FrameLayout(page.getContext());
    dock.addView(bar, -1, -1);
    final DockScroll controller = new DockScroll(page, dock, page.getContext());
    page.setOnScrollChangeListener(controller);
    return dock;
  }

  /**
   * v0.1.13: TalkBack 터치 탐색이 켜져 있는지 — AccessibilityManager가 null이거나 조회가 실패하면 false.
   * 예전에는 getSystemService(AccessibilityManager.class)의 반환값을 바로 써서, 서비스가 없는 환경에서
   * 스크롤마다 NullPointerException이 나 하단 독 숨김 애니메이션이 멈췄다.
   */
  static boolean touchExplorationEnabled(android.content.Context c) {
    if (c == null) return false;
    try {
      android.view.accessibility.AccessibilityManager am =
          c.getSystemService(android.view.accessibility.AccessibilityManager.class);
      return am != null && am.isTouchExplorationEnabled();
    } catch (RuntimeException e) {
      return false;
    }
  }

  /**
   * Scroll listener for the floating dock: runs the auto-hide travel logic ({@link DockMotion})
   * with the shared {@code ui} settings (auto-hide toggle, animation speed). No backdrop view and
   * no dirty tracking anymore — the crystal glass is drawn by {@link LiquidGlassDrawable} directly.
   */
  private static final class DockScroll implements View.OnScrollChangeListener {
    final FrameLayout dock;
    final float d;
    /** v0.1.11: 공유 ui 저장소의 자동 숨김·애니메이션 속도 설정(설정을 바꾸면 render 로 새로 읽는다). */
    final boolean autoHide;
    final int speed;
    int travel;
    boolean hidden;

    DockScroll(ScrollView page, FrameLayout dock, android.content.Context c) {
      this.dock = dock;
      this.d = c.getResources().getDisplayMetrics().density;
      java.util.Map<String, ?> all;
      try {
        // v0.1.32 감사: 손상된 ui prefs에서 getAll()이 던져도 스크롤 독이 죽지 않게 기본값으로.
        all = c.getSharedPreferences(GlassOpacity.PREFS, android.content.Context.MODE_PRIVATE).getAll();
      } catch (RuntimeException e) {
        all = java.util.Collections.emptyMap();
      }
      this.autoHide = DockMotion.autoHideFrom(all);
      this.speed = DockMotion.speedFrom(all);
    }

    @Override
    public void onScrollChange(View v, int x, int y, int oldX, int oldY) {
      int delta = y - oldY;
      if (Integer.signum(delta) != Integer.signum(travel)) travel = 0;
      travel += delta;
      // v0.1.13: AccessibilityManager가 없는 기기(서비스 조회가 null)에서도 스크롤이 NPE로 멈추지 않는다.
      boolean accessible = touchExplorationEnabled(v.getContext());
      // v0.1.11: 숨김 판정·지속 시간을 DockMotion(순수 Java)으로 옮겼다 — 자동 숨김 OFF·TalkBack ON이면 항상 보인다.
      boolean hide = DockMotion.shouldHide(
          autoHide, accessible, y, d, v.canScrollVertically(1), travel, hidden);
      if (hide == hidden || dock.getHeight() == 0) return;
      hidden = hide;
      travel = 0;
      dock.animate().translationY(hide ? dock.getHeight()+32*d : 0)
          .setDuration(hide ? DockMotion.hideDurationMs(speed) : DockMotion.showDurationMs(speed))
          .setInterpolator(new android.view.animation.DecelerateInterpolator())
          .start();
    }
  }
}
