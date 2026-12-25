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
  /** v0.0.2: 마지막 pause()가 미디어 정지 키를 보내고 돌아왔는지. */
  private boolean keyPaused;

  public MediaPause(Output out) {
    this.out = out;
  }

  /**
   * 영상 일시정지 옵션에 따라 일시정지를 시도한다. 옵션이 꺼져 있으면 아무것도 하지 않는다.
   *
   * <p>v0.0.4: 호출할 때마다 이전 호출의 상태(정지 키 전송 여부·잡고 있던 포커스)를 먼저
   * 정리한다. 예전에는 pause(true)가 정지 키를 보낸 뒤 pause(false)를 불러도 {@code keyPaused}가
   * 남아, 뒤이은 {@link #confirmPausedAfterKey(boolean)}가 실제로는 보내지도 않은 정지 키를
   * 확인한 것처럼 오디오 포커스를 잡았다.
   */
  public Result pause(boolean enabled) {
    keyPaused = false;
    if (focusHeld) releaseFocus();
    if (!enabled) return Result.SKIPPED;
    if (out == null) return Result.FAILED;
    boolean keyOk;
    try {
      keyOk = out.sendPauseKey();
    } catch (RuntimeException e) {
      keyOk = false;
    }
    if (keyOk) {
      keyPaused = true;
      return Result.PAUSED_BY_KEY;
    }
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

  /** v0.0.2: 정지 키를 보낸 뒤 실제로 멈췄는지 확인하기 위한 상태. */
  public boolean keyPaused() {
    return keyPaused;
  }

  /**
   * v0.0.2 — 정지 키가 실제로 먹었는지 사후 확인한다.
   *
   * <p>{@code AudioManager.dispatchMediaKeyEvent()}는 반환값이 없어서 정지 키를 "보냈다"는 것만으로는
   * 재생이 멈췄는지 알 수 없다(키를 무시하는 앱에서는 조용히 아무 일도 일어나지 않는다). 그래서
   * {@link #pause(boolean)}가 {@link Result#PAUSED_BY_KEY}를 돌려준 뒤 잠깐(약 450ms) 있다가
   * 호출자가 "아직 소리가 재생 중인가"를 확인해 이 메서드를 부른다. 아직 재생 중이면 그제야
   * {@code AUDIOFOCUS_GAIN_TRANSIENT} 폴백을 요청한다.
   *
   * @return {@link Result#PAUSED_BY_KEY} 재생이 이미 멈춤(폴백 불필요), {@link Result#PAUSED_BY_FOCUS}
   *     폴백 포커스를 잡음, {@link Result#FAILED} 아직 재생 중인데 포커스도 거절됨, {@link Result#SKIPPED}
   *     정지 키를 보낸 적이 없음
   */
  public Result confirmPausedAfterKey(boolean stillAudible) {
    if (!keyPaused) return Result.SKIPPED;
    if (!stillAudible) return Result.PAUSED_BY_KEY;
    if (focusHeld) return Result.PAUSED_BY_FOCUS;
    boolean focusOk;
    try {
      focusOk = out != null && out.requestTransientFocus();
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
