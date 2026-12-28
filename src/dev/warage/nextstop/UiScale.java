// SPDX-License-Identifier: GPL-3.0-only
// NextStop v0.1.12 — 타이포그래피·버튼 높이·팝업 높이 예산(순수 Java, Android 의존 없음).
package dev.warage.nextstop;

/**
 * v0.1.12: 앱 전체의 글자 크기(sp)와 버튼·다이얼로그 높이(dp)를 한 곳에 모은 규칙.
 *
 * <p>신고: "버튼이 너무 크거나 업데이트 팝업 내 글자가 너무 커서 글씨가 안 보인다."
 * v0.1.11까지는 팝업 제목 20sp · 본문 15sp · 버튼 15sp(높이 50dp)에 다이얼로그 패딩 28dp라
 * 짧은 가로 태블릿(960×540dp · 800×480dp)과 360×640dp 폰에서 고정 영역이 너무 두꺼웠고,
 * 시스템 글꼴 배율을 그대로 곱해(글꼴 '크게') 본문이 화면을 넘치거나 제목·버튼이 잘렸다.
 *
 * <ul>
 *   <li><b>타입 스케일</b>: 페이지 제목 22 · 카드 제목 18 · 섹션 제목 16 · 본문 14 · 캡션 12 ·
 *       라벨 11sp. <b>팝업은 제목 17 · 본문 14 · 버튼 14 · 오류 13sp</b>, 페이지 버튼 14sp,
 *       보조/인라인 필 버튼 13sp, 칩 13sp — 14sp를 넘는 버튼 글자는 없다.</li>
 *   <li><b>높이</b>: 기본 버튼 40dp(예전 50) · 보조 필 버튼 36dp(예전 44) · 칩 최소 36dp(예전 44) ·
 *       입력칸 44dp(예전 48). 버튼 사이 간격은 8dp.</li>
 *   <li><b>늘어난 버튼 방지</b>: 가로 액션 줄은 최대 {@link #ACTION_ROW_MAX_DP}(420dp) 폭으로
 *       묶어 태블릿에서 버튼 두 개가 카드 폭 전체(800dp+)로 늘어나지 않는다.</li>
 *   <li><b>글꼴 배율 상한</b>: 팝업 글자는 시스템 글꼴 배율을 {@link #DIALOG_MAX_FONT_SCALE}
 *       (1.25배)까지만, 버튼·입력칸 글자는 {@link #BUTTON_MAX_FONT_SCALE}(1.2배)까지만 따른다.
 *       기기 글꼴을 아무리 키워도 팝업 제목·본문·버튼이 서로를 밀어내거나 잘리지 않는다.</li>
 *   <li><b>업데이트 팝업 요약 한도</b>: {@link #popupSummaryLimit(int, int, float)}가 지금 화면의
 *       스크롤 영역에 보이는 줄×글자 수만큼만 요약을 넣는다(360×640dp 폰 ≈ 300자, 가로 태블릿
 *       ≈ 480자 상한). 예전처럼 700자를 넣어 스크롤을 끝없이 내리지 않아도 된다.</li>
 * </ul>
 *
 * <p>Android 의존이 없어 JVM 테스트가 폰(360×640dp)·가로 태블릿(960×540dp · 800×480dp) ×
 * 글꼴 배율(1.0 · 1.3 · 1.5 · 2.0) 매트릭스에서 예산을 그대로 검증한다.
 */
public final class UiScale {
  private UiScale() {}

  // ---------------------------------------------------------------- 타입 스케일 (sp)

  /** 페이지 제목(Views.DISPLAY). 예전 26sp. */
  public static final int PAGE_TITLE_SP = 22;
  /** 카드 제목(Views.TITLE). 예전 20sp. */
  public static final int CARD_TITLE_SP = 18;
  /** 카드 안 소제목(Views.HEADING). 예전 17sp. */
  public static final int SECTION_TITLE_SP = 16;
  /** 본문(Views.BODY). 예전 15sp. */
  public static final int BODY_SP = 14;
  /** 캡션(Views.CAPTION). 예전 13sp. */
  public static final int CAPTION_SP = 12;
  /** 라벨·배지·오버라인(Views.LABEL). 예전 12sp. */
  public static final int LABEL_SP = 11;

