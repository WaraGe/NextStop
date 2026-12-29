// SPDX-License-Identifier: GPL-3.0-only
// Adapted from wolfdate25/ember's core Views.java design system (GPL-3.0-only).
// See THIRD_PARTY_NOTICES.md.
package dev.warage.nextstop;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.CompoundButton;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.NumberPicker;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

/**
 * Shared design system (same visual language as Ember): theme-aware colors from
 * res/values[-night]/colors.xml, a small type scale, and the components every card is built from.
 */
final class Views {
  private Views() {}

  /**
   * Type scale, in sp (v0.1.12: compact scale from {@link UiScale} — 26/20/17/15/13/12 used to
   * make page titles, cards and dialog text oversized on a 360dp phone and a short landscape
   * tablet; buttons and dialogs use their own {@code UiScale.DIALOG_*} / {@code BUTTON_SP} sizes).
   */
  static final int DISPLAY = UiScale.PAGE_TITLE_SP,
      TITLE = UiScale.CARD_TITLE_SP,
      HEADING = UiScale.SECTION_TITLE_SP,
      BODY = UiScale.BODY_SP,
      CAPTION = UiScale.CAPTION_SP,
      LABEL = UiScale.LABEL_SP;

  /**
   * v0.1.12: sets a text size in px so the system font scale only counts up to {@code maxScale}.
   * A phone/tablet with the largest font setting no longer pushes dialog titles, body text or
   * buttons past the dialog width or height (the popup text was reported as too big to read).
   */
  static void cappedText(TextView t, Context c, int sp, float maxScale) {
    if (t == null || c == null) return;
    DisplayMetrics dm = c.getResources().getDisplayMetrics();
    float fontScale = c.getResources().getConfiguration().fontScale;
    t.setTextSize(TypedValue.COMPLEX_UNIT_PX, UiScale.cappedPx(sp, dm.density, fontScale, maxScale));
  }

  private static final int READABLE_WIDTH = NarrowLayout.READABLE_WIDTH_DP;

  /** Floating Liquid Glass capsule navigation bar (v0.1.19: UiSpec — 64 dp, 16 dp margins). */
  static final int NAV_BAR_HEIGHT_DP = UiSpec.BAR_HEIGHT;
  static final int NAV_BAR_MARGIN_DP = UiSpec.BAR_MARGIN_BOTTOM;
  /**
   * Bottom padding of every tab page so content scrolls clear of the floating capsule bar
   * (v0.1.19: 120 dp = 5 × 24 dp — bar 64 + margin 16 + breathing room 40).
   */
  static final int PAGE_BOTTOM_DP = UiSpec.PAGE_BOTTOM_PADDING;

  enum Tone {
    INFO,
    WARNING,
    DANGER,
    SUCCESS
  }

  static int dp(Context c, int n) {
    return Math.round(c.getResources().getDisplayMetrics().density * n);
  }

  static int color(Context c, int res) {
    return c.getColor(res);
  }

  static Typeface medium() {
    return Typeface.create("sans-serif-medium", Typeface.NORMAL);
  }

  static boolean wide(Context c) {
    return c.getResources().getConfiguration().screenWidthDp >= 600;
  }

  static GradientDrawable rounded(Context c, int fill, int radiusDp) {
    GradientDrawable d = new GradientDrawable();
    d.setColor(fill);
    d.setCornerRadius(dp(c, radiusDp));
    return d;
  }

  /** Outlined variant for the selected (non-CTA) option buttons — accent outline, no fill accent. */
  static GradientDrawable roundedStroke(
      Context c, int fill, int stroke, int strokeDp, int radiusDp) {
    GradientDrawable d = rounded(c, fill, radiusDp);
    d.setStroke(dp(c, strokeDp), stroke);
    return d;
  }

  // ---- Layout ----

  /**
   * v0.1.21 landscape/wide audit (cross-patch PadCTS v1.2.8): host container whose width is capped
   * at {@link #READABLE_WIDTH} dp (960) so the top bar lines up with the centred page on wide /
   * landscape tablets (before, the page was clamped and centred while the top bar sat at the far
   * left edge of the screen).
   */
  static LinearLayout clamped(Context c) {
    return new Clamped(c, dp(c, READABLE_WIDTH));
  }

  /** A page body whose width is capped for readable line lengths on large screens. */
  static LinearLayout page(Context c) {
    LinearLayout l = clamped(c);
    l.setOrientation(LinearLayout.VERTICAL);
    int side = wide(c) ? UiSpec.PAGE_SIDE_WIDE : UiSpec.PAGE_SIDE_NARROW;
    // v0.1.19: reserve the floating crystal capsule bar height (120 dp = 5 × 24 dp) and use the
    // 8 / 16 / 24 dp spacing scale only.
    l.setPadding(dp(c, side), dp(c, UiSpec.GROUP_GAP), dp(c, side), dp(c, PAGE_BOTTOM_DP));
    return l;
  }

  static ScrollView scroll(LinearLayout l) {
    PageScrollView s = new PageScrollView(l.getContext());
    s.setFillViewport(true);
    s.setClipToPadding(false);
    s.setVerticalScrollBarEnabled(false);
    s.addView(l, new android.widget.FrameLayout.LayoutParams(-1, -2, Gravity.CENTER_HORIZONTAL));
    return s;
  }

  /**
   * ScrollView that notifies when its own display list is drawn/re-recorded (kept for the
   * generic page hook; v0.1.19 removed the blur backdrop that used to listen to it).
   */
  static final class PageScrollView extends ScrollView {
    private Runnable onContentDraw;

    PageScrollView(Context c) {
      super(c);
    }

    void setOnContentDraw(Runnable r) {
      onContentDraw = r;
    }

    @Override
    public void draw(Canvas canvas) {
      super.draw(canvas);
      Runnable r = onContentDraw;
      if (r != null) r.run();
    }
  }

  /**
   * Buttons side by side on wide screens, stacked on phones.
   *
   * <p>v0.1.12: on wide screens the row is capped at {@link UiScale#ACTION_ROW_MAX_DP} (420dp) and
   * right-aligned, so two or three buttons no longer stretch across the whole card on a tablet
   * (each button is at most 210dp wide instead of 400dp+). Phones keep the full-width stack with
   * the same 8dp gap between buttons.
   */
  static LinearLayout actions(LinearLayout parent) {
    Context c = parent.getContext();
    boolean rowWise = wide(c);
    LinearLayout row = rowWise ? new CappedRow(c, dp(c, UiScale.ACTION_ROW_MAX_DP)) : new LinearLayout(c);
    row.setOrientation(rowWise ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
    p.setMargins(0, dp(c, UiScale.DIALOG_BUTTON_GAP_DP), 0, 0);
    if (rowWise) p.gravity = Gravity.END;
    parent.addView(row, p);
    return row;
  }

  /**
   * Always-vertical button column (v1.1.8): for a dialog whose buttons carry long labels in every
   * language (the signature-mismatch dialog's "open app settings" button is 134–346 dp at 15 sp),
   * so they never wrap inside a half-width cell even on full width.
   */
  static LinearLayout buttonColumn(LinearLayout parent) {
    Context c = parent.getContext();
    LinearLayout column = new LinearLayout(c);
    column.setOrientation(LinearLayout.VERTICAL);
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
    p.setMargins(0, dp(c, UiScale.DIALOG_BUTTON_GAP_DP), 0, 0);
    parent.addView(column, p);
    return column;
  }

  static LinearLayout card(LinearLayout parent) {
    Context c = parent.getContext();
    LinearLayout card = new LinearLayout(c);
    card.setOrientation(LinearLayout.VERTICAL);
    // v0.1.19: flat solid surface + 1 dp hairline (0 dp shadow), 24 dp radius with 16 dp padding →
    // nested boxes follow the concentric 8 dp inner radius (UiSpec).
    card.setBackground(LiquidGlassDrawable.card(c));
    card.setPadding(
        dp(c, UiSpec.CARD_PADDING), dp(c, UiSpec.CARD_PADDING),
        dp(c, UiSpec.CARD_PADDING), dp(c, UiSpec.CARD_PADDING));
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
    p.setMargins(0, 0, 0, dp(c, UiSpec.SECTION_GAP));
    parent.addView(card, p);
    return card;
  }

  static void divider(LinearLayout parent) {
    Context c = parent.getContext();
    View line = new View(c);
    line.setBackgroundColor(color(c, R.color.op_outline));
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, Math.max(1, dp(c, 1)));
    p.setMargins(0, dp(c, UiSpec.TWO), 0, dp(c, UiSpec.TWO));
    parent.addView(line, p);
  }

  // ---- Text ----

