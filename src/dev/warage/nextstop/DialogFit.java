// SPDX-License-Identifier: GPL-3.0-only
// NextStop v0.1.10 — 다이얼로그 높이 예산·고정 영역·스크롤 최대 높이(가로 태블릿 글자 사라짐 수정)·창 폭·IME 인셋 규칙 · 순수 Java(Android 의존 없음).
package dev.warage.nextstop;

/**
 * v0.1.9: 다이얼로그와 키보드(IME)가 화면 안에 들어오는지 정하는 순수 Java 규칙.
 *
 * <p>실기기(PayCal 같은) 감사에서 드러난 두 가지 종류의 결함을 NextStop에도 없애기 위해,
 * Android 뷰 코드({@code MainActivity.DialogBox}·인셋 리스너)에서 쓰는 계산을 여기로 분리했다.
 *
 * <ul>
 *   <li><b>다이얼로그 높이</b>: {@code WRAP_CONTENT} 창에 키 큰 내용(노선 추가 폼 8칸, 백업 JSON
 *       붙여넣기, 업데이트 릴리스 노트)을 넣으면 상자 높이에 상한이 없어 하단 [취소]/[저장]/[확인]
 *       버튼이 화면 밖으로 밀린다. 이제 상자는 <b>쓸 수 있는 높이의 85%</b>({@link #MAX_HEIGHT_PERCENT})를
 *       상한으로 두고, 그 안에서 스크롤 본문(weight 1)만 늘어나고 버튼은 하단에 고정된다.
 *   <li><b>키보드(IME)</b>: Android 11(API 30)+에서 {@code setDecorFitsSystemWindows(false)}(edge-to-edge)
 *       를 쓰면 시스템이 키보드만큼 창을 줄여 주지 않는다. 앱이 {@code WindowInsets.Type.ime()} 인셋을
 *       직접 받아 화면 아래를 비워야 검색·입력칸이 키보드에 가리지 않는다({@link #frameBottomPadding},
 *       {@link #imeVisible}).
 * </ul>
 *
 * Android 의존이 없어 JVM 테스트가 경계를 그대로 검증한다.
 */
public final class DialogFit {
  private DialogFit() {}

  /** 다이얼로그 상자의 최대 높이 비율(%) — 쓸 수 있는 높이의 85%. */
  public static final int MAX_HEIGHT_PERCENT = 85;

  /** 다이얼로그 창의 최대 폭(dp). 태블릿·가로 화면에서 줄 길이가 너무 길어지지 않게 한다. */
  public static final int MAX_WIDTH_DP = 520;

  /** 다이얼로그 창이 화면 양옆에 남기는 여백(dp). 360dp 화면이면 창 폭 328dp. */
  public static final int SIDE_MARGIN_DP = 32;

  /**
   * 화면(프레임) 아래에 줄 인셋(px) — 시스템 내비게이션 바 인셋과 키보드(IME) 인셋 중 <b>큰 값</b>.
   * 음수는 0으로 본다. 키보드가 내려가면 내비게이션 바 인셋만 남는다.
   */
  public static int frameBottomPadding(int systemBarBottomPx, int imeBottomPx) {
    return Math.max(Math.max(0, systemBarBottomPx), Math.max(0, imeBottomPx));
  }

  /**
   * 키보드가 시스템 내비게이션 바보다 더 위로 올라와 화면 아래를 가리고 있는지.
   * 이때는 화면 맨 아래에 떠 있는 하단 독을 숨겨 입력칸을 가리지 않게 한다.
   */
  public static boolean imeVisible(int imeBottomPx, int systemBarBottomPx) {
    return imeBottomPx > Math.max(0, systemBarBottomPx);
  }

  /**
   * 다이얼로그가 쓸 수 있는 높이(px) = 화면 높이 − 위 인셋(상태 표시줄·컷아웃) − 아래 인셋(내비게이션 바).
   * 인셋이 화면보다 커도 0 아래로 내려가지 않는다.
   */
  public static int availableHeightPx(int screenHeightPx, int topInsetPx, int bottomInsetPx) {
    int s = Math.max(0, screenHeightPx);
    int top = Math.max(0, topInsetPx);
    int bottom = Math.max(0, bottomInsetPx);
    long free = (long) s - top - bottom;
    return (int) Math.max(0L, free);
  }

  /** 다이얼로그 상자 높이 상한(px) = 쓸 수 있는 높이의 85% (반올림). 쓸 수 있는 높이가 0 이하면 0. */
  public static int maxBoxHeightPx(int availableHeightPx) {
    if (availableHeightPx <= 0) return 0;
    return (int) Math.round(availableHeightPx * (MAX_HEIGHT_PERCENT / 100.0));
  }

  /**
   * {@code DialogBox.onMeasure}가 쓸 높이 상한(px): 쓸 수 있는 높이의 85%와 창이 준 높이 중 작은 쪽.
   * {@code windowHeightPx}가 0(MeasureSpec.UNSPECIFIED, WRAP_CONTENT 창)이면 85% 상한만 쓴다. 키보드가
   * 올라와 창이 줄어들면 창 높이가 상한보다 작아져 스크롤 본문만 더 줄어든다(버튼은 남는다).
   */
  public static int measureCapPx(int availableHeightPx, int windowHeightPx) {
    int cap = maxBoxHeightPx(availableHeightPx);
    if (windowHeightPx > 0) cap = Math.min(cap, windowHeightPx);
    return Math.max(0, cap);
  }