  /** 팝업 제목 — 16~17sp 예산 안(예전 20sp). */
  public static final int DIALOG_TITLE_SP = 17;
  /** 팝업 본문 — 13~14sp 예산 안(예전 15sp). */
  public static final int DIALOG_BODY_SP = 14;
  /** 팝업 캡션. */
  public static final int DIALOG_CAPTION_SP = 12;
  /** 팝업 버튼 — 13~14sp 예산 안(예전 15sp). */
  public static final int DIALOG_BUTTON_SP = 14;
  /** 팝업 오류 줄. */
  public static final int DIALOG_ERROR_SP = 13;

  /** 페이지 기본 버튼(Views.button/primaryButton/dangerButton). 예전 15sp. */
  public static final int BUTTON_SP = 14;
  /** 보조·인라인 필 버튼(smallButton). */
  public static final int SMALL_BUTTON_SP = 13;
  /** 선택 칩(choiceChip). */
  public static final int CHIP_SP = 13;
  /** 배지(tag·pill). */
  public static final int BADGE_SP = 11;
  /** 카운트다운 시계 숫자(예전 38sp → 32sp: 360dp 폰에서 남은 정거장 줄과 겹치지 않게). */
  public static final int CLOCK_SP = 32;
  /** v0.1.19 첫 화면 히어로 숫자(남은 정거장 · 남은 분) — 36~44sp 범위의 40sp Bold. */
  public static final int HERO_SP = (int) UiSpec.HERO_SP;
  /** 하단 독 탭 이름. */
  public static final int TAB_LABEL_SP = 11;
  /** 설정 6묶음 접이식 머리줄 제목·요약. */
  public static final int ACCORDION_TITLE_SP = 14;
  public static final int ACCORDION_SUBTITLE_SP = 11;
  /** 섹션 오버라인("LINE", "UPDATE" 등). */
  public static final int OVERLINE_SP = 11;
  /** 입력칸 글자. 예전 15sp. */
  public static final int INPUT_SP = 14;

  /** 버튼 글자 상한 — 어떤 버튼도 이 값을 넘지 않는다. */
  public static final int MAX_BUTTON_TEXT_SP = BUTTON_SP;
  /** 팝업 본문 글자 상한. */
  public static final int MAX_DIALOG_BODY_SP = DIALOG_BODY_SP;
  /** 팝업 제목 글자 상한. */
  public static final int MAX_DIALOG_TITLE_SP = DIALOG_TITLE_SP;

  // ---------------------------------------------------------------- 높이·간격 (dp)

  /**
   * v0.1.19 @leem0gi 여백 5대 공식: 여백은 8·16·24dp만, 버튼·칩·입력칸 터치 영역은 최소 48×48dp,
   * 인접 버튼 사이 8dp. (v0.1.12의 40/36/44dp 컴팩트 규칙을 48dp 터치 기준으로 올렸다 —
   * 글자 크기는 그대로 14/13sp 상한을 지켜 팝업이 넘치지 않는다.)
   */
  /** 기본 버튼 높이(터치 기준 48dp = UiSpec.BUTTON_HEIGHT). */
  public static final int BUTTON_HEIGHT_DP = UiSpec.BUTTON_HEIGHT;
  /** 보조·인라인 필 버튼 높이(터치 기준 48dp). */
  public static final int SMALL_BUTTON_HEIGHT_DP = UiSpec.TOUCH_MIN;
  /** 팝업 버튼 높이(터치 기준 48dp). */
  public static final int DIALOG_BUTTON_HEIGHT_DP = UiSpec.BUTTON_HEIGHT;
  /** 선택 칩 최소 높이(터치 기준 48dp). */
  public static final int CHIP_MIN_HEIGHT_DP = UiSpec.TOUCH_MIN;
  /** 입력칸 최소 높이(터치 기준 48dp). */
  public static final int FIELD_MIN_HEIGHT_DP = UiSpec.TOUCH_MIN;
  /** 버튼 최소 폭. */
  public static final int BUTTON_MIN_WIDTH_DP = UiSpec.TOUCH_MIN;
  /** 버튼 사이 간격(같은 묶음 8dp = UiSpec.BUTTON_GAP). */
  public static final int BUTTON_GAP_DP = UiSpec.BUTTON_GAP;
  /** 버튼 좌우 패딩. */
  public static final int BUTTON_SIDE_PAD_DP = UiSpec.TWO;
  /** 보조 필 버튼 좌우 패딩. */
  public static final int SMALL_BUTTON_SIDE_PAD_DP = UiSpec.TWO;
  /** 가로 화면에서 버튼 줄의 최대 폭 — 태블릿에서 버튼이 카드 폭 전체로 늘어나지 않게 한다. */
  public static final int ACTION_ROW_MAX_DP = 420;
  /** 팝업 상자 안쪽 여백(동심원 공식: 24 − 16 = 8dp 안쪽 모서리). */
  public static final int DIALOG_PAD_DP = UiSpec.DIALOG_PADDING;
  /** 팝업 본문 위아래 여백(4 + 4). */
  public static final int DIALOG_BODY_PAD_DP = UiSpec.GROUP_GAP;
  /** 팝업 제목 줄 아래 여유(8dp 묶음 간격). */
  public static final int DIALOG_TITLE_PAD_DP = UiSpec.GROUP_GAP;
  /** 팝업 버튼 줄 위 여백(Views.actions 윗 마진). */
  public static final int DIALOG_BUTTON_GAP_DP = UiSpec.BUTTON_GAP;
  /** 설정 접이식 머리줄 최소 높이(48dp 터치 + 8dp 여유 = 56dp). */
  public static final int ACCORDION_ROW_MIN_DP = 56;
  /** 설정 접이식 머리줄 셰브론 크기. */
  public static final int ACCORDION_CHEVRON_DP = 20;
  /** 머리줄 제목과 오른쪽 요약 사이 간격. */
  public static final int ACCORDION_GAP_DP = UiSpec.GROUP_GAP;
  /** 요약과 셰브론 사이 간격. */
  public static final int ACCORDION_CHEVRON_GAP_DP = UiSpec.GROUP_GAP;

