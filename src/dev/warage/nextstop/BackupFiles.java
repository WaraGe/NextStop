// SPDX-License-Identifier: GPL-3.0-only
// NextStop v0.0.9 — 백업 JSON 파일(SAF 내보내기/불러오기) 도우미 · 순수 Java(Android 의존 없음).
package dev.warage.nextstop;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CharsetDecoder;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/**
 * v0.0.9: 백업 JSON을 <b>파일로 내보내기 / 파일에서 불러오기</b>할 때 쓰는 순수 Java 도우미.
 *
 * <p>Android 쪽({@code MainActivity})은 SAF(Storage Access Framework)의 {@code ACTION_CREATE_DOCUMENT} ·
 * {@code ACTION_OPEN_DOCUMENT}로 사용자가 고른 문서 URI만 읽고 쓰므로 저장소 권한을 하나도 요청하지
 * 않는다. 이 클래스는 기기에 독립적인 부분 — 제안 파일명({@code NextStop-backup-YYYYMMDD-HHmm.json}),
 * 파일 크기 상한({@link #MAX_FILE_BYTES} = 4MB), 상한을 넘는 파일을 끝까지 읽지 않고 거절하는
 * 스트림 읽기, 엄격한 UTF-8 디코딩 — 을 단위 테스트할 수 있게 따로 둔다.
 *
 * <p>불러온 텍스트는 그대로 {@link BackupCodec#parse(String)}에 넘긴다(schema·app·항목 검증, 2MB
 * 문자 상한, 짝 없는 서로게이트 정리는 모두 백업 코덱이 맡는다).
 */
public final class BackupFiles {
  private BackupFiles() {}

  /**
   * 파일에서 불러올 때 읽는 최대 바이트 수(4MB).
   *
   * <p>앱 상한을 꽉 채운 합법적인 자기 백업(노선 100개 × 경유지 60개 × 80자 + 메모 500자, 한글 UTF-8
   * 기준 약 1.7MB)보다 넉넉히 크게 잡아, 앱이 내보낸 백업 파일은 항상 다시 불러올 수 있게 한다.
   */
  public static final int MAX_FILE_BYTES = 4 * 1024 * 1024;

  public static final String PREFIX = "NextStop-backup-";
  public static final String SUFFIX = ".json";

  /** 내보내기 파일 선택 화면에 보여 주는 제안 파일명 형식(설명용 상수). */
  public static final String NAME_PATTERN = PREFIX + "YYYYMMDD-HHmm" + SUFFIX;

  private static final String STAMP_PATTERN = "yyyyMMdd-HHmm";

  /**
   * 화면·안내 문구용 상한 표기 — v1.0.0 최종 감사: {@link AppUpdater#formatBytes(long)}로 십진 단위
   * ({@code 4.19 MB})를 쓴다. 예전에는 4,194,304바이트를 "4MB"로 적어 실제 한도(4.19 MB)와
   * 앱의 다른 십진 표기(진행률·받기 기록·저장 공간 정리)와 어긋났다.
   */
  public static String limitLabel() {
    return AppUpdater.formatBytes(MAX_FILE_BYTES);
  }

  /**
   * 내보내기 파일의 제안 이름 {@code NextStop-backup-YYYYMMDD-HHmm.json}.
   * 시각은 {@code zone}(null이면 UTC) 기준이며 음수 시각은 0으로 본다.
   * v0.1.8: 17~18자리 같은 비정상 epoch도 {@link BackupStamp#MAX_AT_MS}(UTC+14에서도 9999-12-31 23:59)로
   * 제한해 파일명 날짜가 언제나 8자리 연도·4자리 분으로 끝나게 한다(예전에는 8자리 연도 파일명이 나왔다).
   */
  public static String suggestedName(long nowMs, TimeZone zone) {
    SimpleDateFormat f = new SimpleDateFormat(STAMP_PATTERN, Locale.US);
    f.setTimeZone(zone == null ? TimeZone.getTimeZone("UTC") : zone);
    return PREFIX + f.format(new Date(Math.min(BackupStamp.MAX_AT_MS, Math.max(0L, nowMs)))) + SUFFIX;
  }

  /** 파일 읽기 결과. ok=false면 code·message에 사람이 읽을 사유가 있다. */
  public static final class ReadResult {
    public final boolean ok;
    public final String text;
    public final String code;
    public final String message;

    private ReadResult(boolean ok, String text, String code, String message) {
      this.ok = ok;
      this.text = text == null ? "" : text;
      this.code = code == null ? "" : code;
      this.message = message == null ? "" : message;
    }

    static ReadResult ok(String text) {
      return new ReadResult(true, text, "", "");
    }

    static ReadResult error(String code, String message) {
      return new ReadResult(false, "", code, message);
    }
  }

  /**
   * 백업 파일 스트림을 최대 {@code maxBytes} 바이트까지 읽어 UTF-8 텍스트로 푼다.
   *
   * <p>상한을 넘는 파일은 나머지를 더 읽지 않고 곧바로 {@code too_large}로 거절한다(큰 파일을 메모리에
   * 다 올리지 않는다). 스트림은 닫지 않는다(호출자의 try-with-resources가 닫는다). 실패해도 예외를
   * 던지지 않고 {@link ReadResult}로 사유를 돌려준다.
   */
  public static ReadResult read(InputStream in, int maxBytes) {
    if (in == null) return ReadResult.error("io", "백업 파일을 열 수 없습니다. 다시 선택해 주세요.");
    if (maxBytes <= 0) return tooLarge();
    ByteArrayOutputStream out = new ByteArrayOutputStream(Math.min(64 * 1024, maxBytes));
    byte[] buf = new byte[16 * 1024];
    int zeroReads = 0;
    try {
      int n;
      while ((n = in.read(buf)) != -1) {
        if (n == 0) {
          // v0.1.2: 0바이트를 계속 돌려주는 깨진 스트림(문서 제공자 오류)에서 무한히 맴돌지 않는다.
          if (++zeroReads > 64) return ReadResult.error("io", "백업 파일을 읽지 못했습니다. 파일이 손상되었거나 접근이 끊겼습니다.");
          continue;
        }
        zeroReads = 0;
        if ((long) out.size() + (long) n > (long) maxBytes) return tooLarge();
        out.write(buf, 0, n);
      }
    } catch (IOException | RuntimeException e) {
      return ReadResult.error("io", "백업 파일을 읽지 못했습니다. 파일이 손상되었거나 접근이 끊겼습니다.");
    }
    return decode(out.toByteArray());
  }

