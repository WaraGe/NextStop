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

  private boolean started;
  private boolean running;
  private boolean cancelled;
  private boolean alighted;
  private boolean preFired;
  private long startedAt;
  private long accumulatedMs;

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
    long rem = totalMs - elapsedMs(now);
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
   */
  public int remainingStops(long now) {
    if (totalStops <= 0) return 0;
    long rem = remainingMs(now);
    if (rem <= 0) return 0;
    if (rem >= totalMs) return totalStops;
    double frac = (double) rem / (double) totalMs;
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