  // ---------------------------------------------------------------- 글꼴 배율 상한

  /** 팝업 제목·본문·버튼·캡션이 따르는 시스템 글꼴 배율 상한. */
  public static final float DIALOG_MAX_FONT_SCALE = 1.25f;
  /** 버튼·칩·입력칸 글자가 따르는 시스템 글꼴 배율 상한. */
  public static final float BUTTON_MAX_FONT_SCALE = 1.20f;

  /** 한 줄 높이 근사 계수(TextView 기본 font padding 포함). */
  public static final float LINE_HEIGHT_FACTOR = 1.32f;
  /** 줄 간격 1.18을 준 팝업 본문 한 줄 높이 계수. */
  public static final float BODY_LINE_FACTOR = 1.56f;

  /** 업데이트 팝업 요약 글자 한도의 하한·상한. */
  public static final int POPUP_SUMMARY_MIN = 160;
  public static final int POPUP_SUMMARY_MAX = 480;

  /** v0.1.13: ViewGroup.LayoutParams.WRAP_CONTENT(-2) — 태블릿의 세로 카드·팝업 버튼은 내용 폭 알약. */
  public static final int WIDTH_WRAP_CONTENT = -2;
  /** v0.1.13: ViewGroup.LayoutParams.MATCH_PARENT(-1) — 폰의 세로 버튼은 누르기 좋은 전체 폭. */
  public static final int WIDTH_MATCH_PARENT = -1;
  /**
   * v0.1.13: 세로 카드·팝업에 놓는 기본 버튼({@code Views.styledButton})의 LayoutParams.width.
   * 넓은 화면(≥{@link NarrowLayout#WIDE_MIN_DP}dp, 태블릿)은 컴팩트 알약(WRAP_CONTENT)으로 묶어
   * 버튼 하나가 카드 폭(800dp+)을 가로지르지 않게 하고, 폰에서는 전체 폭을 유지한다.
   */
  public static int verticalButtonWidthSpec(boolean wide) {
    return wide ? WIDTH_WRAP_CONTENT : WIDTH_MATCH_PARENT;
  }

  /** 팝업 안쪽 본문 폭이 양수인지 보장하는 최소치. */
  private static final int MIN_INNER_DP = 1;

  // ---------------------------------------------------------------- 순수 계산

  /** 시스템 글꼴 배율을 maxScale까지만 따른다. 0 이하·NaN은 1.0으로 본다. */
  public static float cappedScale(float fontScale, float maxScale) {
    float s = (fontScale <= 0f || Float.isNaN(fontScale)) ? 1f : fontScale;
    float max = maxScale <= 0f ? 1f : maxScale;
    return Math.max(0.5f, Math.min(s, max));
  }

