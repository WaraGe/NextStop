// SPDX-License-Identifier: GPL-3.0-only
// NextStop v0.1.18 — 하차 알림 음성 안내 문구 규칙 · 순수 Java(Android 의존 없음).
package dev.warage.nextstop;

/**
 * v0.1.18 자체 벤치마크 발굴: 하차 알림 <b>음성 안내</b> 문구 규칙.
 *
 * <p>카카오지하철은 "이어폰으로 음악을 들으며 잠들어도 목적지를 놓치지 않도록" 하차 알림을 제공하며
 * "진동 모드에서는 진동으로, 이어폰 착용 시에는 음성으로 안내됩니다"라고 안내한다(2026-05-17 공개
 * 소개 글). NextStop은 진동·알림음·팝업만 있어 이어폰으로 영상을 보거나 음악을 들을 때 알림을
 * 놓치기 쉽다. 설정 › 하차 알림 동작의 "음성 안내"를 켜면 미리 알림·환승역·하차 알림을 짧은
 * 한국어 음성으로도 읽어 준다(새 권한 없음 · 기기의 TTS 엔진 사용).
 *
 * <ul>
 *   <li>{@link #preText} — {@code 곧 하차합니다. 1호선, 서면에서 노포. 시간 기준 약 1정거장 전.}</li>
 *   <li>{@link #alightText} — {@code 하차할 역입니다. 1호선, 서면에서 노포.}</li>
 *   <li>{@link #transferText} — {@code 곧 환승역입니다. 연산.}</li>
 * </ul>
 *
 * <p>"서면 → 노포"의 화살표와 "·" 구분자는 읽기 자연스럽게 "에서"·", "로 바꾸고, 줄바꿈·제어 문자는
 * 공백 하나로 접어 한 줄·80 코드 포인트 안으로 다듬는다. Android 의존이 없어 JVM 테스트가 문구를
 * 그대로 검증한다.
 */
public final class VoiceGuide {
  private VoiceGuide() {}

  /** 미리 알림 음성 첫 문장. */
  public static final String PRE_PREFIX = "곧 하차합니다. ";
  /** 하차 시점 음성 첫 문장. */
  public static final String ALIGHT_PREFIX = "하차할 역입니다. ";
  /** 환승역 알림 음성 첫 문장. */
  public static final String TRANSFER_PREFIX = "곧 환승역입니다. ";
  /** 음성 문구 최대 글자 수(코드 포인트). */
  public static final int MAX_SPEECH_CHARS = 80;

  /**
   * 미리 알림 음성 문구: {@code 곧 하차합니다. <구간>. <미리 알림 문구>.}
   * 미리 알림 문구가 비었거나 "없음"이면 덧붙이지 않는다.
   */
  public static String preText(String label, String whenText) {
    String l = spokenLabel(label);
    String w = clean(whenText);
    if (w.isEmpty() || "없음".equals(w)) return PRE_PREFIX + l + ".";
    return PRE_PREFIX + l + ". " + w + ".";
  }

  /** 하차 시점 음성 문구: {@code 하차할 역입니다. <구간>.} */
  public static String alightText(String label) {
    return ALIGHT_PREFIX + spokenLabel(label) + ".";
  }

  /** 환승역 알림 음성 문구: {@code 곧 환승역입니다. <역>.} */
  public static String transferText(String station) {
    String s = clean(station);
    if (s.isEmpty()) s = "환승역";
    return TRANSFER_PREFIX + s + ".";
  }

  /**
   * 구간 이름을 읽기 자연스럽게 바꾼다 — {@code "1호선 · 서면 → 노포"} → {@code "1호선, 서면에서 노포"}.
   * 비었으면 {@code "하차 지점"}.
   */
  public static String spokenLabel(String raw) {
    String s = clean(raw);
    if (s.isEmpty()) return "하차 지점";
    s = s.replace(" → ", "에서 ");
    s = s.replace("→", "에서 ");
    s = s.replace(" · ", ", ");
    return s;
  }

  /**
   * 한 줄 정리: 제어 문자·줄 구분자·유니코드 공백(NBSP·전각 공백 포함)을 공백 하나로 접고, 짝 없는
   * 서로게이트는 버리며, 앞뒤 공백을 지우고 {@link #MAX_SPEECH_CHARS} 코드 포인트로 자른다.
   */
  static String clean(String raw) {
    if (raw == null) return "";
    StringBuilder sb = new StringBuilder();
    boolean pendingSpace = false;
    for (int i = 0; i < raw.length(); ) {
      int cp = raw.codePointAt(i);
      i += Character.charCount(cp);
      if (cp < 0x20 || cp == 0x7F || cp == 0x85 || cp == 0x2028 || cp == 0x2029
          || cp == 0xFEFF || cp == 0x200B || Character.isWhitespace(cp) || Character.isSpaceChar(cp)) {
        if (sb.length() > 0) pendingSpace = true;
        continue;
      }
      if (cp <= 0xFFFF && Character.isSurrogate((char) cp)) continue; // 짝 없는 서로게이트
      if (pendingSpace) {
        sb.append(' ');
        pendingSpace = false;
      }
      sb.appendCodePoint(cp);
    }
    String folded = sb.toString().trim();
    if (folded.codePointCount(0, folded.length()) <= MAX_SPEECH_CHARS) return folded;
    int cut = folded.offsetByCodePoints(0, MAX_SPEECH_CHARS);
    return folded.substring(0, cut).trim();
  }
}
