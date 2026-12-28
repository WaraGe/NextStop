// SPDX-License-Identifier: GPL-3.0-only
// NextStop v0.1.16 — 도착 예정 시각 공유용 한 줄 복사 문구(노선명·예정 도착·미리 알림 시각 포함) · 순수 Java(Android 의존 없음).
package dev.warage.nextstop;

import java.util.ArrayList;
import java.util.List;
import java.util.TimeZone;

/**
 * v0.1.15~16: 탑승 중 카드의 [도착 시각 복사]가 클립보드에 넣는 한 줄 공유 문구.
 *
 * <p>카카오지하철·지하철종결자의 "도착시간 공유"처럼 약속 장소에서 기다리는 사람에게 도착 예정
 * 시각을 메신저로 보낼 수 있게, 앱 SDK 없이 클립보드 복사로만 제공한다(새 권한·새 다이얼로그 없음).
 *
 * <ul>
 *   <li>기본(진행 중): {@code NextStop · 서면 → 노포 · 도착 예정 19:42 · 약 19분 남음}
 *   <li>상세(진행 중): {@code NextStop · 1호선 · 서면 → 노포 · 도착 예정 19:42 · 미리 알림 19:39 (시간 기준 약 3정거장 전) · 약 19분 남음}
 *   <li>일시정지 중: {@code NextStop · 서면 → 노포 · 일시정지 중} (시각이 흐르지 않으므로 예정 시각은 적지 않는다)
 * </ul>
 *
 * <p>v0.1.16부터 노선명·미리 알림 시각을 <b>선택적으로</b> 담는다 — 빈 값은 구분자째 빠지고, 조각 안의
 * 줄바꿈·탭·제어 문자는 공백으로 접어 언제나 한 줄이며 앞뒤/연속 구분자(" ·  · ")를 만들지 않는다.
 * 구간 이름은 하차 기록과 같은 규칙({@link RideBook#sanitizeHistoryText})으로 한 줄·60자 상한으로 다듬는다.
 * Android 의존이 없어 JVM 테스트가 문구·경계를 그대로 검증한다.
 */
public final class ArrivalShare {
  private ArrivalShare() {}

  /** 공유 문구 앞에 붙는 앱 이름. */
  public static final String APP = "NextStop";
  /** 조각 구분자. */
  public static final String SEP = " · ";
  /** 노선명 최대 코드 포인트(RideBook.MAX_HISTORY_LINE과 같은 값). */
  public static final int MAX_LINE_CHARS = RideBook.MAX_HISTORY_LINE;
  /** 남은 시간 표시 상한(분, NextStopService.startTrip 600분 상한과 같은 값). */
  /** v0.1.19 감사: 상한을 예상 600분 + 정체 보정 60분 = 660분으로 맞춘다(DelayNotice·StopEstimate와 동일). */
  public static final int MAX_REMAINING_MINUTES = RideAverage.ADJUSTED_MAX_MINUTES;

  /** 진행 중 도착 예정 시각 공유 한 줄(기본 — 노선명·미리 알림 없음). */
  public static String message(String tripLabel, long nowMs, long remainingMs, TimeZone tz) {
    return join(
        APP,
        null,
        label(tripLabel),
        ClockText.arrivalLabel(nowMs, remainingMs, tz),
        null,
        remainingText(remainingMs));
  }

  /**
   * v0.1.16: 노선명·미리 알림 시각을 선택적으로 담은 상세 한 줄.
   *
   * @param lineName       노선명(예: {@code 1호선}). 비었거나 구간 이름이 이미 그 노선명으로 시작하면 생략
   * @param preAlertText   미리 알림 문구({@link #preAlertText} 결과). 비면 생략
   */
  public static String detailMessage(
      String tripLabel, String lineName, long nowMs, long remainingMs, String preAlertText, TimeZone tz) {
    return join(
        APP,
        lineName(lineName, tripLabel),
        label(tripLabel),
        ClockText.arrivalLabel(nowMs, remainingMs, tz),
        preAlertText,
        remainingText(remainingMs));
  }

  /** 일시정지 중 공유 한 줄(남은 시간이 흐르지 않으므로 예정 시각 없이). */
  public static String pausedMessage(String tripLabel) {
    return join(APP, null, label(tripLabel), "일시정지 중", null, null);
  }

  /** v0.1.16: 일시정지 중 상세 한 줄 — 노선명·미리 알림 설정을 선택적으로 덧붙인다. */
  public static String pausedDetailMessage(String tripLabel, String lineName, String preAlertText) {
    return join(APP, lineName(lineName, tripLabel), label(tripLabel), "일시정지 중", preAlertText, null);
  }

  /**
   * v0.1.16: 일시정지 중에는 시각이 흐르지 않으므로 시각 없이 미리 알림 설정만 — {@code 미리 알림 시간 기준 약 3정거장 전}.
   * v0.1.17: 정거장 모드의 미리 알림 시각은 시간 비례 추정이므로 '시간 기준 약'을 붙인다.
   */
  public static String preAlertSetting(int mode, int preValue) {
    // 2-인자(기존 호출)는 총 정거장 수를 받지 않으므로 정거장 모드를 '수 미상'으로 오해하지 않게 알려진 것으로 본다.
    return preAlertSetting(mode, preValue, mode == RideCountdown.MODE_MINUTES ? 0 : 1);
  }

  /** v0.1.17: 총 정거장 수를 아는 일시정지 상세용 — 총 정거장 수가 0이면 '정거장 수 미상'으로 적는다. */
  public static String preAlertSetting(int mode, int preValue, int totalStops) {
    if (preValue <= 0) return "";
    return "미리 알림 " + StopEstimate.preAlertLabel(mode, preValue, totalStops);
  }