  /**
   * v0.1.19 첫 화면 히어로 숫자 — 40sp Bold(36~44 범위), 자간 −0.02em, tabular-nums(tnum).
   * 예: {@code 3정거장}, {@code 12분}, {@code 곧 도착}.
   */
  static TextView heroNumber(LinearLayout parent, String value) {
    Context c = parent.getContext();
    TextView t = new TextView(c);
    t.setText(value);
    cappedText(t, c, UiScale.HERO_SP, UiScale.BUTTON_MAX_FONT_SCALE);
    t.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
    t.setLetterSpacing(UiSpec.HERO_LETTER_SPACING);
    t.setFontFeatureSettings(UiSpec.TABULAR_FEATURES);
    t.setTextColor(color(c, R.color.op_text));
    t.setSingleLine(true);
    t.setEllipsize(TextUtils.TruncateAt.END);
    t.setPadding(0, 0, 0, dp(c, UiSpec.GROUP_GAP));
    parent.addView(t, new LinearLayout.LayoutParams(-1, -2));
    return t;
  }

  private static TextView styled(
      LinearLayout parent, String value, int size, int colorRes, boolean emphasis) {
    Context c = parent.getContext();
    TextView t = new TextView(c);
    t.setText(value);
    t.setTextSize(size);
    t.setTextColor(color(c, colorRes));
    if (emphasis) t.setTypeface(medium());
    t.setLineSpacing(0, 1.18f);
    parent.addView(t);
    return t;
  }

  static TextView title(LinearLayout parent, String value) {
    TextView t = styled(parent, value, TITLE, R.color.op_text, true);
    t.setPadding(0, 0, 0, dp(parent.getContext(), UiSpec.GROUP_GAP));
    return t;
  }

  static TextView heading(LinearLayout parent, String value) {
    TextView t = styled(parent, value, HEADING, R.color.op_text, true);
    t.setPadding(0, 0, 0, dp(parent.getContext(), UiSpec.GROUP_GAP));
    return t;
  }

  static TextView body(LinearLayout parent, String value) {
    TextView t = styled(parent, value, BODY, R.color.op_text_secondary, false);
    t.setPadding(0, 0, 0, dp(parent.getContext(), UiSpec.GROUP_GAP));
    return t;
  }

  static TextView caption(LinearLayout parent, String value) {
    TextView t = styled(parent, value, CAPTION, R.color.op_text_muted, false);
    t.setPadding(0, 0, 0, dp(parent.getContext(), UiSpec.GROUP_GAP));
    return t;
  }

  /**
   * v0.1.32: 탭 가능한 확인 기록 한 줄 — 실패 줄과 같은 보조 글자 모양에 48dp 최소 터치 높이,
   * 리울 피드백, 포커스 가능, TalkBack 설명을 붙인다. 줄 전체가 하나의 터치 대상이다.
   * (360dp· 1.15×에서 긴 사유는 저절로 줄바꿈되고 singleLine을 쓰지 않는다.)
   */
  static TextView tapCaption(LinearLayout parent, String value, String description, Runnable onClick) {
    return tapCaption(parent, value, description, onClick, null);
  }

  /**
   * v0.1.35 (PadCTS v1.3.16 · PadRemote v0.1.33 패리티): the same 48dp tappable caption with an
   * optional long-press action — a failed 받기 이력 row long-pressed copies its masked detail
   * (TalkBack exposes the long click as a standard action). A null action keeps the old behavior.
   */
  static TextView tapCaption(
      LinearLayout parent, String value, String description, Runnable onClick,
      Runnable onLongClick) {
    Context c = parent.getContext();
    TextView t = new TextView(c);
    t.setText(value);
    t.setTextSize(CAPTION);
    t.setTextColor(color(c, R.color.op_text_muted));
    t.setLineSpacing(0, 1.18f);
    t.setMinHeight(dp(c, UiSpec.TOUCH_MIN));
    t.setGravity(Gravity.CENTER_VERTICAL);
    t.setPadding(dp(c, 8), dp(c, 8), dp(c, 8), dp(c, 8));
    t.setBackground(
        new RippleDrawable(
            ColorStateList.valueOf(color(c, R.color.op_outline)),
            null,
            rounded(c, 0xffffffff, UiSpec.INNER_RADIUS)));
    t.setClickable(true);
    t.setFocusable(true);
    if (description != null && !description.isEmpty()) t.setContentDescription(description);
    t.setOnClickListener(v -> onClick.run());
    if (onLongClick != null) {
      t.setLongClickable(true);
      t.setOnLongClickListener(v -> {
        onLongClick.run();
        return true;
      });
    }
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
    p.setMargins(0, 0, 0, dp(c, UiSpec.GROUP_GAP));
    parent.addView(t, p);
    return t;
  }

  /** Small all-caps label above a heading. */
  static TextView overline(LinearLayout parent, String value) {
    TextView t = styled(parent, value, LABEL, R.color.op_primary, true);
    t.setLetterSpacing(0.08f);
    t.setPadding(0, 0, 0, dp(parent.getContext(), UiSpec.GROUP_GAP));
    return t;
  }

  /** Selectable monospace box for raw device output (concentric 8 dp radius inside a card). */
  static TextView output(LinearLayout parent, String value) {
    Context c = parent.getContext();
    TextView t = new TextView(c);
    t.setText(value);
    t.setTextSize(CAPTION);
    t.setTypeface(Typeface.MONOSPACE);
    t.setTextColor(color(c, R.color.op_text_secondary));
    t.setTextIsSelectable(true);
    t.setBackground(rounded(c, color(c, R.color.op_surface_high), UiSpec.INNER_RADIUS));
    t.setPadding(dp(c, UiSpec.TWO), dp(c, UiSpec.TWO), dp(c, UiSpec.TWO), dp(c, UiSpec.TWO));
    t.setLineSpacing(0, 1.15f);
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
    p.setMargins(0, dp(c, UiSpec.GROUP_GAP), 0, dp(c, UiSpec.GROUP_GAP));
    parent.addView(t, p);
    return t;
  }

  /** Page title with a one-line summary and an optional refresh action. */
  static void header(LinearLayout page, String title, String summary, Runnable refresh) {
    Context c = page.getContext();
    LinearLayout row = new LinearLayout(c);
    row.setGravity(Gravity.CENTER_VERTICAL);
    LinearLayout words = new LinearLayout(c);
    words.setOrientation(LinearLayout.VERTICAL);
    TextView t = styled(words, title, DISPLAY, R.color.op_text, false);
    t.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
    if (summary != null) {
      TextView s = styled(words, summary, BODY, R.color.op_text_secondary, false);
      s.setPadding(0, dp(c, UiSpec.GROUP_GAP), 0, 0);
    }
    row.addView(words, new LinearLayout.LayoutParams(0, -2, 1));
    if (refresh != null) row.addView(iconButton(c, R.drawable.op_ic_refresh, Lang.t("a11y_refresh"), refresh));
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
    p.setMargins(0, 0, 0, dp(c, UiSpec.SECTION_GAP));
    page.addView(row, p);
  }

  /** Card heading trio used at the top of every card: overline, title, plain-language summary. */
  static void cardHeader(LinearLayout card, String overline, String title, String summary) {
    overline(card, overline);
    title(card, title);
    if (summary != null && !summary.isEmpty()) {
      TextView s = styled(card, summary, BODY, R.color.op_text_secondary, false);
      s.setPadding(0, 0, 0, dp(card.getContext(), UiSpec.GROUP_GAP));
    }
  }

