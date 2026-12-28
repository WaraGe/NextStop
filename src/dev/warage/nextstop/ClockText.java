// SPDX-License-Identifier: GPL-3.0-only
// NextStop — 도착 예정 시각(HH:MM) 계산·표시 규칙 (순수 Java, Android 의존 없음).
package dev.warage.nextstop;

import java.util.Calendar;
import java.util.Locale;
import java.util.TimeZone;

/**
 * v0.0.2: 하차 카운트다운 옆에 붙는 실제 도착 예정 시각.
 *
 * <p>다른 하차 알림 앱(카카오지하철·카카오버스의 "도착 예정 시간", 지하섬의 남은 정거장·도착 예정
 * 시간 상시 표시)처럼 남은 시간을 {@code mm:ss}로만 보여 주지 않고, 지금 시각 + 남은 시간을
 * 기기 시간대의 24시간제 {@code HH:MM}으로 바꿔 "도착 예정 HH:MM"으로 보여 준다.
 *
 * <p>순수 Java라서 데스크톱 JVM 테스트가 고정 시간대(Asia/Seoul)로 자정 넘김·0 이하 남은 시간까지
 * 검증한다.
 */
public final class ClockText {
  private ClockText() {}

  /** 24시간제 {@code HH:MM} (기기 시간대가 null이면 기본 시간대). */
  public static String hhmm(long epochMs, TimeZone tz) {
    Calendar c = Calendar.getInstance(tz == null ? TimeZone.getDefault() : tz, Locale.US);
    c.setTimeInMillis(epochMs);
    return String.format(
        Locale.US, "%02d:%02d", c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE));
  }

  /**
   * v0.1.18 감사: 넘침 없는 덧셈 — 결과가 long 범위를 벗어나면 a의 부호 쪽 한계(Long.MAX_VALUE 또는
   * Long.MIN_VALUE)로 포화한다. `Long.MAX_VALUE + 1`이 음수로 감싸 과거 시각이 되던 경계를 막는다.
   */
  public static long addClamped(long a, long b) {
    long r = a + b;
    if (((a ^ r) & (b ^ r)) < 0L) return a < 0L ? Long.MIN_VALUE : Long.MAX_VALUE;
    return r;
  }

  /** v0.1.18 감사: 넘침 없는 뺄셈(포화). */
  public static long subClamped(long a, long b) {
    long r = a - b;
    if (((a ^ b) & (a ^ r)) < 0L) return a < 0L ? Long.MIN_VALUE : Long.MAX_VALUE;
    return r;
  }

  /** 지금(nowEpochMs)으로부터 남은 시간(remainingMs) 뒤의 도착 예정 시각. 음수는 0으로 보고 넘치면 포화한다. */
  public static long arrivalEpochMs(long nowEpochMs, long remainingMs) {
    return addClamped(nowEpochMs, Math.max(0L, remainingMs));
  }

  /** "도착 예정 HH:MM" 한 줄. */
  public static String arrivalLabel(long nowEpochMs, long remainingMs, TimeZone tz) {
    return "도착 예정 " + hhmm(arrivalEpochMs(nowEpochMs, remainingMs), tz);
  }
}
