// SPDX-License-Identifier: GPL-3.0-only
// NextStop — 저장 노선 직렬화(줄 단위, 퍼센트 인코딩) · 순수 Java.
package dev.warage.nextstop;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * 줄 하나에 노선 하나. 필드는 '|'로, 경유 정류장은 ';'로 구분하고 각 값은 퍼센트 인코딩해
 * 구분자·줄바꿈·한글이 안전하게 왕복한다. 형식이 깨진 줄은 조용히 건너뛴다.
 * v0.0.4: 저장 형식은 정확히 12필드다 — 필드가 더 붙은 줄(예: 다른 코드가 끼워 넣은 값)은
 * RideBook의 5필드 규칙처럼 깨진 줄로 보고 건너뛴다.
 */
public final class RouteCodec {
  private RouteCodec() {}

  private static final String FIELD_SEP = "|";
  private static final String STOP_SEP = ";";
  private static final int FIELDS = 12;

  public static String encode(List<BusRoute> routes) {
    StringBuilder sb = new StringBuilder();
    if (routes == null) return "";
    for (BusRoute r : routes) {
      if (r == null) continue;
      if (sb.length() > 0) sb.append('\n');
      sb.append(enc(r.id)).append(FIELD_SEP)
          .append(enc(r.region)).append(FIELD_SEP)
          .append(enc(r.routeNo)).append(FIELD_SEP)
          .append(enc(r.routeType)).append(FIELD_SEP)
          .append(enc(r.boardingStop)).append(FIELD_SEP)
          .append(enc(r.targetStop)).append(FIELD_SEP)
          .append(encStops(r.keyStops)).append(FIELD_SEP)
          .append(r.estMinutes).append(FIELD_SEP)
          .append(r.alertBefore).append(FIELD_SEP)
          .append(enc(r.fare)).append(FIELD_SEP)
          .append(enc(r.note)).append(FIELD_SEP)
          .append(r.curated ? "1" : "0");
    }
    return sb.toString();
  }

  public static List<BusRoute> decode(String text) {
    List<BusRoute> out = new ArrayList<>();
    if (text == null || text.isEmpty()) return out;
    for (String line : text.split("\n")) {
      if (line.trim().isEmpty()) continue;
      String[] p = line.split("\\|", -1);
      if (p.length != FIELDS) continue;
      try {
        String id = dec(p[0]);
        if (id.isEmpty()) continue;
        String region = dec(p[1]);
        String routeNo = dec(p[2]);
        String routeType = dec(p[3]);
        String boarding = dec(p[4]);
        String target = dec(p[5]);
        List<String> stops = decStops(p[6]);
        // v0.1.3: Integer.parseInt는 "+3"·전각 숫자("１２")까지 받아들였다 — 0~9 ASCII 숫자만 읽고,
        // 숫자가 아니면 깨진 줄로 보고 건너뛴다(예전처럼).
        Integer parsedMinutes = parseAsciiInt(p[7].trim());
        Integer parsedAlert = parseAsciiInt(p[8].trim());
        if (parsedMinutes == null || parsedAlert == null) continue;
        int minutes = clampInt(parsedMinutes.intValue(), 1, 600, 10);
        int alert = clampInt(parsedAlert.intValue(), 0, 9, 0);
        String fare = dec(p[9]);
        String note = dec(p[10]);
        boolean curated = "1".equals(p[11].trim());
        out.add(new BusRoute(id, region, routeNo, routeType, boarding, target, stops, minutes, alert, fare, note, curated));
      } catch (RuntimeException ignored) {
        // 깨진 줄 하나 때문에 전체 저장 목록을 잃지 않는다.
      }
    }
    return out;
  }

  private static int clampInt(int v, int lo, int hi, int fallback) {
    if (v < lo || v > hi) return fallback;
    return v;
  }

  /** v0.1.3: 0~9 ASCII 숫자(1~9자리)만 정수로. 부호·전각 숫자·공백 섞임·자릿수 초과는 null. */
  static Integer parseAsciiInt(String s) {
    if (s == null) return null;
    String t = s.trim();
    if (t.isEmpty() || t.length() > 9) return null;
    for (int i = 0; i < t.length(); i++) {
      char c = t.charAt(i);
      if (c < '0' || c > '9') return null;
    }
    try {
      return Integer.valueOf(Integer.parseInt(t));
    } catch (NumberFormatException e) {
      return null;
    }
  }

  /** v0.1.3: 0~9 ASCII 숫자(1~18자리)만 long으로. 부호·전각 숫자·기타는 null. */
  public static Long parseAsciiLong(String s) {
    if (s == null) return null;
    String t = s.trim();
    if (t.isEmpty() || t.length() > 18) return null;
    for (int i = 0; i < t.length(); i++) {
      char c = t.charAt(i);
      if (c < '0' || c > '9') return null;
    }
    try {
      return Long.valueOf(Long.parseLong(t));
    } catch (NumberFormatException e) {
      return null;
    }
  }

