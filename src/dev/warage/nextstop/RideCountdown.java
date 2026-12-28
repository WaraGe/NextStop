// SPDX-License-Identifier: GPL-3.0-only
// NextStop — 하차 카운트다운 상태 기계(정지/재개/취소, 미리 알림, 도착) · 순수 Java.
package dev.warage.nextstop;

/**
 * 승차 후 남은 시간을 기준으로 "미리 알림"과 "하차 시점"을 한 번씩 내보내는 상태 기계.
 *
 * <ul>
 *   <li>{@link #MODE_STOPS}: 남은 정거장 수가 {@code preValue} 이하가 될 때 미리 알림
 *       (예: 1역 전, 2역 전). 총 정거장 수가 0이면 분 단위로 대신 판단한다.
 *   <li>{@link #MODE_MINUTES}: 남은 시간이 {@code preValue}분 이하가 될 때 미리 알림.
 * </ul>
 *
 * <p>이벤트({@link #PRE_ALERT}, {@link #ALIGHT})는 각각 한 번만 발생한다. 일시정지 중에는 시간이
 * 흐르지 않아 남은 시간·정거장 수가 그대로 유지되고, <b>어떤 이벤트도 나오지 않는다</b>
 * (v0.0.4: 서비스 티커가 일시정지 중에도 0.5초마다 {@link #tick(long)}을 부르므로, 남은 시간이
 * 미리 알림 구간에 들어선 채 멈춰 있거나 0에 닿은 채 멈춰 있으면 미리 알림·도착이 일시정지 중에
 * 울려 버리던 결함을 고쳤다). 취소하면 어떤 이벤트도 더 나오지 않는다.
 */
public final class RideCountdown {
  public enum Event { NONE, PRE_ALERT, ALIGHT }

  public static final int MODE_STOPS = 0;
  public static final int MODE_MINUTES = 1;

  private final long totalMs;
  private final int mode;
  private final int preValue;
  private final int totalStops;

  /** v0.0.5: 한 번의 출발 지연/조기 도착 보정 상한(밀리초). */
  public static final long MAX_ADJUST_MS = 60L * 60000L;

  private boolean started;
  private boolean running;
  private boolean cancelled;
  private boolean alighted;
  private boolean preFired;
  private long startedAt;
  private long accumulatedMs;
  /** v0.0.5: 지금까지 적용한 출발 지연(+)/조기 도착(-) 보정 합(ms). totalMs(원래 구간 예상)는 그대로 둔다. */
  private long adjustMs;

  public RideCountdown(long totalMs, int mode, int preValue, int totalStops) {
    this.totalMs = Math.max(1000L, totalMs);
    this.mode = mode == MODE_MINUTES ? MODE_MINUTES : MODE_STOPS;
    this.preValue = Math.max(0, preValue);
    this.totalStops = Math.max(0, totalStops);
  }

  public void start(long now) {
    started = true;
    running = true;
    cancelled = false;
    alighted = false;
    preFired = false;
    startedAt = now;
    accumulatedMs = 0L;
    adjustMs = 0L;
  }

  /**
   * v0.0.5: 출발 지연(+)/조기 도착(-)에 맞춰 남은 시간을 실시간으로 미세 조정한다.
   *
   * <p>원래 구간 예상 시간({@link #totalMs()})은 바꾸지 않고 남은 시간에만 보정을 더한다. 그래서
   * 남은 정거장 수·진행률도 보정에 따라 자연스럽게 줄거나(최대 전체 정거장 수로 제한) 늘어난다.
   * 남은 시간은 0 아래로 내려가지 않으며, 0이 되면 다음 {@link #tick(long)}에서 도착으로 판정된다.
   * 일시정지 중에도 보정할 수 있고 재개하면 보정된 남은 시간부터 이어서 센다. 시작 전·취소·도착 뒤에는
   * 아무것도 바꾸지 않는다. 반환값은 실제로 적용된 보정(ms, 음수 가능)이다.
   *
   * @param now   현재 단조 시계(ms)
   * @param deltaMs 음수면 단축(조기 도착), 양수면 연장(지연). 호출당 ±{@link #MAX_ADJUST_MS}
   */
  public long adjust(long now, long deltaMs) {
    if (!started || cancelled || alighted) return 0L;
    if (deltaMs == 0L) return 0L;
    long d = Math.max(-MAX_ADJUST_MS, Math.min(MAX_ADJUST_MS, deltaMs));
    long remaining = remainingMs(now);
    // 누적 보정도 ±MAX_ADJUST_MS 안에서만 유지한다.
    long minDelta = -MAX_ADJUST_MS - adjustMs;
    long maxDelta = MAX_ADJUST_MS - adjustMs;
    d = Math.max(minDelta, Math.min(maxDelta, d));
    // 남은 시간이 0 아래로 내려가지 않게 줄이는 보정만 제한한다.
    if (d < 0L && -d > remaining) d = -remaining;
    if (d == 0L) return 0L;
    adjustMs += d;
    return d;
  }