  /**
   * v0.1.16: 미리 알림 시각 문구 — {@code 미리 알림 19:39 (3정거장 전)}.
   * 미리 알림이 꺼져 있으면 ""(preValue ≤ 0), 이미 울렸으면 {@code 미리 알림 보냄},
   * 지금 미리 알림 구간이면 {@code 미리 알림 곧}.
   */
  public static String preAlertText(
      long nowMs, long remainingMs, long totalMs, int mode, int preValue, int totalStops,
      boolean preFired, TimeZone tz) {
    if (preValue <= 0) return "";
    String setting = StopEstimate.preAlertLabel(mode, preValue, totalStops);
    if (preFired) return "미리 알림 보냄 (" + setting + ")";
    if (remainingMs <= 0L) return "";
    long inMs = preAlertInMs(remainingMs, totalMs, mode, preValue, totalStops);
    if (inMs < 0L) return "";
    if (inMs == 0L) return "미리 알림 곧 (" + setting + ")";
    // v0.1.18: nowMs + inMs 넘침 포화(자정 넘김은 ClockText가 처리).
    return "미리 알림 " + ClockText.hhmm(ClockText.addClamped(nowMs, inMs), tz) + " (" + setting + ")";
  }

  /**
   * v0.1.16: 미리 알림이 울릴 때까지 남은 시간(ms). 미리 알림이 없으면 -1, 이미 그 구간이면 0.
   *
   * <p>{@link RideCountdown}의 판정과 같은 식을 쓴다 — 분 모드는 남은 시간 ≤ preValue분,
   * 정거장 모드는 남은 정거장(올림) ≤ preValue → 남은 시간 ≤ 전체예상 × preValue ÷ 전체정거장.
   */
  public static long preAlertInMs(long remainingMs, long totalMs, int mode, int preValue, int totalStops) {
    if (preValue <= 0 || remainingMs <= 0L) return -1L;
    long leadMs;
    if (mode != RideCountdown.MODE_MINUTES && totalStops > 0 && totalMs > 0L) {
      // remainingStops(now) = ceil(rem / totalMs * totalStops) ≤ preValue  ⇔  rem ≤ totalMs * preValue / totalStops
      double threshold = (double) totalMs * (double) preValue / (double) totalStops;
      leadMs = (long) Math.floor(threshold);
      if (leadMs < 1L) leadMs = 1L;
    } else {
      leadMs = (long) preValue * 60000L;
    }
    long diff = remainingMs - leadMs;
    if (diff <= 0L) return 0L;
    return diff;
  }

  /** 남은 시간 문구: {@code 곧 도착} / {@code 약 19분 남음}(최소 1분, 최대 660분). */
  public static String remainingText(long remainingMs) {
    if (remainingMs <= 0L) return "곧 도착";
    long minutes = Math.round(remainingMs / 60000.0);
    if (minutes < 1L) minutes = 1L;
    // v0.1.16: 상한 없음 — Long.MAX_VALUE면 "약 153722867280912930분 남음"처럼 터무니없는 수가 나왔다.
    if (minutes > MAX_REMAINING_MINUTES) minutes = MAX_REMAINING_MINUTES;
    return "약 " + minutes + "분 남음";
  }

  /** 구간 이름을 한 줄로 다듬는다(빈 값은 "하차 지점", 60 코드 포인트 상한). */
  public static String label(String tripLabel) {
    String s = clean(tripLabel, RideBook.MAX_HISTORY_LABEL);
    return s.isEmpty() ? "하차 지점" : s;
  }

  /**
   * 노선명 조각 — 한 줄·24 코드 포인트로 다듬고, 비었거나 구간 이름이 이미 그 노선명으로 시작하면
   * (예: 구간 이름 {@code 1호선 · 서면 → 노포}) {@code null}이라 중복해서 적지 않는다.
   */
  private static String lineName(String lineName, String tripLabel) {
    String s = clean(lineName, MAX_LINE_CHARS);
    if (s.isEmpty()) return null;
    String lbl = label(tripLabel);
    if (lbl.equals(s) || lbl.startsWith(s + " ·")) return null;
    return s;
  }

  /** 조각 하나 정리: 하차 기록 규칙으로 한 줄·코드 포인트 상한, 조각 안의 연속 공백은 하나로. */
  private static String clean(String raw, int maxCodePoints) {
    String s = RideBook.sanitizeHistoryText(raw, maxCodePoints);
    if (s.isEmpty()) return "";
    StringBuilder sb = new StringBuilder(s.length());
    boolean space = false;
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      if (Character.isWhitespace(c)) {
        if (!space && sb.length() > 0) sb.append(' ');
        space = true;
      } else {
        sb.append(c);
        space = false;
      }
    }
    return sb.toString().trim();
  }

  /** 비지 않은 조각을 " · "로 잇는다 — 빈 조각·연속 중복 조각은 건너뛰어 구분자가 겹치지 않는다. */
  private static String join(String... parts) {
    List<String> list = new ArrayList<>(parts.length);
    for (String p : parts) {
      if (p == null) continue;
      String t = p.trim();
      if (t.isEmpty()) continue;
      if (!list.isEmpty() && list.get(list.size() - 1).equals(t)) continue;
      list.add(t);
    }
    StringBuilder sb = new StringBuilder();
    for (int i = 0; i < list.size(); i++) {
      if (i > 0) sb.append(SEP);
      sb.append(list.get(i));
    }
    return sb.toString();
  }

  /** 복사 성공 토스트. */
  public static String copiedToast() {
    return "도착 시각을 복사했습니다 — 메신저에 붙여넣어 공유하세요";
  }

  /** 복사 실패 토스트. */
  public static String failedToast() {
    return "도착 시각을 복사하지 못했습니다";
  }
}
