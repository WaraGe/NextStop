// SPDX-License-Identifier: GPL-3.0-only
// NextStop v0.1.23 — 숫자 입력칸 공통 검증·1단위 스텝·입력 초안(Draft) 규칙 (순수 Java, Android 의존 없음).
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
   * 호출부가 같은 문장으로 안내한다). v0.1.23: 부호·소수점은 숫자가 아니므로 {@code "-0"}·{@code "-000"}·
   * {@code "+0"}도 0으로 읽지 않고 {@link #NOT_NUMBER}로 거절한다(조용한 클램프 없음).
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

  /**
   * v0.1.22: 유효한 숫자의 표준 표기(앞의 0을 뺀 값). 유효하지 않으면 "".
   * 예: {@code canonical("050", 1, 30, "분") → "50"}, {@code canonical("31", 1, 30, "분") → ""}.
   */
  public static String canonical(String raw, int min, int max, String unit) {
    Result r = validate(raw, min, max, unit);
    return r.ok() ? String.valueOf(r.value) : "";
  }

  /**
   * v0.1.22: 입력 초안으로 보관할 글자를 다듬는다 — 제어 문자를 버리고 최대 {@value #MAX_DRAFT_CHARS}글자.
   * 검증 전 원문(빈 칸·범위 밖·비숫자)을 그대로 두어 다시 그린 뒤에도 글자와 오류가 복원되게 한다.
   */
  public static String draftText(String raw) {
    if (raw == null) return "";
    // v0.1.23 감사: 앞뒤 공백을 먼저 잘라낸 뒤 길이 상한을 적용한다 — 예전에는 앞의 공백이 18자 예산을
    // 차지해 뒤의 숫자가 잘렸다("                 42" → ""). 제어 문자는 버리고, 다듬은 결과를 다시 trim한다.
    String s = trimAsciiSpace(raw);
    StringBuilder sb = new StringBuilder();
    for (int i = 0; i < s.length() && sb.length() < MAX_DRAFT_CHARS * 2; i++) {
      char c = s.charAt(i);
      if (c < 0x20 || c == 0x7f) continue;
      sb.append(c);
    }
    String t = trimAsciiSpace(sb.toString());
    return t.length() > MAX_DRAFT_CHARS ? t.substring(0, MAX_DRAFT_CHARS) : t;
  }

  /** 초안 글자 상한(자릿수 검증이 거절하는 10자리 이상도 몇 자 더 보관해 오류를 복원한다). */
  public static final int MAX_DRAFT_CHARS = 18;

  /**
   * v0.1.22: 입력 중인 글자(초안) — onPause · 재생성(recreate) · 다시 그리기(render) · 언어 전환 뒤에도
   * 입력 중 글자와 인라인 오류를 복원하기 위한 값. {@link #of}가 원문과 검증 결과(상태·문구)를 함께 담는다.
   * 유효한 값이면 {@link #valid}가 true이고 {@link #message}는 빈 문자열이다.
   */
  public static final class Draft {
    public final String raw;
    public final int state;
    public final String message;
    public final boolean valid;

    private Draft(String raw, int state, String message, boolean valid) {
      this.raw = raw == null ? "" : raw;
      this.state = state;
      this.message = message == null ? "" : message;
      this.valid = valid;
    }

    /** 원문 글자로 초안을 만든다(검증은 {@link NumericInput#validate}와 같은 규칙). */
    public static Draft of(String raw, int min, int max, String unit) {
      String r = draftText(raw);
      Result res = validate(r, min, max, unit);
      return new Draft(r, res.state, res.message, res.ok());
    }

    /** 초안이 처음 값(저장된 값)과 달라 아직 저장되지 않았는지. 표준 표기와 원문이 다르면 보관할 가치가 있다. */
    public boolean dirty(int savedValue) {
      if (!valid) return true;
      return !raw.equals(String.valueOf(savedValue));
    }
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
