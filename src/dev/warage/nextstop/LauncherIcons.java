// SPDX-License-Identifier: GPL-3.0-only
package dev.warage.nextstop;

import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import java.util.List;

/**
 * 선택한 런처 아이콘을 다섯 개의 manifest {@code <activity-alias>}로 적용한다.
 *
 * <p>별칭 컴포넌트만 {@link PackageManager#DONT_KILL_APP}으로 토글해서 MainActivity의 태스크와
 * 포그라운드 서비스·단축어 트리거 서버가 끊기지 않는다. 새 별칭을 먼저 켜고 나머지를 나중에 끈다.
 */
final class LauncherIcons {
  static final class Result {
    final boolean ok;
    final String error;

    Result(boolean ok, String error) {
      this.ok = ok;
      this.error = error;
    }
  }

  private LauncherIcons() {}

  private static SharedPreferences prefs(Context c) {
    return c.getSharedPreferences(IconChoice.PREFS, Context.MODE_PRIVATE);
  }

  static String selected(Context c) {
    try {
      // v0.1.3: typed getString 대신 getAll() 스냅샷 + SafePrefs(타입이 어긋나면 기본 아이콘).
      return IconChoice.normalize(
          SafePrefs.of(prefs(c).getAll()).getString(IconChoice.KEY, null));
    } catch (RuntimeException e) {
      return IconChoice.DEFAULT_ID;
    }
  }

  static boolean hasSavedChoice(Context c) {
    try {
      return prefs(c).contains(IconChoice.KEY);
    } catch (RuntimeException e) {
      return false;
    }
  }

  static Result apply(Context c, String id) {
    final String chosen = IconChoice.normalize(id);
    final PackageManager pm;
    try {
      pm = c.getPackageManager();
    } catch (RuntimeException e) {
      return new Result(false, message(e));
    }
    if (pm == null) return new Result(false, "패키지 관리자를 사용할 수 없습니다.");
    final String pkg = c.getPackageName();
    final List<String> order = IconChoice.enableOrder(chosen);
    boolean chosenEnabled = false;
    String disableError = null;
    for (String alias : order) {
      final boolean enable = IconChoice.isSelected(alias, chosen);
      final int state =
          enable
              ? PackageManager.COMPONENT_ENABLED_STATE_ENABLED
              : PackageManager.COMPONENT_ENABLED_STATE_DISABLED;
      try {
        pm.setComponentEnabledSetting(new ComponentName(pkg, alias), state, PackageManager.DONT_KILL_APP);
        if (enable) chosenEnabled = true;
      } catch (RuntimeException e) {
        if (enable) {
          // 새 별칭을 못 켰으면 기존 아이콘을 그대로 둔다(런처 아이콘이 사라지지 않게).
          return new Result(false, "아이콘 전환 실패: " + message(e));
        }
        if (disableError == null) disableError = message(e);
      }
    }
    if (!chosenEnabled) return new Result(false, "아이콘을 켜지 못했습니다.");
    String saveError = null;
    try {
      prefs(c).edit().putString(IconChoice.KEY, chosen).apply();
    } catch (RuntimeException e) {
      saveError = message(e);
    }
    if (disableError != null) return new Result(false, "이전 아이콘을 끄지 못했습니다: " + disableError);
    if (saveError != null) return new Result(false, "아이콘 선택을 저장하지 못했습니다: " + saveError);
    return new Result(true, null);
  }

  /** 저장된 선택이 시스템 상태와 어긋났을 때만 조용히 다시 맞춘다(첫 설치에는 아무 일도 안 함). */
  static void sync(Context c) {
    if (!hasSavedChoice(c)) return;
    final String chosen = selected(c);
    final PackageManager pm;
    try {
      pm = c.getPackageManager();
    } catch (RuntimeException e) {
      return;
    }
    if (pm == null) return;
    final String pkg = c.getPackageName();
    for (String alias : IconChoice.aliasClassNames()) {
      final boolean desired = IconChoice.isSelected(alias, chosen);
      final int want =
          desired
              ? PackageManager.COMPONENT_ENABLED_STATE_ENABLED
              : PackageManager.COMPONENT_ENABLED_STATE_DISABLED;
      try {
        ComponentName cn = new ComponentName(pkg, alias);
        if (pm.getComponentEnabledSetting(cn) != want) {
          pm.setComponentEnabledSetting(cn, want, PackageManager.DONT_KILL_APP);
        }
      } catch (RuntimeException ignored) {
      }
    }
  }

  private static String message(Throwable t) {
    return t.getMessage() == null ? t.toString() : t.getMessage();
  }
}