  /**
   * v0.1.2: 파일 경로로 백업을 읽을 때의 가드. <b>심볼릭 링크</b>(다른 파일·장치를 가리키는 링크)와
   * 디렉터리·특수 파일(장치 · FIFO 등)은 거절한다 — 링크를 따라가면 4MB 상한 밖의 파일이나 끝나지
   * 않는 장치를 읽게 될 수 있다. SAF 문서 URI 경로는 ContentResolver가 링크를 해석하므로 이 함수를
   * 쓰지 않지만, 경로 기반 도구·테스트도 같은 상한과 규칙을 따른다.
   */
  public static ReadResult readFile(File file, int maxBytes) {
    if (file == null) return ReadResult.error("io", "백업 파일을 열 수 없습니다. 다시 선택해 주세요.");
    try {
      Path path = file.toPath();
      if (Files.isSymbolicLink(path)) {
        return ReadResult.error(
            "not_regular",
            "심볼릭 링크(다른 파일을 가리키는 링크)는 백업 파일로 읽지 않습니다. 실제 JSON 파일을 고르세요.");
      }
      if (!Files.exists(path, LinkOption.NOFOLLOW_LINKS)) {
        return ReadResult.error("io", "백업 파일을 열 수 없습니다. 다시 선택해 주세요.");
      }
      if (!Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS)) {
        return ReadResult.error("not_regular", "일반 파일이 아니어서 백업 파일로 읽을 수 없습니다.");
      }
      // v0.1.4: 확인과 열기 사이에 파일이 심볼릭 링크로 바뀌는 TOCTOU를 막도록 NOFOLLOW_LINKS로 연다.
      // 링크면 열기 자체가 IOException(ELOOP)으로 실패한다.
      try (InputStream in = Files.newInputStream(path, LinkOption.NOFOLLOW_LINKS)) {
        return read(in, maxBytes);
      } catch (IOException openFailed) {
        if (Files.isSymbolicLink(path)) {
          return ReadResult.error(
              "not_regular",
              "심볼릭 링크(다른 파일을 가리키는 링크)는 백업 파일로 읽지 않습니다. 실제 JSON 파일을 고르세요.");
        }
        throw openFailed;
      }
    } catch (IOException | RuntimeException e) {
      return ReadResult.error("io", "백업 파일을 읽지 못했습니다. 파일이 손상되었거나 접근이 끊겼습니다.");
    }
  }

  /** 파일 바이트를 엄격한 UTF-8로 풀고 비어 있는지(BOM·공백만 있는지) 확인한다. */
  public static ReadResult decode(byte[] bytes) {
    if (bytes == null || bytes.length == 0) return empty();
    String text;
    try {
      CharsetDecoder decoder =
          StandardCharsets.UTF_8
              .newDecoder()
              .onMalformedInput(CodingErrorAction.REPORT)
              .onUnmappableCharacter(CodingErrorAction.REPORT);
      text = decoder.decode(ByteBuffer.wrap(bytes)).toString();
    } catch (CharacterCodingException | RuntimeException e) {
      return ReadResult.error(
          "bad_encoding",
          "UTF-8 텍스트로 읽을 수 없는 파일입니다. NextStop에서 [파일로 내보내기]로 저장한 JSON 파일인지 확인하세요.");
    }
    // v0.1.3: BOM(U+FEFF)이 맨 앞이든 문서 중간이든, 여러 개든 빈 내용 판정에서는 모두 무시한다.
    // 예전에는 맨 앞 BOM 하나만 떼고 trim 했으므로 BOM 두 개·BOM+공백만 있는 파일이 "비어 있음"이 아니라
    // JSON 구문 오류로 보였다.
    if (isBlankIgnoringBom(text)) return empty();
    return ReadResult.ok(text);
  }

  /** v0.1.3: 모든 U+FEFF를 뺀 나머지가 공백뿐인지. null·빈 문자열도 true. v0.1.4: 저장소 복구 검사에서도 쓴다. v0.1.5: U+2028·U+2029(줄·문단 구분자)도 공백으로 본다. */
  public static boolean isBlankIgnoringBom(String text) {
    if (text == null) return true;
    for (int i = 0; i < text.length(); i++) {
      char ch = text.charAt(i);
      if (ch == '\uFEFF' || ch <= ' ') continue; // BOM과 String.trim()이 지우는 제어·공백 글자
      if (Character.isWhitespace(ch)) continue; // U+2028(U+2029 포함) 같은 줄·문단 구분자
      return false;
    }
    return true;
  }

  private static ReadResult empty() {
    return ReadResult.error("empty", "선택한 파일이 비어 있습니다. NextStop 백업 JSON 파일인지 확인하세요.");
  }

  private static ReadResult tooLarge() {
    return ReadResult.error(
        "too_large",
        "백업 파일이 너무 큽니다 (최대 " + limitLabel() + "). NextStop에서 내보낸 백업 파일인지 확인하세요.");
  }
}