  /**
   * sp를 px로 바꾼다. 시스템 글꼴 배율은 {@code maxScale}까지만 곱한다 —
   * {@code TextView.setTextSize(TypedValue.COMPLEX_UNIT_PX, px)}에 넘겨 과대 글자를 막는다.
   */
  public static float cappedPx(int sp, float density, float fontScale, float maxScale) {
    float d = density <= 0f || Float.isNaN(density) ? 1f : density;
    return Math.max(0, sp) * d * cappedScale(fontScale, maxScale);
  }

  /** 한 줄 높이(dp) = ceil(sp × 배율 × 1.32). */
  public static int lineHeightDp(int sp, float scale) {
    return lineHeightDp(sp, scale, LINE_HEIGHT_FACTOR);
  }

  /** 한 줄 높이(dp) = ceil(sp × 배율 × factor). */
  public static int lineHeightDp(int sp, float scale, float factor) {
    double v = Math.max(1, sp) * cappedScale(scale, 10f) * (factor <= 0f ? LINE_HEIGHT_FACTOR : factor);
    return (int) Math.ceil(v);
  }

  /**
   * 글자 폭 근사(dp): 한글·한자·전각·기타 비ASCII = 1.0×sp, 대문자 0.66, 소문자 0.55, 숫자 0.62,
   * 공백 0.30, 구두점 0.34, 기호(%, ×, ↔, →, ★, ✎) 0.95, 그 밖의 ASCII 0.55.
   * 정확한 측정이 아니라 "한 줄에 들어가는가"를 판단하는 보수적 어림값이다.
   */
  public static int textWidthDp(String text, int sp, float scale) {
    if (text == null || text.isEmpty()) return 0;
    float factor = cappedScale(scale, 10f);
    double units = 0;
    for (int i = 0; i < text.length(); i++) {
      char c = text.charAt(i);
      if (c == ' ') units += 0.30;
      else if (c >= '0' && c <= '9') units += 0.62;
      else if (c >= 'A' && c <= 'Z') units += 0.66;
      else if (c >= 'a' && c <= 'z') units += 0.55;
      else if (c == '·' || c == '.' || c == ',' || c == ':' || c == ';' || c == '!' || c == '|' || c == '\'') units += 0.34;
      else if (c == '%' || c == '×' || c == '↔' || c == '→' || c == '★' || c == '☆' || c == '✎' || c == '…') units += 0.95;
      else if (c == '+' || c == '-' || c == '&' || c == '/' || c == '(' || c == ')') units += 0.55;
      else if (c < 0x80) units += 0.55;
      else units += 1.0;
      if (units > 10000) break;
    }
    return (int) Math.ceil(units * Math.max(0, sp) * factor);
  }

  /** 버튼 하나의 실제 높이(dp) = max(최소 높이, 글자 한 줄 + 위아래 패딩 16dp). */
  public static int buttonHeightDp(int minHeightDp, int textSp, float scale) {
    return Math.max(Math.max(0, minHeightDp), lineHeightDp(textSp, scale) + 16);
  }

  /**
   * 버튼 줄 전체 높이(dp). 가로면 한 줄(버튼 높이 + 위아래 4dp 여백), 세로면 count줄.
   * {@code Views.styledButton}의 상하 마진 4dp까지 포함한다.
   */
  public static int buttonRowDp(int count, boolean horizontal, int minHeightDp, int textSp, float scale) {
    int n = Math.max(0, count);
    if (n == 0) return 0;
    int one = buttonHeightDp(minHeightDp, textSp, scale) + 8;
    return horizontal ? one : n * one;
  }

  /**
   * 다이얼로그 상자의 고정 영역 높이(dp) = 위아래 패딩(20×2) + 제목 줄 + 본문 위아래 여백(8) +
   * 버튼 줄 위 여백(8) + 버튼 줄. 팝업 제목·버튼 글자는 {@link #DIALOG_MAX_FONT_SCALE}까지만 커진다.
   */
  public static int dialogChromeDp(int buttonCount, boolean horizontalButtons, float fontScale) {
    float scale = cappedScale(fontScale, DIALOG_MAX_FONT_SCALE);
    int pad = DIALOG_PAD_DP * 2;
    int title = lineHeightDp(DIALOG_TITLE_SP, scale) + DIALOG_TITLE_PAD_DP;
    int buttons = buttonRowDp(buttonCount, horizontalButtons, DIALOG_BUTTON_HEIGHT_DP, DIALOG_BUTTON_SP, scale);
    return pad + title + DIALOG_BODY_PAD_DP + DIALOG_BUTTON_GAP_DP + buttons;
  }

