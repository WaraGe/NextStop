// SPDX-License-Identifier: GPL-3.0-only
// NextStop — 도착 알림 진동 패턴 선택 (순수 Java, Android 의존 없음).
package dev.warage.nextstop;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * v0.0.4: 하차 시점에 울리는 진동 패턴 선택지.
 *
 * <p>벤치마크(v0.0.4): 하차벨(iPhone)의 "Pure Haptic" 커스텀 진동 패턴 여러 가지, 이어폰 위치 알림의
 * 진동 세기(약하게·보통·강하게), 꼬끼오 알람의 단계적 알람처럼 사용자마다 "얼마나 세게 깨워 주길
 * 원하는지"가 다르다. NextStop은 패턴 4가지(기본·강하게·길게·짧게)만 두어 과하지 않게 고른다.
 *
 * <ul>
 *   <li>{@code standard} — 기본: 진동 2번(0.42초 · 0.16초 간격 · 0.42초). v0.0.1부터 쓰던 패턴 그대로.
 *   <li>{@code strong} — 강하게: 0.5초 진동 3번(0.12초 간격).
 *   <li>{@code long} — 길게: 0.9초 한 번.
 *   <li>{@code short} — 짧게: 0.2초 한 번.
 * </ul>
 *
 * <p>패턴은 {@code VibrationEffect.createWaveform(pattern, -1)}에 그대로 넘길 수 있는 밀리초 배열이며,
 * 항상 0(지연 없음)으로 시작하고 진동 구간으로 끝난다. 모르는 저장값은 {@link #DEFAULT_ID}로 되돌린다.
 * 미리 알림 진동(짧게 한 번)은 이 설정과 무관하게 그대로 둔다.
 */
public final class VibrationChoice {
  private VibrationChoice() {}

  /** 선택지 한 개. */
  public static final class Option {
    public final String id;
    public final String label;
    public final String detail;
    private final long[] pattern;

    Option(String id, String label, String detail, long... pattern) {
      this.id = id;
      this.label = label;
      this.detail = detail;
      this.pattern = pattern.clone();
    }

    /** 이 패턴이 진동하는 총 시간(ms). 구간 사이 지연은 제외한 실제 진동 합. */
    public long vibrateMs() {
      long sum = 0L;
      for (int i = 1; i < pattern.length; i += 2) sum += pattern[i];
      return sum;
    }

    /** 파형 전체 길이(ms). */
    public long totalMs() {
      long sum = 0L;
      for (long p : pattern) sum += p;
      return sum;
    }

    /** 진동 횟수. */
    public int pulses() {
      return pattern.length / 2;
    }
  }

  public static final String DEFAULT_ID = "standard";

  private static final List<Option> OPTIONS =
      Collections.unmodifiableList(
          Arrays.asList(
              new Option("standard", "기본", "진동 2번 (0.42초 · 0.16초 간격 · 0.42초)", 0L, 420L, 160L, 420L),
              new Option("strong", "강하게", "진동 3번 (0.5초씩 세 번)", 0L, 500L, 120L, 500L, 120L, 500L),
              new Option("long", "길게", "한 번 길게 (0.9초)", 0L, 900L),
              new Option("short", "짧게", "짧게 한 번 (0.2초)", 0L, 200L)));

  /** 선택지 전체(기본 → 강하게 → 길게 → 짧게 순). */
  public static List<Option> options() {
    return OPTIONS;
  }

  /** id에 해당하는 선택지. 모르면 기본. */
  public static Option option(String id) {
    String n = normalize(id);
    for (Option o : OPTIONS) if (o.id.equals(n)) return o;
    return OPTIONS.get(0);
  }

  /** 저장값을 정규화한다(null·빈 값·모르는 값 → 기본). */
  public static String normalize(String raw) {
    if (raw == null) return DEFAULT_ID;
    String s = raw.trim().toLowerCase(Locale.ROOT);
    if (s.isEmpty()) return DEFAULT_ID;
    for (Option o : OPTIONS) if (o.id.equals(s)) return o.id;
    return DEFAULT_ID;
  }

  public static String label(String id) {
    return option(id).label;
  }

  public static String detail(String id) {
    return option(id).detail;
  }

  /** 진동 파형(밀리초). 호출자가 바꿔도 내부 값에 영향이 없도록 복사본을 돌려준다. */
  public static long[] pattern(String id) {
    return option(id).pattern.clone();
  }

  /** id 목록(테스트·순회용). */
  public static List<String> ids() {
    List<String> out = new ArrayList<>();
    for (Option o : OPTIONS) out.add(o.id);
    return Collections.unmodifiableList(out);
  }
}
