// SPDX-License-Identifier: GPL-3.0-only
// NextStop v0.1.29 — 업데이트 확인 총 시간 예산(16초)·홉별 남은 예산·콜백 큐 상한(4)의 순수 Java 규칙.
package dev.warage.nextstop;

/**
 * v0.1.29 (SmoothOS v0.4.8 방식 교차 패치): {@code AppUpdater.fetchLatest()} 한 번의 확인 전체를
 * 하나의 시간 예산으로 묶고, 확인 중에 도착한 콜백을 상한 있는 큐로 다루는 순수 Java 규칙이다.
 * Android 의존이 없어 JVM 테스트가 모든 경계를 고정한다.
 *
 * <ul>
 *   <li><b>총 시간 예산:</b> 첫 시도 {@link #FIRST_WAIT_MS}(5초) · 쉼 {@link #RETRY_PAUSE_MS}(1초) ·
 *       폴백 시도 {@link #RETRY_WAIT_MS}(10초)를 합친 {@link #TOTAL_MS}(16초)가 확인 한 번의
 *       하드 상한이다. v0.1.28까지는 홉마다 {@code TIMEOUT_MS}(8초)가 따로 들어 5홉 API 요청과
 *       HTML 폴백이 각각 최대 40초+8초까지 늘어질 수 있었다. 이제 {@link #deadline(long)}이 만든
 *       단조 시계 마감을 {@code AppUpdater}의 리다이렉트 루프·본문 읽기·HTML 태그 스캔에 넘겨
 *       홉마다 남은 예산({@link #hopTimeout})만큼만 기다리고, 예산이 다하면 다음 연결을 열지 않는다.</li>
 *   <li><b>상한 있는 콜백 큐:</b> 확인이 도는 동안 도착한 호출자는 콜백을 큐에 맡긴다. 큐는
 *       {@link #MAX_QUEUED_CALLBACKS}(4)를 넘지 않고, 가득 차면 가장 오래된 것부터 버려 최신
 *       호출자의 콜백이 남는다. {@link #runAll}은 체인을 반복문으로 실행하고 콜백마다
 *       try/catch를 둬 하나가 던져도 다음 콜백이 막히지 않는다.</li>
 * </ul>
 */
public final class UpdateCheck {
  private UpdateCheck() {}

  /** 첫 번째 확인 시도의 기다림(ms) — GitHub API. */
  public static final int FIRST_WAIT_MS = 5000;
  /** 폴백 시도 전의 쉼(ms). */
  public static final int RETRY_PAUSE_MS = 1000;
  /** 폴백 시도(웹 /releases/latest 태그)의 기다림(ms). */
  public static final int RETRY_WAIT_MS = 10000;
  /** v0.1.29: 확인 한 번의 총 시간 상한(ms) — 5초 + 1초 쉼 + 10초 폴백. */
  public static final int TOTAL_MS = FIRST_WAIT_MS + RETRY_PAUSE_MS + RETRY_WAIT_MS;
  /** v0.1.29: 확인이 도는 동안 보관하는 콜백의 최대 개수 — 가득 차면 오래된 것부터 버린다. */
  public static final int MAX_QUEUED_CALLBACKS = 4;
  /** v0.1.29: 마감 없음(테스트·단발 호출에서 예전 홉 타임아웃을 그대로 쓸 때). */
  public static final long NO_DEADLINE = Long.MAX_VALUE;

  /** v0.1.29: {@code startNanos}에서 시작한 확인의 단조 시계 마감 — 덧셈이 넘치지 않게 클램프. */
  public static long deadline(long startNanos) {
    final long add = TOTAL_MS * 1_000_000L;
    return startNanos > Long.MAX_VALUE - add ? Long.MAX_VALUE : startNanos + add;
  }

  /**
   * v0.1.29: {@code deadlineNanos}까지 남은 밀리초(0 이하로 내려가지 않음).
   * v0.1.30 audit: a subtraction that wraps (deadline > now — mono clocks may start below zero)
   * means the budget is far from spent, not expired.
   * v0.1.31 (PayCal v0.5.6 cross-patch): the overflow guard is simply {@code deadline > now}.
   */
  public static long remainingMs(long deadlineNanos, long nowNanos) {
    if (deadlineNanos == NO_DEADLINE) return Long.MAX_VALUE / 1_000_000L;
    final long left = deadlineNanos - nowNanos;
    if (left <= 0L) {
      if (deadlineNanos > nowNanos) return Long.MAX_VALUE / 1_000_000L;
      return 0L;
    }
    return left / 1_000_000L;
  }

