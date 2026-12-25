// SPDX-License-Identifier: GPL-3.0-only
// NextStop — 다섯 가지 런처 아이콘 선택 규칙(순수 Java). PadFont/PadCTS의 5종 아이콘 전환과 같은 구조.
package dev.warage.nextstop;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 다섯 가지 런처 아이콘 변형. AndroidManifest.xml에 선언한 다섯 {@code <activity-alias>}와 1:1로
 * 대응하며, 전환은 새 별칭을 먼저 켜고 나머지를 끄는 순서로 해 런처에서 앱이 사라지는 순간이 없다.
 */
public final class IconChoice {
  public static final String PREFS = "ui";
  public static final String KEY = "icon";
  public static final String DEFAULT_ID = "classic";

  /** 선택 가능한 아이콘 한 개: id, 저장 이름(한국어), 별칭 클래스. */
  public static final class Option {
    public final String id;
    public final String label;
    public final String aliasClassName;

    Option(String id, String label, String aliasClassName) {
      this.id = id;
      this.label = label;
      this.aliasClassName = aliasClassName;
    }

    public String aliasSimpleName() {
      return aliasClassName.substring(aliasClassName.lastIndexOf('.') + 1);
    }

    /** 앱 안 상단 로고로 그리는 원형 비트맵 리소스 이름. */
    public String logoResName() {
      return "ic_launcher_" + id + "_round";
    }

    /** 아이콘 카드 미리보기 리소스 이름(drawable-nodpi). */
    public String previewResName() {
      return "ic_icon_preview_" + id;
    }
  }

  private static final Option[] OPTIONS = {
    new Option("classic", "클래식 스탑", "dev.warage.nextstop.LauncherClassic"),
    new Option("dark", "모노 다크", "dev.warage.nextstop.LauncherDark"),
    new Option("light", "미니멀 화이트", "dev.warage.nextstop.LauncherLight"),
    new Option("subway", "지하철 라인", "dev.warage.nextstop.LauncherSubway"),
    new Option("bus", "버스 · 시외", "dev.warage.nextstop.LauncherBus"),
  };

  private IconChoice() {}

  public static List<Option> options() {
    return Collections.unmodifiableList(Arrays.asList(OPTIONS));
  }

  public static boolean isValid(String id) {
    return find(id) != null;
  }

  public static Option find(String id) {
    if (id == null) return null;
    for (Option o : OPTIONS) if (o.id.equals(id)) return o;
    return null;
  }

  public static String normalize(String id) {
    return isValid(id) ? id : DEFAULT_ID;
  }

  public static Option option(String id) {
    return find(normalize(id));
  }

  public static String label(String id) {
    return option(id).label;
  }

  public static String aliasClassName(String id) {
    return option(id).aliasClassName;
  }

  public static String logoResName(String id) {
    return option(id).logoResName();
  }

  public static List<String> aliasClassNames() {
    List<String> names = new ArrayList<>();
    for (Option o : OPTIONS) names.add(o.aliasClassName);
    return names;
  }

  public static boolean isSelected(String aliasClassName, String selectedId) {
    return aliasClassName != null && aliasClassName.equals(aliasClassName(selectedId));
  }

  /** 선택에 따른 별칭별 활성 상태(정확히 하나만 true). */
  public static Map<String, Boolean> statesFor(String selectedId) {
    String chosen = aliasClassName(selectedId);
    Map<String, Boolean> states = new LinkedHashMap<>();
    for (Option o : OPTIONS) states.put(o.aliasClassName, o.aliasClassName.equals(chosen));
    return states;
  }

  /** 안전한 전환 순서: 선택한 별칭을 먼저 켜고, 나머지 넷을 나중에 끈다. */
  public static List<String> enableOrder(String selectedId) {
    String chosen = aliasClassName(selectedId);
    List<String> order = new ArrayList<>();
    order.add(chosen);
    for (Option o : OPTIONS) if (!o.aliasClassName.equals(chosen)) order.add(o.aliasClassName);
    return order;
  }

  public static String launcherDelayNote() {
    return "런처 아이콘 반영까지 몇 초 걸릴 수 있습니다.";
  }

  public static String switchNotice(String id) {
    return label(id) + " 아이콘으로 바꿨습니다. " + launcherDelayNote();
  }
}
