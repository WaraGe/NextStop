// SPDX-License-Identifier: GPL-3.0-only
// NextStop v0.1.32 — accordion open.*/help.* preference whitelist, pure Java.
package dev.warage.nextstop;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * v0.1.32 (PadCTS v1.3.11 · PayCal v0.5.4 · PadRemote v0.1.29 AccordionPrefs 패리티): 아코디언
 * 펼침 상태 키의 허용 목록과 타입 안전 읽기 규칙 하나. 펼침 상태는 공유 "ui" 저장소
 * ({@link GlassOpacity#PREFS})에 {@code open.<섹션>} 으로 저장한다 — {@link Views#disclosure}가
 * 쓰는 두 섹션({@code trip_details} · {@code trip_estimate})과 v0.1.32의 확인 기록 접이식
 * ({@code update_history})뿐이다. 예전 버전이 남긴 사라진 섹션 키·오타 키, 그리고 손상된
 * 저장소의 Boolean이 아닌 값은 정리 대상으로 돌려준다. 언어·테마·업데이트 pref는 건드리지 않는다.
 */
public final class AccordionPrefs {
  private AccordionPrefs() {}

  public static final String OPEN_PREFIX = "open.";
  public static final String HELP_PREFIX = "help.";

  /** 확인 기록 접이식의 섹션 이름(ui prefs 키 {@code open.update_history}). */
  public static final String UPDATE_HISTORY = "update_history";
  /**
   * v0.1.37: 기록 영역 3건 이상 압축의 펼침 상태 섹션 이름 — ui prefs 키 {@code open.update_records}
   * ({@link UpdateHistory#RECORDS_PREF_KEY}).
   */
  public static final String UPDATE_RECORDS = "update_records";

  /** 지금 화면이 그리는 아코디언 섹션 — Views.disclosure 두 곳 + update_history + update_records. */
  public static final String[] KEYS = {"trip_details", "trip_estimate", UPDATE_HISTORY, UPDATE_RECORDS};

  private static final List<String> KEY_LIST =
      Collections.unmodifiableList(java.util.Arrays.asList(KEYS));

  /** All known section keys (unmodifiable, 3 entries). */
  public static List<String> keys() {
    return KEY_LIST;
  }

  /** The stored preference name for one section — {@code open.<key>}. */
  public static String openPref(String key) {
    return OPEN_PREFIX + key;
  }

  /** True for a section key in the whitelist (case-sensitive, exact). */
  public static boolean isKnownKey(String key) {
    return key != null && KEY_LIST.contains(key);
  }

  /** True for a preference name that belongs to the accordion state space (open.* / help.*). */
  public static boolean isAccordionPref(String pref) {
    return pref != null && (pref.startsWith(OPEN_PREFIX) || pref.startsWith(HELP_PREFIX));
  }

  /**
   * True only for {@code open.<known key>} or {@code help.<known key>} — no extra prefix, no
   * whitespace, no empty section name.
   */
  public static boolean isKnownPref(String pref) {
    if (!isAccordionPref(pref)) return false;
    String key =
        pref.startsWith(OPEN_PREFIX)
            ? pref.substring(OPEN_PREFIX.length())
            : pref.substring(HELP_PREFIX.length());
    return isKnownKey(key);
  }

  /**
   * 정리해야 할 저장 키(정렬): {@code open.*}/{@code help.*} 중 허용 목록 밖 키(사라진 섹션·오타)와
   * 허용 목록 안이라도 저장 값이 Boolean이 아닌 키. 다른 설정(언어·테마·독·업데이트)은 절대 넣지 않는다.
   */
  public static List<String> staleKeys(Map<String, ?> all) {
    List<String> out = new ArrayList<>();
    if (all == null || all.isEmpty()) return out;
    for (Map.Entry<String, ?> e : all.entrySet()) {
      String k = e.getKey();
      if (!isAccordionPref(k)) continue;
      if (!isKnownPref(k) || !(e.getValue() instanceof Boolean)) out.add(k);
    }
    Collections.sort(out);
    return out;
  }

  /** Type-safe Boolean read: the stored Boolean, or {@code fallback} for missing/wrong-typed. */
  public static boolean bool(Map<String, ?> all, String pref, boolean fallback) {
    Object v = all == null ? null : all.get(pref);
    return v instanceof Boolean ? (Boolean) v : fallback;
  }
}
