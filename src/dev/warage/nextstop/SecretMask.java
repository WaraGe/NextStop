// SPDX-License-Identifier: GPL-3.0-only
// NextStop v0.1.11 — 단축어 웹훅 토큰·주소 가림 규칙(순수 Java, Android 의존 없음).
package dev.warage.nextstop;

import java.util.Locale;

/**
 * v0.1.11: 화면에 보이는 비밀 값(단축어 웹훅 토큰과 토큰이 들어 있는 트리거 URL)을 기본으로
 * 가린다. 복사 버튼은 가린 표시와 무관하게 전체 값을 클립보드에 넣으므로(안전 복사), 화면을
 * 옆에서 보거나 스크린샷을 찍어도 토큰이 그대로 드러나지 않는다.
 *
 * <ul>
 *   <li>{@link #maskSecret(String)} — 긴 비밀 값은 앞 4자·뒤 4자만 남기고 가운데를 ●로 채운다
 *       (32자리 토큰 → {@code a1b2●●●●…●●●●9f0e}). 짧은 값은 더 적게 보여 준다.</li>
 *   <li>{@link #maskUrl(String)} — URL의 질의 매개변수 중 비밀 키(token·key·secret·password …)의
 *       값만 가운데를 가린다. {@code label}(하차 지점 이름)·{@code pre}/{@code preMin}(미리 알림)은
 *       그대로 두어 어느 주소·어느 라벨인지 알아볼 수 있게 한다.</li>
 *   <li>{@link #isSecretQueryKey(String)} — 가려야 하는 질의 키인지(대소문자 무시).</li>
 * </ul>
 */
public final class SecretMask {
  private SecretMask() {}

  public static final char BULLET = '●';

  private static final String[] SECRET_KEYS = {
    "token",
    "key",
    "apikey",
    "api_key",
    "api-key",
    "access_token",
    "access-token",
    "accesstoken",
    "refresh_token",
    "auth",
    "authorization",
    "secret",
    "client_secret",
    "password",
    "passwd",
    "pwd",
    "pass",
    "sig",
    "signature",
    "session",
    "sessionid",
    "session_id",
    "x-nextstop-token"
  };

  /** 질의 매개변수 키가 비밀 값(토큰·키·비밀번호 등)인지. */
  public static boolean isSecretQueryKey(String key) {
    if (key == null) return false;
    String k = key.trim().toLowerCase(Locale.ROOT);
    if (k.isEmpty()) return false;
    for (String s : SECRET_KEYS) {
      if (s.equals(k)) return true;
    }
    return false;
  }

  /** 32자리 토큰 같은 비밀 값 가리기: 앞 4자 + ●(가운데) + 뒤 4자. */
  public static String maskSecret(String secret) {
    if (secret == null) return "";
    String s = secret.trim();
    if (s.isEmpty()) return "";
    int n = s.length();
    if (n <= 4) return bullets(4);
    if (n <= 10) return s.substring(0, 2) + bullets(n - 4) + s.substring(n - 2);
    return s.substring(0, 4) + bullets(n - 8) + s.substring(n - 4);
  }

  /** 질의 값 가리기: 긴 값은 앞 4자 + … + 뒤 4자, 짧은 값은 ●로만. */
  public static String maskQueryValue(String value) {
    if (value == null || value.isEmpty()) return "";
    int n = value.length();
    if (n >= 12) return value.substring(0, 4) + "…" + value.substring(n - 4);
    return bullets(Math.max(4, n));
  }

  private static String bullets(int count) {
    StringBuilder sb = new StringBuilder(count);
    for (int i = 0; i < count; i++) sb.append(BULLET);
    return sb.toString();
  }

  /**
   * URL 표시용 가림: {@code '?'} 뒤 질의 문자열을 {@code '&'} 단위로 나눠 비밀 키의 값만 가린다.
   * 나머지(경로·라벨·미리 알림·프래그먼트)는 그대로 둔다. 질의가 없으면 원문 그대로.
   */
  public static String maskUrl(String url) {
    if (url == null) return "";
    int q = url.indexOf('?');
    if (q < 0) return url;
    int hash = url.indexOf('#', q + 1);
    String before = url.substring(0, q + 1);
    String query = hash < 0 ? url.substring(q + 1) : url.substring(q + 1, hash);
    String fragment = hash < 0 ? "" : url.substring(hash);
    StringBuilder sb = new StringBuilder(before.length() + query.length());
    sb.append(before);
    String[] parts = query.split("&", -1);
    for (int i = 0; i < parts.length; i++) {
      if (i > 0) sb.append('&');
      String part = parts[i];
      int eq = part.indexOf('=');
      if (eq <= 0) {
        sb.append(part);
        continue;
      }
      String key = part.substring(0, eq);
      String value = part.substring(eq + 1);
      if (isSecretQueryKey(key)) {
        sb.append(key).append('=').append(maskQueryValue(value));
      } else {
        sb.append(part);
      }
    }
    sb.append(fragment);
    return sb.toString();
  }
}
