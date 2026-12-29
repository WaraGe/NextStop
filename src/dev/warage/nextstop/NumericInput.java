// SPDX-License-Identifier: GPL-3.0-only
// NextStop v0.1.21 — 숫자 입력칸 공통 검증·1단위 스텝 규칙 (순수 Java, Android 의존 없음).
package dev.warage.nextstop;

/**
 * v0.1.21: 앱 안의 모든 숫자 입력칸(미리 알림 분·정거장 전 수·버스 예상 소요 시간·트리거 서버 포트)이
 * 같은 규칙으로 검증되게 한곳에 모은 순수 Java 규칙.
 *
 * <ul>
 *   <li>{@link #validate} — ASCII 0~9 숫자만, 비지 않은 값, {@code min..max} 안. 범위 밖·빈 값·비숫자·
 *       전각/아랍어 숫자·17~18자리 큰 수는 모두 <b>조용히 클램프하지 않고</b> 거절하며, 이유와 허용 범위를
 *       담은 메시지 {@code "잘못된 값입니다 (허용 범위: 1~30분)"}를 돌려준다.</li>
 *   <li>{@link #step} — −/+ 버튼과 휠 피커가 쓰는 1단위 이동. 범위 끝에서는 더 움직이지 않는다.</li>
 *   <li>{@link #defaultText} · {@link #valueText} — 입력칸 표시 문자열.</li>
 * </ul>
 */
public final class NumericInput {
  private NumericInput() {}

  /** 결과 상태: 유효. */
  public static final int OK = 0;
  /** 빈 칸(공백만). */
  public static final int EMPTY = 1;
  /** 숫자가 아닌 글자 포함(부호·소수점·전각/아랍어 숫자·단위 글자). */
  public static final int NOT_NUMBER = 2;
  /** 숫자이지만 허용 범위 밖(0·31·13월·32일·24:30 같은 값). */
  public static final int OUT_OF_RANGE = 3;

  /** 검증 결과 — 유효하면 {@link #ok}이고 {@link #value}를 쓴다. */
  public static final class Result {
    public final int state;
    public final int value;
    /** 유효하지 않을 때 보여 줄 오류 문구. 유효하면 빈 문자열. */
    public final String message;

    Result(int state, int value, String message) {
      this.state = state;
      this.value = value;
      this.message = message == null ? "" : message;
    }

    public boolean ok() {
      return state == OK;
    }
  }

  /**
   * 입력 글자를 검증한다. 앞뒤 ASCII 공백은 허용하고, 빈 칸은 {@link #EMPTY}, 0~9 ASCII 숫자가 아닌
   * 글자는 {@link #NOT_NUMBER}, 범위 밖은 {@link #OUT_OF_RANGE}로 거절한다. 어떤 실패든 문구는
   * {@code "잘못된 값입니다 (허용 범위: <min>~<max><unit>)"}다(날짜 13월·32일도 이 규칙을 쓰는
   * 호출부가 같은 문장으로 안내한다).
   */
  public static Result validate(String raw, int min, int max, String unit) {
    String u = unit == null ? "" : unit;
    String message = "잘못된 값입니다 (허용 범위: " + min + "~" + max + u + ")";
    if (raw == null) return new Result(EMPTY, min, message);
    String s = trimAsciiSpace(raw);
    if (s.isEmpty()) return new Result(EMPTY, min, message);
    if (s.length() > 9) return new Result(OUT_OF_RANGE, min, message);
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      if (c < '0' || c > '9') return new Result(NOT_NUMBER, min, message);
    }
    int v;
    try {
      v = Integer.parseInt(s);
    } catch (NumberFormatException e) {
      return new Result(OUT_OF_RANGE, min, message);
    }
    if (v < min || v > max) return new Result(OUT_OF_RANGE, min, message);
    return new Result(OK, v, "");
  }

  /** 1단위 스텝: 범위 끝을 넘지 않게 잘라 돌려준다(버튼·휠 피커 전용이라 조용한 클램프가 아니다). */
  public static int step(int current, int delta, int min, int max) {
    long next = (long) current + (long) delta;
    if (next < min) next = min;
    if (next > max) next = max;
    return (int) next;
  }

  /** 입력칸에 보여 줄 숫자 문자열. */
  public static String valueText(int value) {
    return String.valueOf(value);
  }

  /** 앞뒤 ASCII 공백만 지운다(trim()이 지우는 다른 제어 문자는 남겨 검증이 거절하게). */
  static String trimAsciiSpace(String raw) {
    int start = 0;
    int end = raw.length();
    while (start < end && (raw.charAt(start) == ' ' || raw.charAt(start) == '\t')) start++;
    while (end > start && (raw.charAt(end - 1) == ' ' || raw.charAt(end - 1) == '\t')) end--;
    return raw.substring(start, end);
  }
}
