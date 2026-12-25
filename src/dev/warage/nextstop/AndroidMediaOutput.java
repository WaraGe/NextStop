// SPDX-License-Identifier: GPL-3.0-only
package dev.warage.nextstop;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioFocusRequest;
import android.media.AudioManager;
import android.os.Build;
import android.view.KeyEvent;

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
}
