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
  private static float pendingRate = 1.0f;

  /** 설정(음성 안내 · 이어폰 전용)까지 확인하고 문구를 읽는다. 알림 흐름을 막지 않도록 메인 스레드에 올려 실행한다. */
  static void announce(Context context, String text) {
    announce(context, text, VoiceGuide.KIND_ALIGHT);
  }

  /**
   * v0.1.21: 알림 종류별 음성 안내 — 종류 토글(미리·환승역·하차)과 속도(0.8×·1.0×·1.3×)를 따른다.
   * 이어폰 전용 모드·기본 토글은 기존과 같다. 문구는 호출부에서 짧게 읽기 설정까지 마쳐 넘긴다.
   */
  static void announce(Context context, String text, int kind) {
    if (context == null || text == null || text.trim().isEmpty()) return;
    final boolean voiceGuideOn;
    final boolean earphoneOnly;
    final boolean kindOn;
    final float rate;
    try {
      voiceGuideOn = AlightSettings.parseBool(
          AlightRunner.prefText(context, AlightSettings.KEY_VOICE_GUIDE),
          AlightSettings.DEFAULT_VOICE_GUIDE);
      if (!voiceGuideOn) return;
      // v0.1.20: 이어폰·블루투스 연결 시에만 말하기(설정이 꺼져 있으면 기존처럼 항상 말한다).
      earphoneOnly = AlightSettings.parseBool(
          AlightRunner.prefText(context, AlightSettings.KEY_VOICE_EARPHONE_ONLY),
          AlightSettings.DEFAULT_VOICE_EARPHONE_ONLY);
      // v0.1.21: 알림 종류별 토글 — 미리 알림·환승역·하차 알림 각각 켜고 끌 수 있다(기본 모두 켜짐).
      boolean preOn = AlightSettings.parseBool(
          AlightRunner.prefText(context, AlightSettings.KEY_VOICE_PRE),
          AlightSettings.DEFAULT_VOICE_PRE);
      boolean transferOn = AlightSettings.parseBool(
          AlightRunner.prefText(context, AlightSettings.KEY_VOICE_TRANSFER),
          AlightSettings.DEFAULT_VOICE_TRANSFER);
      boolean alightOn = AlightSettings.parseBool(
          AlightRunner.prefText(context, AlightSettings.KEY_VOICE_ALIGHT),
          AlightSettings.DEFAULT_VOICE_ALIGHT);
      kindOn = VoiceGuide.allows(kind, preOn, transferOn, alightOn);
      rate = VoiceGuide.speechRate(AlightRunner.prefText(context, AlightSettings.KEY_VOICE_SPEED));
    } catch (RuntimeException ignored) {
      return;
    }
    if (!kindOn) return;
    final Context app = context.getApplicationContext() == null ? context : context.getApplicationContext();
    final String msg = text.trim();
    MAIN.post(
        new Runnable() {
          @Override
          public void run() {
            boolean personal = earphoneOnly && personalAudioConnected(app);
            if (!VoiceRoute.announceAllowed(voiceGuideOn, earphoneOnly, personal)) return;
            speak(app, msg, rate);
          }
        });
  }

  /**
   * v0.1.20: 설정의 [미리 듣기] — 음성 안내 토글·이어폰 전용 설정과 상관없이 사용자가 누른 자리에서
   * 항상 읽는다(스피커로 들어 보는 용도). TTS 엔진이 없으면 기존 안내처럼 조용히 생략한다.
   */
  static void preview(Context context, String text) {
    if (context == null || text == null || text.trim().isEmpty()) return;
    final Context app = context.getApplicationContext() == null ? context : context.getApplicationContext();
    final String msg = text.trim();
    // v0.1.21: 미리 듣기에는 현재 선택한 속도를 그대로 적용한다(토글·이어폰 설정은 무시).
    final float rate;
    try {
      rate = VoiceGuide.speechRate(AlightRunner.prefText(context, AlightSettings.KEY_VOICE_SPEED));
    } catch (RuntimeException e) {
      return;
    }
    MAIN.post(
        new Runnable() {
          @Override
          public void run() {
            speak(app, msg, rate);
          }
        });
  }

  /** 지금 미디어(TTS) 출력이 이어폰·블루투스로 나갈 수 있는지. 판단 실패는 false(말하지 않음). */
  private static boolean personalAudioConnected(Context app) {
    try {
      return new AndroidMediaOutput(app).personalAudioConnected();
    } catch (RuntimeException | LinkageError e) {
      return false;
    }
  }

  private static void speak(Context app, String msg) {
    speak(app, msg, 1.0f);
  }

  private static void speak(Context app, String msg, float rate) {
    try {
      float r = Math.max(0.5f, Math.min(2.0f, rate));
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
        pendingRate = r;
        MAIN.removeCallbacks(SHUTDOWN);
        MAIN.postDelayed(SHUTDOWN, IDLE_SHUTDOWN_MS);
        if (earlyDone[0]) onInit(t, earlyStatus[0]);
        return;
      }
      if (ready) {
        utter(msg, r);
      } else {
        // v0.1.19 감사 ②: 엔진이 아직 초기화 중일 때 새 문구가 오면 대기 문구만 바꾸고
        // 8초 유휴 타이머를 다시 잡지 않아, 초기화가 길면 문구가 사라질 수 있었습니다.
        pending = msg;
        pendingRate = r;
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
    float queuedRate = pendingRate;
    pending = null;
    if (queued != null) utter(queued, queuedRate);
  }

  private static void utter(String msg) {
    utter(msg, 1.0f);
  }

  private static void utter(String msg, float rate) {
    TextToSpeech t = engine;
    if (t == null) return;
    try {
      // v0.1.21: 설정한 속도(0.8×·1.0×·1.3×)를 발화 직전에 적용한다.
      t.setSpeechRate(Math.max(0.5f, Math.min(2.0f, rate)));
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
    pendingRate = 1.0f;
    if (t != null) {
      try {
        t.shutdown();
      } catch (RuntimeException ignored) {
      }
    }
  }
}