  private static String encStops(List<String> stops) {
    StringBuilder sb = new StringBuilder();
    if (stops == null) return "";
    for (String s : stops) {
      if (s == null) continue;
      if (sb.length() > 0) sb.append(STOP_SEP);
      sb.append(enc(s));
    }
    return sb.toString();
  }

  private static List<String> decStops(String raw) {
    List<String> out = new ArrayList<>();
    if (raw == null || raw.isEmpty()) return out;
    for (String s : raw.split(STOP_SEP, -1)) {
      String d = dec(s).trim();
      if (!d.isEmpty()) out.add(d);
    }
    return out;
  }

  /**
   * v0.0.8: 짝 없는 서로게이트(UTF-16 반쪽)를 버린다. 이런 문자가 남아 있으면 UTF-8 인코딩이
   * '?'(0x3F)로 바꿔 저장해 값이 왕복에서 깨지므로 저장·내보내기 전에 미리 지운다
   * ({@link RideBook#sanitizeAlias(String)}와 같은 규칙). 올바른 서로게이트 쌍(이모지 등)은 그대로 둔다.
   */
  public static String stripLoneSurrogates(String s) {
    if (s == null) return "";
    boolean clean = true;
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      if (Character.isHighSurrogate(c)) {
        if (i + 1 < s.length() && Character.isLowSurrogate(s.charAt(i + 1))) {
          i++;
          continue;
        }
        clean = false;
        break;
      }
      if (Character.isLowSurrogate(c)) {
        clean = false;
        break;
      }
    }
    if (clean) return s;
    StringBuilder sb = new StringBuilder(s.length());
    for (int i = 0; i < s.length(); ) {
      char c = s.charAt(i);
      if (Character.isHighSurrogate(c)) {
        if (i + 1 < s.length() && Character.isLowSurrogate(s.charAt(i + 1))) {
          sb.append(c).append(s.charAt(i + 1));
          i += 2;
        } else {
          i++;
        }
        continue;
      }
      if (Character.isLowSurrogate(c)) {
        i++;
        continue;
      }
      sb.append(c);
      i++;
    }
    return sb.toString();
  }

  /** UTF-8 퍼센트 인코딩: A-Z a-z 0-9 - _ . ~ 만 그대로 둔다. v0.0.8: 짝 없는 서로게이트는 버린다. */
  public static String enc(String s) {
    if (s == null) return "";
    byte[] bytes = stripLoneSurrogates(s).getBytes(StandardCharsets.UTF_8);
    StringBuilder sb = new StringBuilder(bytes.length + 8);
    for (byte b : bytes) {
      int c = b & 0xff;
      if ((c >= 'A' && c <= 'Z') || (c >= 'a' && c <= 'z') || (c >= '0' && c <= '9')
          || c == '-' || c == '_' || c == '.' || c == '~') {
        sb.append((char) c);
      } else {
        sb.append('%');
        sb.append(Character.toUpperCase(Character.forDigit((c >> 4) & 0xf, 16)));
        sb.append(Character.toUpperCase(Character.forDigit(c & 0xf, 16)));
      }
    }
    return sb.toString();
  }

  /**
   * 퍼센트 디코딩(UTF-8). 잘못된 % 시퀀스는 글자 그대로 둔다.
   * v0.0.3: 이스케이프되지 않은 보조 문자(이모지 등 서로게이트 쌍)를 한 글자씩 인코딩해
   * "??"로 깨뜨리던 문제를 고쳐, 코드 포인트 단위로 원문 그대로 보존한다.
   * v0.1.4: % 뒤 두 자리는 0~9 A~F ASCII 16진수만 인정한다. Character.digit은 전각 숫자
   * ("%１２")·아랍어 숫자까지 16진수로 받아들여 엉뚱한 제어 문자로 풀렸다.
   */
  public static String dec(String s) {
    if (s == null || s.isEmpty()) return "";
    ByteArrayOutputStream out = new ByteArrayOutputStream(s.length());
    int len = s.length();
    for (int i = 0; i < len; i++) {
      char ch = s.charAt(i);
      if (ch == '%' && i + 2 < len) {
        int hi = asciiHexDigit(s.charAt(i + 1));
        int lo = asciiHexDigit(s.charAt(i + 2));
        if (hi >= 0 && lo >= 0) {
          out.write((hi << 4) | lo);
          i += 2;
          continue;
        }
      }
      int cp = s.codePointAt(i);
      int chars = Character.charCount(cp);
      byte[] utf8 = s.substring(i, i + chars).getBytes(StandardCharsets.UTF_8);
      out.write(utf8, 0, utf8.length);
      i += chars - 1;
    }
    return new String(out.toByteArray(), StandardCharsets.UTF_8);
  }

  /** v0.1.4: 0-9 A-F a-f ASCII 16진수 한 글자의 값, 아니면 -1(전각·아랍어 숫자 거절). */
  static int asciiHexDigit(char c) {
    if (c >= '0' && c <= '9') return c - '0';
    if (c >= 'a' && c <= 'f') return c - 'a' + 10;
    if (c >= 'A' && c <= 'F') return c - 'A' + 10;
    return -1;
  }
}
