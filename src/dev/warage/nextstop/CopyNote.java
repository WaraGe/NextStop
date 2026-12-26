// SPDX-License-Identifier: GPL-3.0-only
// NextStop v0.1.4 — 단축어 URL 복사 상태 강조 문구(점검 카드·주소 줄) — 순수 Java(Android 의존 없음).
package dev.warage.nextstop;

/**
 * v0.1.4: iPhone 단축어 URL을 [URL 복사]로 복사한 뒤 그 결과를 카드에 남긴다.
 *
 * <p>예전에는 [URL 복사]를 누르면 짧은 토스트만 뜨고 카드에는 흔적이 없어, 어느 주소를·어떤 라벨과
 * 미리 알림으로 복사했는지, 라벨을 고친 뒤 다시 복사해야 하는지 알기 어려웠다. 여기서는
 * <ul>
 *   <li>주소 줄의 버튼 이름: {@code URL 복사} → {@code ✓ 복사됨}
 *   <li>주소 목록 아래 상태 줄: {@code ✓ URL 복사됨 · 192.168.0.5:8765 · 라벨 '노포역' · 미리 알림 1정거장 전}
 *       (라벨·미리 알림·토큰이 바뀌어 지금 URL과 달라지면 {@link #staleLine()} 안내)
 *   <li>단축어 점검 카드 콜아웃: 점검 요약 아래에 같은 복사 상태 한 줄을 덧붙여 3단계에 붙여넣을 주소가
 *       복사됐다는 것을 바로 보이게 한다.
 * </ul>
 * Android 의존이 없어 JVM 테스트가 문구와 경계를 그대로 검증한다.
 */
public final class CopyNote {
  private CopyNote() {}

  /** 복사된 주소 줄의 상태 문구가 시작하는 표시. */
  public static final String COPIED_PREFIX = "✓ URL 복사됨";

  /** 단축어 URL 복사 버튼 이름(아직 복사하지 않은 주소). */
  public static final String BUTTON_IDLE = "URL 복사";

  /** 단축어 URL 복사 버튼 이름(지금 복사해 둔 주소). */
  public static final String BUTTON_COPIED = "✓ 복사됨";

  /**
   * 복사 성공 상태 한 줄: {@code ✓ URL 복사됨 · 192.168.0.5:8765 · 라벨 '노포역' · 미리 알림 1정거장 전}.
   * 빈 호스트는 "이 기기", 빈 라벨은 "하차 지점", 빈 미리 알림은 "없음"으로 적는다.
   */
  public static String copiedLine(String host, int port, String label, String preLabel) {
    String h = oneLine(host);
    if (h.isEmpty()) h = "이 기기";
    String l = oneLine(label);
    if (l.isEmpty()) l = "하차 지점";
    String p = oneLine(preLabel);
    if (p.isEmpty()) p = "없음";
    return COPIED_PREFIX + " · " + h + ":" + port + " · 라벨 '" + l + "' · 미리 알림 " + p;
  }

  /**
   * v0.1.5: 복사 상태 줄은 한 줄이어야 한다. 라벨·호스트에 섞여 들어온 줄바꿈(\n·\r·\t)과
   * U+2028·U+2029(줄·문단 구분자), 그 밖의 제어 글자는 공백으로 바꾸고 앞뒤를 다듬는다.
   * v0.1.6: C1 제어 글자(U+0080–U+009F — U+0085 NEL, U+009B CSI 등)도 제어 글자다. 예전에는
   * 0x7F까지만 걸러(C0·DEL만) C1이 복사 상태 줄에 그대로 남았다.
   */
  static String oneLine(String s) {
    if (s == null) return "";
    StringBuilder sb = new StringBuilder(s.length());
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      if (c == '\n' || c == '\r' || c == '\t' || c == '\u2028' || c == '\u2029' || Character.isISOControl(c)) {
        sb.append(' ');
      } else {
        sb.append(c);
      }
    }
    return sb.toString().trim();
  }

  /** 복사한 뒤 라벨·미리 알림·토큰·포트가 바뀌어 지금 URL과 달라졌을 때의 안내. */
  public static String staleLine() {
    return "복사한 URL과 지금 설정(라벨·미리 알림·토큰)이 다릅니다 — [URL 복사]를 다시 눌러 주세요.";
  }

  /** URL 줄의 복사 버튼 이름. */
  public static String copyButtonLabel(boolean copied) {
    return copied ? BUTTON_COPIED : BUTTON_IDLE;
  }

  /** 복사해 둔 URL({@code copiedUrl})이 지금 이 줄의 URL({@code currentUrl})과 같은지. 빈 값은 false. */
  public static boolean isCurrent(String copiedUrl, String currentUrl) {
    return copiedUrl != null && !copiedUrl.isEmpty() && copiedUrl.equals(currentUrl);
  }

  /**
   * 주소 목록 아래 상태 줄. 복사한 적이 없으면 빈 문자열, 지금 주소 중 하나와 같으면 복사 상태 줄,
   * 아니면 다시 복사하라는 안내.
   */
  public static String listStatus(String copiedLine, boolean anyCurrent) {
    if (copiedLine == null || copiedLine.isEmpty()) return "";
    return anyCurrent ? copiedLine : staleLine();
  }

  /**
   * 단축어 점검 카드 콜아웃 본문. 점검 요약 아래에 복사 상태 한 줄을 덧붙이고, 3단계에 붙여넣으라는
   * 안내를 이어 준다. 복사 상태가 없으면 점검 요약을 그대로 돌려준다.
   */
  public static String guideSummary(String checkSummary, String copiedLine) {
    String s = checkSummary == null ? "" : checkSummary;
    if (copiedLine == null || copiedLine.isEmpty()) return s;
    String line = copiedLine + " — 3단계의 'URL의 내용 가져오기'에 붙여넣으세요.";
    return s.isEmpty() ? line : s + "\n" + line;
  }

  /** 클립보드 복사가 실패했을 때의 안내. */
  public static String failedToast() {
    return "URL을 복사하지 못했습니다 — 주소를 길게 눌러 직접 복사하세요";
  }
}