  /**
   * 팝업 창 안쪽 본문 폭(dp) = 창 폭 min(520, 화면−32) − 좌우 패딩 20×2.
   * 360dp 폰이면 288dp. 항상 1 이상.
   */
  public static int dialogInnerWidthDp(int screenWidthDp) {
    int window = DialogFit.windowWidthDp(screenWidthDp);
    return Math.max(MIN_INNER_DP, window - 2 * DIALOG_PAD_DP);
  }

  /**
   * 다이얼로그 스크롤 본문에 남는 높이(dp): 예산(쓸 수 있는 높이의 85%) − 고정 영역.
   * 남는 높이가 0 이하이면 {@link DialogFit#MIN_SCROLL_DP} 바닥값.
   */
  public static int scrollAreaDp(int screenWidthDp, int availableHeightDp, int buttonCount, float fontScale) {
    boolean wide = screenWidthDp >= NarrowLayout.WIDE_MIN_DP;
    int chrome = dialogChromeDp(buttonCount, wide, fontScale);
    int budget = (int) Math.floor(Math.max(0, availableHeightDp) * (DialogFit.MAX_HEIGHT_PERCENT / 100.0));
    int room = budget - chrome;
    return room > 0 ? room : DialogFit.MIN_SCROLL_DP;
  }

  /**
   * 업데이트 팝업 본문 요약의 최대 글자 수 — 지금 화면에서 스크롤 본문에 보이는 줄 수 × 한 줄 글자
   * 수(한글 전각 기준)로 정해 {@link #POPUP_SUMMARY_MIN}..{@link #POPUP_SUMMARY_MAX} 안으로 자른다.
   */
  public static int popupSummaryLimit(int screenWidthDp, int screenHeightDp, float fontScale) {
    int w = Math.max(1, screenWidthDp);
    int h = Math.max(1, screenHeightDp);
    float scale = cappedScale(fontScale, DIALOG_MAX_FONT_SCALE);
    int scroll = scrollAreaDp(w, h, 2, fontScale);
    int lineH = lineHeightDp(DIALOG_BODY_SP, scale, BODY_LINE_FACTOR);
    int lines = Math.max(4, scroll / Math.max(1, lineH));
    int glyph = (int) Math.ceil(DIALOG_BODY_SP * scale);
    int perLine = Math.max(6, dialogInnerWidthDp(w) / Math.max(1, glyph));
    long chars = (long) lines * (long) perLine;
    return (int) Math.max(POPUP_SUMMARY_MIN, Math.min(POPUP_SUMMARY_MAX, chars));
  }

  /**
   * 설정 6묶음 접이식 머리줄에서 제목에 쓸 수 있는 폭(dp) — 카드 안쪽 폭 − 오른쪽 요약 − 간격 −
   * 셰브론. 제목·요약 모두 {@link #BUTTON_MAX_FONT_SCALE}(1.2배)까지만 커지는 글자다.
   */
  public static int accordionTitleSlotDp(int screenWidthDp, String subtitle, float fontScale) {
    float scale = cappedScale(fontScale, BUTTON_MAX_FONT_SCALE);
    float content = NarrowLayout.cardContentWidthDp(screenWidthDp);
    int sub = textWidthDp(subtitle, ACCORDION_SUBTITLE_SP, scale);
    return (int) Math.floor(content - sub - ACCORDION_GAP_DP - ACCORDION_CHEVRON_DP - ACCORDION_CHEVRON_GAP_DP);
  }

  /**
   * 머리줄 제목이 차지할 줄 수(1 또는 2). 제목은 두 줄까지 줄바꿈하므로(말줄임 없음) 2를 넘으면
   * 잘릴 수 있다 — 호출자·테스트가 이 값이 2 이하인지 확인한다. 슬롯이 0 이하이면 3.
   */
  public static int accordionTitleLines(int screenWidthDp, String title, String subtitle, float fontScale) {
    int slot = accordionTitleSlotDp(screenWidthDp, subtitle, fontScale);
    if (slot <= 0) return 3;
    int width = textWidthDp(title, ACCORDION_TITLE_SP, cappedScale(fontScale, BUTTON_MAX_FONT_SCALE));
    if (width <= slot) return 1;
    if (width <= 2L * slot) return 2;
    return 3;
  }
}