  /** Card heading trio with a badge at the right of the overline row (v0.2, e.g. "5/7 준비됨"). */
  static void cardHeaderBadge(
      LinearLayout card, String overline, TextView badge, String title, String summary) {
    Context c = card.getContext();
    LinearLayout row = new LinearLayout(c);
    row.setGravity(Gravity.CENTER_VERTICAL);
    TextView ov = overline(row, overline);
    ov.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1));
    if (badge != null) {
      LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-2, -2);
      bp.setMargins(dp(c, UiSpec.GROUP_GAP), 0, 0, 0);
      row.addView(badge, bp);
    }
    card.addView(row, new LinearLayout.LayoutParams(-1, -2));
    title(card, title);
    if (summary != null && !summary.isEmpty()) {
      TextView s = styled(card, summary, BODY, R.color.op_text_secondary, false);
      s.setPadding(0, 0, 0, dp(c, UiSpec.GROUP_GAP));
    }
  }

  // ---- Buttons ----

  /** Tonal button for ordinary actions (never the accent fill). */
  static Button button(LinearLayout l, String title, Runnable action) {
    Context c = l.getContext();
    return styledButton(
        l,
        title,
        action,
        color(c, R.color.op_primary_container),
        color(c, R.color.op_on_primary_container),
        0);
  }

  /**
   * The one filled accent CTA of a screen/section (e.g. [하차 알림 시작] or [출발]). Selected
   * options use {@link #selectedButton} instead so the accent colour marks one core CTA only.
   */
  static Button primaryButton(LinearLayout l, String title, Runnable action) {
    Context c = l.getContext();
    return styledButton(
        l, title, action, color(c, R.color.op_primary), color(c, R.color.op_on_primary), 0);
  }

  /**
   * v0.1.19: selected option style — tonal surface with a 2 dp accent outline and accent text
   * instead of a filled accent, so the accent colour only marks the single core CTA.
   */
  static Button selectedButton(LinearLayout l, String title, Runnable action) {
    Context c = l.getContext();
    return styledButton(
        l,
        title,
        action,
        color(c, R.color.op_surface_high),
        color(c, R.color.op_primary),
        2);
  }

  /** Button for removal, restore-to-stock and other actions that undo work. */
  static Button dangerButton(LinearLayout l, String title, Runnable action) {
    Context c = l.getContext();
    return styledButton(
        l,
        title,
        action,
        color(c, R.color.op_danger_container),
        color(c, R.color.op_danger),
        0);
  }

  /**
   * v0.1.0: 이미 만든 버튼의 배경·글자색만 현재 테마로 다시 칠한다(열린 다이얼로그가 야간/주간 전환을
   * 따라갈 때 쓴다). styledButton과 같은 동근기 12dp·리플 색을 유지한다.
   */
  static void applyButtonPalette(Button b, Context c, int fillRes, int textRes) {
    if (b == null || c == null) return;
    int fill = color(c, fillRes);
    int textColor = color(c, textRes);
    b.setTextColor(textColor);
    b.setBackground(
        new RippleDrawable(
            ColorStateList.valueOf((textColor & 0x00ffffff) | 0x33000000),
            rounded(c, fill, 12),
            null));
  }

  /**
   * v0.1.19 @leem0gi 2탄 버튼 규칙: 48dp 높이(터치 영역 ≥ 48×48dp), 14sp 상한, 16dp 좌우 패딩,
   * 동심원 12dp 모서리(리플 안쪽 8dp = 12 − 4), 인접 버튼 사이 8dp 간격.
   */
  private static Button styledButton(
      LinearLayout l, String title, Runnable action, int fill, int textColor, int strokeDp) {
    Context c = l.getContext();
    Button b = new Button(c);
    b.setText(title);
    b.setAllCaps(false);
    cappedText(b, c, UiScale.BUTTON_SP, UiScale.BUTTON_MAX_FONT_SCALE);
    b.setTypeface(medium());
    b.setTextColor(textColor);
    b.setStateListAnimator(null);
    b.setBackgroundTintList(null);
    GradientDrawable shape =
        roundedStroke(
            c,
            fill,
            strokeDp > 0 ? color(c, R.color.op_primary) : 0x00000000,
            strokeDp > 0 ? strokeDp : 0,
            UiSpec.BUTTON_RADIUS);
    b.setBackground(
        new RippleDrawable(
            ColorStateList.valueOf((textColor & 0x00ffffff) | 0x33000000), shape, null));
    b.setMinHeight(dp(c, UiScale.BUTTON_HEIGHT_DP));
    b.setMinimumHeight(dp(c, UiScale.BUTTON_HEIGHT_DP));
    b.setMinWidth(dp(c, UiScale.BUTTON_MIN_WIDTH_DP));
    b.setPadding(
        dp(c, UiScale.BUTTON_SIDE_PAD_DP), dp(c, UiSpec.GROUP_GAP),
        dp(c, UiScale.BUTTON_SIDE_PAD_DP), dp(c, UiSpec.GROUP_GAP));
    b.setOnClickListener(v -> action.run());
    LinearLayout.LayoutParams p;
    if (l.getOrientation() == LinearLayout.HORIZONTAL) {
      p = new LinearLayout.LayoutParams(0, -2, 1);
      // Adjacent buttons keep at least 8 dp between them (right gap only — one left start line).
      p.setMargins(0, 0, dp(c, UiSpec.BUTTON_GAP), 0);
    } else {
      // v0.1.13: 태블릿의 세로 카드·팝업에서는 컴팩트 알약(WRAP_CONTENT)으로 — 버튼 하나가 카드 폭 전체로
      // 늘어나지 않게 한다. 폰(360dp)에서는 엄지로 누르기 좋은 전체 폭 버튼을 유지한다.
      p = new LinearLayout.LayoutParams(UiScale.verticalButtonWidthSpec(wide(c)), -2);
      p.setMargins(0, 0, 0, dp(c, UiSpec.BUTTON_GAP));
    }
    l.addView(b, p);
    return b;
  }

  static ImageView icon(Context c, int res, int tint, int sizeDp) {
    ImageView i = new ImageView(c);
    i.setImageResource(res);
    i.setImageTintList(ColorStateList.valueOf(tint));
    i.setLayoutParams(new LinearLayout.LayoutParams(dp(c, sizeDp), dp(c, sizeDp)));
    return i;
  }

  static ImageButton iconButton(Context c, int res, String description, Runnable action) {
    ImageButton b = new ImageButton(c);
    b.setImageResource(res);
    b.setImageTintList(ColorStateList.valueOf(color(c, R.color.op_text_secondary)));
    b.setBackground(
        new RippleDrawable(ColorStateList.valueOf(color(c, R.color.op_outline)), null, null));
    b.setContentDescription(description);
    b.setTooltipText(description);
    b.setOnClickListener(v -> action.run());
    b.setLayoutParams(new LinearLayout.LayoutParams(dp(c, UiSpec.ICON_BUTTON_SIZE), dp(c, UiSpec.ICON_BUTTON_SIZE)));
    return b;
  }

  /**
   * Labelled ON/OFF switch row (v1.2), used by the update popup toggle: the label (up to 3 lines)
   * takes the remaining width and the Switch stays on the right so it stays reachable at 360 dp.
   * Returns the Switch so callers/tests can inspect or update its state.
   */
  static Switch toggleRow(
      LinearLayout parent,
      String label,
      String caption,
      boolean checked,
      CompoundButton.OnCheckedChangeListener listener) {
    Context c = parent.getContext();
    LinearLayout row = new LinearLayout(c);
    row.setOrientation(LinearLayout.HORIZONTAL);
    row.setGravity(Gravity.CENTER_VERTICAL);
    row.setMinimumHeight(dp(c, UiSpec.TOUCH_MIN));
    LinearLayout words = new LinearLayout(c);
    words.setOrientation(LinearLayout.VERTICAL);
    TextView name = new TextView(c);
    name.setText(label);
    name.setTextSize(BODY);
    name.setTypeface(medium());
    name.setTextColor(color(c, R.color.op_text));
    name.setSingleLine(false);
    name.setMaxLines(3);
    words.addView(name, new LinearLayout.LayoutParams(-1, -2));
    if (caption != null && !caption.isEmpty()) {
      TextView s = new TextView(c);
      s.setText(caption);
      s.setTextSize(CAPTION);
      s.setTextColor(color(c, R.color.op_text_secondary));
      s.setLineSpacing(0f, 1.15f);
      s.setPadding(0, dp(c, UiSpec.GROUP_GAP), 0, 0);
      words.addView(s, new LinearLayout.LayoutParams(-1, -2));
    }
    LinearLayout.LayoutParams wp = new LinearLayout.LayoutParams(0, -2, 1f);
    wp.setMargins(0, 0, dp(c, UiSpec.TWO), 0);
    row.addView(words, wp);
    Switch sw = new Switch(c);
    sw.setChecked(checked);
    sw.setText("");
    sw.setMinHeight(dp(c, UiSpec.TOUCH_MIN));
    sw.setMinimumHeight(dp(c, UiSpec.TOUCH_MIN));
    sw.setContentDescription(label);
    sw.setOnCheckedChangeListener(listener);
    row.addView(sw, new LinearLayout.LayoutParams(-2, -2));
    LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, -2);
    rp.setMargins(0, 0, 0, dp(c, UiSpec.GROUP_GAP));
    parent.addView(row, rp);
    return sw;
  }

  // ---- Status ----

  /** Colored, text-labeled state: green ON, red OFF, gray for unknown or not applicable. */
  static TextView pill(Context c, Boolean on, String label) {
    int fg =
        color(
            c,
            on == null
                ? R.color.op_text_secondary
                : on ? R.color.op_success : R.color.op_danger);
    int bg =
        color(
            c,
            on == null
                ? R.color.op_surface_high
                : on ? R.color.op_success_container : R.color.op_danger_container);
    TextView t = new TextView(c);
    t.setText(label);
    t.setTextSize(LABEL);
    t.setTypeface(medium());
    t.setLetterSpacing(0.04f);
    t.setTextColor(fg);
    t.setSingleLine(true);
    t.setEllipsize(TextUtils.TruncateAt.END);
    t.setGravity(Gravity.CENTER_VERTICAL);
    t.setBackground(rounded(c, bg, UiSpec.PILL_RADIUS));
    t.setPadding(dp(c, UiSpec.GROUP_GAP), dp(c, UiSpec.GROUP_GAP), dp(c, UiSpec.GROUP_GAP), dp(c, UiSpec.GROUP_GAP));
    GradientDrawable dot = new GradientDrawable();
    dot.setShape(GradientDrawable.OVAL);
    dot.setColor(fg);
    dot.setSize(dp(c, UiSpec.GROUP_GAP), dp(c, UiSpec.GROUP_GAP));
    t.setCompoundDrawablesRelativeWithIntrinsicBounds(dot, null, null, null);
    t.setCompoundDrawablePadding(dp(c, UiSpec.GROUP_GAP));
    return t;
  }

  /** "Label ........ [● value]" row. */
  static TextView statusRow(LinearLayout parent, String label, Boolean on, String value) {
    Context c = parent.getContext();
    LinearLayout row = new LinearLayout(c);
    row.setGravity(Gravity.CENTER_VERTICAL);
    row.setMinimumHeight(dp(c, UiSpec.TOUCH_MIN));
    TextView name = new TextView(c);
    name.setText(label);
    name.setTextSize(BODY);
    name.setTextColor(color(c, R.color.op_text));
    LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(0, -2, 1);
    np.setMargins(0, 0, dp(c, UiSpec.TWO), 0);
    row.addView(name, np);
    TextView state = pill(c, on, value);
    row.addView(state, new LinearLayout.LayoutParams(-2, -2));
    parent.addView(row, new LinearLayout.LayoutParams(-1, -2));
    return state;
  }

  /**
   * Tappable checklist row (v0.2): ripple feedback, a small spinner while that row is re-checking,
   * the state pill and a refresh cue so it reads as "tap to check again".
   */
  static LinearLayout checkRow(
      LinearLayout parent, String label, Boolean on, String value, boolean checking, Runnable onClick) {
    Context c = parent.getContext();
    // v1.1.8: in a narrow window (multi-window / split-screen, 360–480 dp) a long pill such as
    // Thai "กำลังเชื่อมต่อใหม่" (~192 dp incl. dot and padding) beside the label left the label
    // only ~58 dp at 360 dp. Below 600 dp the pill moves under the label instead, and the label
    // gets the full row width (up to two lines).
    final boolean stacked =
        NarrowLayout.stackCheckPill(c.getResources().getConfiguration().screenWidthDp);
    LinearLayout row = new LinearLayout(c);
    row.setGravity(Gravity.CENTER_VERTICAL);
    row.setMinimumHeight(dp(c, UiSpec.TOUCH_MIN));
    row.setPadding(0, dp(c, stacked ? UiSpec.GROUP_GAP : 0), 0, dp(c, stacked ? UiSpec.GROUP_GAP : 0));
    row.setBackground(
        new RippleDrawable(
            ColorStateList.valueOf(color(c, R.color.op_outline)),
            null,
            rounded(c, 0xffffffff, UiSpec.INNER_RADIUS)));
    row.setClickable(true);
    row.setFocusable(true);
    row.setOnClickListener(v -> onClick.run());
    row.setContentDescription(Lang.f("a11y_check_row", label, value));
    TextView name = new TextView(c);
    name.setText(label);
    name.setTextSize(BODY);
    name.setTextColor(color(c, R.color.op_text));
    name.setEllipsize(TextUtils.TruncateAt.END);
    if (checking) name.setAlpha(0.6f);
    // v0.1.21 large-font audit: at 1.3×–2.0× the label needs a third line instead of being cut.
    final boolean bigFont = c.getResources().getConfiguration().fontScale > 1.3f;
    TextView statePill = pill(c, on, value);
    if (stacked) {
      LinearLayout words = new LinearLayout(c);
      words.setOrientation(LinearLayout.VERTICAL);
      name.setSingleLine(false);
      name.setMaxLines(bigFont ? 3 : 2);
      words.addView(name, new LinearLayout.LayoutParams(-1, -2));
      LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(-2, -2);
      pp.setMargins(0, dp(c, UiSpec.GROUP_GAP), 0, 0);
      words.addView(statePill, pp);
      LinearLayout.LayoutParams wp = new LinearLayout.LayoutParams(0, -2, 1);
      wp.setMargins(0, 0, dp(c, UiSpec.GROUP_GAP), 0);
      row.addView(words, wp);
      if (checking) {
        ProgressBar pb = new ProgressBar(c, null, android.R.attr.progressBarStyleSmall);
        pb.setIndeterminateTintList(ColorStateList.valueOf(color(c, R.color.op_primary)));
        LinearLayout.LayoutParams ppb = new LinearLayout.LayoutParams(dp(c, 16), dp(c, 16));
        ppb.setMargins(0, 0, dp(c, UiSpec.GROUP_GAP), 0);
        row.addView(pb, ppb);
      } else {
        row.addView(refreshCue(c));
      }
    } else {
      // v0.1.21 large-font audit: on a wide window a 2.0× label beside the pill wraps to 3 lines
      // instead of being ellipsized on one line.
      name.setSingleLine(!bigFont);
      if (bigFont) name.setMaxLines(3);
      LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(0, -2, 1);
      np.setMargins(0, 0, dp(c, UiSpec.GROUP_GAP), 0);
      row.addView(name, np);
      if (checking) {
        ProgressBar pb = new ProgressBar(c, null, android.R.attr.progressBarStyleSmall);
        pb.setIndeterminateTintList(ColorStateList.valueOf(color(c, R.color.op_primary)));
        LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(dp(c, 16), dp(c, 16));
        pp.setMargins(0, 0, dp(c, UiSpec.GROUP_GAP), 0);
        row.addView(pb, pp);
      }
      row.addView(statePill, new LinearLayout.LayoutParams(-2, -2));
      row.addView(refreshCue(c));
    }
    LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, -2);
    rp.setMargins(0, 0, 0, 0);
    parent.addView(row, rp);
    return row;
  }

  /** Small muted refresh icon at the right of a checklist row (16 dp, 8 dp left margin). */
  private static ImageView refreshCue(Context c) {
    ImageView cue = icon(c, R.drawable.op_ic_refresh, color(c, R.color.op_text_muted), UiSpec.ICON_HINT);
    LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(dp(c, UiSpec.ICON_HINT), dp(c, UiSpec.ICON_HINT));
    cp.setMargins(dp(c, UiSpec.GROUP_GAP), 0, 0, 0);
    cue.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    cue.setLayoutParams(cp);
    return cue;
  }

  /**
   * One selectable launcher icon cell (v0.2.1): rounded, clipped preview, short label and a check
   * badge when selected. The whole cell is one tap target with ripple feedback.
   */
  static LinearLayout iconChoiceCell(
      LinearLayout row, int previewRes, String label, boolean selected, Runnable onClick) {
    Context c = row.getContext();
    LinearLayout cell = new LinearLayout(c);
    cell.setOrientation(LinearLayout.VERTICAL);
    cell.setGravity(Gravity.CENTER_HORIZONTAL);
    cell.setMinimumHeight(dp(c, 96));
    cell.setPadding(dp(c, UiSpec.GROUP_GAP), dp(c, UiSpec.GROUP_GAP), dp(c, UiSpec.GROUP_GAP), dp(c, UiSpec.GROUP_GAP));
    // v1.2.1: an unselected choice is still clearly a button — visible soft fill + 1dp outline in
    // both themes (light mode used to leave it as invisible floating text).
    GradientDrawable bg = new GradientDrawable();
    bg.setCornerRadius(dp(c, UiSpec.TWO));
    if (selected) {
      bg.setColor(color(c, R.color.op_surface_high));
      bg.setStroke(dp(c, 2), color(c, R.color.op_primary));
    } else {
      bg.setColor(color(c, R.color.op_choice_fill));
      bg.setStroke(Math.max(1, dp(c, 1)), color(c, R.color.op_choice_stroke));
    }
    cell.setBackground(
        new RippleDrawable(
            ColorStateList.valueOf(color(c, R.color.op_outline)),
            bg,
            rounded(c, 0xffffffff, UiSpec.INNER_RADIUS)));
    cell.setClickable(true);
    cell.setFocusable(true);
    cell.setOnClickListener(v -> onClick.run());
    cell.setContentDescription(
        selected
            ? Lang.f("a11y_icon_selected", label)
            : Lang.f("a11y_icon_unselected", label));

    int px = dp(c, UiSpec.TOUCH_MIN);
    FrameLayout box = new FrameLayout(c);
    ImageView icon = new ImageView(c);
    icon.setImageResource(previewRes);
    icon.setScaleType(ImageView.ScaleType.CENTER_CROP);
    icon.setBackground(rounded(c, 0xffffffff, UiSpec.INNER_RADIUS));
    icon.setClipToOutline(true);
    icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    box.addView(icon, new FrameLayout.LayoutParams(px, px));
    if (selected) {
      ImageView check = new ImageView(c);
      check.setImageResource(R.drawable.op_ic_check_circle);
      check.setImageTintList(ColorStateList.valueOf(color(c, R.color.op_primary)));
      check.setBackground(rounded(c, color(c, R.color.op_surface), 999));
      check.setPadding(dp(c, 1), dp(c, 1), dp(c, 1), dp(c, 1));
      check.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
      box.addView(
          check,
          new FrameLayout.LayoutParams(dp(c, 20), dp(c, 20), Gravity.TOP | Gravity.END));
    }
    cell.addView(box, new LinearLayout.LayoutParams(px, px));

    TextView name = new TextView(c);
    name.setText(label);
    name.setTextSize(LABEL);
    name.setTypeface(medium());
    // v1.1.8: a narrow 3-column cell leaves ~89 dp of label width at 360 dp, 7 dp short of Thai
    // "ไทเทเนียม" (96 dp). The label may wrap to two lines in that window; on full width it stays
    // on one line. Ellipsize is the last-resort guard against a hard cut.
    name.setSingleLine(false);
    name.setMaxLines(c.getResources().getConfiguration().fontScale > 1.3f ? 3 : 2);
    name.setEllipsize(TextUtils.TruncateAt.END);
    name.setGravity(Gravity.CENTER);
    name.setTextColor(color(c, selected ? R.color.op_primary : R.color.op_text_secondary));
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
    lp.setMargins(0, dp(c, UiSpec.GROUP_GAP), 0, 0);
    cell.addView(name, lp);

    LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(0, -2, 1f);
    rp.setMargins(dp(c, UiSpec.GROUP_GAP / 2), 0, dp(c, UiSpec.GROUP_GAP / 2), 0);
    row.addView(cell, rp);
    return cell;
  }

  /**
   * One selectable language cell (v0.2.2): rounded ripple target with a check badge when active.
   * Labels are self-names (한국어 / English / 中文 / 日本語 / Русский / ไทย) or the localized Auto label.
   */
  static LinearLayout langChoiceCell(
      LinearLayout row, String label, boolean selected, Runnable onClick) {
    Context c = row.getContext();
    LinearLayout cell = new LinearLayout(c);
    cell.setOrientation(LinearLayout.HORIZONTAL);
    cell.setGravity(Gravity.CENTER);
    cell.setMinimumHeight(dp(c, UiSpec.TOUCH_MIN));
    cell.setPadding(dp(c, UiSpec.TWO), dp(c, UiSpec.GROUP_GAP), dp(c, UiSpec.TWO), dp(c, UiSpec.GROUP_GAP));
    // v1.2.1: every choice cell (theme dark/light/auto, language, auto) keeps a visible fill and
    // border when unselected, so light mode's second THEME button ("라이트") never looks gone.
    GradientDrawable bg = new GradientDrawable();
    bg.setCornerRadius(dp(c, UiSpec.TWO));
    if (selected) {
      bg.setColor(color(c, R.color.op_surface_high));
      bg.setStroke(dp(c, 2), color(c, R.color.op_primary));
    } else {
      bg.setColor(color(c, R.color.op_choice_fill));
      bg.setStroke(Math.max(1, dp(c, 1)), color(c, R.color.op_choice_stroke));
    }
    cell.setBackground(
        new RippleDrawable(
            ColorStateList.valueOf(color(c, R.color.op_outline)),
            bg,
            rounded(c, 0xffffffff, UiSpec.INNER_RADIUS)));
    cell.setClickable(true);
    cell.setFocusable(true);
    cell.setOnClickListener(v -> onClick.run());
    cell.setContentDescription(
        selected
            ? Lang.f("a11y_lang_selected", label)
            : Lang.f("a11y_lang_unselected", label));
    if (selected) {
      ImageView check = new ImageView(c);
      check.setImageResource(R.drawable.op_ic_check_circle);
      check.setImageTintList(ColorStateList.valueOf(color(c, R.color.op_primary)));
      check.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
      LinearLayout.LayoutParams cp =
          new LinearLayout.LayoutParams(dp(c, UiSpec.ICON_HINT), dp(c, UiSpec.ICON_HINT));
      cp.setMargins(0, 0, dp(c, UiSpec.GROUP_GAP), 0);
      cell.addView(check, cp);
    }
    TextView name = new TextView(c);
    name.setText(label);
    name.setTextSize(BODY);
    name.setTypeface(medium());
    name.setEllipsize(TextUtils.TruncateAt.END);
    name.setGravity(Gravity.CENTER);
    name.setTextColor(color(c, selected ? R.color.op_primary : R.color.op_text));
    cell.addView(name, new LinearLayout.LayoutParams(-2, -2));
    LinearLayout.LayoutParams lp;
    final boolean bigFont = c.getResources().getConfiguration().fontScale > 1.3f;
    if (row.getOrientation() == LinearLayout.HORIZONTAL) {
      // v0.1.21 large-font audit: in a horizontal cell a 2.0× "English"/"0.8×" label was
      // ellipsized on one line; wrap to two lines when the system font is large.
      name.setSingleLine(!bigFont);
      if (bigFont) name.setMaxLines(2);
      lp = new LinearLayout.LayoutParams(0, -2, 1f);
      lp.setMargins(dp(c, 0), dp(c, 0), dp(c, 0), dp(c, 0));
    } else {
      // v1.1.8: a full-width cell (Auto in a narrow Views.actions row, Theme's Auto row). Thai
      // "อัตโนมัติ (ภาษาของอุปกรณ์)" is 294 dp at 15 sp and does not fit the ~254 dp left at 360 dp
      // beside the check badge, so the single-line label was ellipsized. Let it wrap to 2 lines
      // (3 lines at 1.3×+ font).
      name.setSingleLine(false);
      name.setMaxLines(bigFont ? 3 : 2);
      lp = new LinearLayout.LayoutParams(-1, -2);
      lp.setMargins(0, dp(c, UiSpec.GROUP_GAP), 0, 0);
    }
    row.addView(cell, lp);
    return cell;
  }

  // ---- Liquid Glass transparency sliders (v1.2.1) ----

  /** Round slider thumb diameter in dp (v1.2.2: also aligns the SeekBar thumb offset to it). */
  static final int GLASS_THUMB_DP = 26;
  /** Rounded slider track thickness in dp. */
  static final int GLASS_TRACK_DP = 8;

  /**
   * Styles a SeekBar as a crisp glass slider in both themes: a round accent-glass thumb with a
   * contrast ring and a top-left gloss dot, a thicker rounded track (8 dp) with an accent fill,
   * and 14 dp side padding so the thumb is never clipped at 0 % / 100 %. Everything is drawn with
   * plain Drawables — no theme-dependent platform thumb that can vanish in light mode.
   * v1.2.2: the thumb offset is set to half the 26 dp thumb so the platform SeekBar cannot push
   * the thumb past the padded track ends (the old default offset left it clipped at 100 %).
   */
  static void styleGlassSlider(Context c, SeekBar bar, int progress, int max) {
    // Drawables first, then max/progress so the SeekBar pushes the level to the custom track.
    bar.setProgressDrawable(new SliderTrack(c));
    bar.setThumb(sliderThumb(c));
    bar.setThumbOffset(dp(c, GLASS_THUMB_DP / 2));
    bar.setSplitTrack(false);
    bar.setMax(max);
    bar.setProgress(progress);
    bar.setBackground(null);
    bar.setPadding(dp(c, UiSpec.TWO), dp(c, UiSpec.GROUP_GAP), dp(c, UiSpec.TWO), dp(c, UiSpec.GROUP_GAP));
    bar.setMinimumHeight(dp(c, UiSpec.TOUCH_MIN));
    bar.setMinimumWidth(dp(c, 120));
  }

  /** Round glass knob: accent fill, contrast ring, small gloss highlight (26 dp). */
  static Drawable sliderThumb(Context c) {
    int size = dp(c, GLASS_THUMB_DP);
    int dot = dp(c, 10);
    GradientDrawable body = new GradientDrawable();
    body.setShape(GradientDrawable.OVAL);
    body.setColor(color(c, R.color.op_primary));
    body.setStroke(Math.max(2, dp(c, 2)), color(c, R.color.op_slider_thumb_ring));
    body.setSize(size, size);
    GradientDrawable gloss = new GradientDrawable();
    gloss.setShape(GradientDrawable.OVAL);
    gloss.setColor(0x80FFFFFF);
    gloss.setSize(dot, dot);
    LayerDrawable layers = new LayerDrawable(new Drawable[] {body, gloss});
    int lr = (size - dot) / 2;
    int top = Math.max(0, lr - dp(c, 2));
    layers.setLayerInset(1, lr, top, lr, size - top - dot);
    return layers;
  }

  /**
   * Rounded 8 dp track: muted full track + accent progress, drawn from the SeekBar level.
   * v1.2.3: the track is painted at the 8 dp design thickness, vertically centred inside the
   * drawable bounds (the SeekBar hands it the full 26 dp thumb-height content area), with a
   * fill stub of one thickness at low percents — see {@link GlassSliderTrack}.
   */
  static final class SliderTrack extends Drawable {
    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int height;
    private int level;

    SliderTrack(Context c) {
      height = Math.max(2, dp(c, GLASS_TRACK_DP));
      trackPaint.setColor(color(c, R.color.op_slider_track));
      fillPaint.setColor(color(c, R.color.op_primary));
    }

    @Override
    public int getIntrinsicHeight() {
      return height;
    }

    @Override
    public int getIntrinsicWidth() {
      return -1;
    }

    @Override
    protected boolean onLevelChange(int lv) {
      if (lv != level) {
        level = lv;
        invalidateSelf();
        return true;
      }
      return false;
    }

    @Override
    public void draw(Canvas canvas) {
      Rect b = getBounds();
      if (b.width() <= 0 || b.height() <= 0) return;
      // v1.2.3: a SeekBar gives this drawable the whole content height (26 dp — the thumb height),
      // so the track is painted at its design thickness (8 dp) centred in the bounds instead of
      // filling them. See GlassSliderTrack.
      float boundsH = b.height();
      float t = GlassSliderTrack.thickness(boundsH, height);
      float top = GlassSliderTrack.top(b.top, boundsH, height);
      float bottom = top + t;
      float r = GlassSliderTrack.radius(boundsH, height);
      canvas.drawRoundRect(b.left, top, b.right, bottom, r, r, trackPaint);
      float right = GlassSliderTrack.fillRight(b.left, b.right, level, boundsH, height);
      if (right > b.left) {
        canvas.drawRoundRect(b.left, top, right, bottom, r, r, fillPaint);
      }
    }

    @Override
    public void setAlpha(int alpha) {
      trackPaint.setAlpha(alpha);
      fillPaint.setAlpha(alpha);
      invalidateSelf();
    }

    @Override
    public int getAlpha() {
      return fillPaint.getAlpha();
    }

    @Override
    public void setColorFilter(ColorFilter cf) {
      trackPaint.setColorFilter(cf);
      fillPaint.setColorFilter(cf);
      invalidateSelf();
    }

    @Override
    public int getOpacity() {
      return PixelFormat.TRANSLUCENT;
    }
  }

  /** Neutral capsule chip for font facts (format, axes, size). */
  static TextView chip(Context c, String label, int fgRes, int bgRes) {
    TextView t = new TextView(c);
    t.setText(label);
    t.setTextSize(LABEL);
    t.setTypeface(medium());
    t.setTextColor(color(c, fgRes));
    t.setBackground(rounded(c, color(c, bgRes), UiSpec.PILL_RADIUS));
    t.setPadding(dp(c, UiSpec.GROUP_GAP), dp(c, UiSpec.GROUP_GAP), dp(c, UiSpec.GROUP_GAP), dp(c, UiSpec.GROUP_GAP));
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
    p.setMargins(0, dp(c, UiSpec.GROUP_GAP), dp(c, UiSpec.GROUP_GAP), 0);
    t.setLayoutParams(p);
    return t;
  }

  // ---- Explanations ----

  /** Highlighted note with an icon: information, caution or a problem that needs attention. */
  static LinearLayout callout(LinearLayout parent, Tone tone, String title, String text) {
    Context c = parent.getContext();
    int fg, bg, glyph;
    switch (tone) {
      case WARNING:
        fg = R.color.op_warning;
        bg = R.color.op_warning_container;
        glyph = R.drawable.op_ic_warning;
        break;
      case DANGER:
        fg = R.color.op_danger;
        bg = R.color.op_danger_container;
        glyph = R.drawable.op_ic_warning;
        break;
      case SUCCESS:
        fg = R.color.op_success;
        bg = R.color.op_success_container;
        glyph = R.drawable.op_ic_check_circle;
        break;
      default:
        fg = R.color.op_primary;
        bg = R.color.op_primary_container;
        glyph = R.drawable.op_ic_info;
    }
    LinearLayout box = new LinearLayout(c);
    box.setBackground(rounded(c, color(c, bg), UiSpec.INNER_RADIUS));
    box.setPadding(dp(c, UiSpec.TWO), dp(c, UiSpec.TWO), dp(c, UiSpec.TWO), dp(c, UiSpec.TWO));
    ImageView i = icon(c, glyph, color(c, fg), UiSpec.ICON_INLINE);
    ((LinearLayout.LayoutParams) i.getLayoutParams()).setMargins(0, 0, dp(c, UiSpec.GROUP_GAP), 0);
    box.addView(i);
    LinearLayout words = new LinearLayout(c);
    words.setOrientation(LinearLayout.VERTICAL);
    if (title != null) {
      TextView t = styled(words, title, BODY, fg, true);
      t.setPadding(0, 0, 0, dp(c, UiSpec.GROUP_GAP));
    }
    styled(words, text, CAPTION + 1, R.color.op_text, false);
    box.addView(words, new LinearLayout.LayoutParams(0, -2, 1));
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
    p.setMargins(0, dp(c, UiSpec.GROUP_GAP), 0, dp(c, UiSpec.GROUP_GAP));
    parent.addView(box, p);
    return box;
  }

  /**
   * The body text view inside a box returned by {@link #callout} (the second line under its
   * title), so a screen can refresh just that text in place — e.g. the per-second reconnect
   * countdown — without rebuilding the page. Null when the box does not have that shape.
   */
  static TextView calloutBody(LinearLayout box) {
    if (box == null || box.getChildCount() < 2) return null;
    View words = box.getChildAt(1);
    if (!(words instanceof ViewGroup) || ((ViewGroup) words).getChildCount() < 2) return null;
    View body = ((ViewGroup) words).getChildAt(1);
    return body instanceof TextView ? (TextView) body : null;
  }

  /** Callout with a tonal action button under its text (e.g. "알림 설정 열기"). */
  static LinearLayout calloutAction(
      LinearLayout parent,
      Tone tone,
      String title,
      String text,
      String actionLabel,
      Runnable action) {
    LinearLayout box = callout(parent, tone, title, text);
    if (actionLabel != null && action != null && box.getChildCount() > 1) {
      LinearLayout words = (LinearLayout) box.getChildAt(1);
      Button b = button(words, actionLabel, action);
      b.setMinHeight(dp(parent.getContext(), UiScale.SMALL_BUTTON_HEIGHT_DP));
      b.setMinimumHeight(dp(parent.getContext(), UiScale.SMALL_BUTTON_HEIGHT_DP));
    }
    return box;
  }

  /** Collapsible section; its open/closed state is remembered under the given key. */
  static LinearLayout disclosure(
      LinearLayout parent, String title, String key, boolean openByDefault) {
    Context c = parent.getContext();
    android.content.SharedPreferences prefs =
        c.getSharedPreferences("ui", Context.MODE_PRIVATE);
    String pref = "open." + key;
    LinearLayout row = new LinearLayout(c);
    row.setGravity(Gravity.CENTER_VERTICAL);
    // v0.1.33 (사용자 지시 — 헤더 전체 탭): 헤더 행 전체가 하나의 터치 대상이다(최소 48dp,
    // clickable·focusable, 리플, 펼침/접힘 TalkBack 설명). 제목·빈 공간·셰브런·셰브런 아래 여백
    // 어디를 눌러도 펼쳐지고 접힌다.
    row.setMinimumHeight(dp(c, UiSpec.TOUCH_MIN));
    row.setClickable(true);
    row.setFocusable(true);
    row.setBackground(
        new RippleDrawable(
            ColorStateList.valueOf(color(c, R.color.op_outline)),
            null,
            rounded(c, 0xffffffff, UiSpec.INNER_RADIUS)));
    TextView label = new TextView(c);
    label.setText(title);
    label.setTextSize(BODY);
    label.setTypeface(medium());
    label.setTextColor(color(c, R.color.op_primary));
    // v0.1.21 large-font audit: section/disclosure titles may take three lines at 1.3×–2.0×.
    label.setSingleLine(false);
    label.setMaxLines(3);
    label.setEllipsize(TextUtils.TruncateAt.END);
    // v0.1.33: TalkBack은 행 하나만 읽는다(제목과 행 설명 중복 낭독 방지).
    label.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    row.addView(label, new LinearLayout.LayoutParams(0, -2, 1));
    ImageView chevron = icon(c, R.drawable.op_ic_expand_more, color(c, R.color.op_primary), 24);
    // v0.1.33: 셰브런은 자기 클릭·포커스를 갖지 않는다 — 행 높이 전체(48dp)를 채워 화살표와 그
    // 아래 여백도 같은 행 클릭으로 토글된다. 셰브런만 따로 도움말을 여는 경우는 없다.
    chevron.setClickable(false);
    chevron.setFocusable(false);
    chevron.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    chevron.setScaleType(ImageView.ScaleType.CENTER);
    row.addView(chevron, new LinearLayout.LayoutParams(dp(c, 24), LinearLayout.LayoutParams.MATCH_PARENT));
    LinearLayout content = new LinearLayout(c);
    content.setOrientation(LinearLayout.VERTICAL);
    // v0.1.3: getAll() 스냅샷 + SafePrefs — 저장 타입이 어긋나도 ClassCastException 없이 기본값.
    // v0.1.32 감사: 손상된 ui prefs에서 getAll() 자체가 RuntimeException을 던져도 화면 렌더가
    // 죽지 않도록 기본값으로 흡수한다(MainActivity.uiPrefs와 같은 기준).
    boolean open;
    try {
      open = SafePrefs.of(prefs.getAll()).getBoolean(pref, openByDefault);
    } catch (RuntimeException e) {
      open = openByDefault;
    }
    content.setVisibility(open ? View.VISIBLE : View.GONE);
    chevron.setRotation(open ? 180 : 0);
    row.setContentDescription(
        open ? Lang.f("a11y_expanded", title) : Lang.f("a11y_collapsed", title));
    row.setOnClickListener(
        v -> {
          boolean show = content.getVisibility() != View.VISIBLE;
          content.setVisibility(show ? View.VISIBLE : View.GONE);
          chevron.animate().rotation(show ? 180 : 0).setDuration(150).start();
          row.setContentDescription(
              show ? Lang.f("a11y_expanded", title) : Lang.f("a11y_collapsed", title));
          try {
            prefs.edit().putBoolean(pref, show).apply();
          } catch (RuntimeException ignored) {
            // v0.1.32 감사: 손상된 prefs에 펼침 상태를 쓰지 못해도 펼침/접기는 그대로 동작한다.
          }
        });
    LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, -2);
    rp.setMargins(0, dp(c, 8), 0, 0);
    parent.addView(row, rp);
    parent.addView(content, new LinearLayout.LayoutParams(-1, -2));
    return content;
  }

  /**
   * v0.1.12: horizontal action row capped at a maximum width (420dp) so its weighted buttons
   * stay compact pills on a tablet instead of stretching across the full card.
   */
  private static final class CappedRow extends LinearLayout {
    private final int max;

    CappedRow(Context c, int max) {
      super(c);
      this.max = max;
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
      int mode = MeasureSpec.getMode(widthSpec);
      int size = MeasureSpec.getSize(widthSpec);
      if (mode != MeasureSpec.UNSPECIFIED && size > max) {
        widthSpec = MeasureSpec.makeMeasureSpec(max, MeasureSpec.EXACTLY);
      }
      super.onMeasure(widthSpec, heightSpec);
    }
  }

  /**
   * v0.1.21 — 통일된 숫자 입력칸: [−] [숫자 칸(탭하면 숫자 키패드로 직접 편집)] [+] [선택(휠 피커)].
   *
   * <ul>
   *   <li><b>눌러서 선택</b>: [선택]을 누르면 {@link NumberPicker} 휠 피커 패널이 열리고, 스크롤해 고른
   *       값을 [적용]으로 넣는다. Android NumberPicker의 내부 EditText는 범위 밖 입력을 조용히 클램프하므로
   *       {@code FOCUS_BLOCK_DESCENDANTS}로 포커스를 막아 두고(그 내부 칸으로는 입력 자체가 불가),
   *       키보드 입력은 항상 바깥의 검증된 {@link EditText}에서만 받는다.</li>
   *   <li><b>한 칸씩 위/아래</b>: [−]/[+]가 1단위로 움직이고 범위 끝에서는 멈춘다.</li>
   *   <li><b>직접 입력</b>: 숫자 칸은 {@code TYPE_CLASS_NUMBER} 키보드로 직접 편집할 수 있고
   *       {@code FOCUS_BLOCK_DESCENDANTS}로 막지 않는다. 범위 밖 값은 즉시 인라인 오류
   *       {@code 잘못된 값입니다 (허용 범위: …)}를 띄우고, {@link #validate()}가 실패를 돌려주며
   *       호출부가 적용(저장)을 거절한다.</li>
   * </ul>
   */
  static NumberBox numberBox(
      Context c, String label, String unit, int min, int max, int value) {
    return new NumberBox(c, label, unit, min, max, value, null);
  }

  /**
   * v0.1.22: 입력 초안({@link NumericInput.Draft})을 함께 받는 숫자 칸. 화면을 다시 그리거나 Activity가
   * 재생성된 뒤에도 입력 중인 글자와 인라인 오류를 그대로 복원한다(초안이 null이면 저장된 값으로 시작).
   */
  static NumberBox numberBox(
      Context c, String label, String unit, int min, int max, int value, NumericInput.Draft draft) {
    return new NumberBox(c, label, unit, min, max, value, draft);
  }

  static final class NumberBox {
    final LinearLayout root;
    final LinearLayout row;
    final Button minus;
    final Button plus;
    final Button pickBtn;
    final EditText edit;
    final TextView error;
    final LinearLayout pickerPanel;
    final NumberPicker picker;
    final Button pickerApply;
    final Button pickerCancel;
    final int min;
    final int max;
    final String unit;
    final String label;
    int lastValid;
    boolean valid = true;
    /** v0.1.22: 입력이 바뀔 때마다 초안 보관을 알리는 콜백(초기 구성 중에는 부르지 않는다). */
    private Runnable onDraftChanged;
    private boolean building = true;
    /** v0.1.23 감사: 저장된 초안을 되돌려 넣는 중 — 복원은 사용자 편집이 아니므로 콜백을 부르지 않는다. */
    private boolean restoring = false;

    NumberBox(Context c, String label, String unit, int min, int max, int value, NumericInput.Draft draft) {
      this.label = label == null ? "" : label;
      this.unit = unit == null ? "" : unit;
      this.min = min;
      this.max = max;
      this.lastValid = Math.max(min, Math.min(max, value));
      root = new LinearLayout(c);
      root.setOrientation(LinearLayout.VERTICAL);
      row = new LinearLayout(c);
      row.setOrientation(LinearLayout.HORIZONTAL);
      row.setGravity(Gravity.CENTER_VERTICAL);

      minus = stepButton(c, "−", this.label + " 1 줄이기", () -> stepBy(-1));
      row.addView(minus, new LinearLayout.LayoutParams(dp(c, 48), dp(c, UiSpec.TOUCH_MIN)));

      edit = new EditText(c);
      edit.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
      edit.setImeOptions(EditorInfo.IME_ACTION_DONE);
      edit.setSingleLine(true);
      cappedText(edit, c, UiScale.BODY_SP, UiScale.BUTTON_MAX_FONT_SCALE);
      edit.setTypeface(medium());
      edit.setGravity(Gravity.CENTER);
      edit.setTextColor(color(c, R.color.op_text));
      edit.setHintTextColor(color(c, R.color.op_text_muted));
      edit.setBackground(rounded(c, color(c, R.color.op_choice_fill), UiSpec.INNER_RADIUS));
      edit.setPadding(dp(c, UiSpec.GROUP_GAP), dp(c, UiSpec.GROUP_GAP), dp(c, UiSpec.GROUP_GAP), dp(c, UiSpec.GROUP_GAP));
      edit.setMinHeight(dp(c, UiSpec.TOUCH_MIN));
      edit.setMinimumHeight(dp(c, UiSpec.TOUCH_MIN));
      edit.setSelectAllOnFocus(true);
      edit.setContentDescription(this.label);
      // v0.1.22: 보관된 입력 초안이 있으면 그 글자로, 없으면 저장된 값으로 시작한다.
      edit.setText(draft == null ? NumericInput.valueText(lastValid) : NumericInput.draftText(draft.raw));
      edit.setSelection(edit.getText().length());
      LinearLayout.LayoutParams ep = new LinearLayout.LayoutParams(0, -2, 1f);
      ep.setMargins(dp(c, UiSpec.GROUP_GAP), 0, dp(c, UiSpec.GROUP_GAP), 0);
      row.addView(edit, ep);

      plus = stepButton(c, "+", this.label + " 1 늘리기", () -> stepBy(1));
      row.addView(plus, new LinearLayout.LayoutParams(dp(c, 48), dp(c, UiSpec.TOUCH_MIN)));

      pickBtn = stepButton(c, "선택", this.label + " 선택 피커 열기", this::togglePicker);
      LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(-2, dp(c, UiSpec.TOUCH_MIN));
      pp.setMargins(dp(c, UiSpec.GROUP_GAP), 0, 0, 0);
      row.addView(pickBtn, pp);
      root.addView(row, new LinearLayout.LayoutParams(-1, -2));

      error = new TextView(c);
      error.setTextSize(CAPTION);
      error.setTextColor(color(c, R.color.op_danger));
      error.setVisibility(View.GONE);
      error.setPadding(0, dp(c, UiSpec.GROUP_GAP), 0, 0);
      error.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_ASSERTIVE);
      root.addView(error, new LinearLayout.LayoutParams(-1, -2));

      pickerPanel = new LinearLayout(c);
      pickerPanel.setOrientation(LinearLayout.VERTICAL);
      pickerPanel.setVisibility(View.GONE);
      picker = new NumberPicker(c);
      picker.setMinValue(min);
      picker.setMaxValue(max);
      picker.setValue(lastValid);
      picker.setWrapSelectorWheel(false);
      // NumberPicker 내부 EditText는 범위 밖 입력을 조용히 클램프한다 — 그 칸으로는 입력하지 않게 막고
      // (직접 입력은 위의 검증된 EditText가 담당), 휠 스크롤은 항상 유효한 값만 고른다.
      picker.setDescendantFocusability(android.view.ViewGroup.FOCUS_BLOCK_DESCENDANTS);
      picker.setContentDescription(this.label + " 선택 휠");
      pickerPanel.addView(picker, new LinearLayout.LayoutParams(-1, dp(c, 140)));
      LinearLayout pickRow = new LinearLayout(c);
      pickRow.setOrientation(LinearLayout.HORIZONTAL);
      pickerApply = stepButton(c, "적용", this.label + " 피커 값 적용", this::applyPicker);
      pickerCancel = stepButton(c, "닫기", this.label + " 피커 닫기", this::togglePicker);
      LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(0, dp(c, UiSpec.TOUCH_MIN), 1f);
      ap.setMargins(0, dp(c, UiSpec.GROUP_GAP), dp(c, UiSpec.GROUP_GAP), 0);
      pickRow.addView(pickerApply, ap);
      LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0, dp(c, UiSpec.TOUCH_MIN), 1f);
      cp.setMargins(0, dp(c, UiSpec.GROUP_GAP), 0, 0);
      pickRow.addView(pickerCancel, cp);
      pickerPanel.addView(pickRow, new LinearLayout.LayoutParams(-1, -2));
      root.addView(pickerPanel, new LinearLayout.LayoutParams(-1, -2));

      edit.addTextChangedListener(
          new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
              checkText();
              if (!building && !restoring && onDraftChanged != null) onDraftChanged.run();
            }
          });
      // 초기 글자(초안 포함)의 오류 상태를 바로 보여 준다.
      checkText();
      building = false;
    }

    /** v0.1.22: 입력 글자가 바뀔 때마다 불린다(초안 보관용). 초기 구성 중에는 불리지 않는다. */
    void setOnDraftChanged(Runnable callback) {
      this.onDraftChanged = callback;
    }

    /** v0.1.22: 지금 입력 중인 글자와 검증 결과를 초안으로 돌려준다. */
    NumericInput.Draft draft() {
      return NumericInput.Draft.of(edit.getText().toString(), min, max, unit);
    }

    /**
     * v0.1.22: 저장된 초안 글자를 칸에 다시 넣는다(오류 표시는 리스너가 갱신).
     * v0.1.23 감사: 복원 중에는 초안 변경 콜백을 부르지 않는다(복원이 저장할 초안을 다시 덮어쓰지 않게).
     */
    void applyDraft(NumericInput.Draft draft) {
      restoring = true;
      try {
        edit.setText(draft == null ? NumericInput.valueText(lastValid) : NumericInput.draftText(draft.raw));
        edit.setSelection(edit.getText().length());
        checkText();
      } finally {
        restoring = false;
      }
    }

    private Button stepButton(Context c, String text, String desc, Runnable action) {
      Button b = new Button(c);
      b.setText(text);
      b.setAllCaps(false);
      cappedText(b, c, UiScale.BUTTON_SP, UiScale.BUTTON_MAX_FONT_SCALE);
      b.setTypeface(medium());
      int fill = color(c, R.color.op_primary_container);
      int fg = color(c, R.color.op_on_primary_container);
      b.setTextColor(fg);
      b.setStateListAnimator(null);
      b.setBackgroundTintList(null);
      b.setBackground(
          new RippleDrawable(
              ColorStateList.valueOf((fg & 0x00ffffff) | 0x33000000),
              rounded(c, fill, UiSpec.BUTTON_RADIUS),
              null));
      b.setMinHeight(dp(c, UiSpec.TOUCH_MIN));
      b.setMinimumHeight(dp(c, UiSpec.TOUCH_MIN));
      b.setMinWidth(dp(c, 48));
      b.setMinimumWidth(dp(c, 48));
      b.setPadding(dp(c, UiSpec.GROUP_GAP), 0, dp(c, UiSpec.GROUP_GAP), 0);
      b.setContentDescription(desc);
      b.setOnClickListener(v -> action.run());
      return b;
    }

    LinearLayout view() {
      return root;
    }

    EditText edit() {
      return edit;
    }

    /** 마지막으로 유효했던 값. 적용 전에는 반드시 {@link #validate()}를 먼저 부른다. */
    int value() {
      return lastValid;
    }

    boolean isValid() {
      return valid;
    }

    private void checkText() {
      NumericInput.Result r = NumericInput.validate(edit.getText().toString(), min, max, unit);
      valid = r.ok();
      if (valid) {
        lastValid = r.value;
        error.setVisibility(View.GONE);
        if (picker != null) {
          try {
            picker.setValue(lastValid);
          } catch (RuntimeException ignored) {
          }
        }
      } else {
        error.setText(r.message);
        error.setVisibility(View.VISIBLE);
      }
    }

    /** 지금 입력값을 검증해 인라인 오류를 갱신하고 결과를 돌려준다(적용 버튼이 확인한다). */
    NumericInput.Result validate() {
      checkText();
      return NumericInput.validate(edit.getText().toString(), min, max, unit);
    }

    /** −/+ 1단위 스텝: 지금 값이 유효하지 않으면 마지막 유효값에서 움직인다. */
    private void stepBy(int delta) {
      NumericInput.Result r = NumericInput.validate(edit.getText().toString(), min, max, unit);
      int base = r.ok() ? r.value : lastValid;
      int next = NumericInput.step(base, delta, min, max);
      edit.setText(NumericInput.valueText(next));
      edit.setSelection(edit.getText().length());
    }

    private void togglePicker() {
      boolean open = pickerPanel.getVisibility() != View.VISIBLE;
      if (open) {
        NumericInput.Result r = NumericInput.validate(edit.getText().toString(), min, max, unit);
        int base = r.ok() ? r.value : lastValid;
        picker.setValue(Math.max(min, Math.min(max, base)));
      }
      pickerPanel.setVisibility(open ? View.VISIBLE : View.GONE);
    }

    private void applyPicker() {
      int picked = picker.getValue();
      if (picked < min || picked > max) return; // 휠이 항상 유효 범위만 고르지만 방어
      edit.setText(NumericInput.valueText(picked));
      edit.setSelection(edit.getText().length());
      pickerPanel.setVisibility(View.GONE);
    }
  }

  /** LinearLayout capped at a maximum width, centered by its parent. */
  private static final class Clamped extends LinearLayout {
    private final int max;

    Clamped(Context c, int max) {
      super(c);
      this.max = max;
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
      int size = MeasureSpec.getSize(widthSpec);
      if (size > max) widthSpec = MeasureSpec.makeMeasureSpec(max, MeasureSpec.EXACTLY);
      super.onMeasure(widthSpec, heightSpec);
    }
  }
}
