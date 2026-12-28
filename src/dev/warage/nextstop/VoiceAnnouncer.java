// SPDX-License-Identifier: GPL-3.0-only
// NextStop v0.1.18 — 하차 알림 음성 안내(TTS) 실행기. 새 권한 없음(기기의 TTS 엔진 사용).
package dev.warage.nextstop;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import java.util.Locale;

/**
 * v0.1.18: 설정 › 하차 알림 동작의 "음성 안내"가 켜져 있을 때만 {@link VoiceGuide} 문구를 기기의
 * TTS(TextToSpeech) 엔진으로 읽는다. 카카오지하철의 "이어폰 착용 시 음성 안내"에서 착안했다.
 *
 * <p>새 권한은 없다. TTS 엔진은 기기·ROM에 따라 없거나 한국어 데이터가 없을 수 있으므로
 * ① 바인딩 실패·언어 미지원·예외를 모두 조용히 무시하고(알림·진동에는 영향 없음), ② 엔진이 없으면
 * 기본 언어로 한 번 더 시도하고, ③ 마지막 발화 뒤 8초가 지나면 엔진을 정리(shutdown)해 자원을 놓는다.
 * 짧은 문구라 8초 안에 끝나며, 새 알림이 오면 대기열을 비우고(QUEUE_FLUSH) 최신 문구만 읽는다.
 */
final class VoiceAnnouncer {
  private VoiceAnnouncer() {}

  private static final long IDLE_SHUTDOWN_MS = 8000L;
  private static final Handler MAIN = new Handler(Looper.getMainLooper());
  private static final Runnable SHUTDOWN =
      new Runnable() {
        @Override
        public void run() {
          release();
        }
      };
  private static TextToSpeech engine;
  private static boolean ready;
  private static String pending;

  /** 설정(음성 안내)까지 확인하고 문구를 읽는다. 알림 흐름을 막지 않도록 메인 스레드에 올려 실행한다. */
  static void announce(Context context, String text) {
    if (context == null || text == null || text.trim().isEmpty()) return;
    try {
      if (!AlightSettings.parseBool(
          AlightRunner.prefText(context, AlightSettings.KEY_VOICE_GUIDE),
          AlightSettings.DEFAULT_VOICE_GUIDE)) {
        return;
      }
    } catch (RuntimeException ignored) {
      return;
    }
    final Context app = context.getApplicationContext() == null ? context : context.getApplicationContext();
    final String msg = text.trim();
    MAIN.post(
        new Runnable() {
          @Override
          public void run() {
            speak(app, msg);
          }
        });
  }

  private static void speak(Context app, String msg) {
    try {
      if (engine == null) {
        // v0.1.19 감사 ①: TTS 엔진이 하나도 없는 기기에서는 TextToSpeech 생성자가
        // initTts() 안에서 onInit(ERROR)를 **동기로** 불러 준다. 예전에는 holder[0]이 아직 null일 때
        // 콜백이 먼저 와 그냥 return 했고, 죽은 엔진을 8초 동안 쥐고 있었습니다(그사이 문구 유실).
        // 이제 생성자 안에서 이미 불렸는지(done) 기억했다가 생성 직후에 같은 초기화 처리를 합니다.
        final TextToSpeech[] holder = new TextToSpeech[1];
        final boolean[] earlyDone = new boolean[1];
        final int[] earlyStatus = new int[1];
        TextToSpeech t =
            new TextToSpeech(
                app,
                status -> {
                  TextToSpeech cur = holder[0];
                  if (cur == null) {
                    earlyDone[0] = true;
                    earlyStatus[0] = status;
                    return;
                  }
                  if (cur != engine) return;
                  onInit(cur, status);
                });
        holder[0] = t;
        engine = t;
        pending = msg;
        MAIN.removeCallbacks(SHUTDOWN);
        MAIN.postDelayed(SHUTDOWN, IDLE_SHUTDOWN_MS);
        if (earlyDone[0]) onInit(t, earlyStatus[0]);
        return;
      }
      if (ready) {
        utter(msg);
      } else {
        // v0.1.19 감사 ②: 엔진이 아직 초기화 중일 때 새 문구가 오면 대기 문구만 바꾸고
        // 8초 유휴 타이머를 다시 잡지 않아, 초기화가 길면 문구가 사라질 수 있었습니다.
        pending = msg;
        MAIN.removeCallbacks(SHUTDOWN);
        MAIN.postDelayed(SHUTDOWN, IDLE_SHUTDOWN_MS);
      }
    } catch (RuntimeException | LinkageError e) {
      release();
    }
  }

  private static void onInit(TextToSpeech cur, int status) {
    if (cur == null || cur != engine) return;
    if (status != TextToSpeech.SUCCESS) {
      release();
      return;
    }
    try {
      int lang = cur.setLanguage(Locale.KOREAN);
      if (lang < TextToSpeech.LANG_AVAILABLE) {
        lang = cur.setLanguage(Locale.getDefault());
      }
      if (lang < TextToSpeech.LANG_AVAILABLE) {
        release();
        return;
      }
      cur.setSpeechRate(1.0f);
    } catch (RuntimeException ignored) {
    }
    ready = true;
    String queued = pending;
    pending = null;
    if (queued != null) utter(queued);
  }

  private static void utter(String msg) {
    TextToSpeech t = engine;
    if (t == null) return;
    try {
      t.speak(msg, TextToSpeech.QUEUE_FLUSH, null, "nextstop_voice");
      MAIN.removeCallbacks(SHUTDOWN);
      MAIN.postDelayed(SHUTDOWN, IDLE_SHUTDOWN_MS);
    } catch (RuntimeException ignored) {
    }
  }

  private static void release() {
    MAIN.removeCallbacks(SHUTDOWN);
    TextToSpeech t = engine;
    engine = null;
    ready = false;
    pending = null;
    if (t != null) {
      try {
        t.shutdown();
      } catch (RuntimeException ignored) {
      }
    }
  }
}
