// SPDX-License-Identifier: GPL-3.0-only
// NextStop — 영상/미디어 일시정지 제어 로직(순수 Java, 출력 장치는 인터페이스로 분리).
package dev.warage.nextstop;

/**
 * 하차 알림 때 재생 중인 영상·음악을 멈추는 순서:
 *
 * <ol>
 *   <li>{@code KEYCODE_MEDIA_PAUSE} 미디어 키 전송(가장 자연스럽게 일시정지),
 *   <li>그 키가 먹지 않으면 짧은 {@code AUDIOFOCUS_GAIN_TRANSIENT} 요청으로 다른 앱의 재생을 멈춤(폴백),
 *   <li>둘 다 실패하면 {@link Result#FAILED}로 정직하게 알린다.
 * </ol>
 *
 * 폴백으로 오디오 포커스를 잡은 경우 {@link #releaseFocus()}로 잠시 뒤 반납한다.
 */
public final class MediaPause {
  public enum Result { PAUSED_BY_KEY, PAUSED_BY_FOCUS, SKIPPED, FAILED }

  /** 실제 안드로이드 AudioManager 호출을 감싸는 출력 장치. */
  public interface Output {
    boolean sendPauseKey();
    boolean requestTransientFocus();
    void abandonFocus();
  }

  private final Output out;
  private boolean focusHeld;

  public MediaPause(Output out) {
    this.out = out;
  }

  /** 영상 일시정지 옵션에 따라 일시정지를 시도한다. 옵션이 꺼져 있으면 아무것도 하지 않는다. */
  public Result pause(boolean enabled) {
    if (!enabled) return Result.SKIPPED;
    if (out == null) return Result.FAILED;
    boolean keyOk;
    try {
      keyOk = out.sendPauseKey();
    } catch (RuntimeException e) {
      keyOk = false;
    }
    if (keyOk) return Result.PAUSED_BY_KEY;
    boolean focusOk;
    try {
      focusOk = out.requestTransientFocus();
    } catch (RuntimeException e) {
      focusOk = false;
    }
    if (focusOk) {
      focusHeld = true;
      return Result.PAUSED_BY_FOCUS;
    }
    return Result.FAILED;
  }

  /** 폴백으로 잡은 오디오 포커스를 반납한다(잡고 있지 않으면 아무 일도 없음). */
  public void releaseFocus() {
    if (!focusHeld) return;
    focusHeld = false;
    try {
      out.abandonFocus();
    } catch (RuntimeException ignored) {
    }
  }

  public boolean focusHeld() {
    return focusHeld;
  }

  /** 사용자에게 보여 줄 결과 문구. */
  public static String describe(Result r) {
    if (r == null) return "영상 일시정지: 결과 없음";
    switch (r) {
      case PAUSED_BY_KEY:
        return "영상 일시정지: 미디어 정지 키 전송";
      case PAUSED_BY_FOCUS:
        return "영상 일시정지: 오디오 포커스 일시 전환(폴백)";
      case SKIPPED:
        return "영상 일시정지: 옵션 꺼짐";
      default:
        return "영상 일시정지: 실패 — 재생 중인 앱에서 직접 멈춰 주세요";
    }
  }
}
