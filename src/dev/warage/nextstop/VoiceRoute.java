// SPDX-License-Identifier: GPL-3.0-only
// NextStop v0.1.20 — 음성 안내를 이어폰·블루투스로만 들을지 판단하는 규칙 · 순수 Java(Android 의존 없음).
package dev.warage.nextstop;

/**
 * v0.1.20 자체 벤치마크 발굴: 음성 안내 <b>이어폰·블루투스 전용 모드</b>의 판정 규칙.
 *
 * <p>카카오지하철은 "이어폰으로 음악을 들으며 잠들어도 목적지를 놓치지 않도록" 하차 알림을 제공하며
 * 이어폰 착용 시 음성으로 안내한다. 스피커로 갑자기 말이 나오면 주변 사람에게 방해가 되므로, 설정에서
 * <b>"이어폰·블루투스 연결 시에만 말하기"</b>를 켜면 실제 출력이 개인용 오디오 장치(유선 이어폰·헤드셋,
 * 블루투스 A2DP/SCO, BLE 헤드셋, USB 헤드셋, 보청기 등)일 때만 읽는다.
 *
 * <p>Android {@code AudioDeviceInfo.getType()} 상수를 그대로 숫자로 옮겨 두어(Android 의존 없이) JVM
 * 테스트가 장치 종류 조합을 그대로 검증한다. 새 권한은 필요 없다 — 출력 장치 목록 조회
 * ({@code AudioManager.getDevices}/{@code getAudioDevicesForAttributes})는 권한이 없다.
 *
 * <ul>
 *   <li>{@link #isPersonalAudioType(int)} — 이어폰·헤드폰·블루투스로 볼 장치 종류인지(휴대폰 스피커·HDMI·
 *       독 스피커·라인 출력은 아님).</li>
 *   <li>{@link #anyPersonal(int[])} — 지금 라우팅/연결된 출력 중 개인용 장치가 하나라도 있는지.</li>
 *   <li>{@link #announceAllowed(boolean, boolean, boolean)} — 음성 안내 설정·이어폰 전용 설정·연결 여부로
 *       지금 말할지. 판단할 수 없으면(연결 여부 false) 이어폰 전용 모드에서는 말하지 않는다(정직한 기본).</li>
 * </ul>
 */
public final class VoiceRoute {
  private VoiceRoute() {}

  // android.media.AudioDeviceInfo 의 TYPE_* 상수와 같은 값(순수 Java라 숫자로 둔다).
  public static final int TYPE_BUILTIN_SPEAKER = 2;
  public static final int TYPE_WIRED_HEADSET = 3;
  public static final int TYPE_WIRED_HEADPHONES = 4;
  public static final int TYPE_LINE_ANALOG = 5;
  public static final int TYPE_LINE_DIGITAL = 6;
  public static final int TYPE_BLUETOOTH = 7;
  public static final int TYPE_BLUETOOTH_A2DP = 8;
  public static final int TYPE_HDMI = 9;
  public static final int TYPE_USB_DEVICE = 11;
  public static final int TYPE_USB_HEADSET = 22;
  public static final int TYPE_HEARING_AID = 23;
  public static final int TYPE_BLE_HEADSET = 26;
  public static final int TYPE_BLE_SPEAKER = 27;
  public static final int TYPE_BLE_BROADCAST = 30;

  /**
   * 이어폰·헤드폰·블루투스로 볼 출력 장치 종류인가.
   *
   * <p>포함: 유선 헤드셋·헤드폰, 블루투스(A2DP · 구형 BLUETOOTH), USB 헤드셋, 보청기, BLE 헤드셋,
   * BLE 스피커(블루투스 출력). 제외: 내장 스피커, HDMI, USB 일반 장치(독·스피커), 라인 출력(aux),
   * BLE 브로드캐스트(보조 청취 방송)와 모르는 값(0 포함).
   */
  public static boolean isPersonalAudioType(int type) {
    switch (type) {
      case TYPE_WIRED_HEADSET:
      case TYPE_WIRED_HEADPHONES:
      case TYPE_BLUETOOTH:
      case TYPE_BLUETOOTH_A2DP:
      case TYPE_USB_HEADSET:
      case TYPE_HEARING_AID:
      case TYPE_BLE_HEADSET:
      case TYPE_BLE_SPEAKER:
        return true;
      default:
        return false;
    }
  }

  /** 출력 장치 종류 목록 중 개인용(이어폰·블루투스) 장치가 하나라도 있는지. null/빈 배열은 false. */
  public static boolean anyPersonal(int[] types) {
    if (types == null) return false;
    for (int t : types) {
      if (isPersonalAudioType(t)) return true;
    }
    return false;
  }

  /**
   * 지금 음성 안내를 말해도 되는지: 음성 안내가 켜져 있고, 이어폰 전용 모드가 꺼져 있거나 개인용 출력이
   * 연결되어 있을 때만. 이어폰 전용 모드에서 연결을 확인할 수 없으면(음성 안내는 하지 않음) 정직하게 false.
   */
  public static boolean announceAllowed(boolean voiceGuideOn, boolean earphoneOnly, boolean personalAudioConnected) {
    if (!voiceGuideOn) return false;
    if (!earphoneOnly) return true;
    return personalAudioConnected;
  }

  /** 설정 화면의 "지금 오디오 출력" 한 줄. */
  public static String outputStatus(boolean personalAudioConnected) {
    return personalAudioConnected
        ? "지금 오디오 출력: 이어폰·블루투스 연결됨"
        : "지금 오디오 출력: 이어폰·블루투스 연결 없음(기기 스피커)";
  }
}