  /**
   * 다이얼로그 창 폭(dp) = min(520, 화면 폭 − 32). 회전·멀티윈도우로 화면 폭이 바뀔 때마다 다시
   * 계산해, 가로(넓은 화면)에서 연 520dp 창이 세로(360dp)에서 화면을 넘지 않게 한다. 항상 1 이상.
   */
  public static int windowWidthDp(int screenWidthDp) {
    int w = Math.max(0, screenWidthDp);
    return Math.max(1, Math.min(MAX_WIDTH_DP, w - SIDE_MARGIN_DP));
  }

  // ---------------------------------------------------------------- v0.1.10 고정 영역 + 스크롤 높이 예산

  /**
   * v0.1.10: 스크롤 본문에 항상 남기는 최소 높이(dp). 창이 고정 영역(제목·버튼)보다도 낮아 남는
   * 높이가 0 이하일 때 돌려주는 바닥 값으로, 스크롤 영역이 0px로 접혀 팝업 글자가 사라지지 않게 한다.
   */
  public static final int MIN_SCROLL_DP = 72;

  /**
   * v0.1.10: 다이얼로그 상자에서 스크롤 본문을 뺀 <b>고정 영역</b>의 높이(px) = 위·아래 패딩 + 제목·
   * 오류 줄·하단 버튼 줄(각 마진 포함)의 합. {@code paddingTopBottomPx}·{@code fixedChildrenPx}의
   * 음수는 0으로 보고, 큰 값은 int 범위로 포화한다.
   */
  public static int chromeHeightPx(int paddingTopBottomPx, int fixedChildrenPx) {
    long p = Math.max(0, paddingTopBottomPx);
    long c = Math.max(0, fixedChildrenPx);
    return (int) Math.min(Integer.MAX_VALUE, p + c);
  }

  /**
   * v0.1.10: 스크롤 본문에 허용하는 최대 높이(px).
   *
   * <ul>
   *   <li>예산 − 고정 영역이 0보다 크면 그 남는 높이 전체 — 제목·버튼은 예산 안에서 자기 높이를
   *       온전히 받고, 스크롤 본문만 남는 만큼 차지한다. 내용이 짧으면 스크롤이 자연 높이로 멈춘다.
   *   <li>남는 높이가 0 이하(창이 고정 영역보다도 낮음)이면 {@code minScrollPx}(기본 72dp)를
   *       돌려줘 스크롤 영역이 0px로 접히지 않는다.
   * </ul>
   *
   * <p>v0.1.9는 {@code ScrollView}에 {@code height=0, weight=1}을 주고 {@code onMeasure} 안에서
   * {@code lp.weight}/{@code lp.height}를 바꿨다 되돌렸다. 가로 태블릿처럼 남는 높이가 작은 창에서는
   * 그 변형이 스크롤 영역을 0px로 접어 업데이트 팝업 본문 글자가 통째로 사라졌다. 이제 상자는 스크롤
   * 본문의 높이를 이 함수로 <b>직접 정해</b> {@code CappedScrollView}에 넘긴다(weight 0, LayoutParams
   * 불변). 반환값은 minScrollPx > 0인 한 항상 양수다.
   */
  public static int scrollMaxHeightPx(int budgetPx, int chromeHeightPx, int minScrollPx) {
    long room = (long) Math.max(0, budgetPx) - Math.max(0, chromeHeightPx);
    long out = room > 0 ? room : Math.max(0, minScrollPx);
    return (int) Math.min(Integer.MAX_VALUE, out);
  }

  // ---------------------------------------------------------------- v0.1.39 요약 다이얼로그 스크롤 상한

  /**
   * v0.1.39(PadCTS v1.3.21 · PayCal v0.6.6 다이얼로그 높이 예산 패리티): 다이얼로그 상자에 허용하는
   * 높이 상한(px) = 예산(85%)과 (고정 영역 + 스크롤 최대 높이) 중 <b>큰 쪽</b>.
   *
   * <p>{@code DialogBox.onMeasure}는 이 값을 {@code AT_MOST}로 넘긴다. 버튼이 5개 이상 세로로 쌓이는
   * [기록 요약] 다이얼로그처럼 고정 영역(제목·버튼 열) + 최소 스크롤 높이(72dp 바닥)가 85% 예산을
   * 넘으면, 예산에서 상자를 자르면 하단 버튼이 화면 밖으로 밀린다. 그때만 상자를 고정 영역 + 최소
   * 스크롤까지 늘려 버튼을 지키고 본문만 스크롤한다. 내용이 짧으면 {@code AT_MOST} 측정이라 상자는
   * 자연 높이까지만 커진다. 음수는 0으로 보고 int 범위로 포화한다.
   */
  public static int boxCapPx(int measureCapPx, int chromePx, int scrollMaxPx) {
    long need = (long) Math.max(0, chromePx) + Math.max(0, scrollMaxPx);
    long cap = Math.max(0, measureCapPx);
    return (int) Math.min(Integer.MAX_VALUE, Math.max(cap, need));
  }
}