  public void pause(long now) {
    if (!started || !running) return;
    accumulatedMs += Math.max(0L, now - startedAt);
    running = false;
  }

  public void resume(long now) {
    if (!started || running || cancelled || alighted) return;
    startedAt = now;
    running = true;
  }

  public void cancel() {
    cancelled = true;
    running = false;
  }

  public boolean isStarted() { return started; }
  public boolean isRunning() { return running && started && !cancelled && !alighted; }
  public boolean isCancelled() { return cancelled; }
  public boolean isAlighted() { return alighted; }
  public boolean preAlertFired() { return preFired; }
  public int mode() { return mode; }
  public int preValue() { return preValue; }
  public int totalStops() { return totalStops; }
  public long totalMs() { return totalMs; }

  /**
   * v0.1.3: 지금까지 적용한 시간 보정의 합(ms). 양수면 지연 연장, 음수면 조기 도착 단축, 없으면 0.
   * 탑승 중 카드가 "시간 보정 +2분" 한 줄과 진행률을 다시 계산할 때 쓴다.
   */
  public long adjustMs() { return adjustMs; }

  /** v0.1.3: 보정을 반영한 전체 예상 시간(최소 1초). 남은 시간 = 이 값 - 경과 시간. v0.1.18: 넘침 포화. */
  public long adjustedTotalMs() { return Math.max(1000L, ClockText.addClamped(totalMs, adjustMs)); }

  private long elapsedMs(long now) {
    if (!started) return 0L;
    long e = accumulatedMs;
    if (running) e += Math.max(0L, now - startedAt);
    return e;
  }

  /** 남은 시간(ms). 0 미만은 0. 취소·도착 뒤에는 항상 0. */
  public long remainingMs(long now) {
    if (cancelled || alighted) return 0L;
    if (!started) return totalMs;
    // v0.1.18: 극단 값에서 totalMs - 경과 + 보정이 넘쳐 음수로 감싸이지 않게 포화 연산.
    long rem = ClockText.addClamped(ClockText.subClamped(totalMs, elapsedMs(now)), adjustMs);
    return Math.max(0L, rem);
  }

  public int remainingMinutesCeil(long now) {
    long rem = remainingMs(now);
    if (rem <= 0) return 0;
    return (int) Math.ceil(rem / 60000.0);
  }

  /**
   * 남은 정거장 수(올림). 출발 직후에는 전체 정거장 수, 남은 시간이 0이면 0.
   * 총 정거장 수가 없으면(0) 0을 돌려준다.
   *
   * <p>v0.1.17: 이 값은 실시간 위치가 아니라 <b>남은 시간 비율 × 전체 정거장 수</b>로 계산한 시간 비례
   * 추정치다. 화면·알림에서는 {@link StopEstimate}가 {@code 시간 기준 약 N정거장}으로 표기한다.
   */
  public int remainingStops(long now) {
    return remainingStopsFor(remainingMs(now), totalMs, totalStops);
  }

  /**
   * v0.1.17: 남은 시간 비율로 계산한 시간 비례 추정 정거장 수(올림, 1..totalStops).
   * 남은 시간이 없으면 0, 전체 예상 이상이면 totalStops, totalStops가 0 이하면 0.
   * {@link #remainingStops}와 {@link StopEstimate#stopsFor}가 같은 식을 쓰도록 공개한다.
   */
  public static int remainingStopsFor(long remainingMs, long totalMs, int totalStops) {
    if (totalStops <= 0) return 0;
    long total = Math.max(1000L, totalMs);
    long rem = Math.max(0L, remainingMs);
    if (rem <= 0L) return 0;
    if (rem >= total) return totalStops;
    double frac = (double) rem / (double) total;
    int s = (int) Math.ceil(frac * totalStops);
    if (s < 1) s = 1;
    if (s > totalStops) s = totalStops;
    return s;
  }

  private boolean preCondition(long now) {
    if (preValue <= 0) return false;
    long rem = remainingMs(now);
    if (rem <= 0) return false;
    if (mode == MODE_MINUTES) return rem <= preValue * 60000L;
    // 정거장 모드: 총 정거장 수가 없으면 분 단위로 대신 판단한다.
    if (totalStops <= 0) return rem <= preValue * 60000L;
    return remainingStops(now) <= preValue;
  }

  /**
   * 시간을 진행시키고 이번 틱에 발생한 이벤트를 돌려준다. 도착 이벤트가 미리 알림보다 우선한다.
   * v0.0.4: 일시정지 중(시작 안 함·정지·취소·도착 포함)에는 시계가 흐르지 않으므로 이벤트를 내지 않는다.
   */
  public Event tick(long now) {
    if (!started || cancelled || alighted || !running) return Event.NONE;
    if (remainingMs(now) <= 0L) {
      alighted = true;
      running = false;
      return Event.ALIGHT;
    }
    if (!preFired && preCondition(now)) {
      preFired = true;
      return Event.PRE_ALERT;
    }
    return Event.NONE;
  }
}
