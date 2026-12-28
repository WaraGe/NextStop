// SPDX-License-Identifier: GPL-3.0-only
// NextStop v0.1.3 — 하차 카운트다운 시간 보정(±1/±2분) 안내 한 줄 · 진행률 — 순수 Java(Android 의존 없음).
package dev.warage.nextstop;

/**
 * v0.1.3: 탑승 중 카운트다운 카드에 보여 줄 시간 보정 안내 한 줄과 진행률 계산.
 *
 * <p>±1분 · ±2분 버튼을 누르면 짧은 토스트만 뜨고 카드에는 아무 흔적이 남지 않아, 보정이 실제로
 * 적용됐는지·몇 분이 더해졌는지 알기 어려웠다. 또한 진행률이 원래 예상 시간({@code totalMs})만
 * 기준이라 시간을 연장하면 진행 막대가 뒤로 되돌아갔다. 여기서는 보정 합과 원래 예상 시간을 함께
 * 받아 \"시간 보정 +2분(늦춤) · 원래 예상 12분 → 지금 14분\" 문구를 만들고, 진행률을 보정 반영 전체
 * 시간 기준으로 계산한다. Android 의존이 없어 JVM 테스트가 문구와 경계를 그대로 검증한다.
 */
public final class CountdownNote {
  private CountdownNote() {}

  /** ms를 "N분" / "N분 M초" / "M초"로. 초 단위로 반올림하고 0이면 "0분". */
  public static String duration(long ms) {
    // v0.1.17: Math.abs(Long.MIN_VALUE)는 음수로 넘쳐 "−153722867280912930분"을 만들 수 있었다.
    // double 크기로 먼저 바꿔 어떤 long 입력에도 양수 크기를 유지한다.
    long sec = Math.round(Math.abs((double) ms) / 1000.0);
    long m = sec / 60L;
    long s = sec % 60L;
    if (s == 0L) return m + "분";
    if (m == 0L) return s + "초";
    return m + "분 " + s + "초";
  }

  /**
   * 탑승 중 카드의 시간 보정 한 줄.
   *
   * <ul>
   *   <li>보정 없음: {@code 시간 보정 없음 · 예상 12분}
   *   <li>연장(+): {@code 시간 보정 +2분(늦춤) · 원래 예상 12분 → 지금 14분}
   *   <li>단축(−): {@code 시간 보정 −1분(앞당김) · 원래 예상 12분 → 지금 11분}
   * </ul>
   *
   * 지금 예상은 0분 아래로 내려가지 않는다.
   */
  public static String adjustLine(long adjustMs, long totalMs) {
    long base = Math.max(0L, totalMs);
    if (adjustMs == 0L) return "시간 보정 없음 · 예상 " + duration(base);
    String sign = adjustMs > 0L ? "+" : "−";
    String word = adjustMs > 0L ? "늦춤" : "앞당김";
    long after = Math.max(0L, ClockText.addClamped(base, adjustMs)); // v0.1.18: 넘침 포화
    return "시간 보정 " + sign + duration(adjustMs) + "(" + word + ") · 원래 예상 " + duration(base)
        + " → 지금 " + duration(after);
  }

  /**
   * 0~1000(‰) 진행률. 보정이 없으면 예전과 같은 정의(경과 ÷ 원래 예상)이고, 연장하면 줄고 단축하면
   * 늘어난다. 보정 반영 전체 시간이 0 이하(이미 지난 구간을 0까지 단축)면 남은 시간이 0일 때 1000.
   */
  public static int progressPermille(long totalMs, long adjustMs, long remainingMs) {
    long adjusted = ClockText.addClamped(totalMs, adjustMs); // v0.1.18: 넘침 포화
    if (adjusted <= 0L) return remainingMs <= 0L ? 1000 : 0;
    long elapsed = ClockText.subClamped(adjusted, remainingMs);
    if (elapsed <= 0L) return 0;
    if (elapsed >= adjusted) return 1000;
    return (int) Math.round(elapsed * 1000.0 / adjusted);
  }
}