  /**
   * v0.1.31 (PayCal v0.5.6 cross-patch): whether {@code deadlineNanos} has passed at exact
   * nanosecond precision — 1 ns before the deadline is still inside the budget, the deadline
   * itself is expired. Subtraction overflow ({@code deadline > now} but a negative difference)
   * means budget remains, never expired; {@link #NO_DEADLINE} never expires.
   */
  public static boolean expired(long deadlineNanos, long nowNanos) {
    if (deadlineNanos == NO_DEADLINE) return false;
    final long left = deadlineNanos - nowNanos;
    if (left > 0L) return false;
    if (left == 0L) return true;
    // left < 0: genuinely past, or subtraction overflow (deadline > now = budget still left).
    return !(deadlineNanos > nowNanos);
  }

  /** v0.1.29: 쉼(1초)을 지나고도 예산이 남아야 폴백 시도를 시작한다. */
  public static boolean canRetry(long remainingMs) {
    return remainingMs > RETRY_PAUSE_MS;
  }

  /**
   * v0.1.29: 한 홉의 타임아웃 — {@code wait}를 남은 예산으로 축소한다. 예산이 다했으면 0,
   * 남은 시간이 1ms 미만이어도 1ms(0 타임아웃으로 잘못 해석되지 않게)로 올림한다.
   */
  public static int hopTimeout(int wait, long deadlineNanos, long nowNanos) {
    if (wait <= 0) return 0;
    if (deadlineNanos == NO_DEADLINE) return wait;
    final long leftNanos = deadlineNanos - nowNanos;
    long leftMs;
    if (leftNanos <= 0L) {
      // v0.1.30 audit / v0.1.31: a wrapped subtraction (deadline > now) is still a full budget.
      if (deadlineNanos > nowNanos) {
        leftMs = Long.MAX_VALUE / 1_000_000L;
      } else {
        return 0;
      }
    } else {
      // v0.1.29 audit: 올림 나눗셈을 몫과 나머지로 계산해 leftNanos + 999999 오버플로를 막는다
      // (마감이 Long.MAX_VALUE에 가까우면 예전 식은 음수로 넘쳐 1ms로 잘못 축소했다).
      leftMs = leftNanos / 1_000_000L + (leftNanos % 1_000_000L == 0L ? 0L : 1L);
    }
    return (int) Math.max(1L, Math.min(wait, Math.min(leftMs, Integer.MAX_VALUE)));
  }

  /**
   * v0.1.29: 확인이 도는 동안 {@code next}를 큐 뒤에 붙인다. null은 무시하고, 길이는
   * {@link #MAX_QUEUED_CALLBACKS}(4)를 넘지 않는다 — 가득 차면 가장 오래된 콜백을 버리고 새
   * 콜백을 끝에 붙여 최신 화면의 콜백이 남는다.
   */
  public static Runnable[] enqueue(Runnable[] queue, Runnable next) {
    if (next == null) return queue == null ? new Runnable[0] : queue;
    final int n = queue == null ? 0 : queue.length;
    if (n < MAX_QUEUED_CALLBACKS) {
      final Runnable[] out = new Runnable[n + 1];
      if (n > 0) System.arraycopy(queue, 0, out, 0, n);
      out[n] = next;
      return out;
    }
    final Runnable[] out = new Runnable[MAX_QUEUED_CALLBACKS];
    System.arraycopy(queue, 1, out, 0, MAX_QUEUED_CALLBACKS - 1);
    out[MAX_QUEUED_CALLBACKS - 1] = next;
    return out;
  }

  /**
   * v0.1.29: 끝난 확인의 기본 콜백({@code done})과 큐에 쌓인 콜백을 오래된 순서대로 실행한다.
   * 반복문이라 재귀 체인 스택 넘침이 없고, 콜백 하나가 던져도 다음 콜백은 계속 실행된다.
   */
  public static void runAll(Runnable done, Runnable[] queued) {
    runOne(done);
    if (queued == null) return;
    for (Runnable r : queued) runOne(r);
  }

  private static void runOne(Runnable r) {
    if (r == null) return;
    try {
      r.run();
    } catch (RuntimeException | Error ignored) {
      // v0.1.29: 실패한 콜백 하나가 나머지 콜백·메인 스레드를 막지 않는다.
    }
  }
}
