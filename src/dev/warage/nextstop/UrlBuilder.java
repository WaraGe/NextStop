// SPDX-License-Identifier: GPL-3.0-only
// NextStop — iPhone 단축어용 트리거 URL·쿼리 인코딩 유틸 · 순수 Java.
package dev.warage.nextstop;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

public final class UrlBuilder {
  private UrlBuilder() {}

  /** 쿼리 값 인코딩(UTF-8, 공백은 %20). A-Z a-z 0-9 - _ . ~ 만 그대로 둔다. */
  public static String encode(String value) {
    if (value == null) return "";
    byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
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
   * 쿼리 값 디코딩(UTF-8). '+'는 공백으로 해석한다(application/x-www-form-urlencoded 호환).
   * v0.0.3: 이스케이프되지 않은 서로게이트 쌍(이모지 등)도 코드 포인트 단위로 보존한다.
   */
  public static String decodeQueryValue(String raw) {
    if (raw == null || raw.isEmpty()) return "";
    ByteArrayOutputStream out = new ByteArrayOutputStream(raw.length());
    int len = raw.length();
    for (int i = 0; i < len; i++) {
      char ch = raw.charAt(i);
      if (ch == '+') {
        out.write(' ');
      } else if (ch == '%' && i + 2 < len) {
        int hi = Character.digit(raw.charAt(i + 1), 16);
        int lo = Character.digit(raw.charAt(i + 2), 16);
        if (hi >= 0 && lo >= 0) {
          out.write((hi << 4) | lo);
          i += 2;
        } else {
          byte[] b = String.valueOf(ch).getBytes(StandardCharsets.UTF_8);
          out.write(b, 0, b.length);
        }
      } else {
        int cp = raw.codePointAt(i);
        int chars = Character.charCount(cp);
        byte[] b = raw.substring(i, i + chars).getBytes(StandardCharsets.UTF_8);
        out.write(b, 0, b.length);
        i += chars - 1;
      }
    }
    return new String(out.toByteArray(), StandardCharsets.UTF_8);
  }

  /** "a=1&b=2" 형태의 쿼리 문자열을 맵으로. 같은 키는 마지막 값. */
  public static Map<String, String> parseQuery(String query) {
    Map<String, String> out = new LinkedHashMap<>();
    if (query == null || query.isEmpty()) return out;
    String q = query.startsWith("?") ? query.substring(1) : query;
    for (String pair : q.split("&")) {
      if (pair.isEmpty()) continue;
      int eq = pair.indexOf('=');
      String key = eq >= 0 ? pair.substring(0, eq) : pair;
      String val = eq >= 0 ? pair.substring(eq + 1) : "";
      out.put(decodeQueryValue(key), decodeQueryValue(val));
    }
    return out;
  }

  /**
   * v0.0.5: URL의 호스트 부분을 정리한다. IPv6 리터럴(콜론 포함)은 [ ]로 감싸고, 링크 로컬 주소의
   * 영역 ID의 '%'는 URL에서 '%25'로 쓴다. 이미 [ ]로 감쌌으면 그대로 둔다.
   */
  public static String hostForUrl(String host) {
    if (host == null) return "";
    String h = host.trim();
    if (h.isEmpty()) return "";
    if (h.startsWith("[") && h.endsWith("]")) return h;
    if (h.indexOf(':') >= 0) {
      return "[" + h.replace("%", "%25") + "]";
    }
    return h;
  }

  /** iPhone 단축어에 넣는 하차 트리거 URL: http://host:port/alight?token=…&label=… */
  public static String triggerUrl(String host, int port, String token, String label) {
    return "http://" + hostForUrl(host) + ":" + port + "/alight?token=" + encode(token == null ? "" : token)
        + "&label=" + encode(label == null || label.isEmpty() ? "하차 지점" : label);
  }

  /** 미리 알림 시각을 함께 보내는 URL: …&pre=1 (정거장 전) 또는 &preMin=3 (분 전). */
  public static String triggerUrlWithPre(
      String host, int port, String token, String label, int preStops, int preMinutes) {
    String base = triggerUrl(host, port, token, label);
    if (preStops > 0) return base + "&pre=" + preStops;
    if (preMinutes > 0) return base + "&preMin=" + preMinutes;
    return base;
  }

  /** 연결 확인용 URL. */
  public static String pingUrl(String host, int port) {
    return "http://" + hostForUrl(host) + ":" + port + "/ping";
  }

  /** 토큰이 URL에 안전한지(16자 이상, 영문·숫자·-·_). */
  public static boolean isSafeToken(String token) {
    if (token == null || token.length() < 16 || token.length() > 128) return false;
    for (int i = 0; i < token.length(); i++) {
      char c = token.charAt(i);
      boolean ok = (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9')
          || c == '-' || c == '_';
      if (!ok) return false;
    }
    return true;
  }
}
