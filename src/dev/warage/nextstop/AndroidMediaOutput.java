// SPDX-License-Identifier: GPL-3.0-only
package dev.warage.nextstop;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioDeviceInfo;
import android.media.AudioFocusRequest;
import android.media.AudioManager;
import android.os.Build;
import android.view.KeyEvent;
import java.util.List;

/** 안드로이드 AudioManager로 미디어 정지 키 전송과 임시 오디오 포커스 폴백을 수행한다. */
final class AndroidMediaOutput implements MediaPause.Output {
  private final Context context;
  private AudioFocusRequest focusRequest;
  private boolean focused;

  AndroidMediaOutput(Context context) {
    this.context = context.getApplicationContext();
  }

  private AudioManager audio() {
    try {
      return (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
    } catch (RuntimeException e) {
      return null;
    }
  }

  @Override
  public boolean sendPauseKey() {
    AudioManager am = audio();
    if (am == null) return false;
    try {
      long now = android.os.SystemClock.uptimeMillis();
      am.dispatchMediaKeyEvent(new KeyEvent(now, now, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_PAUSE, 0));
      am.dispatchMediaKeyEvent(new KeyEvent(now, now, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_MEDIA_PAUSE, 0));
      return true;
    } catch (RuntimeException e) {
      return false;
    }
  }

  @Override
  public boolean requestTransientFocus() {
    AudioManager am = audio();
    if (am == null) return false;
    // v0.0.4: 이전 요청을 반납하지 않고 새 요청을 만들면 이전 AudioFocusRequest가 남는다.
    if (focused) abandonFocus();
    try {
      AudioAttributes attrs =
          new AudioAttributes.Builder()
              .setUsage(AudioAttributes.USAGE_MEDIA)
              .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
              .build();
      int result;
      if (Build.VERSION.SDK_INT >= 26) {
        focusRequest =
            new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                .setAudioAttributes(attrs)
                .setWillPauseWhenDucked(false)
                .build();
        result = am.requestAudioFocus(focusRequest);
      } else {
        result =
            am.requestAudioFocus(
                null, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT);
      }
      focused = result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED;
      return focused;
    } catch (RuntimeException e) {
      return false;
    }
  }

  @Override
  public void abandonFocus() {
    if (!focused) return;
    focused = false;
    AudioManager am = audio();
    if (am == null) return;
    try {
      if (Build.VERSION.SDK_INT >= 26 && focusRequest != null) {
        am.abandonAudioFocusRequest(focusRequest);
      } else {
        am.abandonAudioFocus(null);
      }
    } catch (RuntimeException ignored) {
    }
  }

  /**
   * v0.0.2: 지금 기기에서 음악·영상 소리가 나고 있는지. 정지 키를 보낸 뒤 실제로 멈췄는지
   * 확인하는 용도(AlightRunner). 판단할 수 없으면 false를 돌려준다.
   */
  public boolean isMusicActive() {
    AudioManager am = audio();
    if (am == null) return false;
    try {
      return am.isMusicActive();
    } catch (RuntimeException e) {
      return false;
    }
  }

  /**
   * v0.1.20: 음성 안내(TTS)가 지금 이어폰·헤드폰·블루투스 출력으로 나갈 수 있는지 — 새 권한 없이
   * AudioManager의 출력 장치만 본다(Android 11+ 패키지 가시성 선언도 필요 없음).
   *
   * <p>Android 13(API 33)+에서는 {@code getAudioDevicesForAttributes(USAGE_MEDIA)}로 "지금 미디어를
   * 재생하면 실제로 나갈 장치"를 묻는다(TTS 기본 오디오 속성도 USAGE_MEDIA). 그보다 오래된 기기에서는
   * {@code getDevices(GET_DEVICES_OUTPUTS)}로 연결된 출력 장치를 본다 — 이 경우 블루투스가 연결만 되고
   * 실제로는 스피커로 나갈 수도 있어 "연결된 장치 기준"이라는 한계를 설정 안내에 정직하게 적는다.
   * 조회가 실패하거나 목록을 못 얻으면 연결 없음(false)으로 본다(이어폰 전용 모드에서 조용히 말하지 않음).
   */
  public boolean personalAudioConnected() {
    AudioManager am = audio();
    if (am == null) return false;
    try {
      int[] types = null;
      if (Build.VERSION.SDK_INT >= 33) {
        types = Api33.mediaOutputTypes(am);
      }
      if (types == null) types = outputDeviceTypes(am);
      return VoiceRoute.anyPersonal(types);
    } catch (RuntimeException | LinkageError e) {
      return false;
    }
  }

  private static int[] outputDeviceTypes(AudioManager am) {
    AudioDeviceInfo[] devices = am.getDevices(AudioManager.GET_DEVICES_OUTPUTS);
    if (devices == null) return new int[0];
    int[] out = new int[devices.length];
    for (int i = 0; i < devices.length; i++) {
      out[i] = devices[i] == null ? 0 : devices[i].getType();
    }
    return out;
  }

  /** API 33+ 전용 호출을 따로 둬 오래된 ART에서 클래스 검증이 실패하지 않게 한다. */
  private static final class Api33 {
    static int[] mediaOutputTypes(AudioManager am) {
      AudioAttributes attrs =
          new AudioAttributes.Builder()
              .setUsage(AudioAttributes.USAGE_MEDIA)
              .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
              .build();
      List<AudioDeviceInfo> devices = am.getAudioDevicesForAttributes(attrs);
      if (devices == null || devices.isEmpty()) return null; // 라우팅을 못 얻으면 연결 장치 목록으로 폴백
      int[] out = new int[devices.size()];
      for (int i = 0; i < out.length; i++) {
        AudioDeviceInfo d = devices.get(i);
        out[i] = d == null ? 0 : d.getType();
      }
      return out;
    }
  }
}
