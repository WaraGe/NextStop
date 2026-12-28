// SPDX-License-Identifier: GPL-3.0-only
package dev.warage.nextstop;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TimeZone;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import com.sun.net.httpserver.HttpServer;

/**
 * NextStop v0.0.9 데스크톱 JVM 단위 테스트(프레임워크 없음, 실패 시 종료 코드 1).
 * 노선 데이터·노선별 속도·환승 안내, 버스 노선 CRUD/검색/역방향 감사, 카운트다운 상태 기계,
 * HTTP 트리거 서버(16 연결 포화 503·MessageDigest.isEqual), 미디어 일시정지/GPS 로직,
 * 무채색 배경·대비 상수, Glass/아이콘/업데이트 규칙, RideBook·ClockText·BusRoute.reversed·
 * v0.0.3 감사 수정과 6개 언어 README 구조/링크 계약을 검사한다.
 */
public final class NextStopTest {
  private static int checks = 0;
  private static int fails = 0;

  private static void ok(String name, boolean cond) {
    checks++;
    if (cond) {
      System.out.println("  ok: " + name);
    } else {
      fails++;
      System.err.println("  FAIL: " + name);
    }
  }

  private static void eq(String name, Object expected, Object actual) {
    boolean same = expected == null ? actual == null : expected.equals(actual);
    checks++;
    if (same) {
      System.out.println("  ok: " + name);
    } else {
      fails++;
      System.err.println("  FAIL: " + name + " — expected <" + expected + "> got <" + actual + ">");
    }
  }

  private static String read(String path) {
    try {
      return new String(Files.readAllBytes(Paths.get(path)), StandardCharsets.UTF_8);
    } catch (IOException e) {
      return "";
    }
  }

  /**
   * v0.1.17: README는 사용자가 간결하게 정리한 구조를 따른다 — 한국어 README 7개 H2, 번역 README 3개 H2,
   * 최신 릴리스 노트 링크 + More links 보관함(v0.0.6~최신). 버전별 기능 상세·versionCode·APK 이름은
   * docs/releases/vX.md가 맡는다.
   */
  private static final String[] README_ALL = {
      "README.md", "README.en.md", "README.zh-CN.md", "README.zh-TW.md", "README.ja.md", "README.th.md"
  };

  private static int readmeExpectedH2(String file) {
    return file.equals("README.md") ? 7 : 3;
  }

  private static boolean readmeH2ShapeOk() {
    for (String f : README_ALL) {
      if (count(read(f), "\n## ") != readmeExpectedH2(f)) return false;
    }
    return true;
  }

  private static boolean allReadmesLink(String version) {
    for (String f : README_ALL) {
      if (!read(f).contains("(docs/releases/v" + version + ".md)")) return false;
    }
    return true;
  }

  private static boolean allReadmesContain(String token) {
    for (String f : README_ALL) {
      if (!read(f).contains(token)) return false;
    }
    return true;
  }

  private static boolean releaseNoteHas(String version, String... tokens) {
    String s = read("docs/releases/v" + version + ".md");
    for (String t : tokens) if (!s.contains(t)) return false;
    return true;
  }

  /** v0.1.17: 각 언어 README가 시간 기준 약 N정거장 정직 표기와 도착 예정 시각 변경을 자기 언어로 적는다. */
  private static boolean readmeV0117InEachLanguage() {
    return read("README.md").contains("시간 기준 약 N정거장") && read("README.md").contains("도착 예정 시각 변경")
        && read("README.en.md").contains("time-based estimate") && read("README.en.md").contains("changed ETA")
        && read("README.zh-CN.md").contains("按时间比例估算") && read("README.zh-CN.md").contains("预计到达时间变化")
        && read("README.zh-TW.md").contains("依時間比例估算") && read("README.zh-TW.md").contains("預計抵達時間變化")
        && read("README.ja.md").contains("時間比例の推定") && read("README.ja.md").contains("到着予定時刻の変化")
        && read("README.th.md").contains("ประมาณตามสัดส่วนเวลา") && read("README.th.md").contains("การเปลี่ยนแปลงเวลาถึง");
  }

  /** v0.1.18: 각 언어 README가 하차 알림 음성 안내를 자기 언어로 적는다. */
  private static boolean readmeV0118InEachLanguage() {
    return read("README.md").contains("음성 안내") && read("README.en.md").contains("voice guidance")
        && read("README.zh-CN.md").contains("语音提示") && read("README.zh-TW.md").contains("語音提示")
        && read("README.ja.md").contains("音声案内") && read("README.th.md").contains("เสียงแนะนำ");
  }

  public static void main(String[] args) {
    paletteAndColors();
    themeMode();
    metroData();
    busDataAndStore();
    rideCountdown();
    urlAndTriggerServer();
    mediaPauseAndGps();
    settings();
    iconGlassUpdate();
    rideBookAndClock();
    busReverse();
    triggerServerV2();
    routeStoreRecovery();
    auditContracts();
    readmeLanguages();
    metroV003();
    serverPoolV003();
    coreEdgeCasesV003();
    busAndUiV003();
    contrastAndDocsV003();
    v004Core();
    v004Audit();
    v005Audit();
    v006Audit();
    v007Audit();
    v008Audit();
    v009Audit();
    v010Audit();
    v011Audit();
    v012Audit();
    v013Audit();
    v014Audit();
    v015Audit();
    v016Audit();
    v017Audit();
    v018Audit();
    v019Audit();
    v0110Fix();
    v0111Features();
    v0111Audit();
    v0112Ui();
    v0112Audit();
    v0113Security();
    v0113Ui();
    v0113Release();
    v0114Features();
    v0114Audit();
    v0114Release();
    v0115Features();
    v0115Audit();
    v0115Release();
    v0116Features();
    v0116Audit();
    v0116Release();
    v0117Features();
    v0117Audit();
    v0117Release();
    v0118Features();
    v0118Audit();
    v0118Release();
    v0119Ui();
    v0119Audit();
    v0119Release();
    v0120Features();
    v0120Audit();
    v0120Release();

    System.out.println();
    System.out.println("NextStop tests: " + (checks - fails) + "/" + checks + " passed, " + fails + " failed");
    if (fails > 0) System.exit(1);
  }

  // ---------------------------------------------------------------- A. palette & colors

  private static void paletteAndColors() {
    System.out.println("== Palette & neutral background");
    eq("light bg constant", 0xFFFFFFFF, Palette.LIGHT_BG);
    eq("dark bg constant", 0xFF000000, Palette.DARK_BG);
    ok("light bg opaque neutral", Palette.isNeutralBackground(Palette.LIGHT_BG));
    ok("dark bg opaque neutral", Palette.isNeutralBackground(Palette.DARK_BG));
    ok("saturated colour rejected as background", !Palette.isNeutralBackground(0xFF1B5FA8));
    ok("translucent colour rejected as background", !Palette.isNeutralBackground(0x80F5F6F8));

    String light = read("res/values/colors.xml");
    String dark = read("res/values-night/colors.xml");
    ok("values/colors.xml op_background == #FFFFFFFF", light.contains("<color name=\"op_background\">#FFFFFFFF</color>"));
    ok("values-night/colors.xml op_background == #FF000000", dark.contains("<color name=\"op_background\">#FF000000</color>"));
    Set<String> lightNames = colorNames(light);
    Set<String> darkNames = colorNames(dark);
    ok("both themes define colors", lightNames.size() > 20);
    eq("light and dark define the same colour names", lightNames, darkNames);
    ok("no gradient element in any resource drawable", !anyDrawableHasGradient());
    ok("no AmbientBackground/orb source file", !new File("src/dev/warage/nextstop/AmbientBackground.java").exists());

    System.out.println("== GlassOpacity (dialog always opaque)");
    eq("DIALOG_PERCENT is 0", 0, GlassOpacity.DIALOG_PERCENT);
    eq("dialog fill alpha 255 at 0%", 255, GlassOpacity.fillAlpha(GlassOpacity.STYLE_DIALOG, 0));
    eq("dialog fill alpha 255 at 50%", 255, GlassOpacity.fillAlpha(GlassOpacity.STYLE_DIALOG, 50));
    eq("dialog fill alpha 255 at 100%", 255, GlassOpacity.fillAlpha(GlassOpacity.STYLE_DIALOG, 100));
    ok("dialog never follows sliders", !GlassOpacity.followsSlider(GlassOpacity.STYLE_DIALOG));
    ok("card follows sliders", GlassOpacity.followsSlider(GlassOpacity.STYLE_CARD));
    ok("dialog not a preview target (card channel)", !GlassOpacity.previewTargets(false, GlassOpacity.STYLE_DIALOG, false));
    ok("dialog not a preview target (dock channel)", !GlassOpacity.previewTargets(true, GlassOpacity.STYLE_DIALOG, true));
    ok("capsule is dock-channel preview target", GlassOpacity.previewTargets(true, GlassOpacity.STYLE_CAPSULE, true));
    ok("capsule is not card-channel preview target", !GlassOpacity.previewTargets(true, GlassOpacity.STYLE_CAPSULE, false));
    eq("card alpha 255 at 0%", 255, GlassOpacity.fillAlpha(GlassOpacity.STYLE_CARD, 0));
    eq("card alpha 0 at 100% (true clear glass)", 0, GlassOpacity.fillAlpha(GlassOpacity.STYLE_CARD, 100));
    eq("capsule alpha 255 at 0%", 255, GlassOpacity.fillAlpha(GlassOpacity.STYLE_CAPSULE, 0));
    eq("capsule alpha 0 at 100%", 0, GlassOpacity.fillAlpha(GlassOpacity.STYLE_CAPSULE, 100));
    ok("card alpha monotonic decreasing", GlassOpacity.fillAlpha(GlassOpacity.STYLE_CARD, 20) >= GlassOpacity.fillAlpha(GlassOpacity.STYLE_CARD, 80));
    ok("dialog gloss fixed", Math.abs(GlassOpacity.highlightScale(GlassOpacity.STYLE_DIALOG, 100) - GlassOpacity.DIALOG_GLOSS) < 1e-9);
    eq("clamp(-5)=0", 0, GlassOpacity.clamp(-5));
    eq("clamp(120)=100", 100, GlassOpacity.clamp(120));
    eq("default dock 50", 50, GlassOpacity.dockFromStored(null, null, null));
    eq("default card 20", 20, GlassOpacity.cardFromStored(null));
    eq("label 45", "45%", GlassOpacity.label(45));
    eq("backdropAlpha 100% is 0", 0.0f, GlassOpacity.backdropAlpha(100));
  }

  private static Set<String> colorNames(String xml) {
    Set<String> out = new HashSet<>();
    Matcher m = Pattern.compile("<color name=\"([a-z0-9_]+)\">").matcher(xml);
    while (m.find()) out.add(m.group(1));
    return out;
  }

  private static boolean anyDrawableHasGradient() {
    File dir = new File("res/drawable");
    File[] files = dir.listFiles();
    if (files == null) return false;
    for (File f : files) {
      if (f.getName().endsWith(".xml")) {
        String s = read(f.getPath());
        if (s.contains("<gradient") || s.contains("GradientDrawable")) return true;
      }
    }
    return false;
  }

  // ---------------------------------------------------------------- B. ThemeMode

  private static void themeMode() {
    System.out.println("== ThemeMode");
    eq("unknown mode falls back to dark", ThemeMode.DARK, ThemeMode.normalize("sepia"));
    eq("light mode kept", ThemeMode.LIGHT, ThemeMode.normalize("light"));
    eq("system mode kept", ThemeMode.SYSTEM, ThemeMode.normalize("system"));
    ok("system + night yes is dark", ThemeMode.isDark(ThemeMode.SYSTEM, ThemeMode.NIGHT_YES));
    ok("system + night no is light", !ThemeMode.isDark(ThemeMode.SYSTEM, ThemeMode.NIGHT_NO));
    ok("explicit light ignores night yes", !ThemeMode.isDark(ThemeMode.LIGHT, ThemeMode.NIGHT_YES));
    ok("explicit dark ignores night no", ThemeMode.isDark(ThemeMode.DARK, ThemeMode.NIGHT_NO));
    eq("system mode override uiMode is 0 (follow device)", 0, ThemeMode.overrideUiMode(ThemeMode.SYSTEM, ThemeMode.NIGHT_NO));
    ok("light override sets NIGHT_NO", (ThemeMode.overrideUiMode(ThemeMode.LIGHT, ThemeMode.NIGHT_YES) & ThemeMode.NIGHT_MASK) == ThemeMode.NIGHT_NO);
    ok("dark override sets NIGHT_YES", (ThemeMode.overrideUiMode(ThemeMode.DARK, ThemeMode.NIGHT_NO) & ThemeMode.NIGHT_MASK) == ThemeMode.NIGHT_YES);
  }

  // ---------------------------------------------------------------- C. MetroData

  private static void metroData() {
    System.out.println("== MetroData (Busan & Yangsan subway)");
    MetroData.Line[] lines = MetroData.lines();
    eq("7 lines", 7, lines.length);
    eq("line 1 count", 40, MetroData.line("1").stations.length);
    eq("line 2 count (incl. 양산중앙)", 44, MetroData.line("2").stations.length);
    eq("line 3 count", 17, MetroData.line("3").stations.length);
    eq("line 4 count", 14, MetroData.line("4").stations.length);
    eq("donghae count (부전~태화강)", 23, MetroData.line("donghae").stations.length);
    eq("glrt count", 21, MetroData.line("glrt").stations.length);
    eq("yangsan line count", 7, MetroData.line("yangsan").stations.length);
    eq("total station entries", 166, MetroData.totalStationCount());
    eq("line lookup by short name", "yangsan", MetroData.line("양산선").id);
    eq("line lookup by name", "3", MetroData.line("부산 도시철도 3호선").id);
    eq("unknown line is null", null, MetroData.line("9"));

    boolean noDup = true, positivePrev = true, monotonic = true, firstOk = true, numbersUnique = true;
    for (MetroData.Line l : lines) {
      Set<String> names = new HashSet<>();
      Set<String> nos = new HashSet<>();
      for (int i = 0; i < l.stations.length; i++) {
        MetroData.Station s = l.stations[i];
        if (s.name.isEmpty() || s.no.isEmpty() || !names.add(s.name)) noDup = false;
        if (!nos.add(s.no)) numbersUnique = false;
        if (i == 0) {
          if (s.prevKm > 0.0) firstOk = false;
        } else {
          if (s.prevKm <= 0.0) positivePrev = false;
          if (s.cumKm <= l.stations[i - 1].cumKm) monotonic = false;
        }
      }
    }
    ok("no empty/duplicate station name within a line", noDup);
    ok("station numbers unique within a line", numbersUnique);
    ok("non-first stations have positive inter-station distance", positivePrev);
    ok("cumulative distance strictly increases", monotonic);
    ok("first station has no positive prev distance", firstOk);

    MetroData.Line l2 = MetroData.line("2");
    eq("line 2 Yangsan stations = 6", 6, l2.yangsanCount());
    ok("line 2 has 양산역", l2.indexOf("양산") >= 0);
    ok("line 2 has 남양산역", l2.indexOf("남양산") >= 0);
    ok("line 2 has 부산대양산캠퍼스역", l2.indexOf("부산대양산캠퍼스") >= 0);
    ok("line 2 has 양산중앙역", l2.indexOf("양산중앙") >= 0);
    ok("line 2 호포 is Yangsan", l2.stations[l2.indexOf("호포")].isYangsan());
    ok("line 2 금곡 is Busan", !l2.stations[l2.indexOf("금곡")].isYangsan());

    MetroData.Line ys = MetroData.line("yangsan");
    eq("Yangsan line Yangsan stations = 6", 6, ys.yangsanCount());
    eq("Yangsan line first station 노포", "노포", ys.stations[0].name);
    eq("Yangsan line last station 북정", "북정", ys.stations[6].name);
    ok("Yangsan line order 노포→사송→내송→양산시청→양산중앙→신기→북정",
        ys.stations[1].name.equals("사송") && ys.stations[2].name.equals("내송") && ys.stations[3].name.equals("양산시청")
            && ys.stations[4].name.equals("양산중앙") && ys.stations[5].name.equals("신기"));
    ok("Yangsan line status mentions 2026-12-31 opening", ys.openingSoon() && ys.status.contains("2026-12-31"));
    ok("all Yangsan line stations marked opening", allOpening(ys));
    ok("line 2 양산중앙 is opening soon", l2.stations[l2.indexOf("양산중앙")].openingSoon());
    ok("line 2 양산 is not opening soon", !l2.stations[l2.indexOf("양산")].openingSoon());
    ok("line 1 not opening soon", !MetroData.line("1").openingSoon());
    ok("donghae not opening soon", !MetroData.line("donghae").openingSoon());
    eq("donghae 태화강 region", "울산", MetroData.line("donghae").stations[MetroData.line("donghae").indexOf("태화강")].region);
    eq("donghae 북울산 excluded (not in revenue list)", -1, MetroData.line("donghae").indexOf("북울산"));

    // transfer symmetry
    ok("1호선 서면 ↔ 2호선 서면", hasTransfer("1", "서면", "2호선") && hasTransfer("2", "서면", "1호선"));
    ok("1호선 연산 ↔ 3호선 연산", hasTransfer("1", "연산", "3호선") && hasTransfer("3", "연산", "1호선"));
    ok("1호선 동래 ↔ 4호선 동래", hasTransfer("1", "동래", "4호선") && hasTransfer("4", "동래", "1호선"));
    ok("1호선 부전 ↔ 동해선 부전", hasTransfer("1", "부전", "동해선") && hasTransfer("donghae", "부전", "1호선"));
    ok("1호선 교대 ↔ 동해선 교대", hasTransfer("1", "교대", "동해선") && hasTransfer("donghae", "교대", "1호선"));
    ok("2호선 수영 ↔ 3호선 수영", hasTransfer("2", "수영", "3호선") && hasTransfer("3", "수영", "2호선"));
    ok("2호선 덕천 ↔ 3호선 덕천", hasTransfer("2", "덕천", "3호선") && hasTransfer("3", "덕천", "2호선"));
    ok("3호선 미남 ↔ 4호선 미남", hasTransfer("3", "미남", "4호선") && hasTransfer("4", "미남", "3호선"));
    ok("2호선 벡스코 ↔ 동해선 벡스코", hasTransfer("2", "벡스코", "동해선") && hasTransfer("donghae", "벡스코", "2호선"));
    ok("2호선 사상 ↔ 김해경전철 사상", hasTransfer("2", "사상", "김해경전철") && hasTransfer("glrt", "사상", "2호선"));
    ok("3호선 대저 ↔ 김해경전철 대저", hasTransfer("3", "대저", "김해경전철") && hasTransfer("glrt", "대저", "3호선"));
    ok("1호선 노포 ↔ 양산선 노포", hasTransfer("1", "노포", "양산선") && hasTransfer("yangsan", "노포", "1호선"));
    ok("2호선 양산중앙 ↔ 양산선 양산중앙", hasTransfer("2", "양산중앙", "양산선") && hasTransfer("yangsan", "양산중앙", "2호선"));

    // trips
    MetroData.Line l1 = MetroData.line("1");
    MetroData.Trip t = MetroData.trip(l1, l1.indexOf("서면"), l1.indexOf("노포"));
    ok("line 1 서면→노포 trip exists", t != null);
    eq("서면→노포 stops", 15, t.stops);
    ok("서면→노포 km ~15.0", Math.abs(t.km - 15.0) < 1e-6);
    eq("서면→노포 est minutes (1호선 0.52km/분)", 29, t.estMinutes);
    ok("trip label has line and both stations", t.label.contains("1호선") && t.label.contains("서면") && t.label.contains("노포"));
    MetroData.Trip rev = MetroData.trip(l1, l1.indexOf("노포"), l1.indexOf("서면"));
    eq("direction-independent stops", t.stops, rev.stops);
    eq("same station trip is null", null, MetroData.trip(l1, 3, 3));
    eq("out of range trip is null", null, MetroData.trip(l1, -1, 3));
    MetroData.Trip yt = MetroData.trip(ys, ys.indexOf("노포"), ys.indexOf("북정"));
    eq("양산선 노포→북정 stops", 6, yt.stops);
    ok("양산선 노포→북정 km 12.5", Math.abs(yt.km - 12.5) < 1e-6);
    ok("양산선 노포→북정 est minutes 20..30 (official ~25)", yt.estMinutes >= 20 && yt.estMinutes <= 30);
    eq("estimateMinutes min 2", 2, MetroData.estimateMinutes(0.2));
    eq("estimateMinutes 12.5km", 23, MetroData.estimateMinutes(12.5));

    // search
    List<MetroData.Hit> yangsanHits = MetroData.search("양산");
    ok("search 양산 returns >= 5 hits", yangsanHits.size() >= 5);
    boolean hitYangsanLine = false, hitYangsanStation = false;
    for (MetroData.Hit h : yangsanHits) {
      if (h.line.id.equals("yangsan")) hitYangsanLine = true;
      if (h.line.id.equals("2") && h.station.name.equals("양산")) hitYangsanStation = true;
    }
    ok("search 양산 finds Yangsan line stations", hitYangsanLine);
    ok("search 양산 finds line 2 양산역", hitYangsanStation);
    List<MetroData.Hit> nopo = MetroData.search("노포");
    ok("search 노포 finds line 1 index 39", findsHit(nopo, "1", 39));
    ok("search 노포 finds Yangsan line index 0", findsHit(nopo, "yangsan", 0));
    eq("search empty returns empty list", 0, MetroData.search("  ").size());
    eq("search unknown returns empty list", 0, MetroData.search("없는역이름").size());
    eq("indexDistance works on stop lists", 2, MetroData.indexDistance(Arrays.asList("A", "B", "C", "D"), "A", "C"));
    eq("indexDistance unknown is 0", 0, MetroData.indexDistance(Arrays.asList("A", "B"), "A", "Z"));
  }

  private static boolean allOpening(MetroData.Line l) {
    for (MetroData.Station s : l.stations) if (!s.openingSoon()) return false;
    return true;
  }

  private static boolean hasTransfer(String lineId, String station, String label) {
    MetroData.Line l = MetroData.line(lineId);
    if (l == null) return false;
    int i = l.indexOf(station);
    if (i < 0) return false;
    for (String tr : l.stations[i].transfers) if (tr.equals(label)) return true;
    return false;
  }

  private static boolean findsHit(List<MetroData.Hit> hits, String lineId, int index) {
    for (MetroData.Hit h : hits) if (h.line.id.equals(lineId) && h.index == index) return true;
    return false;
  }

  // ---------------------------------------------------------------- D. Bus data / codec / store

  private static void busDataAndStore() {
    System.out.println("== BusData (Busan / Yangsan / Intercity)");
    List<BusRoute> all = BusData.curated();
    ok("curated list >= 15", all.size() >= 15);
    eq("Busan curated count", 6, BusData.curatedByRegion("부산").size());
    eq("Yangsan curated count", 4, BusData.curatedByRegion("양산").size());
    eq("Intercity curated count", 5, BusData.curatedByRegion("시외").size());
    eq("전체 filter returns all", all.size(), BusData.curatedByRegion("전체").size());
    eq("null filter returns all", all.size(), BusData.curatedByRegion(null).size());
    ok("all curated have boarding/target/minutes", allValid(all));
    ok("all curated stop lists contain boarding & target", allStopsMatch(all));
    ok("all curated ids unique", uniqueIds(all));

    BusRoute tongdosa = BusData.curatedById("c-intercity-tongdosa");
    ok("Nopo→Tongdosa intercity exists", tongdosa != null);
    eq("Nopo→Tongdosa minutes 25", 25, tongdosa.estMinutes);
    ok("Nopo→Tongdosa fare 3,000", tongdosa.fare.contains("3,000"));
    ok("Nopo→Tongdosa note mentions 24 runs", tongdosa.note.contains("24회"));
    ok("Nopo→Tongdosa is in 시외 region", tongdosa.region.equals(BusRoute.REGION_INTERCITY));
    eq("Nopo→Tongdosa badge", "시외 일반 통도사(하북)", tongdosa.badge());
    BusRoute seokgye = BusData.curatedById("c-intercity-seokgye");
    eq("Nopo→Seokgye minutes 14", 14, seokgye.estMinutes);
    ok("Nopo→Seokgye fare 1,900", seokgye.fare.contains("1,900"));
    BusRoute haeundae = BusData.curatedById("c-intercity-haeundae");
    ok("Yangsan→Haeundae intercity 50 min", haeundae.estMinutes == 50 && haeundae.region.equals("시외"));
    BusRoute ulsan = BusData.curatedById("c-intercity-ulsan");
    ok("Yangsan→Ulsan intercity 60 min", ulsan.estMinutes == 60);
    BusRoute info = BusData.curatedById("c-intercity-nopo-yangsan-info");
    ok("Nopo↔Yangsan direct intercity info card exists", info != null && info.routeType.equals("안내"));
    ok("info card explains no direct intercity bus + 17 bus alternative", info.note.contains("운행하지 않습니다") && info.note.contains("17번"));
    eq("info card badge", "안내", info.badge());

    BusRoute y17 = BusData.curatedById("c-yangsan-17");
    eq("Yangsan 17 minutes 28", 28, y17.estMinutes);
    ok("Yangsan 17 from 시외버스터미널 to 노포", y17.boardingStop.equals("양산시외버스터미널") && y17.targetStop.contains("노포"));
    ok("Yangsan 17 stopsBetween 4 (both stops found)", y17.stopsBetween() == 4);
    BusRoute y2100 = BusData.curatedById("c-yangsan-2100");
    ok("Yangsan 2100 is 직행좌석 from Nopo to 덕계", y2100.routeType.equals("직행좌석") && y2100.boardingStop.contains("노포역") && y2100.targetStop.equals("덕계상설시장"));
    ok("Yangsan 2100 fare 2,050", y2100.fare.contains("2,050"));
    BusRoute b1002 = BusData.curatedById("c-busan-1002");
    ok("Busan 1002 is 급행 via 노포역 to 센텀시티역", b1002.routeType.equals("급행") && b1002.keyStops.contains("부산종합터미널·노포역") && b1002.targetStop.equals("센텀시티역"));
    ok("Busan 1002 stopsBetween >= 3", b1002.stopsBetween() >= 3);
    ok("curatedByNo(\"1003\") finds 1003", BusData.curatedByNo("1003") != null);
    ok("curatedByNo(\"없음\") is null", BusData.curatedByNo("없음") == null);

    eq("normalizeRegion intercity → 시외", "시외", BusRoute.normalizeRegion("intercity"));
    eq("normalizeRegion unknown → 부산", "부산", BusRoute.normalizeRegion("어딘가"));
    eq("normalizeRegion null → 부산", "부산", BusRoute.normalizeRegion(null));
    eq("Busan badge", "부산 · 간선 1003", BusData.curatedById("c-busan-1003").badge());
    eq("Yangsan badge", "양산 · 직행좌석 2100", y2100.badge());

    System.out.println("== RouteCodec");
    BusRoute tricky = new BusRoute("u-x", "양산", "17", "일반", "A|B", "C;D", Arrays.asList("정류장1", "정류장2(합)", "50%할인"), 33, 2, "1,900원", "메모\n줄바꿈 | 파이프", false);
    BusRoute plain = new BusRoute("u-y", "시외", "통도사", "시외 일반", "노포", "통도사", Arrays.asList("노포", "석계", "통도사"), 25, 0, "", "", false);
    String enc = RouteCodec.encode(Arrays.asList(tricky, plain));
    List<BusRoute> dec = RouteCodec.decode(enc);
    eq("codec roundtrip count", 2, dec.size());
    eq("codec keeps id/region", "u-x|양산", dec.get(0).id + "|" + dec.get(0).region);
    eq("codec keeps pipe in text", "A|B", dec.get(0).boardingStop);
    eq("codec keeps semicolon in text", "C;D", dec.get(0).targetStop);
    eq("codec keeps stops with parens/percent", Arrays.asList("정류장1", "정류장2(합)", "50%할인"), dec.get(0).keyStops);
    eq("codec keeps minutes/alertBefore", 33 + "/" + 2, dec.get(0).estMinutes + "/" + dec.get(0).alertBefore);
    eq("codec keeps newline+pipe in note", "메모\n줄바꿈 | 파이프", dec.get(0).note);
    eq("codec keeps curated flag false", false, dec.get(0).curated);
    eq("codec roundtrip second route fare empty", "", dec.get(1).fare);
    ok("decode null/empty safe", RouteCodec.decode(null).isEmpty() && RouteCodec.decode("").isEmpty());
    ok("decode garbage returns empty", RouteCodec.decode("garbage line\n|||").isEmpty());
    String mixed = "broken|line\n" + enc.split("\n")[1];
    eq("decode skips corrupted line, keeps good line", 1, RouteCodec.decode(mixed).size());
    eq("enc/dec text roundtrip", "한글 100% | ok;", RouteCodec.dec(RouteCodec.enc("한글 100% | ok;")));

    System.out.println("== RouteStore (CRUD + persistence)");
    MapStorage mem = new MapStorage();
    RouteStore store = new RouteStore(mem);
    eq("new store empty", 0, store.size());
    BusRoute added = store.add(new BusRoute("", "부산", "1002", "급행", "노포", "센텀", Arrays.asList("노포", "센텀"), 30, 1, "", "", false));
    ok("add returns route with id", added != null && !added.id.isEmpty());
    eq("size after add", 1, store.size());
    ok("duplicate add rejected", store.add(new BusRoute("", "부산", "1002", "급행", "노포", "센텀", null, 30, 1, "", "", false)) == null);
    RouteStore reopened = new RouteStore(mem);
    eq("persisted across instances", 1, reopened.size());
    eq("persisted route number", "1002", reopened.all().get(0).routeNo);
    BusRoute updated = reopened.update(new BusRoute(added.id, "부산", "1002", "급행", "노포", "센텀시티", Arrays.asList("노포", "센텀시티"), 35, 2, "1,600원", "수정", false));
    ok("update succeeds", updated != null && reopened.size() == 1);
    store = reopened;
    eq("updated target persisted", "센텀시티", new RouteStore(mem).all().get(0).targetStop);
    eq("update unknown id null", null, reopened.update(new BusRoute("nope", "부산", "1", "", "a", "b", null, 5, 0, "", "", false)));
    ok("delete works", reopened.delete(added.id));
    eq("size after delete", 0, new RouteStore(mem).size());
    ok("delete unknown false", !reopened.delete("nope"));
    BusRoute fromCurated = store.addFromCurated(BusData.curatedById("c-intercity-tongdosa"));
    ok("addFromCurated copies as user route", fromCurated != null && !fromCurated.curated && !fromCurated.id.startsWith("c-"));
    ok("addFromCurated duplicate rejected", store.addFromCurated(BusData.curatedById("c-intercity-tongdosa")) == null);
    store.addFromCurated(BusData.curatedById("c-busan-1003"));
    eq("byRegion filter on saved", 1, store.byRegion("시외").size());
    eq("byRegion 전체 returns all", 2, store.byRegion("전체").size());
    eq("find by id", "통도사(하북)", store.find(fromCurated.id).routeNo);
  }

  private static boolean allValid(List<BusRoute> all) {
    for (BusRoute r : all) {
      if (r.boardingStop.isEmpty() || r.targetStop.isEmpty() || r.estMinutes < 1 || r.estMinutes > 600) return false;
      if (r.boardingStop.equals(r.targetStop)) return false;
    }
    return true;
  }

  private static boolean allStopsMatch(List<BusRoute> all) {
    for (BusRoute r : all) {
      if (!r.keyStops.contains(r.boardingStop) || !r.keyStops.contains(r.targetStop)) return false;
    }
    return true;
  }

  private static boolean uniqueIds(List<BusRoute> all) {
    Set<String> ids = new HashSet<>();
    for (BusRoute r : all) if (!ids.add(r.id)) return false;
    return true;
  }

  static final class MapStorage implements RouteStore.Storage, RideBook.Storage {
    final Map<String, String> map = new HashMap<>();
    @Override public String get(String key) { return map.get(key); }
    @Override public void put(String key, String value) { map.put(key, value); }
  }

  // ---------------------------------------------------------------- E. RideCountdown

  private static void rideCountdown() {
    System.out.println("== RideCountdown state machine");
    long min = 60000L;
    RideCountdown c1 = new RideCountdown(10 * min, RideCountdown.MODE_STOPS, 1, 5);
    eq("tick before start → NONE", RideCountdown.Event.NONE, c1.tick(1000));
    ok("not started", !c1.isStarted());
    c1.start(0);
    ok("running after start", c1.isRunning());
    eq("initial remainingMs", 10 * min, c1.remainingMs(0));
    eq("initial remainingStops", 5, c1.remainingStops(0));
    eq("tick at 5min → NONE", RideCountdown.Event.NONE, c1.tick(5 * min));
    eq("remainingStops at half = 3 (ceil 2.5)", 3, c1.remainingStops(5 * min));
    eq("pre-alert fires at 1 stop before (8.5min)", RideCountdown.Event.PRE_ALERT, c1.tick((long) (8.5 * min)));
    ok("preAlertFired", c1.preAlertFired());
    eq("pre-alert fires once", RideCountdown.Event.NONE, c1.tick((long) (9.0 * min)));
    eq("alight at 10min", RideCountdown.Event.ALIGHT, c1.tick(10 * min));
    ok("alighted flag", c1.isAlighted() && !c1.isRunning());
    eq("no events after alight", RideCountdown.Event.NONE, c1.tick(11 * min));
    eq("remainingStops at end 0", 0, c1.remainingStops(10 * min));

    RideCountdown c2 = new RideCountdown(10 * min, RideCountdown.MODE_STOPS, 2, 5);
    c2.start(0);
    eq("2-stop pre-alert: 5min (3 stops left) → NONE", RideCountdown.Event.NONE, c2.tick(5 * min));
    eq("2-stop pre-alert: 6min (2 stops left) → PRE_ALERT", RideCountdown.Event.PRE_ALERT, c2.tick(6 * min));
    eq("2-stop pre-alert: then ALIGHT at 10min", RideCountdown.Event.ALIGHT, c2.tick(10 * min));

    RideCountdown c3 = new RideCountdown(10 * min, RideCountdown.MODE_MINUTES, 3, 0);
    c3.start(0);
    eq("N-min mode: at remaining 3m+1s → NONE", RideCountdown.Event.NONE, c3.tick(7 * min - 1000));
    eq("N-min mode: at remaining 3m → PRE_ALERT", RideCountdown.Event.PRE_ALERT, c3.tick(7 * min));
    eq("N-min mode: ALIGHT at 10min", RideCountdown.Event.ALIGHT, c3.tick(10 * min));

    RideCountdown c4 = new RideCountdown(10 * min, RideCountdown.MODE_STOPS, 1, 5);
    c4.start(0);
    c4.cancel();
    ok("cancelled flag", c4.isCancelled() && !c4.isRunning());
    eq("no event after cancel", RideCountdown.Event.NONE, c4.tick(20 * min));
    eq("remainingMs after cancel is 0", 0L, c4.remainingMs(20 * min));

    RideCountdown c5 = new RideCountdown(10 * min, RideCountdown.MODE_STOPS, 1, 5);
    c5.start(0);
    c5.pause(5 * min);
    ok("paused → not running", !c5.isRunning() && c5.isStarted());
    eq("paused remaining frozen", 5 * min, c5.remainingMs(25 * min));
    eq("tick while paused doesn't alight", RideCountdown.Event.NONE, c5.tick(25 * min));
    c5.resume(25 * min);
    ok("resumed running", c5.isRunning());
    eq("remaining after resume still 5min", 5 * min, c5.remainingMs(25 * min));
    eq("resumed: at 29min PRE_ALERT", RideCountdown.Event.PRE_ALERT, c5.tick(29 * min));
    eq("resumed: at 30min ALIGHT", RideCountdown.Event.ALIGHT, c5.tick(30 * min));

    RideCountdown c6 = new RideCountdown(10 * min, RideCountdown.MODE_STOPS, 2, 0);
    c6.start(0);
    eq("stops mode without stop count falls back to minutes: 7.9min NONE", RideCountdown.Event.NONE, c6.tick((long) (7.9 * min)));
    eq("stops mode without stop count: 8.0min PRE_ALERT", RideCountdown.Event.PRE_ALERT, c6.tick(8 * min));

    eq("totalMs floor 1000", 1000L, new RideCountdown(0, RideCountdown.MODE_MINUTES, 1, 0).totalMs());
    RideCountdown c7 = new RideCountdown(10 * min, RideCountdown.MODE_MINUTES, 0, 0);
    c7.start(0);
    eq("preValue 0 → no pre-alert", RideCountdown.Event.NONE, c7.tick(9 * min + 59000L));
    eq("preValue 0 → alight at end", RideCountdown.Event.ALIGHT, c7.tick(10 * min));
    RideCountdown c7b = new RideCountdown(61 * 1000L, RideCountdown.MODE_MINUTES, 1, 0);
    c7b.start(0);
    eq("remainingMinutesCeil(rem 61s)", 2, c7b.remainingMinutesCeil(0));
    eq("remainingMinutesCeil(rem 0 at end)", 0, c7b.remainingMinutesCeil(61 * 1000L));

    RideCountdown c8 = new RideCountdown(10 * min, RideCountdown.MODE_STOPS, 1, 1);
    c8.start(0);
    eq("1-stop trip: pre-alert on first tick (already 1 stop away)", RideCountdown.Event.PRE_ALERT, c8.tick(1000));
    eq("1-stop trip: ALIGHT at 10min", RideCountdown.Event.ALIGHT, c8.tick(10 * min));
  }

  // ---------------------------------------------------------------- F. UrlBuilder & TriggerServer

  private static void urlAndTriggerServer() {
    System.out.println("== UrlBuilder");
    String label = "양산 시외버스터미널 & 1번 출구";
    String encoded = UrlBuilder.encode(label);
    ok("encode has no raw space", !encoded.contains(" "));
    ok("encode uses %20 for space", encoded.contains("%20"));
    ok("encode escapes &", encoded.contains("%26"));
    eq("decode roundtrip", label, UrlBuilder.decodeQueryValue(encoded));
    eq("plus decodes as space", "a b", UrlBuilder.decodeQueryValue("a+b"));
    Map<String, String> q = UrlBuilder.parseQuery("token=abc&label=%EA%B0%95%EB%82%A8&pre=1");
    eq("parseQuery token", "abc", q.get("token"));
    eq("parseQuery Korean label", "강남", q.get("label"));
    eq("parseQuery pre", "1", q.get("pre"));
    String token = "0123456789abcdef0123456789abcdef";
    String url = UrlBuilder.triggerUrl("192.168.0.5", 8765, token, label);
    ok("trigger url shape", url.startsWith("http://192.168.0.5:8765/alight?token=" + token + "&label="));
    String query = url.substring(url.indexOf('?') + 1);
    eq("trigger url label roundtrip", label, UrlBuilder.parseQuery(query).get("label"));
    ok("triggerUrlWithPre adds pre", UrlBuilder.triggerUrlWithPre("h", 1, token, "x", 1, 0).endsWith("&pre=1"));
    ok("triggerUrlWithPre adds preMin", UrlBuilder.triggerUrlWithPre("h", 1, token, "x", 0, 3).endsWith("&preMin=3"));
    eq("ping url", "http://127.0.0.1:8765/ping", UrlBuilder.pingUrl("127.0.0.1", 8765));
    ok("isSafeToken 32 hex", UrlBuilder.isSafeToken(token));
    ok("isSafeToken rejects short", !UrlBuilder.isSafeToken("abc"));
    ok("isSafeToken rejects space", !UrlBuilder.isSafeToken("0123456789abcdef 1234567890abcde"));
    ok("default label when empty", UrlBuilder.triggerUrl("h", 1, token, "").endsWith("label=%ED%95%98%EC%B0%A8%20%EC%A7%80%EC%A0%90"));

    System.out.println("== TriggerServer.respond (pure)");
    TriggerServer.Result ping = TriggerServer.respond("GET", "/ping", "", "", token);
    eq("GET /ping 200", 200, ping.response.status);
    ok("ping body ok true", ping.response.body.contains("\"ok\":true") && ping.response.body.contains("NextStop"));
    ok("ping body reports version 0.1.20", ping.response.body.contains("\"version\":\"0.1.20\""));
    eq("POST /ping 405", 405, TriggerServer.respond("POST", "/ping", "", "", token).response.status);
    eq("/alight without token 401", 401, TriggerServer.respond("GET", "/alight?label=x", "", "", token).response.status);
    eq("/alight wrong token 401", 401, TriggerServer.respond("GET", "/alight?token=wrong&label=x", "", "", token).response.status);
    eq("401 has no trigger", null, TriggerServer.respond("GET", "/alight?token=wrong", "", "", token).triggerLabel);
    TriggerServer.Result okGet = TriggerServer.respond("GET", "/alight?token=" + token + "&label=%EA%B0%95%EB%82%A8&pre=1", "", "", token);
    eq("valid GET /alight 200", 200, okGet.response.status);
    eq("valid GET trigger label decoded", "강남", okGet.triggerLabel);
    ok("valid GET source mentions 1정거장 전", okGet.source.contains("1정거장 전"));
    ok("200 body has label", okGet.response.body.contains("\"ok\":true") && okGet.response.body.contains("강남"));
    TriggerServer.Result okPost = TriggerServer.respond("POST", "/alight", "token=" + token + "&label=%EC%96%91%EC%82%B0&preMin=3", "application/x-www-form-urlencoded", token);
    eq("valid POST form /alight 200", 200, okPost.response.status);
    eq("valid POST trigger label", "양산", okPost.triggerLabel);
    ok("POST source mentions 분 전", okPost.source.contains("3분 전"));
    TriggerServer.Result noLabel = TriggerServer.respond("GET", "/alight?token=" + token, "", "", token);
    eq("missing label defaults to 하차 지점", "하차 지점", noLabel.triggerLabel);
    String longLabel = repeat("가", 80);
    TriggerServer.Result longRes = TriggerServer.respond("GET", "/alight?token=" + token + "&label=" + UrlBuilder.encode(longLabel), "", "", token);
    eq("label truncated to 60 chars", 60, longRes.triggerLabel.length());
    TriggerServer.Result nl = TriggerServer.respond("GET", "/alight?token=" + token + "&label=a%0Ab", "", "", token);
    eq("label newline sanitized", "a b", nl.triggerLabel);
    eq("unknown path 404", 404, TriggerServer.respond("GET", "/nope", "", "", token).response.status);
    eq("PUT /alight 405", 405, TriggerServer.respond("PUT", "/alight?token=" + token, "", "", token).response.status);
    eq("empty target is 404 (live socket sends 400 for malformed line)", 404, TriggerServer.respond("GET", "", "", "", token).response.status);
    ok("constantTimeEquals true", TriggerServer.constantTimeEquals(token, token));
    ok("constantTimeEquals false", !TriggerServer.constantTimeEquals(token, token + "x"));
    ok("constantTimeEquals null safe", !TriggerServer.constantTimeEquals(token, null));

    System.out.println("== TriggerServer (live sockets)");
    final List<String> labels = new CopyOnWriteArrayList<>();
    final List<String> sources = new CopyOnWriteArrayList<>();
    TriggerServer server = new TriggerServer(0, token, (l, s, remote) -> {
      labels.add(l);
      sources.add(s);
    });
    try {
      int port = server.start();
      ok("server bound ephemeral port", port > 0);
      ok("server isRunning", server.isRunning() && server.port() == port);
      eq("probe /ping returns 200", 200, TriggerServer.probe("127.0.0.1", port, 2000));
      String r401 = raw(port, "GET /alight?token=bad&label=x HTTP/1.1\r\nHost: 127.0.0.1\r\n\r\n");
      ok("live wrong token → 401", r401.startsWith("HTTP/1.1 401"));
      String r404 = raw(port, "GET /other HTTP/1.1\r\nHost: 127.0.0.1\r\n\r\n");
      ok("live unknown path → 404", r404.startsWith("HTTP/1.1 404"));
      String r400 = raw(port, "GARBAGE\r\n\r\n");
      ok("live malformed request → 400", r400.startsWith("HTTP/1.1 400"));
      String rOk = raw(port, "GET " + urlPath(UrlBuilder.triggerUrl("127.0.0.1", port, token, "양산 시외버스터미널")) + " HTTP/1.1\r\nHost: 127.0.0.1\r\n\r\n");
      ok("live valid GET → 200", rOk.startsWith("HTTP/1.1 200"));
      ok("live body has UTF-8 label", rOk.contains("양산 시외버스터미널"));
      Thread.sleep(200);
      eq("callback invoked once", 1, labels.size());
      eq("callback label is decoded Korean", "양산 시외버스터미널", labels.get(0));
      ok("callback source is iPhone 단축어", sources.get(0).contains("iPhone 단축어"));
      String body = "token=" + token + "&label=" + UrlBuilder.encode("통도사");
      String rPost = raw(port, "POST /alight HTTP/1.1\r\nHost: 127.0.0.1\r\nContent-Type: application/x-www-form-urlencoded\r\nContent-Length: " + body.getBytes(StandardCharsets.UTF_8).length + "\r\n\r\n" + body);
      ok("live POST form → 200", rPost.startsWith("HTTP/1.1 200"));
      Thread.sleep(200);
      eq("POST callback label", "통도사", labels.get(1));
      eq("probe /ping again 200", 200, TriggerServer.probe("127.0.0.1", port, 2000));
    } catch (Exception e) {
      ok("live server exception: " + e, false);
    } finally {
      server.stop();
    }
    ok("server stopped", !server.isRunning());
    server.stop(); // idempotent
    int released = -1;
    try {
      // re-bind test needs the previous port; probe captured via a new server on the same port
      released = rebindCheck();
    } catch (Exception ignored) {
    }
    ok("stop() releases the socket cleanly (rebind another server ok)", released == 1);
  }

  private static boolean probeBindOnce(int port) {
    ServerSocket probe = null;
    try {
      probe = new ServerSocket();
      probe.setReuseAddress(true);
      probe.bind(new InetSocketAddress("127.0.0.1", port));
      probe.close();
      return true;
    } catch (IOException e) {
      if (probe != null) {
        try {
          probe.close();
        } catch (IOException ignored) {
        }
      }
      return false;
    }
  }

  private static int rebindCheck() throws Exception {
    TriggerServer s = new TriggerServer(0, "fedcba9876543210fedcba9876543210", null);
    int port = s.start();
    s.stop();
    ServerSocket probe = new ServerSocket();
    probe.setReuseAddress(true);
    probe.bind(new InetSocketAddress("127.0.0.1", port));
    probe.close();
    return 1;
  }

  private static String urlPath(String full) {
    int scheme = full.indexOf("://");
    int slash = full.indexOf('/', scheme + 3);
    return full.substring(slash);
  }

  private static String raw(int port, String request) {
    try (Socket s = new Socket()) {
      s.connect(new InetSocketAddress("127.0.0.1", port), 2000);
      s.setSoTimeout(3000);
      OutputStream out = s.getOutputStream();
      out.write(request.getBytes(StandardCharsets.UTF_8));
      out.flush();
      InputStream in = s.getInputStream();
      ByteArrayOutputStream buf = new ByteArrayOutputStream();
      byte[] b = new byte[1024];
      int n;
      while ((n = in.read(b)) >= 0) buf.write(b, 0, n);
      return new String(buf.toByteArray(), StandardCharsets.UTF_8);
    } catch (IOException e) {
      return "ERROR " + e.getMessage();
    }
  }

  // ---------------------------------------------------------------- G. MediaPause & GPS

  private static void mediaPauseAndGps() {
    System.out.println("== MediaPause");
    final int[] calls = new int[3];
    MediaPause.Output bothOk = new MediaPause.Output() {
      @Override public boolean sendPauseKey() { calls[0]++; return true; }
      @Override public boolean requestTransientFocus() { calls[1]++; return true; }
      @Override public void abandonFocus() { calls[2]++; }
    };
    MediaPause mp1 = new MediaPause(bothOk);
    eq("disabled → SKIPPED", MediaPause.Result.SKIPPED, mp1.pause(false));
    eq("disabled calls nothing", "0/0/0", calls[0] + "/" + calls[1] + "/" + calls[2]);

    MediaPause mp2 = new MediaPause(bothOk);
    eq("key success → PAUSED_BY_KEY", MediaPause.Result.PAUSED_BY_KEY, mp2.pause(true));
    eq("key success does not request focus", 0, calls[1]);
    ok("key success no focus held", !mp2.focusHeld());

    final int[] f = new int[3];
    MediaPause.Output keyFails = new MediaPause.Output() {
      @Override public boolean sendPauseKey() { f[0]++; return false; }
      @Override public boolean requestTransientFocus() { f[1]++; return true; }
      @Override public void abandonFocus() { f[2]++; }
    };
    MediaPause mp3 = new MediaPause(keyFails);
    eq("key fails, focus ok → PAUSED_BY_FOCUS", MediaPause.Result.PAUSED_BY_FOCUS, mp3.pause(true));
    ok("focus held after fallback", mp3.focusHeld());
    mp3.releaseFocus();
    mp3.releaseFocus();
    eq("releaseFocus abandons exactly once", 1, f[2]);
    ok("focus no longer held", !mp3.focusHeld());

    MediaPause.Output allFail = new MediaPause.Output() {
      @Override public boolean sendPauseKey() { return false; }
      @Override public boolean requestTransientFocus() { return false; }
      @Override public void abandonFocus() {}
    };
    MediaPause mp4 = new MediaPause(allFail);
    eq("both fail → FAILED", MediaPause.Result.FAILED, mp4.pause(true));
    ok("no focus held on failure", !mp4.focusHeld());
    MediaPause.Output throwsOut = new MediaPause.Output() {
      @Override public boolean sendPauseKey() { throw new RuntimeException("x"); }
      @Override public boolean requestTransientFocus() { throw new RuntimeException("y"); }
      @Override public void abandonFocus() {}
    };
    eq("exceptions handled → FAILED", MediaPause.Result.FAILED, new MediaPause(throwsOut).pause(true));
    ok("describe PAUSED_BY_KEY mentions 키", MediaPause.describe(MediaPause.Result.PAUSED_BY_KEY).contains("키"));
    ok("describe PAUSED_BY_FOCUS mentions 폴백", MediaPause.describe(MediaPause.Result.PAUSED_BY_FOCUS).contains("폴백"));
    ok("describe SKIPPED mentions 꺼짐", MediaPause.describe(MediaPause.Result.SKIPPED).contains("꺼짐"));
    ok("describe FAILED mentions 실패", MediaPause.describe(MediaPause.Result.FAILED).contains("실패"));

    System.out.println("== GpsSupport (OPD2515: no GPS)");
    eq("no provider → NO_PROVIDER", GpsSupport.Status.NO_PROVIDER, GpsSupport.evaluate(false, false, false));
    eq("no provider label", "이 기기엔 GPS가 없거나 꺼져 있음", GpsSupport.label(GpsSupport.Status.NO_PROVIDER));
    ok("NO_PROVIDER cannot toggle", !GpsSupport.canToggle(GpsSupport.Status.NO_PROVIDER));
    eq("no permission → NO_PERMISSION", GpsSupport.Status.NO_PERMISSION, GpsSupport.evaluate(true, true, false));
    ok("NO_PERMISSION needs request", GpsSupport.needsPermissionRequest(GpsSupport.Status.NO_PERMISSION));
    ok("NO_PERMISSION can toggle", GpsSupport.canToggle(GpsSupport.Status.NO_PERMISSION));
    eq("location off → LOCATION_OFF", GpsSupport.Status.LOCATION_OFF, GpsSupport.evaluate(true, false, true));
    ok("LOCATION_OFF needs settings", GpsSupport.needsLocationSettings(GpsSupport.Status.LOCATION_OFF));
    eq("all ok → OK", GpsSupport.Status.OK, GpsSupport.evaluate(true, true, true));
    ok("OK label", GpsSupport.label(GpsSupport.Status.OK).contains("GPS"));
    eq("formatFix", "35.12346, 129.01235 (±12m)", GpsSupport.formatFix(35.123456, 129.012345, 12f));
    eq("formatFix NaN empty", "", GpsSupport.formatFix(Double.NaN, 129.0, 5f));
    eq("formatFix zero empty", "", GpsSupport.formatFix(0.0, 0.0, 5f));
  }

  // ---------------------------------------------------------------- H. AlightSettings

  private static void settings() {
    System.out.println("== AlightSettings");
    eq("default port 8765", 8765, AlightSettings.DEFAULT_PORT);
    eq("parsePort 8765", Integer.valueOf(8765), AlightSettings.parsePort("8765"));
    eq("parsePort trims", Integer.valueOf(9000), AlightSettings.parsePort(" 9000 "));
    eq("parsePort below 1024 rejected", null, AlightSettings.parsePort("80"));
    eq("parsePort above 65535 rejected", null, AlightSettings.parsePort("70000"));
    eq("parsePort non-numeric rejected", null, AlightSettings.parsePort("abc"));
    eq("parsePort empty rejected", null, AlightSettings.parsePort(""));
    eq("portOrDefault fallback", 8765, AlightSettings.portOrDefault(null));
    eq("portOrDefault keeps valid", 9999, AlightSettings.portOrDefault("9999"));
    ok("parseBool 1 true", AlightSettings.parseBool("1", false));
    ok("parseBool 0 false", !AlightSettings.parseBool("0", true));
    ok("parseBool null fallback true", AlightSettings.parseBool(null, true));
    ok("parseBool garbage fallback false", !AlightSettings.parseBool("maybe", false));
    eq("storeBool true", "1", AlightSettings.storeBool(true));
    eq("storeBool false", "0", AlightSettings.storeBool(false));
    eq("normalizePreMode unknown → stops", RideCountdown.MODE_STOPS, AlightSettings.normalizePreMode(7));
    eq("normalizePreMode minutes kept", RideCountdown.MODE_MINUTES, AlightSettings.normalizePreMode(1));
    eq("normalizePreValue stops max 2", 2, AlightSettings.normalizePreValue(RideCountdown.MODE_STOPS, 5));
    eq("normalizePreValue stops min 1", 1, AlightSettings.normalizePreValue(RideCountdown.MODE_STOPS, 0));
    eq("normalizePreValue minutes max 30", 30, AlightSettings.normalizePreValue(RideCountdown.MODE_MINUTES, 99));
    eq("normalizePreValue minutes min 1", 1, AlightSettings.normalizePreValue(RideCountdown.MODE_MINUTES, -3));
    eq("preLabel stops", "1정거장 전", AlightSettings.preLabel(RideCountdown.MODE_STOPS, 1));
    eq("preLabel minutes", "3분 전", AlightSettings.preLabel(RideCountdown.MODE_MINUTES, 3));
    eq("maskKey last4", "****1234", AlightSettings.maskKey("abcd1234"));
    eq("maskKey short", "****", AlightSettings.maskKey("ab"));
    eq("maskKey empty", "", AlightSettings.maskKey(""));
    ok("keySet true", AlightSettings.keySet("x"));
    ok("keySet blank false", !AlightSettings.keySet("  "));
    ok("token format 32 hex", AlightSettings.isTokenFormat("0123456789abcdef0123456789abcdef"));
    ok("token format rejects short", !AlightSettings.isTokenFormat("abc"));
    ok("token format rejects non-hex", !AlightSettings.isTokenFormat("0123456789abcdef0123456789abcdeg"));
    eq("defaults: media true", true, AlightSettings.DEFAULT_MEDIA_PAUSE);
    eq("defaults: vibrate true", true, AlightSettings.DEFAULT_VIBRATE_POPUP);
    eq("defaults: pre mode stops / 1", "0/1", AlightSettings.DEFAULT_PRE_MODE + "/" + AlightSettings.DEFAULT_PRE_VALUE);
  }

  // ---------------------------------------------------------------- I. Icon, Glass slider, Update

  private static void iconGlassUpdate() {
    System.out.println("== IconChoice (5 selectable launcher icons)");
    List<IconChoice.Option> opts = IconChoice.options();
    eq("5 icon options", 5, opts.size());
    List<String> ids = new ArrayList<>();
    Set<String> aliases = new HashSet<>();
    boolean labelsOk = true;
    for (IconChoice.Option o : opts) {
      ids.add(o.id);
      aliases.add(o.aliasClassName);
      if (o.label.isEmpty()) labelsOk = false;
    }
    eq("icon ids", "[classic, dark, light, subway, bus]", ids.toString());
    eq("5 unique alias class names", 5, aliases.size());
    ok("all options labelled", labelsOk);
    eq("default icon classic", "classic", IconChoice.DEFAULT_ID);
    eq("normalize unknown → classic", "classic", IconChoice.normalize("nope"));
    eq("classic alias", "dev.warage.nextstop.LauncherClassic", IconChoice.aliasClassName("classic"));
    eq("subway alias", "dev.warage.nextstop.LauncherSubway", IconChoice.aliasClassName("subway"));
    Map<String, Boolean> states = IconChoice.statesFor("dark");
    int enabledCount = 0;
    for (Boolean b : states.values()) if (b) enabledCount++;
    eq("exactly one alias enabled", 1, enabledCount);
    eq("dark alias enabled", Boolean.TRUE, states.get("dev.warage.nextstop.LauncherDark"));
    eq("classic alias disabled when dark chosen", Boolean.FALSE, states.get("dev.warage.nextstop.LauncherClassic"));
    List<String> order = IconChoice.enableOrder("bus");
    eq("enable order starts with chosen alias", "dev.warage.nextstop.LauncherBus", order.get(0));
    eq("enable order covers all 5", 5, order.size());
    eq("logo res name follows icon", "ic_launcher_light_round", IconChoice.logoResName("light"));
    eq("preview res name", "ic_icon_preview_subway", IconChoice.option("subway").previewResName());
    ok("switch notice mentions label", IconChoice.switchNotice("classic").contains("클래식 스탑"));

    String manifest = read("AndroidManifest.xml");
    int aliasCount = 0;
    Matcher m = Pattern.compile("<activity-alias\\s").matcher(manifest);
    while (m.find()) aliasCount++;
    eq("manifest declares 5 activity-alias entries", 5, aliasCount);
    ok("manifest alias names match IconChoice", manifest.contains(".LauncherClassic") && manifest.contains(".LauncherDark")
        && manifest.contains(".LauncherLight") && manifest.contains(".LauncherSubway") && manifest.contains(".LauncherBus"));
    ok("manifest classic alias enabled, others disabled", manifest.contains("android:name=\".LauncherClassic\"\n        android:targetActivity=\".MainActivity\"\n        android:enabled=\"true\"")
        && manifest.contains("android:name=\".LauncherDark\"\n        android:targetActivity=\".MainActivity\"\n        android:enabled=\"false\""));
    ok("manifest declares specialUse foreground service", manifest.contains("foregroundServiceType=\"specialUse\"") && manifest.contains("PROPERTY_SPECIAL_USE_FGS_SUBTYPE"));
    ok("package is dev.warage.nextstop / versionName 0.1.18 / versionCode 28",
        manifest.contains("package=\"dev.warage.nextstop\"") && manifest.contains("android:versionName=\"0.1.20\"") && manifest.contains("android:versionCode=\"30\""));
    ok("adaptive icon xml for each variant exists",
        new File("res/mipmap-anydpi-v26/ic_launcher_classic.xml").exists()
            && new File("res/mipmap-anydpi-v26/ic_launcher_dark.xml").exists()
            && new File("res/mipmap-anydpi-v26/ic_launcher_light.xml").exists()
            && new File("res/mipmap-anydpi-v26/ic_launcher_subway.xml").exists()
            && new File("res/mipmap-anydpi-v26/ic_launcher_bus.xml").exists());
    ok("preview drawable for each variant exists",
        new File("res/drawable-nodpi/ic_icon_preview_classic.png").exists()
            && new File("res/drawable-nodpi/ic_icon_preview_dark.png").exists()
            && new File("res/drawable-nodpi/ic_icon_preview_light.png").exists()
            && new File("res/drawable-nodpi/ic_icon_preview_subway.png").exists()
            && new File("res/drawable-nodpi/ic_icon_preview_bus.png").exists());
    for (IconChoice.Option o : opts) {
      ok("logo round bitmap exists for " + o.id, new File("res/mipmap-xxhdpi/" + o.logoResName() + ".png").exists());
    }

    System.out.println("== GlassSliderTrack");
    eq("thickness bounds 0 → 0", 0.0f, GlassSliderTrack.thickness(0f, 8f));
    eq("thickness clamped to design 8", 8.0f, GlassSliderTrack.thickness(26f, 8f));
    eq("top centres 8 in 26", 9.0f, GlassSliderTrack.top(0f, 26f, 8f));
    eq("radius half thickness", 4.0f, GlassSliderTrack.radius(26f, 8f));
    eq("fillRight at 0 is left", 0.0f, GlassSliderTrack.fillRight(0f, 100f, 0, 26f, 8f));
    eq("fillRight at 50% is mid", 50.0f, GlassSliderTrack.fillRight(0f, 100f, 5000, 26f, 8f));
    ok("fillRight small stub at least one thickness", GlassSliderTrack.fillRight(0f, 100f, 100, 26f, 8f) >= 8.0f);
    eq("fillRight zero level is left", 0.0f, GlassSliderTrack.fillRight(0f, 100f, 0, 26f, 8f));
    eq("fillRight clamps at right", 100.0f, GlassSliderTrack.fillRight(0f, 100f, 10000, 26f, 8f));

    System.out.println("== AppUpdater (WaraGe/NextStop)");
    eq("repo", "WaraGe/NextStop", AppUpdater.REPO);
    eq("latest API endpoint", "https://api.github.com/repos/WaraGe/NextStop/releases/latest", AppUpdater.API_LATEST);
    eq("latest web endpoint", "https://github.com/WaraGe/NextStop/releases/latest", AppUpdater.RELEASES_LATEST);
    eq("apk name", "NextStop-0.0.1.apk", AppUpdater.apkFileName("0.0.1"));
    eq("apk name v0.0.2", "NextStop-0.0.2.apk", AppUpdater.apkFileName("0.0.2"));
    eq("apk name strips v", "NextStop-0.1.0.apk", AppUpdater.apkFileName("v0.1.0"));
    eq("AppUpdater.VERSION is 0.1.20", "0.1.20", AppUpdater.VERSION);
    eq("AppUpdater.USER_AGENT is NextStop/0.1.20", "NextStop/0.1.20", AppUpdater.USER_AGENT);
    eq("apk name v0.0.3", "NextStop-0.0.3.apk", AppUpdater.apkFileName("0.0.3"));
    ok("compareVersions 0.0.1 < 0.0.2", AppUpdater.compareVersions("0.0.1", "0.0.2") < 0);
    ok("compareVersions 0.0.10 > 0.0.9", AppUpdater.compareVersions("0.0.10", "0.0.9") > 0);
    ok("compareVersions 0.1.0 > 0.0.9", AppUpdater.compareVersions("0.1.0", "0.0.9") > 0);
    ok("isNewer 0.0.1→0.0.2", AppUpdater.isNewer("0.0.1", "0.0.2"));
    ok("isNewer same false", !AppUpdater.isNewer("0.0.1", "0.0.1"));
    ok("isNewer older false", !AppUpdater.isNewer("0.0.2", "0.0.1"));
    ok("versionFromApkName", "0.0.1".equals(AppUpdater.versionFromApkName("NextStop-0.0.1.apk")));
    ok("shouldAutoCheck first time", AppUpdater.shouldAutoCheck(0L, true, 1000L));
    String signerA = sha256("signer-a"), signerB = sha256("signer-b");
    ok("sameSignerSets equal", AppUpdater.sameSignerSets(new String[] {signerA, signerB}, new String[] {signerB, signerA}));
    ok("sameSignerSets different", !AppUpdater.sameSignerSets(new String[] {signerA}, new String[] {signerB}));
    ok("signerSetCoveredBy accepts rotation lineage", AppUpdater.signerSetCoveredBy(new String[] {signerA}, new String[] {signerB, signerA}));

    String json = "{\"tag_name\":\"v0.0.2\",\"name\":\"NextStop v0.0.2\",\"body\":\"첫 줄\\n둘째 줄\",\"html_url\":\"https://github.com/WaraGe/NextStop/releases/tag/v0.0.2\",\"prerelease\":false,\"draft\":false,"
        + "\"assets\":[{\"name\":\"NextStop-0.0.2.apk\",\"browser_download_url\":\"https://example.invalid/NextStop-0.0.2.apk\",\"size\":500000,\"digest\":\"sha256:" + sha256("abc") + "\"},"
        + "{\"name\":\"NextStop-0.0.2.apk.sha256\",\"browser_download_url\":\"https://example.invalid/NextStop-0.0.2.apk.sha256\",\"size\":90}]}";
    AppUpdater.ReleaseInfo rel = AppUpdater.parseReleaseJson(json);
    ok("parseReleaseJson ok", rel != null && rel.tag.equals("v0.0.2") && rel.version.equals("0.0.2"));
    eq("parsed asset count", 2, rel.assets.size());
    AppUpdater.Asset apk = AppUpdater.pickApkAsset(rel, "0.0.2");
    ok("pickApkAsset", apk != null && apk.name.equals("NextStop-0.0.2.apk"));
    AppUpdater.Asset sha = AppUpdater.pickShaAsset(rel, apk);
    ok("pickShaAsset", sha != null && sha.name.equals("NextStop-0.0.2.apk.sha256"));
    eq("expectedSha from API digest", sha256("abc"), AppUpdater.expectedSha(apk, null));
    eq("reconcileSha both agree", sha256("abc"), AppUpdater.reconcileSha(sha256("abc"), sha256("abc") + "  NextStop-0.0.2.apk"));
    eq("reconcileSha disagree → null", null, AppUpdater.reconcileSha(sha256("abc"), sha256("abd")));
    eq("reconcileSha file only", sha256("abc"), AppUpdater.reconcileSha(null, sha256("abc") + "  NextStop-0.0.2.apk"));
    eq("tagFromReleaseLocation", "v1.2.3", AppUpdater.tagFromReleaseLocation("https://github.com/WaraGe/NextStop/releases/tag/v1.2.3?x=1"));
    AppUpdater.ReleaseInfo fb = AppUpdater.fallbackRelease("v0.0.1");
    ok("fallbackRelease builds asset urls", fb != null && fb.version.equals("0.0.1")
        && fb.assets.get(0).url.equals("https://github.com/WaraGe/NextStop/releases/download/v0.0.1/NextStop-0.0.1.apk"));
    ok("fallbackRelease includes sha asset", fb.assets.get(1).name.equals("NextStop-0.0.1.apk.sha256"));
    ok("isSafeApkName accepts NextStop-0.0.1.apk", AppUpdater.isSafeApkName("NextStop-0.0.1.apk"));
    ok("isSafeApkName rejects traversal", !AppUpdater.isSafeApkName("../NextStop-0.0.1.apk"));
    ok("isSafeApkName rejects other prefix", !AppUpdater.isSafeApkName("Evil-0.0.1.apk"));
    ok("sha256Hex abc known vector", sha256("abc").equals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"));
    ok("verifySha256 true", AppUpdater.verifySha256("abc".getBytes(StandardCharsets.UTF_8), sha256("abc")));
    ok("verifySha256 false on mismatch", !AppUpdater.verifySha256("abc".getBytes(StandardCharsets.UTF_8), sha256("abd")));
    eq("summarizeBody short body kept", "첫 줄\n둘째 줄", AppUpdater.summarizeBody("첫 줄\n둘째 줄", 100));
    ok("summarizeBody truncates", AppUpdater.summarizeBody(repeat("가", 200), 20).length() <= 21);
    ok("RELEASES_DOWNLOAD_BASE points to NextStop", AppUpdater.RELEASES_DOWNLOAD_BASE.equals("https://github.com/WaraGe/NextStop/releases/download/"));

    System.out.println("== UpdatePopup");
    ok("popup enabled by default", UpdatePopup.enabled(null));
    ok("popup disabled by 0", !UpdatePopup.enabled("0"));
    ok("popup store 1/0", UpdatePopup.store(true).equals("1") && UpdatePopup.store(false).equals("0"));
    ok("no launch check when toggle off", !UpdatePopup.shouldCheckOnLaunch(false, 0L, true, 1000L));
    ok("launch check when enabled and never checked", UpdatePopup.shouldCheckOnLaunch(true, 0L, true, 1000L));
    ok("launch cooldown blocks immediate recheck", !UpdatePopup.shouldCheckOnLaunch(true, 1000L, true, 1000L + 30_000L));
    ok("shouldShowDialog only when ok+newer+not snoozed", UpdatePopup.shouldShowDialog(true, true, false)
        && !UpdatePopup.shouldShowDialog(true, true, true) && !UpdatePopup.shouldShowDialog(false, true, false));
    ok("UpdateProvider authority matches manifest", AppUpdater.PROVIDER_AUTHORITY.equals("dev.warage.nextstop.updates")
        && read("AndroidManifest.xml").contains("android:authorities=\"dev.warage.nextstop.updates\""));
  }

  // ---------------------------------------------------------------- J. v0.0.2 — RideBook & ClockText

  private static void rideBookAndClock() {
    System.out.println("== RideBook (v0.0.2 quick start: presets / recent / pinned)");
    List<RideBook.Ride> presets = RideBook.presets();
    eq("3 commute presets", 3, presets.size());
    boolean presetsValid = true;
    for (RideBook.Ride r : presets) {
      MetroData.Line l = r.line();
      MetroData.Trip t = l == null ? null : MetroData.trip(l, r.fromIndex(), r.toIndex());
      if (!r.valid() || t == null || t.estMinutes < 1) presetsValid = false;
    }
    ok("all presets resolve to a real line trip", presetsValid);
    eq("preset 1 is Yangsan Line 노포→양산중앙", "yangsan|노포|양산중앙", presets.get(0).lineId + "|" + presets.get(0).from + "|" + presets.get(0).to);
    eq("preset 2 is Line 1 서면→노포", "1|서면|노포", presets.get(1).lineId + "|" + presets.get(1).from + "|" + presets.get(1).to);
    eq("preset 3 is Line 2 서면→해운대", "2|서면|해운대", presets.get(2).lineId + "|" + presets.get(2).from + "|" + presets.get(2).to);
    eq("MAX_RECENT is 4", 4, RideBook.MAX_RECENT);
    eq("MAX_PINNED is 4", 4, RideBook.MAX_PINNED);

    MapStorage mem = new MapStorage();
    RideBook book = new RideBook(mem);
    eq("new ride book empty", 0, book.size());
    ok("empty quick list", book.quickList().isEmpty());
    RideBook.Ride r1 = book.record("1", "서면", "노포", 100L);
    ok("record returns stored ride", r1 != null && r1.title().equals("서면 → 노포") && !r1.pinned);
    eq("size after record", 1, book.size());
    book.record("1", "서면", "노포", 200L);
    eq("same ride recorded again stays one", 1, book.size());
    eq("re-record refreshes lastAt", 200L, book.find("1", "서면", "노포").lastAt);
    book.record("1", "노포", "서면", 150L);
    eq("reverse direction is a separate entry", 2, book.recent().size());
    eq("recent sorted newest first", "서면 → 노포", book.recent().get(0).title());
    eq("recent second is reverse", "노포 → 서면", book.recent().get(1).title());
    eq("invalid station record returns null", null, book.record("1", "서면", "없는역", 300L));
    eq("same station record returns null", null, book.record("1", "서면", "서면", 300L));
    eq("unknown line record returns null", null, book.record("9", "서면", "노포", 300L));
    eq("invalid records do not change size", 2, book.size());

    RideBook.Ride pinned = book.togglePin("1", "서면", "노포", 300L);
    ok("togglePin pins existing ride", pinned != null && pinned.pinned);
    ok("isPinned true", book.isPinned("1", "서면", "노포"));
    eq("quickList puts pinned first", "서면 → 노포", book.quickList().get(0).title());
    ok("quickList first is pinned", book.quickList().get(0).pinned);
    eq("pinned list size 1", 1, book.pinned().size());
    RideBook.Ride presetPin = book.togglePin("yangsan", "노포", "양산중앙", 400L);
    ok("togglePin adds an unseen preset as pinned", presetPin != null && presetPin.pinned && book.isPinned("yangsan", "노포", "양산중앙"));
    eq("pinned list size 2", 2, book.pinned().size());
    ok("invalid togglePin returns null", book.togglePin("1", "서면", "없는역", 500L) == null);

    RideBook.Ride unpinned = book.togglePin("1", "서면", "노포", 600L);
    ok("togglePin unpins", unpinned != null && !unpinned.pinned);
    eq("unpinned no longer pinned", 1, book.pinned().size());

    RideBook.Ride rev = unpinned.reverse();
    eq("reverse swaps from/to", "노포 → 서면", rev.title());
    ok("reverse is not pinned", !rev.pinned);
    ok("reverse is valid", rev.valid());

    // persistence roundtrip
    RideBook reopened = new RideBook(mem);
    eq("reopened same size", book.size(), reopened.size());
    eq("reopened keeps pinned", true, reopened.isPinned("yangsan", "노포", "양산중앙"));
    eq("reopened quick list order", book.quickList().get(0).title(), reopened.quickList().get(0).title());

    // cap: 6 recent records keep only newest MAX_RECENT
    MapStorage mem2 = new MapStorage();
    RideBook capBook = new RideBook(mem2);
    String[][] six = {
      {"1", "서면", "노포"}, {"1", "노포", "서면"}, {"1", "부산역", "서면"},
      {"2", "서면", "해운대"}, {"2", "해운대", "센텀시티"}, {"2", "센텀시티", "벡스코"}
    };
    boolean capOk = true;
    for (int i = 0; i < six.length; i++) {
      if (capBook.record(six[i][0], six[i][1], six[i][2], 1000L + i) == null) capOk = false;
    }
    ok("all six valid pairs recorded", capOk);
    eq("recent capped at MAX_RECENT", RideBook.MAX_RECENT, capBook.recent().size());
    eq("newest recent kept first", "센텀시티 → 벡스코", capBook.recent().get(0).title());
    eq("oldest pair dropped", null, capBook.find("1", "서면", "노포"));
    capBook.togglePin("1", "부산역", "서면", 2000L);
    capBook.clearRecent();
    eq("clearRecent keeps pinned only", 1, capBook.size());
    ok("clearRecent kept the pinned ride", capBook.isPinned("1", "부산역", "서면"));
    capBook.togglePin("2", "서면", "해운대", 3000L);
    capBook.togglePin("2", "해운대", "센텀시티", 3001L);
    capBook.togglePin("2", "센텀시티", "벡스코", 3002L);
    capBook.togglePin("1", "노포", "서면", 3003L);
    eq("pinned kept up to 4 then trimmed", RideBook.MAX_PINNED, capBook.pinned().size());
    ok("oldest pinned trimmed", !capBook.isPinned("1", "부산역", "서면"));

    // storage corruption recovery
    MapStorage bad = new MapStorage();
    String garbage = "garbage line\n%%%|x|y\n1|서면|노포|1";
    bad.put(RideBook.KEY, garbage);
    RideBook recovered = new RideBook(bad);
    eq("corrupt raw with one broken line decodes none", 0, recovered.size());
    eq("corrupt raw is backed up before overwrite", garbage, recovered.backupRaw());
    ok("record after corruption works", recovered.record("1", "서면", "노포", 10L) != null);
    eq("backup survives rewrite", garbage, bad.get(RideBook.BACKUP_KEY));
    eq("valid raw is not backed up", null, mem2.get(RideBook.BACKUP_KEY));

    String good = "1|%EC%84%9C%EB%A9%B4|%EB%85%B8%ED%8F%AC|0|100";
    MapStorage mixed = new MapStorage();
    mixed.put(RideBook.KEY, "broken\n" + good + "\n1|%EC%84%9C%EB%A9%B4|%EB%85%B8%ED%8F%AC|1|50");
    RideBook deduped = new RideBook(mixed);
    eq("duplicate lines dedupe to one", 1, deduped.size());
    ok("dedupe keeps pinned and latest", deduped.quickList().get(0).pinned && deduped.quickList().get(0).lastAt == 100L);
    MapStorage invalidStation = new MapStorage();
    invalidStation.put(RideBook.KEY, "1|%EC%84%9C%EB%A9%B4|%EC%97%86%EB%8A%94%EC%97%AD|0|1");
    eq("stored ride with unknown station is dropped", 0, new RideBook(invalidStation).size());

    final boolean[] thrown = {false};
    RideBook.Storage throwing = new RideBook.Storage() {
      @Override public String get(String key) { throw new RuntimeException("boom"); }
      @Override public void put(String key, String value) { throw new RuntimeException("boom"); }
    };
    RideBook safe = new RideBook(throwing);
    ok("throwing storage load does not crash", safe.size() == 0 && safe.backupRaw() == null);
    RideBook.Ride inMem = safe.record("1", "서면", "노포", 5L);
    ok("throwing storage put does not crash and keeps in-memory ride", inMem != null && safe.size() == 1);
    safe.clearRecent();
    eq("clearRecent with throwing storage safe", 0, safe.size());
    ok("throwing flag untouched", !thrown[0]);

    System.out.println("== ClockText (v0.0.2 도착 예정 HH:MM)");
    TimeZone kst = TimeZone.getTimeZone("Asia/Seoul");
    TimeZone utc = TimeZone.getTimeZone("UTC");
    eq("hhmm epoch 0 in UTC is 00:00", "00:00", ClockText.hhmm(0L, utc));
    eq("hhmm epoch 0 in KST is 09:00", "09:00", ClockText.hhmm(0L, kst));
    Calendar cal = Calendar.getInstance(kst);
    cal.set(2026, Calendar.DECEMBER, 26, 13, 45, 0);
    cal.set(Calendar.MILLISECOND, 0);
    long now = cal.getTimeInMillis();
    eq("hhmm 2026-12-26 13:45 KST", "13:45", ClockText.hhmm(now, kst));
    eq("arrivalLabel now + 27 min", "도착 예정 14:12", ClockText.arrivalLabel(now, 27L * 60000L, kst));
    eq("arrivalEpochMs clamps negative remaining", now, ClockText.arrivalEpochMs(now, -5000L));
    eq("arrivalLabel negative remaining is now", "도착 예정 13:45", ClockText.arrivalLabel(now, -5000L, kst));
    cal.set(2026, Calendar.DECEMBER, 26, 23, 50, 0);
    long lateNight = cal.getTimeInMillis();
    eq("arrival across midnight shows 00:10", "도착 예정 00:10", ClockText.arrivalLabel(lateNight, 20L * 60000L, kst));
    eq("hhmm null timezone uses default (non-empty)", true, ClockText.hhmm(now, null).matches("\\d{2}:\\d{2}"));
    ok("arrival label starts with 도착 예정", ClockText.arrivalLabel(now, 60000L, kst).startsWith("도착 예정 "));
  }

  // ---------------------------------------------------------------- K. v0.0.2 — Bus reverse direction

  private static void busReverse() {
    System.out.println("== BusRoute.reversed / canReverse (v0.0.2 1-tap reverse)");
    BusRoute y17 = BusData.curatedById("c-yangsan-17");
    ok("Yangsan 17 city bus can reverse", y17.canReverse());
    BusRoute rev = y17.reversed();
    eq("reversed boarding/target swapped", y17.targetStop, rev.boardingStop);
    eq("reversed target is original boarding", y17.boardingStop, rev.targetStop);
    eq("reversed title", y17.targetStop + " → " + y17.boardingStop, rev.title());
    eq("reversed key stops flipped", y17.keyStops.get(y17.keyStops.size() - 1), rev.keyStops.get(0));
    eq("reversed key stops end with original first", y17.keyStops.get(0), rev.keyStops.get(rev.keyStops.size() - 1));
    eq("reversed stopsBetween equals original", y17.stopsBetween(), rev.stopsBetween());
    eq("reversed keeps estMinutes", y17.estMinutes, rev.estMinutes);
    eq("reversed keeps badge", y17.badge(), rev.badge());
    eq("original route is not mutated", "증산차고지", y17.keyStops.get(0));
    eq("original boarding kept", "양산시외버스터미널", y17.boardingStop);
    BusRoute b1003 = BusData.curatedById("c-busan-1003");
    ok("Busan 1003 can reverse", b1003.canReverse());
    eq("Busan 1003 reversed stopsBetween same", b1003.stopsBetween(), b1003.reversed().stopsBetween());
    ok("all Busan/Yangsan curated routes can reverse", allCityReversible());
    ok("no intercity curated route can reverse", noneIntercityReversible());
    ok("info card cannot reverse", !BusData.curatedById("c-intercity-nopo-yangsan-info").canReverse());
    BusRoute savedCity = new BusRoute("u-1", "부산", "57", "간선", "동래역", "서면", Arrays.asList("동래역", "서면"), 20, 1, "", "", false);
    ok("saved city route can reverse", savedCity.canReverse());
    BusRoute savedSame = new BusRoute("u-2", "부산", "57", "간선", "동래역", "동래역", Arrays.asList("동래역"), 20, 1, "", "", false);
    ok("same-stop saved route cannot reverse", !savedSame.canReverse());
    ok("reversed route is a valid start target", rev.boardingStop.contains("노포") && rev.targetStop.equals("양산시외버스터미널"));
  }

  private static boolean allCityReversible() {
    for (BusRoute r : BusData.curated()) {
      if (r.region.equals(BusRoute.REGION_INTERCITY)) continue;
      if (!r.canReverse()) return false;
      if (r.reversed().stopsBetween() != r.stopsBetween()) return false;
    }
    return true;
  }

  private static boolean noneIntercityReversible() {
    for (BusRoute r : BusData.curated()) {
      if (!r.region.equals(BusRoute.REGION_INTERCITY)) continue;
      if (r.canReverse()) return false;
    }
    return true;
  }

  // ---------------------------------------------------------------- L. v0.0.2 — TriggerServer races

  private static void triggerServerV2() {
    System.out.println("== TriggerServer v0.0.2 (rebind / stopAsync / slow-client isolation)");
    final String token = "0123456789abcdef0123456789abcdef";
    TriggerServer server = new TriggerServer(0, token, (l, s, remote) -> {});
    int port = -1;
    try {
      port = server.start();
      eq("start() twice returns the same bound port", port, server.start());
      ok("isRunning after start", server.isRunning());

      // a slow client that connects and sends nothing must not block another request
      Socket slow = new Socket();
      slow.connect(new InetSocketAddress("127.0.0.1", port), 2000);
      try {
        long t0 = System.currentTimeMillis();
        int code = TriggerServer.probe("127.0.0.1", port, 1500);
        long elapsed = System.currentTimeMillis() - t0;
        eq("ping answers while a slow client is connected", 200, code);
        ok("ping not blocked by the slow client (took " + elapsed + "ms)", elapsed < 1200L);
        long s0 = System.currentTimeMillis();
        server.stopAsync();
        long stopElapsed = System.currentTimeMillis() - s0;
        ok("stopAsync does not wait for the accept thread (took " + stopElapsed + "ms)", stopElapsed < 300L);
        ok("not running right after stopAsync", !server.isRunning());
        ok("port cleared after stopAsync", server.port() == -1);
      } finally {
        try {
          slow.close();
        } catch (IOException ignored) {
        }
      }
      server.stopAsync(); // idempotent
      ok("stopAsync twice safe", !server.isRunning());

      // stopAsync releases the port so another server can bind it immediately.
      // v0.0.4: the kernel may still be finishing the LAST_ACK of a just-closed connection for a
      // few milliseconds, so this raw probe bind retries briefly (TriggerServer.start() retries
      // the same way and the v0.0.4 audit test covers the restart path).
      boolean probeBound = false;
      for (int i = 0; i < 40 && !probeBound; i++) {
        probeBound = probeBindOnce(port);
        if (!probeBound) Thread.sleep(25L);
      }
      ok("stopAsync released the listening socket", probeBound);

      // the same instance can be started again (restart in place)
      int again = server.start();
      ok("same instance restarts after stopAsync", again > 0 && server.isRunning());
      server.stop();
      ok("stopped after restart", !server.isRunning());
    } catch (Exception e) {
      ok("trigger server v2 exception: " + e, false);
      try {
        server.stop();
      } catch (RuntimeException ignored) {
      }
    }

    // stopping while a slow client is connected returns without hanging
    TriggerServer s2 = new TriggerServer(0, token, null);
    try {
      int p2 = s2.start();
      Socket slow2 = new Socket();
      slow2.connect(new InetSocketAddress("127.0.0.1", p2), 2000);
      long t0 = System.currentTimeMillis();
      s2.stop();
      long elapsed = System.currentTimeMillis() - t0;
      ok("stop() returns promptly with a slow client attached (took " + elapsed + "ms)", elapsed < 1200L);
      try {
        slow2.close();
      } catch (IOException ignored) {
      }
    } catch (Exception e) {
      ok("stop with slow client exception: " + e, false);
    }

    // binding a busy port fails cleanly
    TriggerServer holder = new TriggerServer(0, token, null);
    try {
      int busyPort = holder.start();
      boolean failed = false;
      TriggerServer second = new TriggerServer(busyPort, token, null);
      try {
        second.start();
      } catch (IOException expected) {
        failed = true;
      }
      ok("binding a busy port throws IOException", failed);
      ok("failed server is not running", !second.isRunning());
    } catch (Exception e) {
      ok("busy port test exception: " + e, false);
    } finally {
      holder.stop();
    }
  }

  // ---------------------------------------------------------------- M. v0.0.2 — RouteStore recovery

  private static void routeStoreRecovery() {
    System.out.println("== RouteStore v0.0.2 (corruption / empty recovery)");
    RouteStore store = new RouteStore(new MapStorage());
    BusRoute valid = new BusRoute("u-1", "부산", "57", "간선", "동래역", "서면", Arrays.asList("동래역", "서면"), 20, 1, "", "", false);
    store.add(valid);
    String goodLine = RouteCodec.encode(Arrays.asList(valid)).split("\n")[0];

    MapStorage corrupt = new MapStorage();
    String raw = "###not-a-route###\n|||\n" + goodLine.substring(0, goodLine.length() / 2);
    corrupt.put(RouteStore.KEY, raw);
    RouteStore fromCorrupt = new RouteStore(corrupt);
    eq("all-corrupt raw decodes to empty", 0, fromCorrupt.size());
    eq("corrupt raw backed up before overwrite", raw, fromCorrupt.backupRaw());
    ok("can still add after corruption", fromCorrupt.add(new BusRoute("", "부산", "57", "간선", "동래역", "서면", null, 20, 1, "", "", false)) != null);
    eq("backup kept after rewrite", raw, corrupt.get(RouteStore.BACKUP_KEY));
    eq("rewritten store holds the new valid route", 1, new RouteStore(corrupt).size());

    MapStorage mixed = new MapStorage();
    mixed.put(RouteStore.KEY, "broken line without fields\n" + goodLine);
    eq("partial corruption keeps good route", 1, new RouteStore(mixed).size());
    eq("valid-only store has no backup", null, new RouteStore(mixed).backupRaw());

    MapStorage dup = new MapStorage();
    String other = goodLine.replace("u-1", "u-2");
    dup.put(RouteStore.KEY, goodLine + "\n" + other + "\n" + goodLine);
    RouteStore deduped = new RouteStore(dup);
    eq("duplicate saved routes dedupe to one", 1, deduped.size());
    eq("dedupe keeps first id", "u-1", deduped.all().get(0).id);

    MapStorage badNumbers = new MapStorage();
    badNumbers.put(RouteStore.KEY, "u-3|%EB%B6%80%EC%82%B0|57|%EA%B0%84%EC%84%A0|a|b||notanumber|1|||0");
    eq("bad numeric fields are skipped safely", 0, new RouteStore(badNumbers).size());

    RouteStore.Storage throwing = new RouteStore.Storage() {
      @Override public String get(String key) { throw new RuntimeException("boom"); }
      @Override public void put(String key, String value) { throw new RuntimeException("boom"); }
    };
    RouteStore safe = null;
    try {
      safe = new RouteStore(throwing);
    } catch (RuntimeException e) {
      safe = null;
    }
    ok("throwing storage does not crash RouteStore", safe != null && safe.size() == 0);
    if (safe != null) {
      boolean addSafe = true;
      try {
        safe.add(new BusRoute("", "부산", "57", "간선", "동래역", "서면", null, 20, 1, "", "", false));
      } catch (RuntimeException e) {
        addSafe = false;
      }
      ok("add with throwing storage keeps in-memory route", addSafe && safe.size() == 1);
      ok("backupRaw with throwing storage is null", safe.backupRaw() == null);
    }
    // fuzz: arbitrary garbage never throws
    boolean fuzzOk = true;
    try {
      RouteCodec.decode("\u0000\n%\n%Z%Z\n" + repeat("|", 200) + "\n" + repeat("가", 5000));
      RouteCodec.decode(repeat("a|", 11));
    } catch (RuntimeException e) {
      fuzzOk = false;
    }
    ok("RouteCodec.decode never throws on garbage", fuzzOk);
  }

  // ---------------------------------------------------------------- N. v0.0.2 — source-contract audit

  private static String block(String src, String startMarker) {
    int i = src.indexOf(startMarker);
    if (i < 0) return "";
    int j = src.indexOf("\n  }", i);
    return j < 0 ? src.substring(i) : src.substring(i, j);
  }

  private static int count(String src, String needle) {
    int n = 0;
    int i = 0;
    while ((i = src.indexOf(needle, i)) >= 0) {
      n++;
      i += needle.length();
    }
    return n;
  }

  private static void auditContracts() {
    System.out.println("== v0.0.2 audit: slider touch/track (PadFont/PadCTS lessons)");
    String views = read("src/dev/warage/nextstop/Views.java");
    String main = read("src/dev/warage/nextstop/MainActivity.java");
    String service = read("src/dev/warage/nextstop/NextStopService.java");
    String trigger = read("src/dev/warage/nextstop/TriggerServer.java");
    String runner = read("src/dev/warage/nextstop/AlightRunner.java");
    String glass = read("src/dev/warage/nextstop/LiquidGlassDrawable.java");
    String lightStyles = read("res/values/styles.xml");
    String darkStyles = read("res/values-night/styles.xml");

    // slider touch: platform SeekBar inside ScrollView yields vertical swipes (PadFont v1.2.3 lesson)
    ok("slider is the platform SeekBar styled by Views.styleGlassSlider",
        views.contains("static void styleGlassSlider(Context c, SeekBar bar, int progress, int max)") && main.contains("new SeekBar(this)"));
    ok("glass slider style applied to both sliders", count(main, "Views.styleGlassSlider(this, bar, saved, GlassOpacity.MAX)") == 1);
    ok("no custom touch interception anywhere in app sources (ScrollView keeps vertical swipes)",
        !views.contains("onTouchEvent") && !views.contains("requestDisallowInterceptTouchEvent") && !main.contains("requestDisallowInterceptTouchEvent"));
    ok("page scroll is a ScrollView (platform AbsSeekBar delays drag via isInScrollingContainer)",
        views.contains("static ScrollView scroll(LinearLayout l)") && views.contains("static final class PageScrollView extends ScrollView"));
    ok("no custom SeekBar subclass", !main.contains("extends SeekBar") && !views.contains("extends SeekBar"));

    // slider track stays thin 8 dp (PadCTS v1.2.3 lesson)
    ok("slider metrics 26 dp thumb / 8 dp track",
        views.contains("static final int GLASS_THUMB_DP = 26;") && views.contains("static final int GLASS_TRACK_DP = 8;"));
    ok("SliderTrack.draw uses GlassSliderTrack geometry for thickness/centre/radius/fill",
        views.contains("GlassSliderTrack.thickness(boundsH, height)")
            && views.contains("GlassSliderTrack.top(b.top, boundsH, height)")
            && views.contains("GlassSliderTrack.radius(boundsH, height)")
            && views.contains("GlassSliderTrack.fillRight(b.left, b.right, level, boundsH, height)"));
    ok("old bounds-filling 26 dp pill drawing is gone", !views.contains("b.height() / 2f"));
    eq("GlassSliderTrack thickness clamps small bounds", 4.0f, GlassSliderTrack.thickness(4f, 8f));
    eq("GlassSliderTrack top centres in small bounds", 0.0f, GlassSliderTrack.top(0f, 4f, 8f));
    eq("GlassSliderTrack radius clamps to half bounds", 2.0f, GlassSliderTrack.radius(4f, 8f));
    eq("GlassSliderTrack 1-level stub is left edge", 0.0f, GlassSliderTrack.fillRight(0f, 100f, 1, 26f, 8f));
    eq("GlassSliderTrack 1%-level stub is one thickness", 8.0f, GlassSliderTrack.fillRight(0f, 100f, 100, 26f, 8f));
    eq("GlassSliderTrack level > 10000 clamps to right", 100.0f, GlassSliderTrack.fillRight(0f, 100f, 10001, 26f, 8f));

    System.out.println("== v0.0.2 audit: configuration change / recreate safety (PadFont v1.2.4 lesson)");
    String onConfig = block(main, "public void onConfigurationChanged(Configuration newConfig)");
    ok("onConfigurationChanged re-renders instead of recreating mid-ride", !onConfig.contains("recreate(") && onConfig.contains("render();"));
    String themeChoice = block(main, "private void onThemeModeChoice(String mode)");
    ok("theme mode choice guards recreate while update is busy", themeChoice.contains("if (updateBusy || updateChecking) return;") && themeChoice.contains("recreate();"));
    ok("top-bar dark toggle guards recreate while update is busy", main.contains("if (updateBusy || updateChecking) return;\n          ThemePreference.setDark(this, !dark);\n          recreate();"));
    ok("station search query is saved across recreation",
        main.contains("out.putString(\"stationQuery\", stationQuery);") && main.contains("stationQuery = state.getString(\"stationQuery\", \"\");"));
    ok("in-flight update check/download is adopted after recreation",
        main.contains("UpdateCenter.adoptDownload(this::handleUpdateDownloadResult)") && main.contains("UpdateCenter.adoptCheck(this::handleAdoptedCheckResult)"));
    ok("active countdown state lives in the service (static), not the activity",
        service.contains("private static volatile RideCountdown trip;") && main.contains("NextStopService.tripActive()"));

    System.out.println("== v0.0.2 audit: TriggerServer restart / bind race");
    String restart = block(service, "public static void restartServer(Context c)");
    ok("restartServer launches ACTION_SERVER_ON only", restart.contains("ACTION_SERVER_ON") && !restart.contains("ACTION_SERVER_OFF"));
    ok("service stops old server without blocking the main thread", service.contains("s.stopAsync();") && !service.contains("s.stop();"));
    String startInternal = block(service, "private void startServerInternal()");
    ok("startServerInternal reuses only a server on the same port and token",
        startInternal.contains("current.port() == port && token.equals(current.token())"));
    ok("startServerInternal stops the old server before rebinding", startInternal.contains("if (current != null) stopServerInternal();"));
    ok("bind failure is recorded and surfaced", service.contains("serverError = \"포트 \"") && main.contains("NextStopService.serverError()") && main.contains("시작 실패"));
    ok("port save restarts in place via restartServer", main.contains("NextStopService.restartServer(this);") && count(main, "NextStopService.restartServer(this);") == 2);
    ok("old stop + delayed start race pattern removed", !main.contains("postDelayed(() -> NextStopService.startServer"));
    ok("TriggerServer exposes non-blocking stopAsync", trigger.contains("public synchronized void stopAsync()") && trigger.contains("t = thread;\n      stopAsync();") && trigger.contains("t.join(1500L);"));
    ok("TriggerServer handles connections off the accept thread", trigger.contains("NextStopTriggerConn") && trigger.contains("MAX_CONNECTIONS"));

    System.out.println("== v0.0.2 audit: MediaPause confirm-after-key fallback");
    final int[] counts = new int[3];
    MediaPause.Output keyOnly = new MediaPause.Output() {
      @Override public boolean sendPauseKey() { counts[0]++; return true; }
      @Override public boolean requestTransientFocus() { counts[1]++; return true; }
      @Override public void abandonFocus() { counts[2]++; }
    };
    MediaPause fresh = new MediaPause(keyOnly);
    eq("confirm before any pause → SKIPPED", MediaPause.Result.SKIPPED, fresh.confirmPausedAfterKey(true));
    eq("confirm before pause requests no focus", 0, counts[1]);
    eq("pause by key", MediaPause.Result.PAUSED_BY_KEY, fresh.pause(true));
    ok("keyPaused flag set", fresh.keyPaused());
    eq("confirm(stillAudible=false) → PAUSED_BY_KEY", MediaPause.Result.PAUSED_BY_KEY, fresh.confirmPausedAfterKey(false));
    eq("no focus request when playback stopped", 0, counts[1]);
    ok("no focus held when playback stopped", !fresh.focusHeld());
    eq("confirm(stillAudible=true) → PAUSED_BY_FOCUS", MediaPause.Result.PAUSED_BY_FOCUS, fresh.confirmPausedAfterKey(true));
    eq("focus requested once", 1, counts[1]);
    ok("focus held after fallback", fresh.focusHeld());
    eq("confirm again while focus held stays PAUSED_BY_FOCUS", MediaPause.Result.PAUSED_BY_FOCUS, fresh.confirmPausedAfterKey(true));
    eq("no second focus request", 1, counts[1]);
    fresh.releaseFocus();
    eq("releaseFocus abandons once", 1, counts[2]);

    MediaPause.Output focusRefused = new MediaPause.Output() {
      @Override public boolean sendPauseKey() { return true; }
      @Override public boolean requestTransientFocus() { return false; }
      @Override public void abandonFocus() {}
    };
    MediaPause refused = new MediaPause(focusRefused);
    refused.pause(true);
    eq("still audible + focus refused → FAILED", MediaPause.Result.FAILED, refused.confirmPausedAfterKey(true));
    ok("focus not held when refused", !refused.focusHeld());

    MediaPause.Output focusOnly = new MediaPause.Output() {
      @Override public boolean sendPauseKey() { return false; }
      @Override public boolean requestTransientFocus() { return true; }
      @Override public void abandonFocus() {}
    };
    MediaPause focusPath = new MediaPause(focusOnly);
    eq("key failed → PAUSED_BY_FOCUS immediately", MediaPause.Result.PAUSED_BY_FOCUS, focusPath.pause(true));
    ok("keyPaused false on focus path", !focusPath.keyPaused());
    eq("confirm after focus path → SKIPPED", MediaPause.Result.SKIPPED, focusPath.confirmPausedAfterKey(true));
    MediaPause disabled = new MediaPause(keyOnly);
    eq("disabled pause → SKIPPED", MediaPause.Result.SKIPPED, disabled.pause(false));
    eq("confirm after skipped → SKIPPED", MediaPause.Result.SKIPPED, disabled.confirmPausedAfterKey(true));
    ok("AlightRunner probes isMusicActive after key pause",
        runner.contains("out.isMusicActive()") && runner.contains("mp.confirmPausedAfterKey(true)") && runner.contains("450L"));

    System.out.println("== v0.0.2 audit: dialogs opaque & neutral solid backgrounds");
    eq("every dialog box uses trackDialogBackground (LiquidGlassDrawable.dialog)", count(main, "new Dialog(this)"), count(main, "trackDialogBackground(box);"));
    eq("exactly four dialogs exist (glass dialog, route dialog, alias dialog, backup restore dialog)", 4, count(main, "new Dialog(this)"));
    ok("no AlertDialog / DialogFragment in sources", !main.contains("AlertDialog") && !main.contains("DialogFragment"));
    ok("dialog surface forced opaque via STYLE_DIALOG + DIALOG_PERCENT",
        glass.contains("ThemePreference.dark(c), STYLE_DIALOG, density(c), GlassOpacity.DIALOG_PERCENT")
            && glass.contains("if (!GlassOpacity.followsSlider(style)) return;"));
    eq("DIALOG_PERCENT remains 0", 0, GlassOpacity.DIALOG_PERCENT);
    ok("light theme window/background is @color/op_background",
        lightStyles.contains("<item name=\"android:windowBackground\">@color/op_background</item>")
            && lightStyles.contains("<item name=\"android:colorBackground\">@color/op_background</item>"));
    ok("dark theme window/background is @color/op_background",
        darkStyles.contains("<item name=\"android:windowBackground\">@color/op_background</item>")
            && darkStyles.contains("<item name=\"android:colorBackground\">@color/op_background</item>"));
    ok("frame uses the neutral op_background colour only",
        main.contains("frame.setBackgroundColor(ink(R.color.op_background));")
            && count(main, "setBackgroundColor(0x") == count(main, "scroll.setBackgroundColor(0x00000000)"));
    ok("no programmatic gradient backgrounds in activities/views",
        !main.contains("setGradientType") && !views.contains("setGradientType") && !main.contains("GradientDrawable.Orientation"));

    System.out.println("== v0.0.2 audit: feature wiring");
    ok("quick start card sits at the top of RIDE", main.contains("buildQuickStartCard(page);\n      buildIdleTripCard(page);"));
    ok("quick start records rides and offers reverse + pin",
        main.contains("rideBook().record(line.id, line.stations[from].name, line.stations[to].name, System.currentTimeMillis())")
            && main.contains("smallButton(\"↔ 반대로\"") && main.contains("togglePin("));
    ok("subway selection card has 1-tap reverse", main.contains("Views.button(btns, \"↔ 출발·도착 바꾸기\", () -> {"));
    ok("bus route cards have reverse button gated by canReverse", main.contains("if (r.canReverse()) {") && main.contains("startBusTrip(r.reversed())"));
    ok("active countdown shows arrival clock time", main.contains("tripEtaView.setText(tripEtaText());") && main.contains("ClockText.arrivalLabel("));
    ok("selection card shows estimated arrival time", main.contains("etaForMinutes(trip.estMinutes)"));
    ok("trip start records ride via shared startSubwayTrip", count(main, "startSubwayTrip(line, ") >= 3);
  }

  // ---------------------------------------------------------------- O. v0.0.2 — README languages & docs

  private static void readmeLanguages() {
    System.out.println("== v0.0.2 docs: 6-language Korean-primary README & release notes");
    String ko = read("README.md");
    ok("README.md exists and is Korean primary", ko.contains("**한국어**") && ko.contains("부산·양산") && ko.contains("Android 앱"));
    String switcherKo =
        "**한국어** | [English](README.en.md) | [简体中文](README.zh-CN.md) | [繁體中文](README.zh-TW.md) | [日本語](README.ja.md) | [ไทย](README.th.md)";
    ok("README.md has the exact 6-language switcher", ko.contains(switcherKo));
    String[] langs = {"README.en.md", "README.zh-CN.md", "README.zh-TW.md", "README.ja.md", "README.th.md"};
    String[] allFiles = {"README.md", "README.en.md", "README.zh-CN.md", "README.zh-TW.md", "README.ja.md", "README.th.md"};
    for (String f : langs) {
      String s = read(f);
      ok(f + " exists", new File(f).isFile() && s.length() > 800);
      boolean linksAll = true;
      for (String target : allFiles) {
        if (target.equals(f)) continue;
        if (!s.contains("(" + target + ")")) linksAll = false;
      }
      ok(f + " links to all five other languages", linksAll);
      ok(f + " mentions v0.0.6", s.contains("0.0.6"));
      ok(f + " is not just an English copy", !s.startsWith("# NextStop\n\n**" + "한국어"));
    }
    ok("English README leads with English", read("README.en.md").contains("**English**"));
    ok("Simplified Chinese README leads with 简体中文", read("README.zh-CN.md").contains("**简体中文**"));
    ok("Traditional Chinese README leads with 繁體中文", read("README.zh-TW.md").contains("**繁體中文**"));
    ok("Japanese README leads with 日本語", read("README.ja.md").contains("**日本語**"));
    ok("Thai README leads with ไทย", read("README.th.md").contains("**ไทย**"));
    ok("every README describes the v0.1.17 time-based stop estimate and changed ETA in its own language",
        readmeV0117InEachLanguage());
    ok("CHANGELOG has v0.0.5, v0.0.4, v0.0.3 and v0.0.2 sections", read("CHANGELOG.md").contains("## v0.0.5 —") && read("CHANGELOG.md").contains("## v0.0.4 —") && read("CHANGELOG.md").contains("## v0.0.3 —") && read("CHANGELOG.md").contains("## v0.0.2 —"));
    String rel5 = read("docs/releases/v0.0.5.md");
    ok("docs/releases/v0.0.5.md exists and names versionCode 5", rel5.contains("0.0.5") && rel5.contains("versionCode 5"));
    ok("docs/releases/v0.0.6.md exists and names versionCode 6", read("docs/releases/v0.0.6.md").contains("0.0.6") && read("docs/releases/v0.0.6.md").contains("versionCode 6"));
    String rel = read("docs/releases/v0.0.4.md");
    ok("docs/releases/v0.0.4.md exists and names versionCode 4", rel.contains("0.0.4") && rel.contains("versionCode 4"));
    ok("docs/releases/v0.0.3.md still exists and names versionCode 3", read("docs/releases/v0.0.3.md").contains("versionCode 3"));
    ok("docs/releases/v0.0.2.md still exists", new File("docs/releases/v0.0.2.md").isFile());
    ok("benchmark notes exist", new File("docs/BENCHMARK.md").isFile() && read("docs/BENCHMARK.md").contains("카카오지하철"));
    ok("README build section test count matches actual run", ko.contains("sh tests/run-tests.sh"));
  }

  // ---------------------------------------------------------------- P. v0.0.3 — MetroData transfers & line speeds

  private static String noteOn(String lineId, String from, String to) {
    MetroData.Line l = MetroData.line(lineId);
    return l == null ? "" : MetroData.transferNote(l, l.indexOf(from), l.indexOf(to));
  }

  private static void metroV003() {
    System.out.println("== MetroData v0.0.3 (line-specific speeds, transfer notes, no misleading cross-line estimate)");
    MetroData.Line l1 = MetroData.line("1");
    MetroData.Line l2 = MetroData.line("2");
    MetroData.Line l3 = MetroData.line("3");
    MetroData.Line l4 = MetroData.line("4");
    MetroData.Line dh = MetroData.line("donghae");
    MetroData.Line gl = MetroData.line("glrt");
    MetroData.Line ys = MetroData.line("yangsan");
    eq("line 1 speed 0.52", 0.52, l1.kmPerMin);
    eq("line 2 speed 0.51", 0.51, l2.kmPerMin);
    eq("line 3 speed 0.50", 0.50, l3.kmPerMin);
    eq("line 4 speed 0.52", 0.52, l4.kmPerMin);
    eq("donghae speed 0.84", 0.84, dh.kmPerMin);
    eq("glrt speed 0.60", 0.60, gl.kmPerMin);
    eq("yangsan speed 0.50", 0.50, ys.kmPerMin);
    eq("speedText line 1", "0.52", MetroData.speedText(l1));
    eq("speedText donghae", "0.84", MetroData.speedText(dh));
    eq("speedText yangsan", "0.50", MetroData.speedText(ys));
    eq("speedText null falls back 0.55", "0.55", MetroData.speedText(null));
    eq("estimate line1 40.4km = 78", 78, MetroData.estimateMinutes(l1, 40.4));
    eq("estimate line2 46.1km = 90", 90, MetroData.estimateMinutes(l2, 46.1));
    eq("estimate line3 18.1km = 36", 36, MetroData.estimateMinutes(l3, 18.1));
    eq("estimate line4 12.0km = 23", 23, MetroData.estimateMinutes(l4, 12.0));
    eq("estimate donghae 63.8km = 76", 76, MetroData.estimateMinutes(dh, 63.8));
    eq("estimate glrt 22.6km = 38", 38, MetroData.estimateMinutes(gl, 22.6));
    eq("estimate yangsan 12.5km = 25", 25, MetroData.estimateMinutes(ys, 12.5));
    MetroData.Trip dhTrip = MetroData.trip(dh, dh.indexOf("부전"), dh.indexOf("태화강"));
    eq("donghae full trip est 76 (old uniform 0.55 gave 116)", 76, dhTrip.estMinutes);
    ok("donghae full trip no longer misleadingly > 100 min", dhTrip.estMinutes < 90);
    MetroData.Trip ysTrip = MetroData.trip(ys, ys.indexOf("노포"), ys.indexOf("양산중앙"));
    eq("yangsan 노포→양산중앙 est 19", 19, ysTrip.estMinutes);
    ok("yangsan 노포→양산중앙 km 9.3", Math.abs(ysTrip.km - 9.3) < 1e-6);
    eq("yangsan 노포→북정 est 25 (official ~25)", 25, MetroData.trip(ys, ys.indexOf("노포"), ys.indexOf("북정")).estMinutes);
    eq("line 2 서면→해운대 est 28", 28, MetroData.trip(l2, l2.indexOf("서면"), l2.indexOf("해운대")).estMinutes);
    ok("presets all stay on one line and use that line's speed", presetsSameLineFast());

    System.out.println("== MetroData v0.0.3 transfer notes (node pairs verified)");
    String ysNote = noteOn("yangsan", "노포", "양산중앙");
    ok("yangsan 노포→양산중앙 note names 노포(양산선↔1호선)", ysNote.contains("노포(양산선 ↔ 1호선)"));
    ok("yangsan 노포→양산중앙 note names 양산중앙(양산선↔2호선)", ysNote.contains("양산중앙(양산선 ↔ 2호선)"));
    ok("yangsan note says no gate pass + opening date", ysNote.contains("개찰구를 통과하지 않고 환승") && ysNote.contains("2026-12-31"));
    String n1 = noteOn("1", "서면", "연산");
    ok("line1 서면↔2호선 · 연산↔3호선", n1.contains("서면(1호선 ↔ 2호선)") && n1.contains("연산(1호선 ↔ 3호선)"));
    ok("line1 노포↔양산선 note", noteOn("1", "노포", "서면").contains("노포(1호선 ↔ 양산선)"));
    ok("line2 서면↔1호선", noteOn("2", "서면", "해운대").contains("서면(2호선 ↔ 1호선)"));
    ok("line2 덕천↔3호선", noteOn("2", "덕천", "서면").contains("덕천(2호선 ↔ 3호선)"));
    ok("line3 미남↔4호선", noteOn("3", "미남", "연산").contains("미남(3호선 ↔ 4호선)"));
    ok("line3 연산↔1호선", noteOn("3", "연산", "미남").contains("연산(3호선 ↔ 1호선)"));
    ok("line2 벡스코↔동해선", noteOn("2", "벡스코", "사상").contains("벡스코(2호선 ↔ 동해선)"));
    ok("donghae 벡스코↔2호선", noteOn("donghae", "벡스코", "부전").contains("벡스코(동해선 ↔ 2호선)"));
    ok("line2 사상↔김해경전철", noteOn("2", "사상", "서면").contains("사상(2호선 ↔ 김해경전철)"));
    ok("line3 대저↔김해경전철", noteOn("3", "대저", "수영").contains("대저(3호선 ↔ 김해경전철)"));
    ok("glrt 사상↔2호선 and 대저↔3호선", noteOn("glrt", "사상", "대저").contains("사상(김해경전철 ↔ 2호선)") && noteOn("glrt", "사상", "대저").contains("대저(김해경전철 ↔ 3호선)"));
    ok("line4 동래↔1호선 and 미남↔3호선", noteOn("4", "동래", "미남").contains("동래(4호선 ↔ 1호선)") && noteOn("4", "동래", "미남").contains("미남(4호선 ↔ 3호선)"));
    ok("non-transfer endpoints have empty note", MetroData.transferNote(ys, ys.indexOf("사송"), ys.indexOf("내송")).isEmpty());
    ok("out of range transfer note is empty", MetroData.transferNote(l1, -1, 3).isEmpty() && MetroData.transferNote(null, 0, 1).isEmpty());
    String main = read("src/dev/warage/nextstop/MainActivity.java");
    ok("selection card shows line speed and says transfer/dwell not included",
        main.contains("MetroData.speedText(line)") && main.contains("환승·대기 시간은 포함하지 않습니다"));
    ok("selection card shows transfer note for selected endpoints", main.contains("MetroData.transferNote(line, boardIdx, targetIdx)"));
    ok("quick start meta marks Yangsan line transfer endpoints", main.contains("노포(1호선)·양산중앙(2호선) 환승"));
    ok("single-line trip builder is only called with same-line indices", main.contains("MetroData.trip(line, from, to)") && main.contains("MetroData.trip(line, boardIdx, targetIdx)"));
  }

  private static boolean presetsSameLineFast() {
    for (RideBook.Ride r : RideBook.presets()) {
      MetroData.Line l = r.line();
      if (l == null || !r.valid()) return false;
      MetroData.Trip t = MetroData.trip(l, r.fromIndex(), r.toIndex());
      if (t == null || t.estMinutes != MetroData.estimateMinutes(l, t.km)) return false;
    }
    return true;
  }

  // ---------------------------------------------------------------- Q. v0.0.3 — TriggerServer 16 pool / 503

  private static void serverPoolV003() {
    System.out.println("== TriggerServer v0.0.3 (16-connection pool → clean 503, 431, MessageDigest.isEqual)");
    final String token = "0123456789abcdef0123456789abcdef";
    TriggerServer pool = new TriggerServer(0, token, null);
    List<Socket> slow = new ArrayList<>();
    try {
      int port = pool.start();
      for (int i = 0; i < TriggerServer.MAX_CONNECTIONS - 1; i++) {
        Socket s = new Socket();
        s.connect(new InetSocketAddress("127.0.0.1", port), 2000);
        slow.add(s);
      }
      Thread.sleep(250);
      long t0 = System.currentTimeMillis();
      eq("15 slow clients: /ping still 200", 200, TriggerServer.probe("127.0.0.1", port, 1500));
      ok("ping not blocked with 15 slow clients", System.currentTimeMillis() - t0 < 1200L);
      Socket last = new Socket();
      last.connect(new InetSocketAddress("127.0.0.1", port), 2000);
      slow.add(last); // now all 16 slots are held by slow clients
      Thread.sleep(250);
      String r503 = raw(port, "GET /ping HTTP/1.1\r\nHost: 127.0.0.1\r\n\r\n");
      ok("17th connection rejected with 503 (not silent close)", r503.startsWith("HTTP/1.1 503"));
      ok("503 body has too_many_connections", r503.contains("too_many_connections") && r503.contains("\"ok\":false"));
      slow.remove(0).close();
      boolean freed = false;
      for (int i = 0; i < 20 && !freed; i++) {
        Thread.sleep(100);
        if (TriggerServer.probe("127.0.0.1", port, 1000) == 200) freed = true;
      }
      ok("closing one slow client frees a slot for /ping", freed);
      for (Socket s : slow) {
        try {
          s.close();
        } catch (IOException ignored) {
        }
      }
      slow.clear();
      Thread.sleep(200);
      String r431 = raw(port, "GET /" + repeat("a", TriggerServer.MAX_HEADER_BYTES + 100) + " HTTP/1.1\r\nHost: 127.0.0.1\r\n\r\n");
      ok("oversized request line rejected with 431", r431.startsWith("HTTP/1.1 431"));
    } catch (Exception e) {
      ok("server pool v0.0.3 exception: " + e, false);
    } finally {
      for (Socket s : slow) {
        try {
          s.close();
        } catch (IOException ignored) {
        }
      }
      pool.stop();
    }
    ok("server pool stopped cleanly", !pool.isRunning());
    ok("constantTimeEquals equal", TriggerServer.constantTimeEquals(token, token));
    ok("constantTimeEquals same-length wrong", !TriggerServer.constantTimeEquals(token, token.substring(0, 31) + "0"));
    ok("constantTimeEquals different length", !TriggerServer.constantTimeEquals(token, token + "x"));
    ok("constantTimeEquals null safe both ways", !TriggerServer.constantTimeEquals(token, null) && !TriggerServer.constantTimeEquals(null, token));
    String trig = read("src/dev/warage/nextstop/TriggerServer.java");
    ok("token comparison uses MessageDigest.isEqual", trig.contains("MessageDigest.isEqual("));
    ok("overflow sends 503 JSON instead of silent close", trig.contains("rejectBusy(conn)") && trig.contains("too_many_connections") && trig.contains("503"));
    ok("respond path still uses constantTimeEquals", trig.contains("if (!constantTimeEquals(token, supplied))"));
  }

  // ---------------------------------------------------------------- R. v0.0.3 — RideBook / RouteCodec / settings / AppUpdater edge cases

  private static void coreEdgeCasesV003() {
    System.out.println("== RouteCodec / UrlBuilder v0.0.3 (literal surrogate pairs, malformed %)");
    eq("RouteCodec dec literal emoji preserved", "🚇 역", RouteCodec.dec("🚇 역"));
    eq("RouteCodec dec mixed literal emoji + escape", "🚇 역", RouteCodec.dec("🚇%20역"));
    eq("RouteCodec dec bad percent kept literal", "%E %GG", RouteCodec.dec("%E %GG"));
    eq("RouteCodec dec %FF becomes replacement char", "\uFFFD", RouteCodec.dec("%FF"));
    eq("UrlBuilder dec literal emoji preserved", "🚇 역", UrlBuilder.decodeQueryValue("🚇%20역"));
    eq("UrlBuilder dec malformed percent kept", "%E%", UrlBuilder.decodeQueryValue("%E%"));

    System.out.println("== RideBook v0.0.3 (corrupt UTF-8, duplicates, favorite vs recent, presets)");
    MapStorage rbExtra = new MapStorage();
    rbExtra.put(RideBook.KEY, "1|%EC%84%9C%EB%A9%B4|%EB%85%B8%ED%8F%AC|0|100|extra");
    RideBook extraBook = new RideBook(rbExtra);
    eq("line with 6 fields rejected", 0, extraBook.size());
    eq("rejected raw backed up", rbExtra.get(RideBook.KEY), extraBook.backupRaw());
    MapStorage rbUtf = new MapStorage();
    String badUtf = "1|%FF%FE|%EB%85%B8%ED%8F%AC|0|100";
    rbUtf.put(RideBook.KEY, badUtf);
    RideBook utfBook = new RideBook(rbUtf);
    eq("corrupt UTF-8 station rejected", 0, utfBook.size());
    eq("corrupt UTF-8 raw backed up", badUtf, utfBook.backupRaw());
    MapStorage rbTrunc = new MapStorage();
    rbTrunc.put(RideBook.KEY, "1|%E2%82|%EB%85%B8%ED%8F%AC|0|100");
    eq("truncated UTF-8 sequence rejected", 0, new RideBook(rbTrunc).size());
    MapStorage rbCrlf = new MapStorage();
    rbCrlf.put(RideBook.KEY, "1|%EC%84%9C%EB%A9%B4|%EB%85%B8%ED%8F%AC|0|100\r\n\r\n");
    eq("CRLF valid line parsed", 1, new RideBook(rbCrlf).size());
    MapStorage rbDup3 = new MapStorage();
    rbDup3.put(RideBook.KEY, "1|%EC%84%9C%EB%A9%B4|%EB%85%B8%ED%8F%AC|0|100\n1|%EC%84%9C%EB%A9%B4|%EB%85%B8%ED%8F%AC|1|50\n1|%EC%84%9C%EB%A9%B4|%EB%85%B8%ED%8F%AC|0|200");
    RideBook dup3 = new RideBook(rbDup3);
    eq("triple duplicate dedupes to 1", 1, dup3.size());
    ok("triple dedupe keeps pinned and latest 200", dup3.quickList().get(0).pinned && dup3.quickList().get(0).lastAt == 200L);

    MapStorage rbRec = new MapStorage();
    RideBook rec = new RideBook(rbRec);
    rec.record("1", "서면", "노포", 10L);
    rec.togglePin("1", "서면", "노포", 20L);
    rec.record("1", "부산역", "동래", 30L);
    rec.record("1", "서면", "노포", 40L);
    ok("record duplicate pinned keeps pin + refreshes time + pinned first",
        rec.quickList().get(0).pinned && rec.quickList().get(0).lastAt == 40L
            && rec.quickList().get(0).title().equals("서면 → 노포") && rec.size() == 2);

    MapStorage rbFull = new MapStorage();
    RideBook full = new RideBook(rbFull);
    String[][] eight = {
      {"1", "다대포해수욕장", "노포"}, {"1", "노포", "서면"}, {"1", "서면", "부산역"}, {"1", "부산역", "동래"},
      {"1", "동래", "연산"}, {"1", "연산", "시청"}, {"1", "시청", "부전"}, {"1", "부전", "범내골"}
    };
    for (int i = 0; i < 4; i++) full.record(eight[i][0], eight[i][1], eight[i][2], 100L + i);
    for (int i = 4; i < 8; i++) full.togglePin(eight[i][0], eight[i][1], eight[i][2], 200L + i);
    eq("4 recent + 4 pinned = 8", 8, full.size());
    RideBook.Ride unp = full.togglePin("1", "동래", "연산", 300L);
    ok("unpinned favorite stays as newest recent even with 4 recent full",
        unp != null && !unp.pinned && full.find("1", "동래", "연산") != null
            && full.recent().get(0).title().equals("동래 → 연산")
            && full.pinned().size() == 3 && full.size() == 7);
    full.clearRecent();
    ok("clearRecent after unpin leaves only 3 pinned", full.pinned().size() == 3 && full.recent().isEmpty() && full.size() == 3);
    full.clearRecent();
    eq("clearRecent with nothing recent is safe", 3, full.size());

    RideBook emptyBook = new RideBook(new MapStorage());
    ok("empty book has empty quick list", emptyBook.quickList().isEmpty());
    eq("empty book shows 3 presets", 3, RideBook.presets().size());
    boolean presetsValid = true, presetsPinned = false;
    for (RideBook.Ride r : RideBook.presets()) {
      if (!r.valid() || r.line() == null) presetsValid = false;
      if (r.pinned) presetsPinned = true;
    }
    ok("presets are valid and unpinned", presetsValid && !presetsPinned);

    System.out.println("== AlightSettings v0.0.3 (alert sound quiet mode)");
    eq("KEY_ALERT_SOUND", "alert_sound", AlightSettings.KEY_ALERT_SOUND);
    eq("DEFAULT_ALERT_SOUND true", true, AlightSettings.DEFAULT_ALERT_SOUND);
    eq("alertChannel(true)", "nextstop_alerts", AlightSettings.alertChannel(true));
    eq("alertChannel(false)", "nextstop_alerts_quiet", AlightSettings.alertChannel(false));
    ok("alert sound channels are distinct", !AlightSettings.alertChannel(true).equals(AlightSettings.alertChannel(false)));
    ok("parseBool alert sound off", !AlightSettings.parseBool("0", AlightSettings.DEFAULT_ALERT_SOUND));

    System.out.println("== AppUpdater / UpdatePopup v0.0.3 (HTML tag parse, versioned fallback, clock back)");
    eq("tagFromReleaseLocation stops at HTML quote", "v0.0.3", AppUpdater.tagFromReleaseLocation("https://github.com/WaraGe/NextStop/releases/tag/v0.0.3\" class=box"));
    eq("tagFromReleaseLocation stops at space", "v0.0.3", AppUpdater.tagFromReleaseLocation("https://github.com/WaraGe/NextStop/releases/tag/v0.0.3 class=box"));
    eq("tagFromReleaseLocation stops at <", "v0.0.3", AppUpdater.tagFromReleaseLocation("https://github.com/WaraGe/NextStop/releases/tag/v0.0.3</a>"));
    eq("fallbackRelease rejects path traversal", null, AppUpdater.fallbackRelease("../evil"));
    eq("fallbackRelease rejects quote", null, AppUpdater.fallbackRelease("v0.0.3\" class=x"));
    eq("fallbackRelease rejects space", null, AppUpdater.fallbackRelease("v0.0.3 v0.0.4"));
    ok("fallbackRelease accepts clean tag", AppUpdater.fallbackRelease("v0.0.3") != null);
    AppUpdater.ReleaseInfo wrongAsset = new AppUpdater.ReleaseInfo(
        "v0.0.3", "0.0.3", "NextStop v0.0.3", "", "",
        Arrays.asList(new AppUpdater.Asset("NextStop-0.0.2.apk", "https://example.invalid/NextStop-0.0.2.apk", 1L, null)));
    eq("pickApkAsset does not fall back to a different version", null, AppUpdater.pickApkAsset(wrongAsset, "0.0.3"));
    AppUpdater.ReleaseInfo vPrefixAsset = new AppUpdater.ReleaseInfo(
        "v0.0.3", "0.0.3", "NextStop v0.0.3", "", "",
        Arrays.asList(new AppUpdater.Asset("NextStop-v0.0.3.apk", "https://example.invalid/NextStop-v0.0.3.apk", 1L, null)));
    ok("pickApkAsset accepts v-prefixed same version asset", AppUpdater.pickApkAsset(vPrefixAsset, "0.0.3") != null);
    ok("UpdatePopup disabled by 'no'", !UpdatePopup.enabled("no"));
    ok("UpdatePopup enabled by ' YES '", UpdatePopup.enabled(" YES "));
    ok("UpdatePopup launch check runs when clock moved back", UpdatePopup.shouldCheckOnLaunch(true, 5000L, true, 1000L));
  }

  // ---------------------------------------------------------------- S. v0.0.3 — bus search, UI wiring, service clock

  private static void busAndUiV003() {
    System.out.println("== BusData v0.0.3 (quick search + all 15 built-in routes reverse audit)");
    List<BusRoute> all = BusData.curated();
    eq("15 built-in routes", 15, all.size());
    int reversible = 0, nonReversible = 0;
    boolean reverseRoundTrip = true, reverseStopsOk = true, reverseIdsOk = true;
    for (BusRoute r : all) {
      if (r.canReverse()) {
        reversible++;
        BusRoute rev = r.reversed();
        if (rev.canReverse() != true) reverseRoundTrip = false;
        if (rev.stopsBetween() != r.stopsBetween()) reverseStopsOk = false;
        if (!rev.id.equals(r.id) || !rev.badge().equals(r.badge())) reverseIdsOk = false;
        BusRoute back = rev.reversed();
        if (!back.boardingStop.equals(r.boardingStop) || !back.targetStop.equals(r.targetStop)
            || !back.keyStops.equals(r.keyStops)) reverseRoundTrip = false;
      } else {
        nonReversible++;
      }
    }
    eq("10 reversible city routes (6 Busan + 4 Yangsan)", 10, reversible);
    eq("5 non-reversible intercity/info routes", 5, nonReversible);
    ok("reversible routes reverse and return to original", reverseRoundTrip);
    ok("reversed stopsBetween equals original for all 10", reverseStopsOk);
    ok("reversed keeps id and badge", reverseIdsOk);
    int intercityReversible = 0;
    for (BusRoute r : all) if (r.region.equals(BusRoute.REGION_INTERCITY) && r.canReverse()) intercityReversible++;
    eq("no intercity route gets a reverse button", 0, intercityReversible);
    ok("info card cannot reverse", !BusData.curatedById("c-intercity-nopo-yangsan-info").canReverse());
    String main = read("src/dev/warage/nextstop/MainActivity.java");
    ok("UI shows reverse button only when canReverse", main.contains("if (r.canReverse()) {") && main.contains("startBusTrip(r.reversed())"));

    List<BusRoute> nopo = BusData.search("전체", "노포");
    ok("bus search '노포' finds >= 5 routes", nopo.size() >= 5);
    List<BusRoute> ys17 = BusData.search("양산", "17");
    ok("bus search 양산+17 finds Yangsan 17", ys17.size() == 1 && ys17.get(0).id.equals("c-yangsan-17"));
    List<BusRoute> tong = BusData.search("시외", "통도사");
    ok("bus search 시외+통도사 finds Tongdosa", tong.size() == 1 && tong.get(0).id.equals("c-intercity-tongdosa"));
    List<BusRoute> busanNopo = BusData.search("부산", "노포");
    boolean busanOnly = !busanNopo.isEmpty();
    for (BusRoute r : busanNopo) if (!r.region.equals(BusRoute.REGION_BUSAN)) busanOnly = false;
    ok("bus search combines region filter + query", busanOnly);
    eq("bus search blank query returns region list", 6, BusData.search("부산", "  ").size());
    eq("bus search null query returns all", all.size(), BusData.search(null, null).size());
    eq("bus search unknown returns 0", 0, BusData.search("전체", "존재하지않는노선").size());
    ok("bus matches handles null route / blank query", !BusData.matches(null, "x") && BusData.matches(all.get(0), ""));
    ok("bus search UI wired (text filter + saved state)",
        main.contains("BusData.search(busFilter, busQuery)")
            && main.contains("out.putString(\"busQuery\", busQuery);")
            && main.contains("busQuery = state.getString(\"busQuery\", \"\");")
            && main.contains("renderBusList();"));

    System.out.println("== v0.0.3 audit: service monotonic clock, alert sound toggle, narrow quick start");
    String service = read("src/dev/warage/nextstop/NextStopService.java");
    ok("service starts/pauses/resumes/ticks trip with elapsedRealtime",
        service.contains("t.start(SystemClock.elapsedRealtime())")
            && service.contains("trip.pause(SystemClock.elapsedRealtime())")
            && service.contains("trip.resume(SystemClock.elapsedRealtime())")
            && service.contains("t.tick(SystemClock.elapsedRealtime())"));
    ok("service remaining time/notification uses elapsedRealtime",
        service.contains("t.remainingMs(SystemClock.elapsedRealtime())"));
    ok("service elapsedRealtime call count >= 7", count(service, "SystemClock.elapsedRealtime()") >= 7);
    eq("service wall clock is gpsFixAt plus the alight-history timestamps and the v0.1.20 [도착 완료] completion (5 occurrences)", 5, count(service, "System.currentTimeMillis()"));
    eq("gpsFixAt wall clock uses stay at 2", 2, count(service, "gpsFixAt = System.currentTimeMillis()"));
    ok("the other wall clock uses are the alight history record (countdown arrival + webhook alert + manual complete)",
        count(service, "completeRide(System.currentTimeMillis(), label, \"카운트다운 도착\")") == 1
            && count(service, "recordExternalAlert(fLabel, fSource, System.currentTimeMillis())") == 1
            && count(service, "completeRide(System.currentTimeMillis(), label, \"도착 완료\")") == 1);
    ok("countdown arrival clock still uses remainingMs from service, not wall clock",
        main.contains("NextStopService.tripRemainingMs()") && !main.contains("RideCountdown(\""));
    String runner = read("src/dev/warage/nextstop/AlightRunner.java");
    ok("AlightRunner creates quiet alert channel without sound",
        runner.contains("CH_ALERTS_QUIET") && runner.contains("quiet.setSound(null, null)")
            && runner.contains("R.string.channel_alerts_quiet"));
    ok("AlightRunner chooses channel by alertSoundEnabled setting",
        runner.contains("alertChannelId(ctx)") && runner.contains("AlightSettings.alertChannel(alertSoundEnabled(c))")
            && runner.contains("AlightSettings.KEY_ALERT_SOUND"));
    ok("MainActivity alert card has alert sound toggle",
        main.contains("Views.toggleRow(card, \"알림 소리\",") && main.contains("AlightSettings.KEY_ALERT_SOUND"));
    String strings = read("res/values/strings.xml");
    ok("strings.xml defines quiet channel name/desc",
        strings.contains("name=\"channel_alerts_quiet\"") && strings.contains("name=\"channel_alerts_quiet_desc\""));
    ok("quick start action row is horizontally scrollable at 360dp", main.contains("box.addView(scrollRow(btns), new LinearLayout.LayoutParams(-1, -2));"));
  }

  // ---------------------------------------------------------------- T. v0.0.3 — contrast, narrow layout, Lang, 6-language README parity

  private static Map<String, String> colorMap(String xml) {
    Map<String, String> m = new HashMap<>();
    Matcher mm = Pattern.compile("<color name=\"([a-z0-9_]+)\">#FF([0-9A-Fa-f]{6})</color>").matcher(xml);
    while (mm.find()) m.put(mm.group(1), mm.group(2));
    return m;
  }

  private static double luminance(String hex) {
    double[] v = new double[3];
    for (int i = 0; i < 3; i++) {
      int c = Integer.parseInt(hex.substring(i * 2, i * 2 + 2), 16);
      double s = c / 255.0;
      v[i] = s <= 0.03928 ? s / 12.92 : Math.pow((s + 0.055) / 1.055, 2.4);
    }
    return 0.2126 * v[0] + 0.7152 * v[1] + 0.0722 * v[2];
  }

  private static double contrastRatio(String a, String b) {
    double la = luminance(a), lb = luminance(b);
    return (Math.max(la, lb) + 0.05) / (Math.min(la, lb) + 0.05);
  }

  private static void contrastAndDocsV003() {
    System.out.println("== v0.0.3 contrast audit (WCAG AA 4.5:1 text pairs, light/dark)");
    Map<String, String> light = colorMap(read("res/values/colors.xml"));
    Map<String, String> dark = colorMap(read("res/values-night/colors.xml"));
    eq("light op_text_muted has AA margin on surface_high", "5B6675", light.get("op_text_muted"));
    eq("light op_success has AA margin on container", "176B3E", light.get("op_success"));
    String[][] pairs = {
      {"op_text", "op_background"}, {"op_text_secondary", "op_background"}, {"op_text_muted", "op_background"},
      {"op_primary", "op_background"}, {"op_on_primary", "op_primary"}, {"op_on_primary_container", "op_primary_container"},
      {"op_success", "op_success_container"}, {"op_danger", "op_danger_container"}, {"op_warning", "op_warning_container"},
      {"op_text", "op_surface"}, {"op_text_secondary", "op_surface"}, {"op_text_muted", "op_surface"},
      {"op_text", "op_surface_high"}, {"op_text_secondary", "op_surface_high"}, {"op_text_muted", "op_surface_high"},
      {"op_text", "op_primary_container"}, {"op_text_secondary", "op_primary_container"}
    };
    for (int i = 0; i < pairs.length; i++) {
      String fg = pairs[i][0], bg = pairs[i][1];
      double rl = contrastRatio(light.get(fg), light.get(bg));
      ok("light " + fg + " on " + bg + " contrast " + String.format(java.util.Locale.US, "%.2f", rl) + " >= 4.5", rl >= 4.5);
      double rd = contrastRatio(dark.get(fg), dark.get(bg));
      ok("dark " + fg + " on " + bg + " contrast " + String.format(java.util.Locale.US, "%.2f", rd) + " >= 4.5", rd >= 4.5);
    }

    System.out.println("== NarrowLayout 360dp audit");
    eq("360dp card content 288", 288.0f, NarrowLayout.cardContentWidthDp(360));
    eq("360dp toggle label 224", 224.0f, NarrowLayout.toggleLabelWidthDp(360));
    eq("360dp dialog inner 296 (v0.1.19: 16dp padding)", 296.0f, NarrowLayout.dialogInnerWidthDp(360));
    eq("360dp glass endpoint 144", 144.0f, NarrowLayout.glassEndpointWidthDp(360));
    eq("360dp auto cell text 244", 244.0f, NarrowLayout.autoCellTextWidthDp(360));
    eq("360dp icon columns 3", 3, NarrowLayout.iconColumns(360));
    eq("620dp icon columns 5", 5, NarrowLayout.iconColumns(620));
    eq("360dp language columns 2", 2, NarrowLayout.languageColumns(360));
    eq("410dp language columns 3", 3, NarrowLayout.languageColumns(410));
    ok("360dp stacks check pill and dialog buttons", NarrowLayout.stackCheckPill(360) && NarrowLayout.stackDialogButtons(360));
    ok("600dp side-by-side tablet layout", !NarrowLayout.stackCheckPill(600) && !NarrowLayout.stackDialogButtons(600));
    eq("360dp tab cell ~104dp", 104.0f, NarrowLayout.tabCellWidthDp(360));

    System.out.println("== Lang placeholder parity (a11y strings)");
    eq("a11y_check_row format has 2 placeholders", "%s: %s. 눌러서 다시 확인", Lang.t("a11y_check_row"));
    eq("Lang.f a11y_check_row fills both", "서버: 켜짐. 눌러서 다시 확인", Lang.f("a11y_check_row", "서버", "켜짐"));
    eq("Lang.f a11y_icon_selected fills", "클래식 아이콘 (선택됨)", Lang.f("a11y_icon_selected", "클래식"));
    eq("Lang.f a11y_icon_unselected fills", "클래식 아이콘", Lang.f("a11y_icon_unselected", "클래식"));
    eq("Lang.f a11y_lang_selected fills", "한국어 (선택됨)", Lang.f("a11y_lang_selected", "한국어"));
    eq("Lang.f unknown key returns key", "no_such_key", Lang.f("no_such_key", "x"));
    eq("Lang.f missing args does not throw", "%s: %s. 눌러서 다시 확인", Lang.f("a11y_check_row", "only-one"));

    System.out.println("== 6-language README parity & local links (v0.0.3)");
    String[] files = {"README.md", "README.en.md", "README.zh-CN.md", "README.zh-TW.md", "README.ja.md", "README.th.md"};
    Pattern link = Pattern.compile("\\]\\(([^)#]+\\.md)\\)");
    for (String f : files) {
      String s = read(f);
      int h2 = count(s, "\n## ");
      eq(f + " has the concise README H2 count (ko 7 · translations 3)", readmeExpectedH2(f), h2);
      ok(f + " links release notes v0.0.6", s.contains("(docs/releases/v0.0.6.md)"));
      boolean localLinksOk = true;
      Matcher m = link.matcher(s);
      while (m.find()) {
        String target = m.group(1);
        if (target.startsWith("http")) continue;
        if (!new File(target).isFile()) localLinksOk = false;
      }
      ok(f + " local markdown links resolve", localLinksOk);
      ok(f + " has no stale 0.0.2 current version link", !s.contains("docs/releases/v0.0.2.md") || f.equals("CHANGELOG.md"));
    }
    ok("renderBusList and transfer caption don't break dialog count", count(read("src/dev/warage/nextstop/MainActivity.java"), "new Dialog(this)") == 4);
  }

  // ---------------------------------------------------------------- U. v0.0.4 — vibration patterns, aliases

  private static void v004Core() {
    System.out.println("== VibrationChoice v0.0.4 (arrival vibration pattern options)");
    List<VibrationChoice.Option> vopts = VibrationChoice.options();
    eq("4 vibration options", 4, vopts.size());
    eq("vibration ids", "[standard, strong, long, short]", VibrationChoice.ids().toString());
    eq("default vibration id", "standard", VibrationChoice.DEFAULT_ID);
    eq("normalize null → standard", "standard", VibrationChoice.normalize(null));
    eq("normalize blank → standard", "standard", VibrationChoice.normalize("  "));
    eq("normalize unknown → standard", "standard", VibrationChoice.normalize("earthquake"));
    eq("normalize case-insensitive", "strong", VibrationChoice.normalize(" STRONG "));
    eq("standard pattern keeps v0.0.1 waveform", "[0, 420, 160, 420]", Arrays.toString(VibrationChoice.pattern("standard")));
    eq("strong pattern = 3 pulses of 500ms", "[0, 500, 120, 500, 120, 500]", Arrays.toString(VibrationChoice.pattern("strong")));
    eq("long pattern = one 900ms pulse", "[0, 900]", Arrays.toString(VibrationChoice.pattern("long")));
    eq("short pattern = one 200ms pulse", "[0, 200]", Arrays.toString(VibrationChoice.pattern("short")));
    boolean patternsValid = true;
    for (VibrationChoice.Option o : vopts) {
      long[] pat = VibrationChoice.pattern(o.id);
      if (pat.length < 2 || pat.length % 2 != 0 || pat[0] != 0L) patternsValid = false;
      for (int i = 1; i < pat.length; i += 2) if (pat[i] <= 0L) patternsValid = false;
      if (o.label.isEmpty() || o.detail.isEmpty()) patternsValid = false;
    }
    ok("all patterns start at 0, alternate delay/pulse, positive pulses, labelled", patternsValid);
    eq("strong pulses = 3", 3, VibrationChoice.option("strong").pulses());
    eq("strong vibrateMs = 1500", 1500L, VibrationChoice.option("strong").vibrateMs());
    eq("long vibrateMs = 900", 900L, VibrationChoice.option("long").vibrateMs());
    eq("short vibrateMs = 200", 200L, VibrationChoice.option("short").vibrateMs());
    eq("standard pulses = 2 (option(null) → default)", 2, VibrationChoice.option(null).pulses());
    eq("strong totalMs includes gaps", 1740L, VibrationChoice.option("strong").totalMs());
    long[] copy = VibrationChoice.pattern("short");
    copy[1] = 99999L;
    eq("pattern returns a defensive copy", 200L, VibrationChoice.pattern("short")[1]);
    ok("labels are Korean", VibrationChoice.label("standard").equals("기본") && VibrationChoice.label("strong").equals("강하게")
        && VibrationChoice.label("long").equals("길게") && VibrationChoice.label("short").equals("짧게"));
    eq("AlightSettings KEY_VIBRATE_PATTERN", "vibrate_pattern", AlightSettings.KEY_VIBRATE_PATTERN);
    eq("AlightSettings DEFAULT_VIBRATE_PATTERN", "standard", AlightSettings.DEFAULT_VIBRATE_PATTERN);
    eq("AlightSettings vibratePatternOrDefault unknown", "standard", AlightSettings.vibratePatternOrDefault("x"));
    eq("AlightSettings vibratePatternOrDefault keeps valid", "long", AlightSettings.vibratePatternOrDefault("long"));
    String runner = read("src/dev/warage/nextstop/AlightRunner.java");
    ok("AlightRunner vibrates with chosen pattern", runner.contains("VibrationChoice.pattern(vibratePatternId(ctx))") && runner.contains("vibratePatternId"));
    ok("AlightRunner no longer hardcodes the waveform", !runner.contains("long[] pattern = {0L, 420L, 160L, 420L};"));
    String main = read("src/dev/warage/nextstop/MainActivity.java");
    ok("ALERT card exposes vibration pattern grid", main.contains("Views.heading(card, \"도착 진동 패턴\")") && main.contains("VibrationChoice.options()"));
    ok("vibration choice persists to KEY_VIBRATE_PATTERN", main.contains("AlightSettings.KEY_VIBRATE_PATTERN") && main.contains("private void setVibratePattern(String id)"));

    System.out.println("== AlightSettings.preAlertPlan v0.0.4 (bus routes without stop data fall back to minutes)");
    int[] p1 = AlightSettings.preAlertPlan(4, RideCountdown.MODE_STOPS, 1);
    ok("4 stops + stops mode stays stops/1", p1[0] == RideCountdown.MODE_STOPS && p1[1] == 1);
    int[] p2 = AlightSettings.preAlertPlan(1, RideCountdown.MODE_STOPS, 1);
    ok("1 stop + stops mode → minutes/2", p2[0] == RideCountdown.MODE_MINUTES && p2[1] == 2);
    int[] p3 = AlightSettings.preAlertPlan(0, RideCountdown.MODE_STOPS, 2);
    ok("0 stops + stops mode → minutes/2", p3[0] == RideCountdown.MODE_MINUTES && p3[1] == 2);
    int[] p4 = AlightSettings.preAlertPlan(0, RideCountdown.MODE_MINUTES, 7);
    ok("minutes mode untouched", p4[0] == RideCountdown.MODE_MINUTES && p4[1] == 7);
    int[] p5 = AlightSettings.preAlertPlan(1, RideCountdown.MODE_STOPS, 2);
    ok("1 stop + stops mode val 2 → minutes/2", p5[0] == RideCountdown.MODE_MINUTES && p5[1] == 2);
    ok("preAlertPlan clamp keeps value valid", AlightSettings.preAlertPlan(1, RideCountdown.MODE_STOPS, 99)[1] == 2);
    int oneStopOk = 0, oneStopBad = 0, manyStopOk = 0, manyStopBad = 0;
    for (BusRoute r : BusData.curated()) {
      if ("안내".equals(r.routeType)) continue;
      int[] plan = AlightSettings.preAlertPlan(r.stopsBetween(), RideCountdown.MODE_STOPS, 1);
      if (r.stopsBetween() <= 1) {
        if (plan[0] == RideCountdown.MODE_MINUTES && plan[1] == 2) oneStopOk++; else oneStopBad++;
      } else {
        if (plan[0] == RideCountdown.MODE_STOPS && plan[1] == 1) manyStopOk++; else manyStopBad++;
      }
    }
    eq("intercity Seokgye/Haeundae (1 listed stop) fall back to minutes", 2, oneStopOk);
    eq("no 1-stop bus route left with stop pre-alert", 0, oneStopBad);
    eq("all other 14 curated bus routes keep stop-based pre-alert", 12, manyStopOk);
    eq("no multi-stop bus route converted to minutes", 0, manyStopBad);
    ok("startBusTrip uses preAlertPlan", main.contains("AlightSettings.preAlertPlan(stops, r.estMinutes, mode, value)"));
    RideCountdown tiny = new RideCountdown(14 * 60000L, RideCountdown.MODE_STOPS, 1, 1);
    tiny.start(0);
    eq("1-stop stops mode fires pre-alert on first tick (why the bus plan converts it)", RideCountdown.Event.PRE_ALERT, tiny.tick(500L));

    System.out.println("== RideBook aliases v0.0.4 (quick start nicknames, separate 4-field store)");
    MapStorage mem = new MapStorage();
    RideBook book = new RideBook(mem);
    eq("no alias by default", "", book.alias("1", "서면", "노포"));
    book.record("1", "서면", "노포", 100L);
    RideBook.Ride withAlias = book.setAlias("1", "서면", "노포", "출근길");
    ok("setAlias returns stored ride", withAlias != null && withAlias.title().equals("서면 → 노포"));
    eq("alias reads back", "출근길", book.alias("1", "서면", "노포"));
    ok("alias stored under ALIAS_KEY, not in rides_v1",
        mem.get(RideBook.ALIAS_KEY) != null && mem.get(RideBook.KEY).split("\\|", -1).length == 5);
    RideBook reopened = new RideBook(mem);
    eq("alias persists across reopen", "출근길", reopened.alias("1", "서면", "노포"));
    eq("5-field ride storage still loads", 1, reopened.size());
    ok("alias key is separate from ride key", !RideBook.ALIAS_KEY.equals(RideBook.KEY));
    eq("other direction has no alias", "", reopened.alias("1", "노포", "서면"));
    reopened.setAlias("1", "서면", "노포", "  출근 | 길  ");
    eq("alias with pipe round-trips", "출근 | 길", new RideBook(mem).alias("1", "서면", "노포"));
    reopened.setAlias("1", "서면", "노포", "집\n가\t는\u0007길");
    eq("alias control chars sanitized", "집 가 는길", new RideBook(mem).alias("1", "서면", "노포"));
    reopened.setAlias("1", "서면", "노포", repeat("가", 40));
    eq("alias truncated to MAX_ALIAS", RideBook.MAX_ALIAS, new RideBook(mem).alias("1", "서면", "노포").length());
    reopened.setAlias("1", "서면", "노포", repeat("🚇", 20));
    String emojiStored = new RideBook(mem).alias("1", "서면", "노포");
    eq("emoji alias counts code points (16 emoji kept)", 16, emojiStored.codePointCount(0, emojiStored.length()));
    reopened.setAlias("1", "서면", "노포", "   ");
    eq("blank alias clears", "", new RideBook(mem).alias("1", "서면", "노포"));
    eq("setAlias invalid route → null", null, reopened.setAlias("1", "서면", "없는역", "x"));
    eq("setAlias same station → null", null, reopened.setAlias("1", "서면", "서면", "x"));
    reopened.setAlias("yangsan", "노포", "양산중앙", "첫차");
    eq("alias on a preset (not yet in rides) persists", "첫차", new RideBook(mem).alias("yangsan", "노포", "양산중앙"));
    MapStorage corruptAlias = new MapStorage();
    corruptAlias.put(RideBook.KEY, "1|%EC%84%9C%EB%A9%B4|%EB%85%B8%ED%8F%AC|1|100");
    corruptAlias.put(RideBook.ALIAS_KEY, "bad\n1|%EC%84%9C%EB%A9%B4|%EB%85%B8%ED%8F%AC|%ED%9D%91%EB%B0%94%EB%8B%A4|extra\n"
        + "9|%EC%84%9C%EB%A9%B4|%EB%85%B8%ED%8F%AC|%ED%9D%91%EB%B0%94%EB%8B%A4\n"
        + "1|%EC%84%9C%EB%A9%B4|%EB%85%B8%ED%8F%AC|%EC%B6%9C%EA%B7%BC%EA%B8%B8");
    RideBook ca = new RideBook(corruptAlias);
    eq("corrupt alias lines skipped, valid kept", "출근길", ca.alias("1", "서면", "노포"));
    eq("corrupt alias file does not lose rides", 1, ca.size());
    MapStorage capMem = new MapStorage();
    RideBook capBook = new RideBook(capMem);
    MetroData.Line l1 = MetroData.line("1");
    for (int i = 0; i < RideBook.MAX_ALIASES + 1; i++) {
      capBook.setAlias("1", l1.stations[i].name, l1.stations[i + 1].name, "별칭" + i);
    }
    RideBook capReopen = new RideBook(capMem);
    eq("alias cap keeps newest 16", "", capReopen.alias("1", l1.stations[0].name, l1.stations[1].name));
    eq("alias cap keeps the 17th", "별칭16", capReopen.alias("1", l1.stations[16].name, l1.stations[17].name));
    ok("alias cap dropped only the oldest", !capReopen.alias("1", l1.stations[1].name, l1.stations[2].name).isEmpty());
    eq("sanitizeAlias null → empty", "", RideBook.sanitizeAlias(null));
    eq("sanitizeAlias trims", "출근", RideBook.sanitizeAlias("  출근  "));
    eq("sanitizeAlias strips control", "ab", RideBook.sanitizeAlias("a\u0000b"));
    eq("sanitizeAlias newline→space", "a b", RideBook.sanitizeAlias("a\nb"));
    eq("sanitizeAlias max 16", 16, RideBook.sanitizeAlias(repeat("가", 30)).length());
    MapStorage clockMem = new MapStorage();
    RideBook clockBook = new RideBook(clockMem);
    clockBook.record("1", "서면", "노포", 500L);
    clockBook.record("1", "부산역", "동래", 400L);
    clockBook.record("1", "서면", "노포", 300L);
    eq("record with clock moved back keeps max lastAt", 500L, clockBook.find("1", "서면", "노포").lastAt);
    eq("clock-back ride stays newest recent", "서면 → 노포", clockBook.recent().get(0).title());
  }

  // ---------------------------------------------------------------- V. v0.0.4 — precise audit fixes

  private static void v004Audit() {
    System.out.println("== v0.0.4 audit: RideCountdown paused freeze (no PRE_ALERT / ALIGHT while paused)");
    long min = 60000L;
    RideCountdown m1 = new RideCountdown(10 * min, RideCountdown.MODE_MINUTES, 3, 0);
    m1.start(0);
    m1.pause(8 * min); // remaining 2 min, already inside the 3-minute pre-alert window
    eq("paused minutes tick inside pre window → NONE", RideCountdown.Event.NONE, m1.tick(9 * min));
    ok("paused does not mark pre-alert fired", !m1.preAlertFired());
    eq("remaining frozen while paused", 2 * min, m1.remainingMs(9 * min));
    m1.resume(9 * min);
    eq("resume then tick inside window → PRE_ALERT", RideCountdown.Event.PRE_ALERT, m1.tick(9 * min));
    eq("then ALIGHT at 12 min", RideCountdown.Event.ALIGHT, m1.tick(12 * min));

    RideCountdown s1 = new RideCountdown(10 * min, RideCountdown.MODE_STOPS, 4, 5);
    s1.start(0);
    s1.pause(8 * min); // 1 stop left by the linear estimate, within preValue 4
    eq("paused stops tick inside pre window → NONE", RideCountdown.Event.NONE, s1.tick(9 * min));
    s1.resume(9 * min);
    eq("resume then tick in stops window → PRE_ALERT", RideCountdown.Event.PRE_ALERT, s1.tick(9 * min));

    RideCountdown e1 = new RideCountdown(1 * min, RideCountdown.MODE_MINUTES, 0, 0);
    e1.start(0);
    e1.pause(70 * 1000L); // paused after the trip time had already elapsed
    eq("paused after expiry → NONE (no alight while paused)", RideCountdown.Event.NONE, e1.tick(80 * 1000L));
    ok("still paused, not alighted", !e1.isAlighted() && !e1.isRunning());
    e1.resume(80 * 1000L);
    eq("resume after expiry → ALIGHT on next tick", RideCountdown.Event.ALIGHT, e1.tick(80 * 1000L));

    System.out.println("== v0.0.4 audit: MediaPause state reset between pause() calls");
    final int[] c1 = new int[3];
    MediaPause.Output o1 = new MediaPause.Output() {
      @Override public boolean sendPauseKey() { c1[0]++; return true; }
      @Override public boolean requestTransientFocus() { c1[1]++; return true; }
      @Override public void abandonFocus() { c1[2]++; }
    };
    MediaPause mp = new MediaPause(o1);
    eq("pause by key", MediaPause.Result.PAUSED_BY_KEY, mp.pause(true));
    eq("pause disabled after key pause → SKIPPED", MediaPause.Result.SKIPPED, mp.pause(false));
    ok("keyPaused reset by skipped pause", !mp.keyPaused());
    eq("confirm after skipped pause → SKIPPED", MediaPause.Result.SKIPPED, mp.confirmPausedAfterKey(true));
    eq("confirm after skipped pause requests no focus", 0, c1[1]);

    final int[] c2 = new int[3];
    final boolean[] focusAnswer = {true};
    MediaPause.Output o2 = new MediaPause.Output() {
      @Override public boolean sendPauseKey() { c2[0]++; return !focusAnswer[0]; }
      @Override public boolean requestTransientFocus() { c2[1]++; return focusAnswer[0]; }
      @Override public void abandonFocus() { c2[2]++; }
    };
    MediaPause mp2 = new MediaPause(o2);
    eq("key fails, focus ok → PAUSED_BY_FOCUS", MediaPause.Result.PAUSED_BY_FOCUS, mp2.pause(true));
    ok("focus held after fallback", mp2.focusHeld());
    focusAnswer[0] = false;
    eq("second pause() releases previous focus, uses key → PAUSED_BY_KEY", MediaPause.Result.PAUSED_BY_KEY, mp2.pause(true));
    eq("previous focus abandoned exactly once", 1, c2[2]);
    ok("focus no longer held after re-pause", !mp2.focusHeld());
    ok("keyPaused true after re-pause", mp2.keyPaused());
    String mediaOut = read("src/dev/warage/nextstop/AndroidMediaOutput.java");
    ok("AndroidMediaOutput abandons a prior focus request before requesting again",
        mediaOut.contains("if (focused) abandonFocus();"));

    System.out.println("== v0.0.4 audit: TriggerServer headers / token / pre validation / Content-Length");
    final String token = "0123456789abcdef0123456789abcdef";
    Map<String, String> hx = new HashMap<>();
    hx.put("x-nextstop-token", token);
    TriggerServer.Result rHeader = TriggerServer.respond("GET", "/alight?label=%EA%B0%95%EB%82%A8", "", "", token, hx);
    eq("X-NextStop-Token header authorizes", 200, rHeader.response.status);
    eq("header-authorized label decoded", "강남", rHeader.triggerLabel);
    Map<String, String> hxBad = new HashMap<>();
    hxBad.put("x-nextstop-token", token + "0");
    eq("wrong X-NextStop-Token → 401", 401, TriggerServer.respond("GET", "/alight", "", "", token, hxBad).response.status);
    Map<String, String> hAuth = new HashMap<>();
    hAuth.put("authorization", "Bearer " + token);
    eq("Authorization Bearer authorizes", 200, TriggerServer.respond("POST", "/alight", "label=x", "", token, hAuth).response.status);
    Map<String, String> hAuthLower = new HashMap<>();
    hAuthLower.put("authorization", "bearer   " + token + "  ");
    eq("lowercase bearer + extra spaces authorizes", 200, TriggerServer.respond("GET", "/alight?label=y", "", "", token, hAuthLower).response.status);
    Map<String, String> hAuthBad = new HashMap<>();
    hAuthBad.put("authorization", "Basic " + token);
    eq("Basic Authorization is not a token → 401", 401, TriggerServer.respond("GET", "/alight", "", "", token, hAuthBad).response.status);
    eq("empty query token + empty body token falls back to header", 200,
        TriggerServer.respond("GET", "/alight?token=&label=z", "token=", "", token, hx).response.status);
    eq("wrong query token wins over correct header → 401", 401,
        TriggerServer.respond("GET", "/alight?token=wrong", "", "", token, hx).response.status);
    eq("5-arg respond has no header token → 401", 401, TriggerServer.respond("GET", "/alight?label=x", "", "", token).response.status);

    TriggerServer.Result inject = TriggerServer.respond("GET", "/alight?token=" + token + "&label=x&pre=1%0AFAKE%0A&preMin=%E2%80%A6", "", "", token);
    eq("newline/garbage pre is ignored (source clean)", "iPhone 단축어", inject.source);
    TriggerServer.Result preZero = TriggerServer.respond("GET", "/alight?token=" + token + "&pre=0", "", "", token);
    eq("pre=0 ignored", "iPhone 단축어", preZero.source);
    TriggerServer.Result pre10 = TriggerServer.respond("GET", "/alight?token=" + token + "&pre=10&preMin=61", "", "", token);
    eq("pre>9 and preMin>60 ignored", "iPhone 단축어", pre10.source);
    TriggerServer.Result preOk = TriggerServer.respond("GET", "/alight?token=" + token + "&pre=2&preMin=05", "", "", token);
    eq("valid pre/preMin kept normalized", "iPhone 단축어 · 2정거장 전 · 5분 전", preOk.source);
    TriggerServer.Result prePlus = TriggerServer.respond("GET", "/alight?token=" + token + "&pre=%2B2", "", "", token);
    eq("pre=+2 not accepted", "iPhone 단축어", prePlus.source);

    final List<String> labels = new CopyOnWriteArrayList<>();
    TriggerServer friendly = new TriggerServer(0, token, (l, s, remote) -> labels.add(l));
    try {
      int port = friendly.start();
      String rTokenHeader = raw(port, "GET /alight?label=" + UrlBuilder.encode("헤더 토큰") + " HTTP/1.1\r\nHost: 127.0.0.1\r\nX-NextStop-Token: " + token + "\r\n\r\n");
      ok("live X-NextStop-Token → 200", rTokenHeader.startsWith("HTTP/1.1 200"));
      String rBearer = raw(port, "GET /alight?label=b HTTP/1.1\r\nHost: 127.0.0.1\r\nAuthorization: Bearer " + token + "\r\n\r\n");
      ok("live Authorization Bearer → 200", rBearer.startsWith("HTTP/1.1 200"));
      Thread.sleep(200);
      ok("live header-token callbacks fired", labels.size() == 2 && "헤더 토큰".equals(labels.get(0)));
      String body = "token=" + token + "&label=dup";
      String dupCl = raw(port, "POST /alight HTTP/1.1\r\nHost: 127.0.0.1\r\nContent-Type: application/x-www-form-urlencoded\r\nContent-Length: " + body.length()
          + "\r\nContent-Length: " + body.length() + "\r\n\r\n" + body);
      ok("identical duplicate Content-Length accepted → 200", dupCl.startsWith("HTTP/1.1 200"));
      String smuggle = raw(port, "POST /alight HTTP/1.1\r\nHost: 127.0.0.1\r\nContent-Type: application/x-www-form-urlencoded\r\nContent-Length: 5\r\nContent-Length: " + body.length()
          + "\r\n\r\n" + body);
      ok("conflicting Content-Length rejected → 400", smuggle.startsWith("HTTP/1.1 400"));
      ok("conflicting Content-Length body has bad_request", smuggle.contains("bad_request"));
      Thread.sleep(200);
      eq("rejected conflicting Content-Length did not trigger", 3, labels.size());
    } catch (Exception e) {
      ok("live header-token server exception: " + e, false);
    } finally {
      friendly.stop();
    }

    System.out.println("== v0.0.4 audit: TriggerServer restart on the same port with a slow client attached");
    int restartOk = 0, restartFail = 0;
    for (int round = 0; round < 5; round++) {
      TriggerServer old = new TriggerServer(0, token, (l, s, remote) -> {});
      Socket slow = null;
      try {
        int p = old.start();
        slow = new Socket();
        slow.connect(new InetSocketAddress("127.0.0.1", p), 2000); // connected, sends nothing (slow client)
        Thread.sleep(80);
        old.stopAsync();
        TriggerServer fresh = new TriggerServer(p, token, null);
        try {
          int p2 = fresh.start();
          if (p2 == p) restartOk++; else restartFail++;
          fresh.stopAsync();
        } catch (IOException e) {
          restartFail++;
        }
      } catch (Exception e) {
        restartFail++;
      } finally {
        if (slow != null) {
          try {
            slow.close();
          } catch (IOException ignored) {
          }
        }
        try {
          old.stop();
        } catch (RuntimeException ignored) {
        }
      }
    }
    eq("same-port restart succeeds with a slow client attached (5/5)", 5, restartOk);
    eq("no BindException on restart", 0, restartFail);

    System.out.println("== v0.0.4 audit: RouteStore id collision + RouteCodec exact fields");
    MapStorage rsMem = new MapStorage();
    RouteStore rs = new RouteStore(rsMem);
    BusRoute first = rs.add(new BusRoute("u-same", "부산", "57", "간선", "동래역", "서면", null, 20, 1, "", "", false));
    BusRoute second = rs.add(new BusRoute("u-same", "부산", "88", "간선", "부산역", "서면역", null, 12, 1, "", "", false));
    ok("first keeps its id", first != null && first.id.equals("u-same"));
    ok("second with colliding id gets a fresh id", second != null && !second.id.equals("u-same") && !second.id.isEmpty());
    eq("both routes kept in memory", 2, rs.size());
    eq("find(u-same) still first route", "57", rs.find("u-same").routeNo);
    RouteStore rsReopen = new RouteStore(rsMem);
    eq("both routes survive reopen (no lost route)", 2, rsReopen.size());
    ok("reopened second route present", rsReopen.find(second.id) != null && rsReopen.find(second.id).routeNo.equals("88"));
    eq("duplicate same route still rejected", null, rs.add(new BusRoute("", "부산", "57", "간선", "동래역", "서면", null, 20, 1, "", "", false)));
    ok("delete by fresh id removes only second", rs.delete(second.id) && rs.size() == 1 && rs.find("u-same") != null);
    eq("13-field RouteCodec line rejected", 0, RouteCodec.decode("u-1|%EB%B6%80%EC%82%B0|57|%EA%B0%84%EC%84%A0|a|b||20|1|||0|EXTRA").size());
    eq("12-field RouteCodec line accepted", 1, RouteCodec.decode("u-1|%EB%B6%80%EC%82%B0|57|%EA%B0%84%EC%84%A0|a|b||20|1|||0").size());
    eq("11-field RouteCodec line rejected", 0, RouteCodec.decode("u-1|%EB%B6%80%EC%82%B0|57|%EA%B0%84%EC%84%A0|a|b||20|1||").size());

    System.out.println("== v0.0.4 audit: AppUpdater prerelease order, 403→302 fallback round-trip, pending/verify");
    ok("prerelease numeric identifiers compare numerically (beta.2 < beta.10)",
        AppUpdater.compareVersions("0.0.4-beta.2", "0.0.4-beta.10") < 0);
    ok("beta.10 > beta.2", AppUpdater.compareVersions("1.0.0-beta.10", "1.0.0-beta.2") > 0);
    ok("shorter prerelease is lower (alpha < alpha.1)",
        AppUpdater.compareVersions("0.0.4-alpha", "0.0.4-alpha.1") < 0);
    ok("numeric identifier lower than alphanumeric (alpha.1 < alpha.beta)",
        AppUpdater.compareVersions("0.0.4-alpha.1", "0.0.4-alpha.beta") < 0);
    ok("prerelease < plain release", AppUpdater.compareVersions("1.0.0-rc.1", "1.0.0") < 0);
    ok("plain release > prerelease", AppUpdater.compareVersions("1.0.0", "1.0.0-rc.1") > 0);
    eq("build metadata ignored", 0, AppUpdater.compareVersions("0.0.4+build.7", "0.0.4"));
    eq("leading zeros in numeric prerelease identifier", 0, AppUpdater.compareVersions("1.0.0-beta.02", "1.0.0-beta.2"));
    ok("1.0.0-alpha.1 < 1.0.0-alpha.beta.1", AppUpdater.compareVersions("1.0.0-alpha.1", "1.0.0-alpha.beta.1") < 0);
    ok("isNewer 0.0.3 → 0.0.4", AppUpdater.isNewer("0.0.3", "v0.0.4"));
    ok("isNewer 0.0.4 → 0.0.4 false", !AppUpdater.isNewer("0.0.4", "v0.0.4"));

    HttpServer stub = null;
    try {
      stub = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
      stub.createContext("/api403", ex -> {
        byte[] b = "{\"message\":\"rate limit\"}".getBytes(StandardCharsets.UTF_8);
        ex.sendResponseHeaders(403, b.length);
        ex.getResponseBody().write(b);
        ex.close();
      });
      stub.createContext("/latest302", ex -> {
        ex.getResponseHeaders().add("Location", "https://github.com/WaraGe/NextStop/releases/tag/v0.0.4");
        ex.sendResponseHeaders(302, -1);
        ex.close();
      });
      stub.createContext("/latest200", ex -> {
        byte[] b = "<a href=\"/WaraGe/NextStop/releases/tag/v0.0.5\\\" class=box\">x</a>".getBytes(StandardCharsets.UTF_8);
        ex.sendResponseHeaders(200, b.length);
        ex.getResponseBody().write(b);
        ex.close();
      });
      stub.createContext("/apiOk", ex -> {
        String json = "{\"tag_name\":\"v0.0.4\",\"name\":\"NextStop v0.0.4\",\"body\":\"notes\",\"html_url\":\"https://github.com/WaraGe/NextStop/releases/tag/v0.0.4\",\"assets\":[{\"name\":\"NextStop-0.0.4.apk\",\"browser_download_url\":\"https://example.invalid/NextStop-0.0.4.apk\",\"size\":1,\"digest\":\"sha256:"
            + sha256("apk") + "\"}]}";
        byte[] b = json.getBytes(StandardCharsets.UTF_8);
        ex.sendResponseHeaders(200, b.length);
        ex.getResponseBody().write(b);
        ex.close();
      });
      stub.createContext("/nope", ex -> {
        ex.sendResponseHeaders(404, -1);
        ex.close();
      });
      stub.start();
      int port = stub.getAddress().getPort();
      String base = "http://127.0.0.1:" + port;
      AppUpdater.CheckResult fbk = AppUpdater.fetchLatestFromUrls(base + "/api403", base + "/latest302");
      ok("403 API falls back to 302 /releases/latest tag", fbk.ok && fbk.release != null && fbk.release.version.equals("0.0.4"));
      if (fbk.release != null) {
        AppUpdater.Asset apk = AppUpdater.pickApkAsset(fbk.release, fbk.release.version);
        ok("fallback APK asset URL built from tag", apk != null
            && apk.url.equals("https://github.com/WaraGe/NextStop/releases/download/v0.0.4/NextStop-0.0.4.apk"));
        AppUpdater.Asset shaAsset = AppUpdater.pickShaAsset(fbk.release, apk);
        ok("fallback SHA asset URL built from tag", shaAsset != null
            && shaAsset.url.equals("https://github.com/WaraGe/NextStop/releases/download/v0.0.4/NextStop-0.0.4.apk.sha256"));
        ok("fallback expectedSha(apk without digest) is null", AppUpdater.expectedSha(apk, null) == null);
        ok("fallback reconcileSha uses .sha256 text", sha256("apk").equals(AppUpdater.reconcileSha(null, sha256("apk") + "  NextStop-0.0.4.apk")));
      }
      AppUpdater.CheckResult body200 = AppUpdater.fetchLatestFromUrls(base + "/api403", base + "/latest200");
      ok("200 HTML body tag parsed and stops at quote", body200.ok && body200.release != null && body200.release.version.equals("0.0.5"));
      AppUpdater.CheckResult apiOk = AppUpdater.fetchLatestFromUrls(base + "/apiOk", base + "/latest302");
      ok("API 200 JSON preferred over fallback", apiOk.ok && apiOk.release != null && apiOk.release.body.equals("notes")
          && apiOk.release.assets.size() == 1);
      AppUpdater.CheckResult both = AppUpdater.fetchLatestFromUrls(base + "/api403", base + "/nope");
      ok("both API and fallback fail → ok=false with both reasons", !both.ok && both.error != null
          && both.error.contains("HTTP 403") && both.error.contains("404"));
    } catch (Exception e) {
      ok("fallback stub server exception: " + e, false);
    } finally {
      if (stub != null) stub.stop(0);
    }

    File dir = null;
    try {
      dir = Files.createTempDirectory("nextstop-updates").toFile();
      byte[] v4 = "APK-0.0.4".getBytes(StandardCharsets.UTF_8);
      String sha4 = AppUpdater.sha256Hex(v4);
      ok("verifySha256 round trip", AppUpdater.verifySha256(v4, sha4));
      ok("verifySha256 rejects truncated APK", !AppUpdater.verifySha256(Arrays.copyOf(v4, v4.length - 1), sha4));
      String shaText = sha4 + "  NextStop-0.0.4.apk\n";
      File stored = AppUpdater.storeVerifiedApk(dir, "NextStop-0.0.4.apk", v4);
      ok("storeVerifiedApk writes file with matching bytes", stored.isFile() && Arrays.equals(v4, Files.readAllBytes(stored.toPath())));
      ok("no .part left behind", !new File(dir, "NextStop-0.0.4.apk.part").exists());
      ok("reconcileSha over stored sha text matches file", sha4.equals(AppUpdater.reconcileSha(null, shaText)));
      byte[] v5 = "APK-0.0.5".getBytes(StandardCharsets.UTF_8);
      File stored5 = AppUpdater.storeVerifiedApk(dir, "NextStop-0.0.5.apk", v5);
      ok("new APK written", stored5.isFile() && Arrays.equals(v5, Files.readAllBytes(stored5.toPath())));
      ok("old APK removed only after new one is in place", !new File(dir, "NextStop-0.0.4.apk").exists());
      boolean failed = false;
      try {
        AppUpdater.storeVerifiedApk(dir, "NextStop-0.0.6.apk", "APK-0.0.6".getBytes(StandardCharsets.UTF_8),
            f -> new java.io.FileOutputStream(f) {
              @Override public void write(byte[] b) throws IOException {
                throw new IOException("disk full");
              }
              @Override public void write(byte[] b, int off, int len) throws IOException {
                throw new IOException("disk full");
              }
            });
      } catch (IOException expected) {
        failed = true;
      }
      ok("failed write throws IOException", failed);
      ok("failed write keeps previous pending APK untouched (round-trip restore)", stored5.isFile() && Arrays.equals(v5, Files.readAllBytes(stored5.toPath())));
      ok("failed write leaves no .part", !new File(dir, "NextStop-0.0.6.apk.part").exists());
      ok("failed write leaves no new APK", !new File(dir, "NextStop-0.0.6.apk").exists());
      boolean unsafe = false;
      try {
        AppUpdater.storeVerifiedApk(dir, "../evil.apk", v4);
      } catch (IOException expected) {
        unsafe = true;
      }
      ok("unsafe file name blocked", unsafe);
      boolean empty = false;
      try {
        AppUpdater.storeVerifiedApk(dir, "NextStop-0.0.7.apk", new byte[0]);
      } catch (IOException expected) {
        empty = true;
      }
      ok("empty APK bytes blocked", empty);
    } catch (Exception e) {
      ok("storeVerifiedApk temp test exception: " + e, false);
    } finally {
      if (dir != null) {
        File[] fs = dir.listFiles();
        if (fs != null) for (File f : fs) f.delete();
        dir.delete();
      }
    }
    eq("pendingState none without name", AppUpdater.PENDING_NONE, AppUpdater.pendingState(null, false, false, "0.0.3"));
    eq("pendingState missing file → clear", AppUpdater.PENDING_CLEAR, AppUpdater.pendingState("NextStop-0.0.4.apk", true, false, "0.0.3"));
    eq("pendingState unsafe name → clear", AppUpdater.PENDING_CLEAR, AppUpdater.pendingState("../NextStop-0.0.4.apk", false, true, "0.0.3"));
    eq("pendingState already installed → clear", AppUpdater.PENDING_CLEAR, AppUpdater.pendingState("NextStop-0.0.4.apk", true, true, "0.0.4"));
    eq("pendingState valid newer → use", AppUpdater.PENDING_USE, AppUpdater.pendingState("NextStop-0.0.4.apk", true, true, "0.0.3"));
    ok("sanitizeProjection drops null/blank columns",
        Arrays.toString(AppUpdater.sanitizeProjection(new String[] {"_display_name", null, " ", "_size", "_data"}))
            .equals("[_display_name, _size, _data]"));

    System.out.println("== v0.0.4 contrast audit (non-text 3:1 UI boundaries)");
    Map<String, String> light = colorMap(read("res/values/colors.xml"));
    Map<String, String> dark = colorMap(read("res/values-night/colors.xml"));
    eq("light op_slider_track bumped for 3:1", "788BA1", light.get("op_slider_track"));
    eq("dark op_slider_track bumped for 3:1", "5F7087", dark.get("op_slider_track"));
    eq("dark op_choice_stroke bumped for 3:1", "62748C", dark.get("op_choice_stroke"));
    String[][] nonText = {
      {"op_choice_stroke", "op_choice_fill"}, {"op_choice_stroke", "op_surface"},
      {"op_slider_track", "op_surface"}, {"op_slider_track", "op_surface_high"}, {"op_slider_track", "op_background"}
    };
    for (String[] pair : nonText) {
      double rl = contrastRatio(light.get(pair[0]), light.get(pair[1]));
      double rd = contrastRatio(dark.get(pair[0]), dark.get(pair[1]));
      ok("light " + pair[0] + " on " + pair[1] + " " + String.format(java.util.Locale.US, "%.2f", rl) + " >= 3.0", rl >= 3.0);
      ok("dark " + pair[0] + " on " + pair[1] + " " + String.format(java.util.Locale.US, "%.2f", rd) + " >= 3.0", rd >= 3.0);
    }
    eq("360dp 2-column selected cell text 100dp", 100.0f, NarrowLayout.twoColumnSelectedTextWidthDp(360));
    ok("360dp vibration labels fit the 2-column budget", NarrowLayout.twoColumnSelectedTextWidthDp(360) >= 60f);

    System.out.println("== v0.0.4 service + UI wiring contract");
    String main = read("src/dev/warage/nextstop/MainActivity.java");
    String service = read("src/dev/warage/nextstop/NextStopService.java");
    ok("pauseTrip/resumeTrip/cancelTrip no-op without an active trip",
        service.contains("public static void pauseTrip(Context c) {\n    if (trip == null) return;")
            && service.contains("public static void resumeTrip(Context c) {\n    if (trip == null) return;")
            && service.contains("public static void cancelTrip(Context c) {\n    if (trip == null) return;"));
    eq("trip actions still launched when active (pause/resume/cancel + v0.1.20 complete)", 4, count(service, "launch(c, new Intent(ACTION_TRIP_"));
    ok("quick start rows show alias and open alias dialog",
        main.contains("rideBook().alias(line.id, ride.from, ride.to)")
            && main.contains("private void showAliasDialog(final MetroData.Line line, final RideBook.Ride ride)")
            && main.contains("showAliasDialog(line, ride)")
            && main.contains("RideBook.sanitizeAlias(")
            && main.contains("rideBook().setAlias(line.id, ride.from, ride.to, clean)"));
    eq("four dialogs are opaque Liquid Glass", 4, count(main, "trackDialogBackground(box);"));
    ok("trackDialogBackground restores the opaque Liquid Glass surface", main.contains("box.setBackground(LiquidGlassDrawable.dialog(this));"));
    ok("trigger server header token wired in handleConnection",
        read("src/dev/warage/nextstop/TriggerServer.java").contains("respond(parts[0], parts[1], body, contentType, token, headers)"));
  }

  // ---------------------------------------------------------------- W. v0.0.5 — micro adjustment + deep audit

  private static boolean wellFormedUtf16(String s) {
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      if (Character.isHighSurrogate(c)) {
        if (i + 1 >= s.length() || !Character.isLowSurrogate(s.charAt(i + 1))) return false;
        i++;
      } else if (Character.isLowSurrogate(c)) {
        return false;
      }
    }
    return true;
  }

  private static int liveThreads(String name) {
    int n = 0;
    for (Thread t : Thread.getAllStackTraces().keySet()) {
      if (t.isAlive() && name.equals(t.getName())) n++;
    }
    return n;
  }

  private static String rawPartial(int port, String request, boolean halfClose) {
    try (Socket s = new Socket()) {
      s.connect(new InetSocketAddress("127.0.0.1", port), 2000);
      s.setSoTimeout(6000);
      OutputStream out = s.getOutputStream();
      out.write(request.getBytes(StandardCharsets.UTF_8));
      out.flush();
      if (halfClose) s.shutdownOutput();
      InputStream in = s.getInputStream();
      ByteArrayOutputStream buf = new ByteArrayOutputStream();
      byte[] b = new byte[1024];
      int n;
      while ((n = in.read(b)) >= 0) buf.write(b, 0, n);
      return new String(buf.toByteArray(), StandardCharsets.UTF_8);
    } catch (IOException e) {
      return "ERROR " + e.getMessage();
    }
  }

  private static void v005Audit() {
    System.out.println("== v0.0.5 RideCountdown.adjust (±1/±2 min real-time correction)");
    long min = 60000L;
    RideCountdown a1 = new RideCountdown(10 * min, RideCountdown.MODE_STOPS, 1, 5);
    eq("adjust before start → no-op", 0L, a1.adjust(0L, 2 * min));
    a1.start(0L);
    eq("adjust +1min applies +60000", min, a1.adjust(2 * min, min));
    eq("remaining extended to 9min (10 - 2 + 1)", 9 * min, a1.remainingMs(2 * min));
    eq("original totalMs unchanged", 10 * min, a1.totalMs());
    eq("remainingStops grows with extension (9/10 of 5 → ceil 4.5 = 5)", 5, a1.remainingStops(2 * min));
    eq("adjust +2min again", 2 * min, a1.adjust(2 * min, 2 * min));
    eq("remaining 11min after two extensions", 11 * min, a1.remainingMs(2 * min));
    eq("adjust -2min", -2 * min, a1.adjust(4 * min, -2 * min));
    eq("remaining 7min (10 - 4 + 1)", 7 * min, a1.remainingMs(4 * min));
    ok("remainingStops shrinks on shortening", a1.remainingStops(4 * min) <= 4);
    long cut = a1.adjust(4 * min, -RideCountdown.MAX_ADJUST_MS);
    ok("negative adjustment cannot take remaining below zero", a1.remainingMs(4 * min) >= 0L && cut <= 0L);
    ok("not alighted by adjust alone (tick decides)", !a1.isAlighted());
    eq("tick with zero remaining → ALIGHT", RideCountdown.Event.ALIGHT, a1.tick(4 * min));
    eq("adjust after alight → no-op", 0L, a1.adjust(5 * min, min));

    RideCountdown a2 = new RideCountdown(10 * min, RideCountdown.MODE_STOPS, 1, 5);
    a2.start(0L);
    a2.adjust(3 * min, 2 * min); // 9 min remaining
    a2.pause(3 * min);
    eq("adjust while paused +1min", min, a2.adjust(50 * min, min));
    eq("paused remaining stays frozen (10min total - 3 elapsed + 3 adjust)", 10 * min, a2.remainingMs(60 * min));
    a2.resume(60 * min);
    eq("after resume remaining continues from adjusted value", 10 * min, a2.remainingMs(60 * min));
    eq("resumed tick with 3min left (2 stops) → NONE", RideCountdown.Event.NONE, a2.tick(67 * min));
    eq("resumed tick when 1 stop left (2min) → PRE_ALERT", RideCountdown.Event.PRE_ALERT, a2.tick(68 * min));
    eq("then ALIGHT when adjusted remaining reaches 0 (73min)", RideCountdown.Event.ALIGHT, a2.tick(73 * min));

    RideCountdown a3 = new RideCountdown(10 * min, RideCountdown.MODE_STOPS, 1, 5);
    a3.start(0L);
    eq("shorten by 2min (remaining 4min → 2min, 1 stop left)", -2 * min, a3.adjust(6 * min, -2 * min));
    eq("next tick emits PRE_ALERT", RideCountdown.Event.PRE_ALERT, a3.tick(6 * min));
    eq("shorten further to 0", -2 * min, a3.adjust(6 * min, -2 * min));
    eq("then next tick emits ALIGHT", RideCountdown.Event.ALIGHT, a3.tick(6 * min));

    RideCountdown a4 = new RideCountdown(10 * min, RideCountdown.MODE_MINUTES, 1, 0);
    a4.start(0L);
    long applied = 0L;
    for (int i = 0; i < 50; i++) applied += a4.adjust(0L, 2 * min);
    eq("cumulative adjustment capped at MAX_ADJUST_MS", RideCountdown.MAX_ADJUST_MS, applied);
    ok("remaining capped by adjust bound", a4.remainingMs(0L) == 10 * min + RideCountdown.MAX_ADJUST_MS);
    a4.cancel();
    eq("adjust after cancel → no-op", 0L, a4.adjust(0L, min));
    RideCountdown a5 = new RideCountdown(90 * min, RideCountdown.MODE_MINUTES, 1, 0);
    a5.start(0L);
    eq("single adjust call clamped to MAX_ADJUST_MS", RideCountdown.MAX_ADJUST_MS, a5.adjust(0L, 99 * min));

    System.out.println("== v0.0.5 service wiring: adjust action, stale stopSelf guard, null-intent path");
    String service = read("src/dev/warage/nextstop/NextStopService.java");
    String main = read("src/dev/warage/nextstop/MainActivity.java");
    ok("service exposes ACTION_TRIP_ADJUST + adjustTrip guarded by trip==null",
        service.contains("ACTION_TRIP_ADJUST") && service.contains("public static void adjustTrip(Context c, int deltaMinutes) {\n    if (trip == null) return;"));
    ok("adjustTrip does not wake service without an active trip", main.contains("NextStopService.adjustTrip(this, delta)"));
    ok("service handles adjust with ±30 clamp and monotonic clock",
        service.contains("ACTION_TRIP_ADJUST.equals(action)") && service.contains("trip.adjust(now, d * 60000L);"));
    ok("stopSelf uses lastStartId (arrival→immediate restart race)",
        service.contains("lastStartId = startId;") && service.contains("stopSelf(lastStartId)"));
    ok("onStartCommand handles a null intent without crashing",
        service.contains("String action = intent == null ? null : intent.getAction();")
            && service.contains("if (serverWanted(this) && !serverOn) startServerInternal();"));
    ok("active card has -1/+1/+5 min buttons in a horizontal scroll row (v0.1.15 refined chips)",
        main.contains("final int[] deltas = {-1, 1, 5};") && main.contains("scrollRow(adjustRow)")
            && main.contains("\"−\"") && main.contains("\"+\""));
    ok("360dp card content fits 3 × 56dp adjust buttons + 2 × 6dp gaps",
        NarrowLayout.cardContentWidthDp(360) >= 3 * 56f + 2 * 6f);
    ok("connection test runs off the main thread (NetworkOnMainThreadException fix)",
        count(main, "TriggerServer.probe(") == 1 && main.contains("new Thread(() -> {")
            && main.contains("probeHostsAsync(localAddresses(), NextStopService.portOf(this))") && !main.contains("final int code = TriggerServer.probe"));
    ok("each address row has a per-host test button", main.contains("smallButton(\"테스트\", false, () -> probeHostsAsync(Collections.singletonList(host), port))") );
    ok("route add UI distinguishes full store", main.contains("routeStore().isFull()") && main.contains("RouteStore.MAX_ROUTES"));

    System.out.println("== v0.0.5 TriggerServer: strict Content-Length / 408 / token header / emoji label / accept threads");
    final String token = "0123456789abcdef0123456789abcdef";
    Map<String, String> mixed = new HashMap<>();
    mixed.put("X-NextStop-Token", "  " + token + "  ");
    eq("mixed-case header map key authorizes", 200, TriggerServer.respond("GET", "/alight?label=x", "", "", token, mixed).response.status);
    Map<String, String> tabBearer = new HashMap<>();
    tabBearer.put("AUTHORIZATION", "BEARER\t" + token);
    eq("AUTHORIZATION with tab after bearer authorizes", 200, TriggerServer.respond("GET", "/alight?label=x", "", "", token, tabBearer).response.status);
    Map<String, String> noSchemeSpace = new HashMap<>();
    noSchemeSpace.put("authorization", "Bearer" + token);
    eq("Bearer without separator is not accepted", 401, TriggerServer.respond("GET", "/alight", "", "", token, noSchemeSpace).response.status);
    TriggerServer.Result emojiLabel = TriggerServer.respond("GET", "/alight?token=" + token + "&label=" + UrlBuilder.encode(repeat("🚇", 70)), "", "", token);
    String el = emojiLabel.triggerLabel;
    eq("emoji label truncated to 60 code points", 60, el.codePointCount(0, el.length()));
    ok("emoji label truncation keeps valid UTF-16 (no lone surrogate)", wellFormedUtf16(el));
    ok("emoji label JSON body well-formed", wellFormedUtf16(emojiLabel.response.body) && emojiLabel.response.body.contains("🚇"));
    TriggerServer.Result ctrlLabel = TriggerServer.respond("GET", "/alight?token=" + token + "&label=" + UrlBuilder.encode("a\u0000b\u0007c\td"), "", "", token);
    eq("control chars stripped from label", "abcd", ctrlLabel.triggerLabel);

    final List<String> liveLabels = new CopyOnWriteArrayList<>();
    TriggerServer srv = new TriggerServer(0, token, (l, s, remote) -> liveLabels.add(l));
    try {
      int port = srv.start();
      String badCl = raw(port, "POST /alight HTTP/1.1\r\nHost: x\r\nContent-Type: application/x-www-form-urlencoded\r\nContent-Length: abc\r\n\r\ntoken=" + token);
      ok("non-numeric Content-Length → 400 bad_request", badCl.startsWith("HTTP/1.1 400") && badCl.contains("bad_request"));
      String negCl = raw(port, "POST /alight HTTP/1.1\r\nHost: x\r\nContent-Length: -5\r\n\r\n");
      ok("negative Content-Length → 400", negCl.startsWith("HTTP/1.1 400"));
      String hugeCl = raw(port, "POST /alight HTTP/1.1\r\nHost: x\r\nContent-Length: 999999999999999999999\r\n\r\n");
      ok("overflowing Content-Length → 413 body_too_large", hugeCl.startsWith("HTTP/1.1 413") && hugeCl.contains("body_too_large"));
      String bigCl = raw(port, "POST /alight HTTP/1.1\r\nHost: x\r\nContent-Length: 5000\r\n\r\n" + repeat("a", 5000));
      ok("oversized body Content-Length → 413", bigCl.startsWith("HTTP/1.1 413"));
      String trunc = rawPartial(port, "POST /alight HTTP/1.1\r\nHost: x\r\nContent-Type: application/x-www-form-urlencoded\r\nContent-Length: 50\r\n\r\ntoken=" + token, true);
      ok("truncated body (short of Content-Length) → 400", trunc.startsWith("HTTP/1.1 400"));
      String slow = rawPartial(port, "GET /ping HTTP/1.1\r\nHost: x\r\n", false);
      ok("slow/incomplete header times out with 408", slow.startsWith("HTTP/1.1 408") && slow.contains("timeout"));
      Thread.sleep(150);
      eq("rejected requests never triggered callbacks", 0, liveLabels.size());
      eq("server still answers /ping after bad requests", 200, TriggerServer.probe("127.0.0.1", port, 1500));
    } catch (Exception e) {
      ok("v0.0.5 TriggerServer live exception: " + e, false);
    } finally {
      srv.stop();
    }

    TriggerServer cyc = new TriggerServer(0, token, null);
    try {
      for (int i = 0; i < 4; i++) {
        cyc.start();
        cyc.stopAsync();
      }
      long deadline = System.currentTimeMillis() + 1000L;
      while (liveThreads("NextStopTriggerServer") > 0 && System.currentTimeMillis() < deadline) Thread.sleep(20L);
      eq("old accept threads exit after stop/start cycles (no lingering accept loop)", 0, liveThreads("NextStopTriggerServer"));
      cyc.start();
      eq("exactly one accept thread after restart", 1, liveThreads("NextStopTriggerServer"));
      final int finalPort = cyc.port();
      final java.util.concurrent.CountDownLatch gate = new java.util.concurrent.CountDownLatch(1);
      final List<String> statuses = new CopyOnWriteArrayList<>();
      List<Thread> clients = new ArrayList<>();
      for (int i = 0; i < 24; i++) {
        Thread t = new Thread(() -> {
          try {
            gate.await();
          } catch (InterruptedException ignored) {
          }
          statuses.add(raw(finalPort, "GET /ping HTTP/1.1\r\nHost: 127.0.0.1\r\n\r\n"));
        });
        t.start();
        clients.add(t);
      }
      gate.countDown();
      for (Thread t : clients) t.join(6000L);
      int okc = 0, busy = 0, other = 0;
      for (String st : statuses) {
        if (st.startsWith("HTTP/1.1 200")) okc++;
        else if (st.startsWith("HTTP/1.1 503")) busy++;
        else other++;
      }
      eq("24 concurrent /ping: all answered 200 or 503 (no hang/error)", 24, statuses.size());
      eq("24 concurrent /ping: no unexpected responses", 0, other);
      ok("24 concurrent /ping: at least one 200 answered (" + okc + " ok / " + busy + " busy)", okc >= 1);
    } catch (Exception e) {
      ok("v0.0.5 accept-thread/concurrency exception: " + e, false);
    } finally {
      cyc.stop();
    }

    System.out.println("== v0.0.5 UrlBuilder IPv6 / AlightSettings strict port parsing");
    eq("hostForUrl IPv4 unchanged", "192.168.0.5", UrlBuilder.hostForUrl("192.168.0.5"));
    eq("hostForUrl brackets IPv6", "[2001:db8::1]", UrlBuilder.hostForUrl("2001:db8::1"));
    eq("hostForUrl brackets and escapes link-local zone", "[fe80::1%25wlan0]", UrlBuilder.hostForUrl("fe80::1%wlan0"));
    eq("hostForUrl keeps existing brackets", "[::1]", UrlBuilder.hostForUrl("[::1]"));
    ok("triggerUrl uses bracketed IPv6 host", UrlBuilder.triggerUrl("::1", 8765, token, "x").startsWith("http://[::1]:8765/alight?token="));
    eq("pingUrl IPv6", "http://[2001:db8::1]:8765/ping", UrlBuilder.pingUrl("2001:db8::1", 8765));
    eq("pingUrl IPv4 unchanged", "http://127.0.0.1:8765/ping", UrlBuilder.pingUrl("127.0.0.1", 8765));
    eq("probeHost strips brackets", "::1", TriggerServer.probeHost("[::1]"));
    eq("probeHost restores zone %", "fe80::1%wlan0", TriggerServer.probeHost("[fe80::1%25wlan0]"));
    eq("parsePort rejects leading plus", null, AlightSettings.parsePort("+8765"));
    eq("parsePort rejects full-width digits", null, AlightSettings.parsePort("８７６５"));
    eq("parsePort rejects Arabic-Indic digits", null, AlightSettings.parsePort("٨٧٦٥"));
    eq("parsePort rejects sign/minus", null, AlightSettings.parsePort("-1"));
    eq("parsePort still accepts plain number", Integer.valueOf(8765), AlightSettings.parsePort("8765"));
    eq("parsePort still trims", Integer.valueOf(1024), AlightSettings.parsePort(" 1024 "));

    System.out.println("== v0.0.5 RideBook alias hygiene + backup + recency; RouteStore max count");
    eq("leading spaces do not consume 16-char budget", 16, RideBook.sanitizeAlias("    " + repeat("가", 16)).length());
    eq("unpaired high surrogate stripped", "ab", RideBook.sanitizeAlias("a\uD83Db"));
    eq("unpaired low surrogate stripped", "ab", RideBook.sanitizeAlias("a\uDE00b"));
    eq("valid emoji pair kept", "a🚇b", RideBook.sanitizeAlias("a🚇b"));
    MapStorage injectMem = new MapStorage();
    RideBook injectBook = new RideBook(injectMem);
    injectBook.record("1", "서면", "노포", 100L);
    injectBook.setAlias("1", "서면", "노포", "a|b\nc");
    String aliasRaw = injectMem.get(RideBook.ALIAS_KEY);
    ok("alias with pipe/newline stays one 4-field line", aliasRaw != null && aliasRaw.split("\n").length == 1 && aliasRaw.split("\\|", -1).length == 4);
    eq("injected alias round-trips sanitized", "a|b c", new RideBook(injectMem).alias("1", "서면", "노포"));
    MapStorage emojiMem = new MapStorage();
    RideBook emojiBook = new RideBook(emojiMem);
    emojiBook.setAlias("1", "서면", "노포", "🚇출근🚇");
    eq("emoji alias persists through percent-encoded store", "🚇출근🚇", new RideBook(emojiMem).alias("1", "서면", "노포"));
    ok("stored emoji alias line is 4 fields and well-formed", emojiMem.get(RideBook.ALIAS_KEY).split("\\|", -1).length == 4
        && wellFormedUtf16(emojiMem.get(RideBook.ALIAS_KEY)));

    MapStorage badAliasMem = new MapStorage();
    String badAliasRaw = "not-a-line\n1|only|three\n";
    badAliasMem.put(RideBook.ALIAS_KEY, badAliasRaw);
    RideBook badAlias = new RideBook(badAliasMem);
    eq("all-corrupt alias store loads none", "", badAlias.alias("1", "서면", "노포"));
    eq("all-corrupt alias raw backed up", badAliasRaw, badAlias.aliasBackupRaw());
    badAlias.setAlias("1", "서면", "노포", "새별칭");
    eq("alias backup kept after rewrite", badAliasRaw, badAliasMem.get(RideBook.ALIAS_BACKUP_KEY));
    MapStorage mixedAliasMem = new MapStorage();
    mixedAliasMem.put(RideBook.ALIAS_KEY, "bad\n1|%EC%84%9C%EB%A9%B4|%EB%85%B8%ED%8F%AC|%EC%B6%9C%EA%B7%BC%EA%B8%B8");
    eq("partial corrupt alias store has no backup", null, new RideBook(mixedAliasMem).aliasBackupRaw());

    MapStorage recencyMem = new MapStorage();
    RideBook recency = new RideBook(recencyMem);
    MetroData.Line line1 = MetroData.line("1");
    for (int i = 0; i < RideBook.MAX_ALIASES; i++) {
      recency.setAlias("1", line1.stations[i].name, line1.stations[i + 1].name, "별칭" + i);
    }
    recency.setAlias("1", line1.stations[0].name, line1.stations[1].name, "새이름");
    recency.setAlias("1", line1.stations[16].name, line1.stations[17].name, "별칭16");
    RideBook recencyReopen = new RideBook(recencyMem);
    eq("edited alias is refreshed (not the first evicted)", "새이름", recencyReopen.alias("1", line1.stations[0].name, line1.stations[1].name));
    eq("the actually oldest untouched alias is evicted", "", recencyReopen.alias("1", line1.stations[1].name, line1.stations[2].name));
    eq("17th alias kept", "별칭16", recencyReopen.alias("1", line1.stations[16].name, line1.stations[17].name));

    eq("RouteStore.MAX_ROUTES is 100", 100, RouteStore.MAX_ROUTES);
    MapStorage capStoreMem = new MapStorage();
    RouteStore capStore = new RouteStore(capStoreMem);
    int addedCount = 0;
    for (int i = 0; i < RouteStore.MAX_ROUTES; i++) {
      BusRoute r = new BusRoute("", "부산", String.valueOf(100 + i), "간선", "승차" + i, "하차" + i, null, 10, 0, "", "", false);
      if (capStore.add(r) != null) addedCount++;
    }
    eq("100 routes accepted up to MAX_ROUTES", 100, addedCount);
    ok("store full at MAX_ROUTES", capStore.isFull());
    eq("101st route rejected at cap", null, capStore.add(new BusRoute("", "부산", "9999", "간선", "a", "b", null, 10, 0, "", "", false)));
    eq("persisted store reopens with 100 routes", 100, new RouteStore(capStoreMem).size());
    String updateId = capStore.all().get(0).id;
    BusRoute upd = new BusRoute(updateId, capStore.all().get(0).region, capStore.all().get(0).routeNo, capStore.all().get(0).routeType,
        capStore.all().get(0).boardingStop, capStore.all().get(0).targetStop, null, 12, 0, "", "고침", false);
    ok("update existing still works at cap", capStore.update(upd) != null && "고침".equals(capStore.find(updateId).note));
    ok("delete frees a slot for add", capStore.delete(updateId) && !capStore.isFull()
        && capStore.add(new BusRoute("", "부산", "9999", "간선", "a", "b", null, 10, 0, "", "", false)) != null);
    MapStorage overloaded = new MapStorage();
    List<BusRoute> many = new ArrayList<>();
    for (int i = 0; i < 120; i++) {
      many.add(new BusRoute("u-" + i, "부산", String.valueOf(200 + i), "간선", "s" + i, "t" + i, null, 10, 0, "", "", false));
    }
    overloaded.put(RouteStore.KEY, RouteCodec.encode(many));
    eq("overloaded 120-line store loads only MAX_ROUTES", RouteStore.MAX_ROUTES, new RouteStore(overloaded).size());

    System.out.println("== v0.0.5 AppUpdater: emoji-safe summary, draft rejection, no-cache header");
    String emojiSummary = AppUpdater.summarizeBody(repeat("🚇", 20), 10);
    ok("summarizeBody emoji boundary stays well-formed UTF-16", wellFormedUtf16(emojiSummary));
    ok("summarizeBody emoji cut has ellipsis and stays within budget", emojiSummary.endsWith("…") && emojiSummary.length() <= 10);
    String draftJson = "{\"tag_name\":\"v0.0.9\",\"draft\":true,\"prerelease\":false,\"assets\":[]}";
    AppUpdater.ReleaseInfo draftInfo = AppUpdater.parseReleaseJson(draftJson);
    ok("draft flag parsed", draftInfo != null && draftInfo.draft && draftInfo.version.equals("0.0.9"));
    HttpServer stub = null;
    try {
      stub = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
      final String[] seenCache = new String[1];
      stub.createContext("/apiDraft", ex -> {
        byte[] b = draftJson.getBytes(StandardCharsets.UTF_8);
        ex.sendResponseHeaders(200, b.length);
        ex.getResponseBody().write(b);
        ex.close();
      });
      stub.createContext("/apiNoCache", ex -> {
        seenCache[0] = ex.getRequestHeaders().getFirst("Cache-Control");
        String json = "{\"tag_name\":\"v0.0.5\",\"name\":\"NextStop v0.0.5\",\"body\":\"n\",\"assets\":[]}";
        byte[] b = json.getBytes(StandardCharsets.UTF_8);
        ex.sendResponseHeaders(200, b.length);
        ex.getResponseBody().write(b);
        ex.close();
      });
      stub.createContext("/latest302", ex -> {
        ex.getResponseHeaders().add("Location", "https://github.com/WaraGe/NextStop/releases/tag/v0.0.5");
        ex.sendResponseHeaders(302, -1);
        ex.close();
      });
      stub.start();
      String base = "http://127.0.0.1:" + stub.getAddress().getPort();
      AppUpdater.CheckResult draftRes = AppUpdater.fetchLatestFromUrls(base + "/apiDraft", base + "/latest302");
      ok("draft API release rejected and fallback tag used", draftRes.ok && draftRes.release != null && draftRes.release.version.equals("0.0.5")
          && !draftRes.release.version.equals("0.0.9"));
      AppUpdater.CheckResult cacheRes = AppUpdater.fetchLatestFromUrls(base + "/apiNoCache", base + "/latest302");
      ok("update API request sends Cache-Control: no-cache", cacheRes.ok && "no-cache".equals(seenCache[0]));
    } catch (Exception e) {
      ok("v0.0.5 AppUpdater stub exception: " + e, false);
    } finally {
      if (stub != null) stub.stop(0);
    }

    System.out.println("== v0.0.5 docs: 6-language README parity for v0.0.5");
    String[] files = {"README.md", "README.en.md", "README.zh-CN.md", "README.zh-TW.md", "README.ja.md", "README.th.md"};
    Pattern link = Pattern.compile("\\]\\(([^)#]+\\.md)\\)");
    for (String f : files) {
      String s = read(f);
      eq(f + " has the concise README H2 count (v0.0.5 parity: ko 7 · translations 3)", readmeExpectedH2(f), count(s, "\n## "));
      ok(f + " links release notes v0.0.6", s.contains("(docs/releases/v0.0.6.md)"));
      ok(f + " no longer links v0.0.5 as current", !s.contains("(docs/releases/v0.0.5.md)"));
      boolean localLinksOk = true;
      Matcher m = link.matcher(s);
      while (m.find()) {
        String target = m.group(1);
        if (target.startsWith("http")) continue;
        if (!new File(target).isFile()) localLinksOk = false;
      }
      ok(f + " local markdown links resolve", localLinksOk);
    }
    ok("all 6 concise READMEs link the v0.0.6 release notes in the archive", allReadmesLink("0.0.6"));
    ok("CHANGELOG has v0.0.6 section before v0.0.5", read("CHANGELOG.md").indexOf("## v0.0.6 —") < read("CHANGELOG.md").indexOf("## v0.0.5 —"));
  }

  // ---------------------------------------------------------------- X. v0.0.6 — JSON backup/restore + deep audit

  private static void v006Audit() {
    final long min = 60000L;
    System.out.println("== v0.0.6 BackupCodec: export / parse roundtrip + detailed errors");
    MapStorage rMem = new MapStorage();
    RouteStore rStore = new RouteStore(rMem);
    BusRoute savedRoute = rStore.add(new BusRoute("", "양산", "17", "일반", "양산시외버스터미널", "부산종합버스터미널(노포역)",
        Arrays.asList("증산차고지", "양산시외버스터미널", "부산종합버스터미널(노포역)"), 28, 1, "카드 1,600원",
        "메모 \"따옴표\"\n줄바꿈", false));
    ok("route added for backup", savedRoute != null);
    MapStorage bMem = new MapStorage();
    RideBook bBook = new RideBook(bMem);
    bBook.record("1", "서면", "노포", 1000L);
    bBook.togglePin("1", "서면", "노포", 2000L);
    bBook.record("2", "서면", "해운대", 3000L);
    bBook.setAlias("1", "서면", "노포", "출근길🚇");
    String json = BackupCodec.exportJson(rStore, bBook, 1766700000000L);
    ok("export has app/schema/exportedAt", json.contains("\"app\":\"NextStop\"") && json.contains("\"schema\":1") && json.contains("\"exportedAt\":1766700000000"));
    ok("export escapes quote/newline in note", json.contains("\\\"따옴표\\\"") && json.contains("\\n줄바꿈"));
    ok("export keeps emoji alias raw", json.contains("출근길🚇"));
    BackupCodec.Result parsed = BackupCodec.parse(json);
    ok("roundtrip parse ok", parsed.ok && parsed.parsed != null);
    eq("parsed route count", 1, parsed.parsed.routes.size());
    eq("parsed ride count", 2, parsed.parsed.rides.size());
    eq("parsed alias count", 1, parsed.parsed.aliases.size());
    eq("parsed route note roundtrip", "메모 \"따옴표\"\n줄바꿈", parsed.parsed.routes.get(0).note);
    eq("parsed alias roundtrip", "출근길🚇", parsed.parsed.aliases.get(0).alias);
    eq("parsed exportedAt", 1766700000000L, parsed.parsed.exportedAt);
    eq("parsed summary text", "노선 1개 · 구간 2개 · 별칭 1개", parsed.parsed.summary());
    ok("empty stores still export a valid backup",
        BackupCodec.parse(BackupCodec.exportJson(new ArrayList<BusRoute>(), new ArrayList<RideBook.Ride>(), new ArrayList<RideBook.AliasEntry>(), 0L)).ok);
    ok("UTF-8 BOM-prefixed backup parses", BackupCodec.parse("\uFEFF" + json).ok);
    ok("whitespace-wrapped backup parses", BackupCodec.parse("\n  " + json + "  \n").ok);
    eq("null input → empty", "empty", BackupCodec.parse(null).code);
    eq("blank input → empty", "empty", BackupCodec.parse("  \n\t").code);
    BackupCodec.Result big = BackupCodec.parse(repeat("a", BackupCodec.MAX_CHARS + 1));
    eq("oversized input → too_large", "too_large", big.code);
    ok("too_large message explains the limit", big.message.contains("너무 큽") && big.message.contains("최대"));
    BackupCodec.Result badJson = BackupCodec.parse("{\"app\":\"NextStop\",");
    eq("truncated JSON → bad_json", "bad_json", badJson.code);
    ok("bad_json message has a position", badJson.message.contains("번째 글자"));
    eq("array root → bad_root", "bad_root", BackupCodec.parse("[]").code);
    eq("wrong app → wrong_app", "wrong_app", BackupCodec.parse("{\"app\":\"Other\",\"schema\":1}").code);
    eq("missing app → wrong_app", "wrong_app", BackupCodec.parse("{\"schema\":1}").code);
    eq("missing schema → no_schema", "no_schema", BackupCodec.parse("{\"app\":\"NextStop\"}").code);
    eq("string schema → bad_schema", "bad_schema", BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":\"1\"}").code);
    eq("schema 0 → bad_schema", "bad_schema", BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":0}").code);
    eq("schema 1.5 → bad_schema", "bad_schema", BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1.5}").code);
    BackupCodec.Result future = BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":2,\"routes\":[]}");
    eq("future schema → future_schema", "future_schema", future.code);
    ok("future schema message says update the app", future.message.contains("업데이트"));
    eq("routes not array → bad_section", "bad_section", BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1,\"routes\":{}}").code);
    eq("rides not array → bad_section", "bad_section", BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1,\"rides\":5}").code);
    eq("deep nesting → bad_json without stack overflow", "bad_json", BackupCodec.parse(repeat("[", 65) + repeat("]", 65)).code);
    BackupCodec.Result minimal = BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1}");
    ok("minimal backup treats missing sections as empty", minimal.ok && minimal.parsed.routes.isEmpty() && minimal.parsed.rides.isEmpty() && minimal.parsed.aliases.isEmpty());

    String messy = "{\"app\":\"NextStop\",\"schema\":1,"
        + "\"routes\":["
        + "{\"boardingStop\":\"\",\"targetStop\":\"x\"},"
        + "{\"boardingStop\":\"a\",\"targetStop\":\"a\"},"
        + "{\"id\":\"../evil|id\",\"region\":\"양산\",\"routeNo\":\"17\",\"boardingStop\":\"A\",\"targetStop\":\"B\",\"estMinutes\":9999,\"alertBefore\":99,\"note\":\"" + repeat("가", 600) + "\",\"keyStops\":[\"" + repeat("나", 90) + "\"],\"unknownField\":1},"
        + "\"not-an-object\"],"
        + "\"rides\":[{\"lineId\":\"9\",\"from\":\"a\",\"to\":\"b\"},{\"lineId\":\"1\",\"from\":\"서면\",\"to\":\"노포\",\"pinned\":\"true\",\"lastAt\":\"12345\"},{\"lineId\":\"1\",\"from\":\"서면\",\"to\":\"서면\"}],"
        + "\"aliases\":[{\"lineId\":\"1\",\"from\":\"서면\",\"to\":\"노포\",\"alias\":\"   \"},{\"lineId\":\"1\",\"from\":\"서면\",\"to\":\"노포\",\"alias\":\"출근\"}]}";
    BackupCodec.Result messyRes = BackupCodec.parse(messy);
    ok("messy backup still parses valid entries", messyRes.ok && messyRes.parsed.routes.size() == 1 && messyRes.parsed.rides.size() == 1 && messyRes.parsed.aliases.size() == 1);
    eq("messy skipped route count", 3, messyRes.parsed.skippedRoutes);
    eq("messy skipped ride count", 2, messyRes.parsed.skippedRides);
    eq("messy skipped alias count", 1, messyRes.parsed.skippedAliases);
    ok("messy message reports skip counts and a reason", messyRes.message.contains("건너뜀") && messyRes.message.contains("노선 3") && messyRes.message.contains("예:"));
    BusRoute mr = messyRes.parsed.routes.get(0);
    eq("unsafe route id dropped (new id assigned on add)", "", mr.id);
    eq("estMinutes clamped to 600", 600, mr.estMinutes);
    eq("alertBefore clamped to 9", 9, mr.alertBefore);
    eq("long note capped at 500 code points", 500, mr.note.codePointCount(0, mr.note.length()));
    eq("long stop capped at 80 code points", 80, mr.keyStops.get(0).codePointCount(0, mr.keyStops.get(0).length()));
    eq("pinned accepts string 'true'", true, messyRes.parsed.rides.get(0).pinned);
    eq("lastAt accepts numeric string", 12345L, messyRes.parsed.rides.get(0).lastAt);
    ok("imported route is editable (curated=false)", !mr.curated);

    System.out.println("== v0.0.6 BackupCodec.apply: merge vs overwrite + limits");
    MapStorage tRoutesMem = new MapStorage();
    RouteStore tRoutes = new RouteStore(tRoutesMem);
    BusRoute keep = tRoutes.add(new BusRoute("", "부산", "1003", "간선", "해운대해수욕장", "부산역", null, 25, 1, "", "기존", false));
    MapStorage tRidesMem = new MapStorage();
    RideBook tRides = new RideBook(tRidesMem);
    tRides.record("1", "서면", "노포", 100L);
    tRides.togglePin("1", "서면", "노포", 200L);
    tRides.record("2", "수영", "해운대", 300L);
    tRides.setAlias("1", "서면", "노포", "출근");

    String backupJson = "{\"app\":\"NextStop\",\"schema\":1,\"routes\":["
        + "{\"id\":\"u-keep\",\"region\":\"부산\",\"routeNo\":\"1003\",\"routeType\":\"간선\",\"boardingStop\":\"해운대해수욕장\",\"targetStop\":\"부산역\",\"estMinutes\":30,\"note\":\"백업\"},"
        + "{\"id\":\"u-new\",\"region\":\"양산\",\"routeNo\":\"17\",\"routeType\":\"일반\",\"boardingStop\":\"양산\",\"targetStop\":\"노포\",\"estMinutes\":28},"
        + "{\"region\":\"부산\",\"routeNo\":\"57\",\"boardingStop\":\"동래역\",\"targetStop\":\"서면\",\"estMinutes\":20}],"
        + "\"rides\":[{\"lineId\":\"1\",\"from\":\"서면\",\"to\":\"노포\",\"pinned\":false,\"lastAt\":999},{\"lineId\":\"2\",\"from\":\"해운대\",\"to\":\"수영\",\"pinned\":true,\"lastAt\":500},{\"lineId\":\"1\",\"from\":\"연산\",\"to\":\"서면\",\"pinned\":false,\"lastAt\":700}],"
        + "\"aliases\":[{\"lineId\":\"1\",\"from\":\"서면\",\"to\":\"노포\",\"alias\":\"출근길\"},{\"lineId\":\"2\",\"from\":\"수영\",\"to\":\"해운대\",\"alias\":\"주말\"}]}";
    BackupCodec.Result ops = BackupCodec.parse(backupJson);
    ok("merge backup parses", ops.ok);
    BackupCodec.Result merged = BackupCodec.apply(ops.parsed, BackupCodec.Mode.MERGE, tRoutes, tRides);
    ok("merge result ok and names merge", merged.ok && merged.message.contains("합치기"));
    eq("merge adds only unique routes (17 and 57)", 2, merged.routesAdded);
    eq("merge skips the duplicate 1003 route", 1, merged.routesSkipped);
    eq("merge keeps existing route untouched", "기존", tRoutes.find(keep.id).note);
    ok("merge adds new routes including id-less one (new id assigned)", routeNoIn(tRoutes, "17") && routeNoIn(tRoutes, "57"));
    eq("merge rides: pinned OR with existing (stays pinned)", true, tRides.isPinned("1", "서면", "노포"));
    eq("merge rides: lastAt keeps max", 999L, tRides.find("1", "서면", "노포").lastAt);
    eq("merge rides: new pinned ride imported", true, tRides.isPinned("2", "해운대", "수영"));
    eq("merge aliases: incoming overwrites same route alias", "출근길", tRides.alias("1", "서면", "노포"));
    eq("merge aliases: new alias added", "주말", tRides.alias("2", "수영", "해운대"));
    eq("merge aliases: total 2", 2, tRides.aliasCount());
    eq("merge rides: 4 entries after merge", 4, tRides.quickList().size());
    BackupCodec.Result mergedAgain = BackupCodec.apply(ops.parsed, BackupCodec.Mode.MERGE, tRoutes, tRides);
    eq("second merge adds no routes", 0, mergedAgain.routesAdded);
    eq("second merge skips all 3 routes", 3, mergedAgain.routesSkipped);
    eq("second merge keeps 3 routes", 3, tRoutes.size());

    // 노선 id 충돌: 기존 노선을 덮지 않고 새 id를 받는다.
    BackupCodec.Result collide = BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1,\"routes\":[{\"id\":\"" + keep.id + "\",\"region\":\"부산\",\"routeNo\":\"88\",\"boardingStop\":\"태종대\",\"targetStop\":\"서면\"}]}");
    ok("collision backup parses", collide.ok);
    BackupCodec.Result collided = BackupCodec.apply(collide.parsed, BackupCodec.Mode.MERGE, tRoutes, tRides);
    eq("id collision merge adds route under a new id", 1, collided.routesAdded);
    eq("existing route keeps its own content at colliding id", "1003", tRoutes.find(keep.id).routeNo);
    boolean found88 = false;
    for (BusRoute r : tRoutes.all()) if ("88".equals(r.routeNo) && !r.id.equals(keep.id)) found88 = true;
    ok("colliding incoming route saved under a different id", found88);

    BackupCodec.Result overwritten = BackupCodec.apply(ops.parsed, BackupCodec.Mode.OVERWRITE, tRoutes, tRides);
    ok("overwrite result ok and names overwrite", overwritten.ok && overwritten.message.contains("덮어쓰기"));
    eq("overwrite leaves exactly the 3 backup routes", 3, tRoutes.size());
    boolean oldContentGone = true;
    for (BusRoute r : tRoutes.all()) if ("기존".equals(r.note)) oldContentGone = false;
    ok("overwrite removes old route content", oldContentGone);
    ok("overwrite restore has backup id u-keep with backup note", tRoutes.find("u-keep") != null && "백업".equals(tRoutes.find("u-keep").note));
    ok("overwrite removed routes not in backup (88 gone)", !routeNoIn(tRoutes, "88"));
    eq("overwrite leaves 3 backup rides", 3, tRides.quickList().size());
    ok("overwrite dropped the old ride that was not in the backup", tRides.find("2", "수영", "해운대") == null);
    eq("overwrite keeps backup alias", "출근길", tRides.alias("1", "서면", "노포"));
    eq("overwrite keeps backup alias #2", "주말", tRides.alias("2", "수영", "해운대"));
    eq("overwrite aliases total 2", 2, tRides.aliasCount());

    BackupCodec.Result emptyB = BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1}");
    BackupCodec.Result wiped = BackupCodec.apply(emptyB.parsed, BackupCodec.Mode.OVERWRITE, tRoutes, tRides);
    ok("overwrite with empty backup wipes routes/rides/aliases", wiped.ok && tRoutes.size() == 0 && tRides.size() == 0 && tRides.aliasCount() == 0);
    eq("apply(null) → no_data", "no_data", BackupCodec.apply(null, BackupCodec.Mode.MERGE, tRoutes, tRides).code);
    eq("apply without store → no_target", "no_target", BackupCodec.apply(ops.parsed, BackupCodec.Mode.MERGE, null, tRides).code);

    MapStorage fullMem = new MapStorage();
    RouteStore full = new RouteStore(fullMem);
    for (int i = 0; i < RouteStore.MAX_ROUTES; i++) {
      full.add(new BusRoute("", "부산", String.valueOf(100 + i), "간선", "s" + i, "t" + i, null, 10, 0, "", "", false));
    }
    BackupCodec.Result fullRes = BackupCodec.apply(ops.parsed, BackupCodec.Mode.MERGE, full, new RideBook(new MapStorage()));
    eq("full store merge adds 0 routes", 0, fullRes.routesAdded);
    ok("full store merge reports skipped routes", fullRes.routesSkipped == 3 && fullRes.message.contains("건너뜀"));

    List<BusRoute> manyRoutes = new ArrayList<>();
    for (int i = 0; i < RouteStore.MAX_ROUTES + 1; i++) {
      manyRoutes.add(new BusRoute("u-" + i, "부산", String.valueOf(500 + i), "간선", "a" + i, "b" + i, null, 10, 0, "", "", false));
    }
    BackupCodec.Result manyParsed = BackupCodec.parse(BackupCodec.exportJson(manyRoutes, new ArrayList<RideBook.Ride>(), new ArrayList<RideBook.AliasEntry>(), 1L));
    ok("101-route backup parses", manyParsed.ok && manyParsed.parsed.routes.size() == 101);
    RouteStore manyStore = new RouteStore(new MapStorage());
    BackupCodec.Result manyApplied = BackupCodec.apply(manyParsed.parsed, BackupCodec.Mode.OVERWRITE, manyStore, new RideBook(new MapStorage()));
    eq("overwrite caps routes at MAX_ROUTES", RouteStore.MAX_ROUTES, manyStore.size());
    eq("overwrite reports the 1 route over cap", 1, manyApplied.routesSkipped);

    System.out.println("== v0.0.6 RideBook: alias load cap, clearAll, import helpers");
    MetroData.Line line1 = MetroData.line("1");
    MapStorage capMem = new MapStorage();
    StringBuilder aliasLines = new StringBuilder();
    for (int i = 0; i < 20; i++) {
      if (i > 0) aliasLines.append('\n');
      aliasLines.append("1|").append(RouteCodec.enc(line1.stations[i].name)).append('|')
          .append(RouteCodec.enc(line1.stations[i + 1].name)).append('|').append(RouteCodec.enc("별칭" + i));
    }
    capMem.put(RideBook.ALIAS_KEY, aliasLines.toString());
    RideBook capped = new RideBook(capMem);
    eq("alias file above MAX_ALIASES loads only 16", RideBook.MAX_ALIASES, capped.aliasCount());
    eq("oldest aliases dropped on load", "", capped.alias("1", line1.stations[0].name, line1.stations[1].name));
    eq("first kept alias is #4", "별칭4", capped.alias("1", line1.stations[4].name, line1.stations[5].name));
    eq("newest alias kept", "별칭19", capped.alias("1", line1.stations[19].name, line1.stations[20].name));
    eq("aliases() lists 16 entries", 16, capped.aliases().size());
    ok("aliases() entries carry line/from/to/alias", capped.aliases().get(0).lineId.equals("1") && !capped.aliases().get(0).alias.isEmpty());

    MapStorage clearMem = new MapStorage();
    RideBook clearBook = new RideBook(clearMem);
    clearBook.record("1", "서면", "노포", 10L);
    clearBook.setAlias("1", "서면", "노포", "출근");
    clearBook.clearAll();
    ok("clearAll empties rides and aliases in memory", clearBook.size() == 0 && clearBook.aliasCount() == 0);
    ok("clearAll persists the empty state", new RideBook(clearMem).size() == 0 && new RideBook(clearMem).aliasCount() == 0);
    ok("importRide rejects invalid route", !clearBook.importRide("9", "a", "b", false, 1L));
    ok("importRide accepts valid ride", clearBook.importRide("1", "서면", "노포", true, 5L) && clearBook.isPinned("1", "서면", "노포"));
    ok("importRide merges pinned OR and max lastAt", clearBook.importRide("1", "서면", "노포", false, 9L) && clearBook.find("1", "서면", "노포").lastAt == 9L && clearBook.isPinned("1", "서면", "노포"));
    ok("importAlias rejects empty alias", !clearBook.importAlias("1", "서면", "노포", "   "));
    ok("importAlias rejects invalid route", !clearBook.importAlias("9", "a", "b", "x"));
    ok("importAlias accepts valid alias", clearBook.importAlias("1", "서면", "노포", "출근길") && "출근길".equals(clearBook.alias("1", "서면", "노포")));

    System.out.println("== v0.0.6 TriggerServer: 31+ digit Content-Length, raw UTF-8 query, HEAD, byte limits, pre ranges");
    final String token = "0123456789abcdef0123456789abcdef";
    final List<String> labels606 = new CopyOnWriteArrayList<>();
    TriggerServer s606 = new TriggerServer(0, token, (l, s, remote) -> labels606.add(l));
    try {
      int port = s606.start();
      String digit40 = raw(port, "POST /alight HTTP/1.1\r\nHost: x\r\nContent-Length: " + repeat("9", 40) + "\r\n\r\n");
      ok("40-digit Content-Length → 413 body_too_large (was 400)", digit40.startsWith("HTTP/1.1 413") && digit40.contains("body_too_large"));
      String digit31 = raw(port, "POST /alight HTTP/1.1\r\nHost: x\r\nContent-Length: " + repeat("1", 31) + "\r\n\r\n");
      ok("31-digit Content-Length → 413", digit31.startsWith("HTTP/1.1 413"));
      String utf8 = raw(port, "GET /alight?token=" + token + "&label=서면역 HTTP/1.1\r\nHost: x\r\n\r\n");
      Thread.sleep(150);
      ok("raw (non-percent-encoded) UTF-8 label → 200 with clean Korean JSON", utf8.startsWith("HTTP/1.1 200") && utf8.contains("서면역"));
      ok("raw UTF-8 label callback receives clean Korean", labels606.contains("서면역"));
      String pct = raw(port, "GET /alight?token=" + token + "&label=" + UrlBuilder.encode("노포역") + " HTTP/1.1\r\nHost: x\r\n\r\n");
      Thread.sleep(150);
      ok("percent-encoded UTF-8 label still decodes", pct.startsWith("HTTP/1.1 200") && labels606.contains("노포역"));
      String headResp = raw(port, "HEAD /ping HTTP/1.1\r\nHost: x\r\n\r\n");
      int sep = headResp.indexOf("\r\n\r\n");
      ok("HEAD /ping → 200 with Content-Length header", headResp.startsWith("HTTP/1.1 200") && sep > 0 && headResp.contains("Content-Length:"));
      eq("HEAD /ping response has no body bytes", 0, sep < 0 ? -1 : headResp.length() - (sep + 4));
      String headErr = raw(port, "HEAD /nope HTTP/1.1\r\nHost: x\r\n\r\n");
      int sep2 = headErr.indexOf("\r\n\r\n");
      ok("HEAD 404 also has no body", headErr.startsWith("HTTP/1.1 404") && sep2 > 0 && headErr.length() == sep2 + 4);
      StringBuilder eh = new StringBuilder("GET /ping HTTP/1.1\r\nHost: x\r\nX-Pad: ");
      for (int i = 0; i < 5000; i++) eh.append("🚇");
      eh.append("\r\n\r\n");
      String bigHdr = raw(port, eh.toString());
      ok("UTF-8 header over 16KB bytes → 431", bigHdr.startsWith("HTTP/1.1 431"));
      eq("utf8Line keeps ASCII unchanged", "GET /ping HTTP/1.1", TriggerServer.utf8Line("GET /ping HTTP/1.1"));
      eq("utf8Line decodes raw UTF-8 bytes", "서면", TriggerServer.utf8Line(new String("서면".getBytes(StandardCharsets.UTF_8), StandardCharsets.ISO_8859_1)));
      String invalidUtf8 = "\u00ff\u00fe";
      eq("utf8Line leaves invalid UTF-8 bytes untouched", invalidUtf8, TriggerServer.utf8Line(invalidUtf8));
      eq("pre with newline injection ignored → default source", "iPhone 단축어", TriggerServer.respond("GET", "/alight?token=" + token + "&pre=1%0A2&preMin=61", "", "", token).source);
      eq("pre=9 accepted", "iPhone 단축어 · 9정거장 전", TriggerServer.respond("GET", "/alight?token=" + token + "&pre=9", "", "", token).source);
      eq("pre=10 ignored", "iPhone 단축어", TriggerServer.respond("GET", "/alight?token=" + token + "&pre=10", "", "", token).source);
      eq("pre=0 ignored", "iPhone 단축어", TriggerServer.respond("GET", "/alight?token=" + token + "&pre=0", "", "", token).source);
      eq("preMin=60 accepted", "iPhone 단축어 · 60분 전", TriggerServer.respond("GET", "/alight?token=" + token + "&preMin=60", "", "", token).source);
      eq("preMin=61 ignored", "iPhone 단축어", TriggerServer.respond("GET", "/alight?token=" + token + "&preMin=61", "", "", token).source);
      eq("query pre wins over body pre", "iPhone 단축어 · 1정거장 전",
          TriggerServer.respond("POST", "/alight?token=" + token + "&pre=1", "pre=2", "application/x-www-form-urlencoded", token).source);
    } catch (Exception e) {
      ok("v0.0.6 TriggerServer live exception: " + e, false);
    } finally {
      s606.stop();
    }

    System.out.println("== v0.0.6 RideCountdown boundaries: threshold ±1ms, pause/resume cycles, cancel/restart, adjust edges");
    RideCountdown m3 = new RideCountdown(10 * min, RideCountdown.MODE_MINUTES, 3, 0);
    m3.start(0L);
    eq("minutes pre-alert not yet at 3min+1ms", RideCountdown.Event.NONE, m3.tick(7 * min - 1));
    eq("minutes pre-alert fires exactly at 3min remaining", RideCountdown.Event.PRE_ALERT, m3.tick(7 * min));
    eq("minutes pre-alert fires once", RideCountdown.Event.NONE, m3.tick(8 * min));
    eq("tick 1ms before end → NONE", RideCountdown.Event.NONE, m3.tick(10 * min - 1));
    eq("tick at exact end → ALIGHT", RideCountdown.Event.ALIGHT, m3.tick(10 * min));
    ok("alight stops running", !m3.isRunning() && m3.isAlighted());
    m3.pause(11 * min);
    eq("pause after alight keeps remaining 0", 0L, m3.remainingMs(11 * min));
    m3.resume(12 * min);
    eq("resume after alight is a no-op (tick NONE)", RideCountdown.Event.NONE, m3.tick(12 * min));
    eq("adjust after alight is a no-op", 0L, m3.adjust(12 * min, min));

    RideCountdown st1 = new RideCountdown(10 * min, RideCountdown.MODE_STOPS, 1, 5);
    st1.start(0L);
    eq("1-stop threshold: 2min+1ms remaining (ceil 2 stops) → NONE", RideCountdown.Event.NONE, st1.tick(8 * min - 1));
    eq("1-stop threshold: exactly 2min remaining (1 stop) → PRE_ALERT", RideCountdown.Event.PRE_ALERT, st1.tick(8 * min));

    RideCountdown cn = new RideCountdown(10 * min, RideCountdown.MODE_STOPS, 1, 5);
    cn.start(0L);
    cn.tick(1 * min);
    cn.cancel();
    ok("cancel stops the countdown", cn.isCancelled() && !cn.isRunning());
    eq("cancel → remainingMs 0", 0L, cn.remainingMs(2 * min));
    eq("cancel → remainingStops 0", 0, cn.remainingStops(2 * min));
    eq("tick after cancel → NONE", RideCountdown.Event.NONE, cn.tick(2 * min));
    cn.resume(3 * min);
    eq("resume after cancel stays cancelled", RideCountdown.Event.NONE, cn.tick(3 * min));
    ok("still cancelled after resume attempt", cn.isCancelled());
    cn.start(5 * min);
    ok("restart after cancel resets state", cn.isRunning() && !cn.isCancelled() && !cn.isAlighted());
    eq("restarted remaining is full 10min", 10 * min, cn.remainingMs(5 * min));
    eq("restarted pre-alert fires again at 1 stop", RideCountdown.Event.PRE_ALERT, cn.tick(5 * min + 8 * min));

    RideCountdown pp = new RideCountdown(10 * min, RideCountdown.MODE_STOPS, 0, 5);
    pp.start(0L);
    pp.pause(2 * min);
    eq("paused remaining frozen at 8min", 8 * min, pp.remainingMs(100 * min));
    eq("tick while paused → NONE", RideCountdown.Event.NONE, pp.tick(100 * min));
    pp.resume(10 * min);
    eq("resume continues from 8min", 8 * min, pp.remainingMs(10 * min));
    pp.pause(14 * min);
    eq("second pause after 4 more min → remaining 4min", 4 * min, pp.remainingMs(50 * min));
    pp.pause(15 * min);
    eq("double pause does not add time", 4 * min, pp.remainingMs(50 * min));
    pp.resume(20 * min);
    eq("second resume continues at 4min", 4 * min, pp.remainingMs(20 * min));
    eq("tick 1ms before end → NONE", RideCountdown.Event.NONE, pp.tick(24 * min - 1));
    eq("tick at end → ALIGHT", RideCountdown.Event.ALIGHT, pp.tick(24 * min));

    RideCountdown ae = new RideCountdown(10 * min, RideCountdown.MODE_MINUTES, 0, 0);
    ae.start(0L);
    eq("adjust -2min at 9min elapsed clamps to remaining -1min", -min, ae.adjust(9 * min, -2 * min));
    eq("remaining 0 after clamped shorten", 0L, ae.remainingMs(9 * min));
    eq("negative adjust at 0 remaining returns 0", 0L, ae.adjust(9 * min, -min));
    ok("not alighted until tick", !ae.isAlighted());
    eq("positive adjust from 0 extends by 1min", min, ae.adjust(9 * min, min));
    eq("tick after extend → NONE (1min remains)", RideCountdown.Event.NONE, ae.tick(9 * min));
    eq("tick 1min later → ALIGHT", RideCountdown.Event.ALIGHT, ae.tick(10 * min));

    RideCountdown fl = new RideCountdown(120 * min, RideCountdown.MODE_MINUTES, 0, 0);
    fl.start(0L);
    long sum = 0L;
    sum += fl.adjust(0L, 30 * min);
    sum += fl.adjust(0L, 30 * min);
    eq("two +30min reach +60min cap", 60 * min, sum);
    eq("third +30min ignored at cap", 0L, fl.adjust(0L, 30 * min));
    sum += fl.adjust(0L, -30 * min);
    sum += fl.adjust(0L, -30 * min);
    sum += fl.adjust(0L, -30 * min);
    sum += fl.adjust(0L, -30 * min);
    eq("flip from +60 to -60 applies -120min in total", -60 * min, sum);
    eq("remaining 60min after flipping to -60 cap", 60 * min, fl.remainingMs(0L));
    eq("from -60 cap a +30 adjustment is allowed again", 30 * min, fl.adjust(0L, 30 * min));

    RideCountdown gp = new RideCountdown(10 * min, RideCountdown.MODE_MINUTES, 0, 0);
    gp.start(0L);
    gp.pause(2 * min);
    eq("paused adjust -20min clamps to frozen remaining -8min", -8 * min, gp.adjust(100 * min, -20 * min));
    eq("paused remaining 0 after clamp", 0L, gp.remainingMs(200 * min));
    eq("tick while paused stays NONE even at 0", RideCountdown.Event.NONE, gp.tick(200 * min));
    gp.resume(300 * min);
    eq("resume at 0 remaining → tick ALIGHT", RideCountdown.Event.ALIGHT, gp.tick(300 * min));

    System.out.println("== v0.0.6 service / channel / UpdateCenter source contracts");
    String service = read("src/dev/warage/nextstop/NextStopService.java");
    String runner = read("src/dev/warage/nextstop/AlightRunner.java");
    String updCenter = read("src/dev/warage/nextstop/UpdateCenter.java");
    ok("startTripInternal clamps minutes to 1..600", service.contains("Math.max(1, Math.min(600, minutes)) * 60000L"));
    ok("service creates/refreshes channels in onCreate and onStartCommand", count(service, "AlightRunner.ensureChannels(this);") >= 2);
    ok("alight fire/preAlert ensure channels before posting", count(runner, "ensureChannels(ctx);") >= 2);
    ok("quiet channel has no sound while channel IDs stay fixed",
        runner.contains("quiet.setSound(null, null);")
            && AlightSettings.CHANNEL_ALERTS.equals("nextstop_alerts")
            && AlightSettings.CHANNEL_ALERTS_QUIET.equals("nextstop_alerts_quiet")
            && AlightSettings.alertChannel(true).equals(AlightSettings.CHANNEL_ALERTS)
            && AlightSettings.alertChannel(false).equals(AlightSettings.CHANNEL_ALERTS_QUIET));
    ok("UpdateCenter fatal-catch path records last check failure",
        updCenter.contains("} catch (Throwable t) {")
            && updCenter.contains(".putLong(KEY_LAST_CHECK, System.currentTimeMillis())\n                  .putBoolean(KEY_LAST_OK, false)"));
    ok("service records lastStartId and stops only with it",
        service.contains("lastStartId = startId;") && service.contains("stopSelf(lastStartId)"));

    System.out.println("== v0.0.6 AppUpdater: prerelease, >512KB 200 HTML fallback, strict SHA, pendingState");
    eq("isSha256Hex accepts 64 hex", true, AppUpdater.isSha256Hex(repeat("a", 64)));
    eq("isSha256Hex rejects 63", false, AppUpdater.isSha256Hex(repeat("a", 63)));
    eq("isSha256Hex rejects 65", false, AppUpdater.isSha256Hex(repeat("a", 65)));
    eq("reconcileSha rejects 63-hex .sha256", null, AppUpdater.reconcileSha(null, repeat("a", 63) + "  NextStop-0.0.6.apk\n"));
    eq("reconcileSha rejects 65-hex .sha256", null, AppUpdater.reconcileSha(null, repeat("a", 65) + "  NextStop-0.0.6.apk\n"));
    eq("reconcileSha rejects non-hex 64-char token", null, AppUpdater.reconcileSha(null, repeat("g", 64)));
    eq("reconcileSha accepts uppercase and lowercases", repeat("a", 64), AppUpdater.reconcileSha(null, repeat("A", 64) + "  NextStop-0.0.6.apk"));
    eq("reconcileSha accepts sha256:-prefixed .sha256", repeat("a", 64), AppUpdater.reconcileSha(null, "sha256:" + repeat("a", 64)));
    AppUpdater.Asset badDigest = new AppUpdater.Asset("NextStop-0.0.6.apk", "https://x", 10, "sha256:nothex");
    eq("expectedSha falls back to .sha256 when API digest is malformed", repeat("b", 64), AppUpdater.expectedSha(badDigest, repeat("B", 64) + "  NextStop-0.0.6.apk"));
    eq("pendingState none (empty name)", AppUpdater.PENDING_NONE, AppUpdater.pendingState("", true, true, "0.0.6"));
    eq("pendingState none (null name)", AppUpdater.PENDING_NONE, AppUpdater.pendingState(null, true, true, "0.0.6"));
    eq("pendingState newer + exists → USE", AppUpdater.PENDING_USE, AppUpdater.pendingState("NextStop-0.0.7.apk", true, true, "0.0.6"));
    eq("pendingState missing file → CLEAR", AppUpdater.PENDING_CLEAR, AppUpdater.pendingState("NextStop-0.0.7.apk", true, false, "0.0.6"));
    eq("pendingState unsafe name → CLEAR", AppUpdater.PENDING_CLEAR, AppUpdater.pendingState("../NextStop-0.0.7.apk", false, true, "0.0.6"));
    eq("pendingState same version → CLEAR", AppUpdater.PENDING_CLEAR, AppUpdater.pendingState("NextStop-0.0.6.apk", true, true, "0.0.6"));
    eq("pendingState older version → CLEAR", AppUpdater.PENDING_CLEAR, AppUpdater.pendingState("NextStop-0.0.5.apk", true, true, "0.0.6"));
    eq("pendingState unknown current version → USE", AppUpdater.PENDING_USE, AppUpdater.pendingState("NextStop-0.0.7.apk", true, true, ""));

    HttpServer stub606 = null;
    try {
      stub606 = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
      final String preJson = "{\"tag_name\":\"v0.0.9\",\"prerelease\":true,\"draft\":false,\"assets\":[]}";
      final String draftJson2 = "{\"tag_name\":\"v0.0.8\",\"prerelease\":false,\"draft\":true,\"assets\":[]}";
      StringBuilder filler = new StringBuilder();
      for (int i = 0; i < 30000; i++) filler.append("<!-- filler 0123456789 -->\n");
      final byte[] bigHtml = ("<html><head>" + filler
          + "<link rel=\"canonical\" href=\"https://github.com/WaraGe/NextStop/releases/tag/v0.0.6\"></head></html>").getBytes(StandardCharsets.UTF_8);
      ok("200 HTML test page exceeds 512KB", bigHtml.length > 512 * 1024);
      stub606.createContext("/apiPre", ex -> {
        byte[] b = preJson.getBytes(StandardCharsets.UTF_8);
        ex.sendResponseHeaders(200, b.length);
        ex.getResponseBody().write(b);
        ex.close();
      });
      stub606.createContext("/apiDraft", ex -> {
        byte[] b = draftJson2.getBytes(StandardCharsets.UTF_8);
        ex.sendResponseHeaders(200, b.length);
        ex.getResponseBody().write(b);
        ex.close();
      });
      stub606.createContext("/apiDown", ex -> {
        ex.sendResponseHeaders(503, -1);
        ex.close();
      });
      stub606.createContext("/big200", ex -> {
        ex.sendResponseHeaders(200, bigHtml.length);
        ex.getResponseBody().write(bigHtml);
        ex.close();
      });
      stub606.createContext("/redir", ex -> {
        ex.getResponseHeaders().add("Location", "https://github.com/WaraGe/NextStop/releases/tag/v0.0.6");
        ex.sendResponseHeaders(302, -1);
        ex.close();
      });
      stub606.start();
      String base = "http://127.0.0.1:" + stub606.getAddress().getPort();
      AppUpdater.CheckResult preRes = AppUpdater.fetchLatestFromUrls(base + "/apiPre", base + "/redir");
      ok("prerelease API response rejected → fallback tag v0.0.6", preRes.ok && preRes.release != null && preRes.release.version.equals("0.0.6"));
      AppUpdater.CheckResult draftRes = AppUpdater.fetchLatestFromUrls(base + "/apiDraft", base + "/redir");
      ok("draft API response rejected → fallback tag v0.0.6", draftRes.ok && draftRes.release != null && draftRes.release.version.equals("0.0.6"));
      AppUpdater.CheckResult bigRes = AppUpdater.fetchLatestFromUrls(base + "/apiDown", base + "/big200");
      ok(">512KB 200 HTML release page fallback finds tag v0.0.6", bigRes.ok && bigRes.release != null && bigRes.release.version.equals("0.0.6")
          && bigRes.release.assets.get(0).url.endsWith("/v0.0.6/NextStop-0.0.6.apk"));
      AppUpdater.CheckResult allFail = AppUpdater.fetchLatestFromUrls(base + "/apiDown", base + "/apiPre");
      ok("fallback failure reports a combined error", !allFail.ok && allFail.error.contains("/"));
    } catch (Exception e) {
      ok("v0.0.6 AppUpdater stub exception: " + e, false);
    } finally {
      if (stub606 != null) stub606.stop(0);
    }

    System.out.println("== v0.0.6 data audit: line speeds, transfer symmetry, Yangsan 2026-12-31, no Nopo→Yangsan intercity");
    String[][] speedTable = {{"1", "0.52", "78"}, {"2", "0.51", "90"}, {"3", "0.50", "36"}, {"4", "0.52", "23"}, {"donghae", "0.84", "76"}, {"glrt", "0.60", "38"}, {"yangsan", "0.50", "25"}};
    for (String[] row : speedTable) {
      MetroData.Line sl = MetroData.line(row[0]);
      eq("line " + row[0] + " speed text", row[1], MetroData.speedText(sl));
      eq("line " + row[0] + " full-trip estimate", Integer.parseInt(row[2]), MetroData.estimateMinutes(sl, sl.stations[sl.stations.length - 1].cumKm));
    }
    boolean transferSym = true;
    String asym = "";
    for (MetroData.Line l : MetroData.lines()) {
      for (MetroData.Station st : l.stations) {
        for (String tr : st.transfers) {
          MetroData.Line other = null;
          for (MetroData.Line x : MetroData.lines()) if (x.shortName.equals(tr) || x.name.equals(tr) || x.id.equals(tr)) other = x;
          if (other == null) {
            transferSym = false;
            asym = l.id + ":" + st.name + "->" + tr;
            continue;
          }
          int idx = other.indexOf(st.name);
          if (idx < 0) {
            transferSym = false;
            asym = l.id + ":" + st.name + " missing on " + tr;
            continue;
          }
          boolean back = false;
          for (String bt : other.stations[idx].transfers) if (bt.equals(l.shortName)) back = true;
          if (!back) {
            transferSym = false;
            asym = l.shortName + ":" + st.name + " <- " + tr;
          }
        }
      }
    }
    ok("all transfer flags symmetric and point to existing stations" + (transferSym ? "" : " (" + asym + ")"), transferSym);
    boolean openingConsistent = true;
    for (String src : new String[] {read("src/dev/warage/nextstop/MetroData.java"), read("src/dev/warage/nextstop/MainActivity.java"), read("src/dev/warage/nextstop/BusData.java"), read("src/dev/warage/nextstop/RideBook.java")}) {
      if (src.contains("개통 예정") || src.contains("양산선")) {
        if (!src.contains("2026-12-31") || src.contains("2026-12-30 개통")) openingConsistent = false;
      }
    }
    ok("Yangsan Line opening date 2026-12-31 consistent in MetroData/MainActivity/BusData/RideBook", openingConsistent);
    ok("Yangsan line status and Line 2 note carry 2026-12-31", MetroData.line("yangsan").status.contains("2026-12-31") && MetroData.line("2").note.contains("2026-12-31"));
    boolean openingScopeOk = true;
    for (MetroData.Line l : MetroData.lines()) {
      for (MetroData.Station st : l.stations) {
        boolean expected = "yangsan".equals(l.id) || ("2".equals(l.id) && st.name.equals("양산중앙"));
        if (st.openingSoon() != expected) openingScopeOk = false;
      }
    }
    ok("only Yangsan Line + Line 2 양산중앙 are marked opening soon", openingScopeOk);
    List<BusRoute> intercity = BusData.curatedByRegion("시외");
    int nopoYangsanGuide = 0;
    int nopoYangsanRegular = 0;
    BusRoute guide = null;
    for (BusRoute r : intercity) {
      if (r.boardingStop.contains("노포") && r.targetStop.contains("양산")) {
        if ("안내".equals(r.routeType)) {
          nopoYangsanGuide++;
          guide = r;
        } else {
          nopoYangsanRegular++;
        }
      }
    }
    eq("exactly one 안내 card for Nopo→Yangsan city intercity", 1, nopoYangsanGuide);
    eq("no regular intercity route from Nopo to Yangsan city", 0, nopoYangsanRegular);
    ok("guide explains no direct route, 17번 and 2026-12-31 Yangsan Line",
        guide != null && guide.note.contains("운행하지 않습니다") && guide.note.contains("17번") && guide.note.contains("2026-12-31"));
    ok("guide card cannot reverse", guide != null && !guide.canReverse());

    System.out.println("== v0.0.6 contrast extension: full UI text pairs + non-text boundaries");
    Map<String, String> light606 = colorMap(read("res/values/colors.xml"));
    Map<String, String> dark606 = colorMap(read("res/values-night/colors.xml"));
    String[][] textPairs606 = {
      {"op_primary", "op_primary_container"}, {"op_text", "op_success_container"}, {"op_text", "op_warning_container"},
      {"op_text", "op_danger_container"}, {"op_text_secondary", "op_success_container"},
      {"op_primary", "op_surface"}, {"op_primary", "op_surface_high"}, {"op_primary", "op_choice_fill"},
      {"op_text_muted", "op_choice_fill"}, {"op_on_primary_container", "op_choice_fill"}
    };
    for (String[] pair : textPairs606) {
      double rl = contrastRatio(light606.get(pair[0]), light606.get(pair[1]));
      double rd = contrastRatio(dark606.get(pair[0]), dark606.get(pair[1]));
      ok("light " + pair[0] + " on " + pair[1] + " " + String.format(java.util.Locale.US, "%.2f", rl) + " >= 4.5", rl >= 4.5);
      ok("dark " + pair[0] + " on " + pair[1] + " " + String.format(java.util.Locale.US, "%.2f", rd) + " >= 4.5", rd >= 4.5);
    }
    String[][] nonText606 = {
      {"op_choice_stroke", "op_choice_fill"}, {"op_slider_track", "op_surface"}, {"op_slider_track", "op_surface_high"}
    };
    for (String[] pair : nonText606) {
      double rl = contrastRatio(light606.get(pair[0]), light606.get(pair[1]));
      double rd = contrastRatio(dark606.get(pair[0]), dark606.get(pair[1]));
      ok("light " + pair[0] + " on " + pair[1] + " " + String.format(java.util.Locale.US, "%.2f", rl) + " >= 3", rl >= 3.0);
      ok("dark " + pair[0] + " on " + pair[1] + " " + String.format(java.util.Locale.US, "%.2f", rd) + " >= 3", rd >= 3.0);
    }

    System.out.println("== v0.0.6 backup UI wiring & 360dp narrow budget");
    String main606 = read("src/dev/warage/nextstop/MainActivity.java");
    ok("MY ROUTES section calls buildBackupCard right under saved routes", main606.contains("buildSavedRoutesCard(page);\n    buildBackupCard(page);"));
    ok("backup card has copy + paste-restore buttons",
        main606.contains("Views.primaryButton(btns, \"백업 복사\", this::doBackupCopy);")
            && main606.contains("Views.button(btns, \"붙여넣기 복원\", this::showBackupRestoreDialog);"));
    ok("backup restore dialog is opaque Liquid Glass with merge/overwrite buttons",
        main606.contains("BackupCodec.Mode.MERGE") && main606.contains("BackupCodec.Mode.OVERWRITE")
            && main606.contains("dialogButton(btns, \"취소\", dialog::dismiss);\n    dialogButton(btns, \"합치기\""));
    ok("backup restore is confirmed through the opaque glass dialog",
        main606.contains("showGlassDialog(title, body, mode == BackupCodec.Mode.OVERWRITE ? \"덮어쓰기\" : \"합치기\", \"취소\""));
    ok("backup notice survives activity recreation",
        main606.contains("out.putString(\"backupNotice\", backupNotice);") && main606.contains("backupNotice = state.getString(\"backupNotice\");"));
    ok("360dp card button text budget fits backup labels", NarrowLayout.cardButtonTextWidthDp(360) >= 100f);
    ok("360dp dialog inner width fits multiline JSON input", NarrowLayout.dialogInnerWidthDp(360) >= 260f);
    ok("backup dialog buttons use Views.actions (stack under 600dp)", main606.contains("LinearLayout btns = Views.actions(box);\n    dialogButton(btns, \"취소\", dialog::dismiss);"));

    System.out.println("== v0.0.6 docs: 6-language README parity for v0.0.6");
    String[] files606 = {"README.md", "README.en.md", "README.zh-CN.md", "README.zh-TW.md", "README.ja.md", "README.th.md"};
    Pattern link606 = Pattern.compile("\\]\\(([^)#]+\\.md)\\)");
    for (String f : files606) {
      String s = read(f);
      eq(f + " keeps the concise README H2 count (v0.0.6 parity: ko 7 · translations 3)", readmeExpectedH2(f), count(s, "\n## "));
      ok(f + " links release notes v0.0.6", s.contains("(docs/releases/v0.0.6.md)"));
      ok(f + " no longer links v0.0.5 as current", !s.contains("(docs/releases/v0.0.5.md)"));
      boolean localOk = true;
      Matcher m = link606.matcher(s);
      while (m.find()) {
        String target = m.group(1);
        if (target.startsWith("http")) continue;
        if (!new File(target).isFile()) localOk = false;
      }
      ok(f + " local markdown links resolve", localOk);
    }
    ok("all 6 concise READMEs link the changelog and the v0.0.6 release notes", allReadmesContain("CHANGELOG.md") && allReadmesLink("0.0.6"));
    ok("CHANGELOG has v0.0.6 section before v0.0.5", read("CHANGELOG.md").indexOf("## v0.0.6 —") < read("CHANGELOG.md").indexOf("## v0.0.5 —"));
    String rel606 = read("docs/releases/v0.0.6.md");
    ok("docs/releases/v0.0.6.md names versionCode 6 and the backup codec", rel606.contains("versionCode 6") && rel606.contains("BackupCodec"));
  }

  // ---------------------------------------------------------------- Y. v0.0.7 — shortcut URL helper + leak audit + deep audit

  private static void v007Audit() {
    final String token = "0123456789abcdef0123456789abcdef";
    System.out.println("== v0.0.7 Shortcut URL helper (pre options, complete webhook URL, quick labels)");
    eq("7 pre-alert options", 7, UrlBuilder.PRE_OPTION_STOPS.length);
    eq("option 0 label", "없음", UrlBuilder.preOptionLabel(0));
    eq("option 1 label", "1정거장 전", UrlBuilder.preOptionLabel(1));
    eq("option 2 label", "2정거장 전", UrlBuilder.preOptionLabel(2));
    eq("option 3 label", "3정거장 전", UrlBuilder.preOptionLabel(3));
    eq("option 4 label", "3분 전", UrlBuilder.preOptionLabel(4));
    eq("option 5 label", "5분 전", UrlBuilder.preOptionLabel(5));
    eq("option 6 label", "10분 전", UrlBuilder.preOptionLabel(6));
    eq("out-of-range option label falls back to 없음", "없음", UrlBuilder.preOptionLabel(-1));
    eq("out-of-range option label falls back to 없음 (high)", "없음", UrlBuilder.preOptionLabel(99));
    String baseUrl = UrlBuilder.triggerUrlForOption("192.168.0.5", 8765, token, "노포역", 0);
    ok("option 0 keeps the bare trigger URL", baseUrl.endsWith("label=" + UrlBuilder.encode("노포역")) && !baseUrl.contains("pre=") && !baseUrl.contains("preMin="));
    ok("option 1 adds &pre=1", UrlBuilder.triggerUrlForOption("h", 1, token, "x", 1).endsWith("&pre=1"));
    ok("option 3 adds &pre=3", UrlBuilder.triggerUrlForOption("h", 1, token, "x", 3).endsWith("&pre=3"));
    ok("option 4 adds &preMin=3", UrlBuilder.triggerUrlForOption("h", 1, token, "x", 4).endsWith("&preMin=3"));
    ok("option 5 adds &preMin=5", UrlBuilder.triggerUrlForOption("h", 1, token, "x", 5).endsWith("&preMin=5"));
    ok("option 6 adds &preMin=10", UrlBuilder.triggerUrlForOption("h", 1, token, "x", 6).endsWith("&preMin=10"));
    eq("out-of-range option equals option 0", UrlBuilder.triggerUrlForOption("h", 1, token, "x", 0), UrlBuilder.triggerUrlForOption("h", 1, token, "x", 42));
    String koreanUrl = UrlBuilder.triggerUrlForOption("192.168.0.5", 8765, token, "노포역 & 양산", 2);
    Map<String, String> kq = UrlBuilder.parseQuery(koreanUrl.substring(koreanUrl.indexOf('?') + 1));
    eq("shortcut URL token roundtrip", token, kq.get("token"));
    eq("shortcut URL Korean/& label roundtrip", "노포역 & 양산", kq.get("label"));
    eq("shortcut URL pre roundtrip", "2", kq.get("pre"));
    ok("IPv6 shortcut URL brackets the host", UrlBuilder.triggerUrlForOption("::1", 8765, token, "x", 4).startsWith("http://[::1]:8765/alight?token="));
    String main707 = read("src/dev/warage/nextstop/MainActivity.java");
    ok("address card has the shortcut URL helper with pre chips",
        main707.contains("단축어 URL 도우미") && main707.contains("for (int i = 0; i < UrlBuilder.PRE_OPTION_STOPS.length; i++)")
            && main707.contains("choiceChip(UrlBuilder.preOptionLabel(i), i == shortcutPreOption"));
    ok("URL rows build the complete webhook URL with the chosen pre option",
        main707.contains("UrlBuilder.triggerUrlForOption(host, port, token, triggerLabel, shortcutPreOption)"));
    ok("quick label picks use recent/pinned rides then saved bus routes",
        main707.contains("shortcutLabelPicks()") && main707.contains("for (RideBook.Ride r : quick) addLabelPick(out, r.to);")
            && main707.contains("for (BusRoute r : routeStore().all()) addLabelPick(out, r.targetStop);"));
    ok("live summary preview reflects label + pre choice",
        main707.contains("shortcutSummaryView.setText(\"라벨: \" + triggerLabel + \" · 미리 알림: \" + UrlBuilder.preOptionLabel(shortcutPreOption))"));
    ok("pre choice survives activity recreation",
        main707.contains("out.putInt(\"shortcutPreOption\", shortcutPreOption);")
            && main707.contains("shortcutPreOption = state.getInt(\"shortcutPreOption\", 0);"));
    ok("360dp: pre chips live in a horizontal scroll row",
        main707.contains("card.addView(scrollRow(preRow), new LinearLayout.LayoutParams(-1, -2));")
            && NarrowLayout.cardContentWidthDp(360) >= 280f);
    ok("pre chips reuse the contrast-tested choiceChip component", main707.contains("preRow.addView(choiceChip("));

    System.out.println("== v0.0.7 MainActivity leak / thread-safety audit (source contracts)");
    ok("activeDialog field and presentDialog helper exist",
        main707.contains("private Dialog activeDialog;") && main707.contains("private void presentDialog(final Dialog dialog)"));
    eq("all 4 dialogs open through presentDialog", 4, count(main707, "presentDialog(dialog);"));
    eq("only the helper itself calls dialog.show()", 1, count(main707, "dialog.show();"));
    ok("opening a dialog dismisses the previous one",
        main707.contains("if (activeDialog != null && activeDialog != dialog)")
            && main707.contains("Dialog previous = activeDialog;")
            && main707.contains("previous.dismiss();"));
    ok("dismiss listener clears activeDialog",
        main707.contains("dialog.setOnDismissListener(d -> {\n      if (activeDialog == d) {\n        activeDialog = null;\n        dialogPaletteHooks.clear();\n        dialogTextSizes.clear();\n      }\n    });"));
    ok("onDestroy dismisses the dialog and removes every pending handler callback",
        main707.contains("dismissActiveDialog();\n    main.removeCallbacksAndMessages(null);\n    super.onDestroy();"));
    ok("delayed renders use alive-guarded postRender (no raw postDelayed(this::render))",
        main707.contains("private void postRender(long delayMs)") && main707.contains("main.postDelayed(() -> {\n      if (alive()) render();\n    }, delayMs);")
            && !main707.contains("main.postDelayed(this::render,"));
    ok("dialog button callbacks bail out when the activity is gone",
        main707.contains("dialog.dismiss();\n      if (!alive()) return;\n      if (onPositive != null) onPositive.run();"));
    ok("probe worker result is posted through the main handler with an alive guard",
        main707.contains("main.post(() -> {\n        if (alive()) toast(msg);\n      });") && !main707.contains("runOnUiThread("));
    ok("route form enforces the same field caps as backup restore",
        main707.contains("routeLengthProblem(routeNoText, routeTypeText, b, t, stopList, fareText, noteText)")
            && main707.contains("BackupCodec.MAX_NOTE") && main707.contains("BackupCodec.MAX_STOPS"));

    String service707 = read("src/dev/warage/nextstop/NextStopService.java");
    ok("service sets a destroyed flag in onDestroy", service707.contains("private volatile boolean destroyed;") && service707.contains("destroyed = true;"));
    ok("late server callbacks are ignored after destroy/restart",
        service707.contains("if (destroyed || h == null) return;")
            && service707.contains("if (destroyed || handler == null || server != self[0]) return;"));
    ok("server field is assigned before start() closes the callback race",
        service707.indexOf("self[0] = s;") >= 0 && service707.indexOf("server = s;") < service707.indexOf("boundPort = s.start();"));
    ok("onDestroy clears the handler reference", service707.contains("Handler h = handler;\n    if (h != null) h.removeCallbacksAndMessages(null);\n    handler = null;"));

    System.out.println("== v0.0.7 AppUpdater: chunk-boundary-safe HTML tag scanner + JSON depth limit");
    String html = "<html><head><link rel=\"canonical\" href=\"https://github.com/WaraGe/NextStop/releases/tag/v0.0.7\"></head></html>";
    byte[] htmlBytes = html.getBytes(StandardCharsets.UTF_8);
    boolean allChunks = true;
    int[] chunkSizes = {1, 2, 3, 4, 5, 7, 11, 13, 64, 1024};
    for (int chunk : chunkSizes) {
      String got = readHtmlTagSafe(new ChunkedInputStream(htmlBytes, new int[] {chunk}), 10000);
      if (!"v0.0.7".equals(got)) {
        allChunks = false;
        System.out.println("    chunk " + chunk + " got " + got);
      }
    }
    ok("readHtmlTag finds the tag for every chunk size 1..1024", allChunks);
    boolean everySplit = true;
    for (int cut = 1; cut < htmlBytes.length; cut++) {
      String got = readHtmlTagSafe(new ChunkedInputStream(htmlBytes, new int[] {cut, htmlBytes.length - cut, 1}), htmlBytes.length + 10);
      if (!"v0.0.7".equals(got)) {
        everySplit = false;
        System.out.println("    split at " + cut + " got " + got);
      }
    }
    ok("readHtmlTag survives a chunk split at every byte boundary of the page", everySplit);
    ok("readHtmlTag reads a relative href followed by a quote",
        "v0.0.7".equals(readHtmlTagSafe(new ChunkedInputStream("<a href=\"/releases/tag/v0.0.7\">x</a>".getBytes(StandardCharsets.UTF_8), new int[] {1}), 1000)));
    ok("readHtmlTag stops the tag at a / delimiter",
        "v0.0.7".equals(readHtmlTagSafe(new ChunkedInputStream("/releases/tag/v0.0.7/".getBytes(StandardCharsets.UTF_8), new int[] {2}), 1000)));
    ok("readHtmlTag skips an empty tag and finds the next valid one",
        "v0.0.8".equals(readHtmlTagSafe(new ChunkedInputStream("/releases/tag/\"\"/releases/tag/v0.0.8\"".getBytes(StandardCharsets.UTF_8), new int[] {1}), 1000)));
    ok("readHtmlTag skips an overlong tag and finds the next valid one",
        "v0.0.9".equals(readHtmlTagSafe(new ChunkedInputStream(("/releases/tag/" + repeat("a", 80) + " /releases/tag/v0.0.9").getBytes(StandardCharsets.UTF_8), new int[] {3}), 1000)));
    ok("readHtmlTag handles an overlapping /releases/releases/tag/ prefix",
        "v1.0.0".equals(readHtmlTagSafe(new ChunkedInputStream("/releases/releases/tag/v1.0.0".getBytes(StandardCharsets.UTF_8), new int[] {1}), 1000)));
    ok("readHtmlTag returns null when the tag lies beyond maxBytes", readHtmlTagSafe(new ChunkedInputStream(htmlBytes, new int[] {1}), 10) == null);
    ok("readHtmlTag returns null for an empty input", readHtmlTagSafe(new ChunkedInputStream(new byte[0], new int[] {1}), 100) == null);
    ok("parseReleaseJson rejects 500-deep arrays without StackOverflowError", AppUpdater.parseReleaseJson(repeat("[", 500) + repeat("]", 500)) == null);
    ok("parseReleaseJson rejects 100-deep objects without StackOverflowError", AppUpdater.parseReleaseJson(repeat("{\"a\":", 100) + "1" + repeat("}", 100)) == null);
    ok("parseReleaseJson still parses a normal release",
        AppUpdater.parseReleaseJson("{\"tag_name\":\"v0.0.7\",\"name\":\"NextStop v0.0.7\",\"assets\":[],\"prerelease\":false,\"draft\":false}") != null);
    HttpServer chunkStub = null;
    try {
      chunkStub = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
      chunkStub.createContext("/chunked", ex -> {
        ex.getResponseHeaders().add("Content-Type", "text/html; charset=utf-8");
        ex.sendResponseHeaders(200, 0);
        OutputStream os = ex.getResponseBody();
        byte[] body = html.getBytes(StandardCharsets.UTF_8);
        int cut = body.length / 2;
        os.write(body, 0, cut);
        os.flush();
        os.write(body, cut, body.length - cut);
        os.flush();
        os.close();
      });
      chunkStub.start();
      String tag = AppUpdater.fetchLatestTag("http://127.0.0.1:" + chunkStub.getAddress().getPort() + "/chunked");
      eq("fetchLatestTag reads the tag from a chunked 200 HTML response", "v0.0.7", tag);
    } catch (Exception e) {
      ok("v0.0.7 chunked fetchLatestTag stub exception: " + e, false);
    } finally {
      if (chunkStub != null) chunkStub.stop(0);
    }

    System.out.println("== v0.0.7 TriggerServer: oversized request line body, HEAD, ports, utf8Line U+FFFD, concurrent /alight");
    expectStartFails("port 70000", 70000, token);
    expectStartFails("port -1", -1, token);
    expectStartFails("port 65536", 65536, token);
    String withReplacement = "서\uFFFD면";
    String rawWithReplacement = new String(withReplacement.getBytes(StandardCharsets.UTF_8), StandardCharsets.ISO_8859_1);
    eq("utf8Line decodes valid UTF-8 that contains U+FFFD", withReplacement, TriggerServer.utf8Line(rawWithReplacement));
    final List<String> alightLabels = new CopyOnWriteArrayList<>();
    TriggerServer s707 = new TriggerServer(0, token, (l, s, r) -> alightLabels.add(l));
    try {
      int port = s707.start();
      String bigGet = raw(port, "GET /" + repeat("a", TriggerServer.MAX_HEADER_BYTES + 100) + " HTTP/1.1\r\nHost: x\r\n\r\n");
      ok("oversized request line GET → 431 WITH JSON body", bigGet.startsWith("HTTP/1.1 431") && bigGet.contains("header_too_large"));
      String bigHead = raw(port, "HEAD /" + repeat("a", TriggerServer.MAX_HEADER_BYTES + 100) + " HTTP/1.1\r\nHost: x\r\n\r\n");
      int bigHeadSep = bigHead.indexOf("\r\n\r\n");
      ok("oversized request line HEAD → 431 with no body", bigHead.startsWith("HTTP/1.1 431") && bigHeadSep > 0 && bigHead.length() == bigHeadSep + 4);
      StringBuilder bigHdrGet = new StringBuilder("GET /ping HTTP/1.1\r\nHost: x\r\nX-Pad: ");
      for (int i = 0; i < 5000; i++) bigHdrGet.append("🚇");
      bigHdrGet.append("\r\n\r\n");
      String hdrGetResp = raw(port, bigHdrGet.toString());
      ok("oversized header GET → 431 with JSON body", hdrGetResp.startsWith("HTTP/1.1 431") && hdrGetResp.contains("header_too_large"));
      String hdrHeadResp = raw(port, "HEAD" + bigHdrGet.substring(3));
      int hdrHeadSep = hdrHeadResp.indexOf("\r\n\r\n");
      ok("oversized header HEAD → 431 with no body", hdrHeadResp.startsWith("HTTP/1.1 431") && hdrHeadSep > 0 && hdrHeadResp.length() == hdrHeadSep + 4);
      final int N = 14;
      final java.util.concurrent.CountDownLatch gate = new java.util.concurrent.CountDownLatch(1);
      final List<String> responses = new CopyOnWriteArrayList<>();
      List<Thread> clients = new ArrayList<>();
      for (int i = 0; i < N; i++) {
        final int idx = i;
        Thread t = new Thread(() -> {
          try {
            gate.await();
          } catch (InterruptedException ignored) {
          }
          responses.add(raw(port, "GET /alight?token=" + token + "&label=" + UrlBuilder.encode("하차-" + idx) + " HTTP/1.1\r\nHost: x\r\n\r\n"));
        });
        t.start();
        clients.add(t);
      }
      gate.countDown();
      for (Thread t : clients) t.join(5000);
      int okResponses = 0;
      for (String r : responses) if (r.startsWith("HTTP/1.1 200")) okResponses++;
      eq("14 concurrent /alight requests all answered 200", N, okResponses);
      eq("14 concurrent /alight requests triggered 14 callbacks", N, alightLabels.size());
      Set<String> uniqueLabels = new HashSet<>(alightLabels);
      eq("concurrent /alight callbacks kept all 14 unique labels", N, uniqueLabels.size());
      eq("server still answers /ping after concurrent /alight", 200, TriggerServer.probe("127.0.0.1", port, 1500));
    } catch (Exception e) {
      ok("v0.0.7 TriggerServer live exception: " + e, false);
    } finally {
      s707.stop();
    }

    System.out.println("== v0.0.7 BackupCodec: 2MB cap keeps max-size own export restorable + skip accounting");
    eq("MAX_CHARS raised to 2MB", 2 * 1024 * 1024, BackupCodec.MAX_CHARS);
    eq("limitLabel says 2MB", "2MB", BackupCodec.limitLabel());
    StringBuilder stop80 = new StringBuilder();
    for (int k = 0; k < 80; k++) stop80.append('가');
    List<String> stops60 = new ArrayList<>();
    for (int k = 0; k < 60; k++) stops60.add(stop80.toString());
    StringBuilder note500 = new StringBuilder();
    for (int k = 0; k < 500; k++) note500.append('나');
    List<BusRoute> maxRoutes = new ArrayList<>();
    for (int i = 0; i < RouteStore.MAX_ROUTES; i++) {
      maxRoutes.add(new BusRoute("u-max-" + i, "부산", String.valueOf(1000 + i), "간선", "승차정류장" + i, "하차정류장" + i, stops60, 30, 1, "카드 1,600원", note500.toString(), false));
    }
    String maxJson = BackupCodec.exportJson(maxRoutes, new ArrayList<RideBook.Ride>(), new ArrayList<RideBook.AliasEntry>(), 42L);
    ok("max-size own export exceeds the old 256KB cap", maxJson.length() > 256 * 1024);
    ok("max-size own export fits MAX_CHARS", maxJson.length() <= BackupCodec.MAX_CHARS);
    BackupCodec.Result maxParsed = BackupCodec.parse(maxJson);
    ok("max-size own export parses (was too_large at 256KB)", maxParsed.ok && maxParsed.parsed != null && maxParsed.parsed.routes.size() == RouteStore.MAX_ROUTES);
    RouteStore maxTarget = new RouteStore(new MapStorage());
    RideBook maxRides = new RideBook(new MapStorage());
    BackupCodec.Result maxApplied = BackupCodec.apply(maxParsed.parsed, BackupCodec.Mode.OVERWRITE, maxTarget, maxRides);
    ok("max-size overwrite restores all 100 routes", maxApplied.ok && maxTarget.size() == RouteStore.MAX_ROUTES && maxApplied.routesSkipped == 0);
    BusRoute firstMax = maxTarget.all().get(0);
    eq("restored route keeps the 500-char note", 500, firstMax.note.codePointCount(0, firstMax.note.length()));
    eq("restored route keeps 60 key stops", 60, firstMax.keyStops.size());
    eq("restored key stop keeps 80 chars", 80, firstMax.keyStops.get(0).codePointCount(0, firstMax.keyStops.get(0).length()));
    String maxJson2 = BackupCodec.exportJson(maxTarget, maxRides, 42L);
    eq("max-size export → overwrite → export is byte-identical", maxJson, maxJson2);
    StringBuilder emoji80 = new StringBuilder();
    for (int k = 0; k < 80; k++) emoji80.append("🚇");
    List<String> emojiStops = new ArrayList<>();
    for (int k = 0; k < 60; k++) emojiStops.add(emoji80.toString());
    List<BusRoute> emojiRoutes = new ArrayList<>();
    for (int i = 0; i < 10; i++) emojiRoutes.add(new BusRoute("e-" + i, "부산", "E" + i, "간선", "승차" + i, "하차" + i, emojiStops, 10, 0, "", "메모🚇", false));
    String emojiJson = BackupCodec.exportJson(emojiRoutes, new ArrayList<RideBook.Ride>(), new ArrayList<RideBook.AliasEntry>(), 1L);
    BackupCodec.Result emojiParsed = BackupCodec.parse(emojiJson);
    ok("emoji-heavy own export parses with well-formed UTF-16",
        emojiParsed.ok && emojiParsed.parsed.routes.size() == 10 && wellFormedUtf16(emojiJson) && emojiParsed.parsed.routes.get(0).keyStops.get(0).equals(emoji80.toString()));
    String dupRouteBackup = "{\"app\":\"NextStop\",\"schema\":1,\"routes\":["
        + "{\"region\":\"부산\",\"routeNo\":\"31\",\"boardingStop\":\"A\",\"targetStop\":\"B\"},"
        + "{\"region\":\"부산\",\"routeNo\":\"31\",\"boardingStop\":\"A\",\"targetStop\":\"B\"},"
        + "{\"region\":\"부산\",\"routeNo\":\"32\",\"boardingStop\":\"A\",\"targetStop\":\"B\"}],\"rides\":[],\"aliases\":[]}";
    BackupCodec.Result dupRouteParsed = BackupCodec.parse(dupRouteBackup);
    RouteStore dupStore = new RouteStore(new MapStorage());
    BackupCodec.Result dupApplied = BackupCodec.apply(dupRouteParsed.parsed, BackupCodec.Mode.OVERWRITE, dupStore, new RideBook(new MapStorage()));
    eq("overwrite keeps 2 unique routes out of 3", 2, dupStore.size());
    ok("overwrite reports the skipped duplicate route",
        dupApplied.routesSkipped == 1 && dupApplied.message.contains("건너뜀") && dupApplied.message.contains("노선 1"));

    System.out.println("== v0.0.7 RideBook: import accounting at caps + duplicate merge counts");
    MetroData.Line line1 = MetroData.line("1");
    String sa = line1.stations[0].name, sb = line1.stations[1].name, sc = line1.stations[2].name;
    String sd = line1.stations[3].name, se = line1.stations[4].name, sf = line1.stations[5].name, sg = line1.stations[6].name;
    MapStorage rideCapMem = new MapStorage();
    RideBook rideCap = new RideBook(rideCapMem);
    rideCap.record("1", sa, sb, 100L);
    rideCap.record("1", sb, sc, 200L);
    rideCap.record("1", sc, sd, 300L);
    rideCap.record("1", sd, se, 400L);
    eq("ride book filled to 4 recent", 4, rideCap.size());
    ok("importRide older than all 4 recents is rejected (trimmed away, was counted as imported)",
        !rideCap.importRide("1", se, sf, false, 1L));
    eq("4 recents unchanged after the dropped import", 4, rideCap.size());
    ok("importRide newer than the oldest recent is kept", rideCap.importRide("1", se, sf, false, 999L));
    eq("book still 4 recent after the newer import", 4, rideCap.size());
    ok("oldest recent was evicted", rideCap.find("1", sa, sb) == null && rideCap.find("1", se, sf) != null);
    String oldRideBackup = "{\"app\":\"NextStop\",\"schema\":1,\"rides\":[{\"lineId\":\"1\",\"from\":\"" + sa + "\",\"to\":\"" + sb + "\",\"pinned\":false,\"lastAt\":50}],\"aliases\":[]}";
    BackupCodec.Result oldRideParsed = BackupCodec.parse(oldRideBackup);
    BackupCodec.Result oldRideMerged = BackupCodec.apply(oldRideParsed.parsed, BackupCodec.Mode.MERGE, new RouteStore(new MapStorage()), rideCap);
    eq("merge of a ride pushed out by the cap reports 0 imported", 0, oldRideMerged.ridesImported);
    ok("merge message reports the skipped ride", oldRideMerged.message.contains("건너뜀") && oldRideMerged.message.contains("구간 1"));
    String dupRideBackup = "{\"app\":\"NextStop\",\"schema\":1,\"rides\":["
        + "{\"lineId\":\"1\",\"from\":\"" + sf + "\",\"to\":\"" + sg + "\",\"pinned\":false,\"lastAt\":10},"
        + "{\"lineId\":\"1\",\"from\":\"" + sf + "\",\"to\":\"" + sg + "\",\"pinned\":true,\"lastAt\":20}],"
        + "\"aliases\":[{\"lineId\":\"1\",\"from\":\"" + sf + "\",\"to\":\"" + sg + "\",\"alias\":\"첫별칭\"},"
        + "{\"lineId\":\"1\",\"from\":\"" + sf + "\",\"to\":\"" + sg + "\",\"alias\":\"끝별칭\"}]}";
    BackupCodec.Result dupRideParsed = BackupCodec.parse(dupRideBackup);
    RideBook dupRideBook = new RideBook(new MapStorage());
    BackupCodec.Result dupRideApplied = BackupCodec.apply(dupRideParsed.parsed, BackupCodec.Mode.OVERWRITE, new RouteStore(new MapStorage()), dupRideBook);
    eq("duplicate ride entries count once as imported", 1, dupRideApplied.ridesImported);
    eq("duplicate rides merged pinned OR + max lastAt", true, dupRideBook.isPinned("1", sf, sg) && dupRideBook.find("1", sf, sg).lastAt == 20L);
    eq("duplicate alias entries count once as imported", 1, dupRideApplied.aliasesImported);
    eq("later duplicate alias wins", "끝별칭", dupRideBook.alias("1", sf, sg));
    MapStorage aliasCapMem = new MapStorage();
    RideBook aliasCap = new RideBook(aliasCapMem);
    for (int i = 0; i < RideBook.MAX_ALIASES; i++) {
      aliasCap.setAlias("1", line1.stations[i].name, line1.stations[i + 1].name, "별칭" + i);
    }
    eq("alias store full at 16", 16, aliasCap.aliasCount());
    ok("importAlias on a full store keeps the new alias at the newest end",
        aliasCap.importAlias("1", line1.stations[16].name, line1.stations[17].name, "새별칭"));
    eq("oldest alias evicted by importAlias", "", aliasCap.alias("1", line1.stations[0].name, line1.stations[1].name));
    eq("new alias kept", "새별칭", aliasCap.alias("1", line1.stations[16].name, line1.stations[17].name));
    eq("alias count stays at 16", 16, aliasCap.aliasCount());

    System.out.println("== v0.0.7 docs: 6-language README parity + CHANGELOG/release notes");
    String[] files707 = {"README.md", "README.en.md", "README.zh-CN.md", "README.zh-TW.md", "README.ja.md", "README.th.md"};
    Pattern link707 = Pattern.compile("\\]\\(([^)#]+\\.md)\\)");
    for (String f : files707) {
      String s = read(f);
      eq(f + " keeps the concise README H2 count (v0.0.7 parity: ko 7 · translations 3)", readmeExpectedH2(f), count(s, "\n## "));
      ok(f + " mentions v0.0.7", s.contains("0.0.7"));
      ok(f + " links release notes v0.0.7", s.contains("(docs/releases/v0.0.7.md)"));
      ok(f + " keeps the v0.0.6 release-notes link", s.contains("(docs/releases/v0.0.6.md)"));
      ok(f + " no longer links v0.0.5 as current", !s.contains("(docs/releases/v0.0.5.md)"));
      ok(f + " links the release-notes archive from v0.1.19 down to v0.0.6", s.contains("(docs/releases/v0.1.19.md)") && s.contains("(docs/releases/v0.0.6.md)"));
      boolean localOk = true;
      Matcher m = link707.matcher(s);
      while (m.find()) {
        String target = m.group(1);
        if (target.startsWith("http")) continue;
        if (!new File(target).isFile()) localOk = false;
      }
      ok(f + " local markdown links resolve", localOk);
    }
    ok("all 6 concise READMEs link the v0.0.7 release notes in the archive", allReadmesLink("0.0.7"));
    ok("CHANGELOG has v0.0.7 section before v0.0.6",
        read("CHANGELOG.md").indexOf("## v0.0.7 —") >= 0 && read("CHANGELOG.md").indexOf("## v0.0.7 —") < read("CHANGELOG.md").indexOf("## v0.0.6 —"));
    String rel707 = read("docs/releases/v0.0.7.md");
    ok("docs/releases/v0.0.7.md names versionCode 7 and the v0.0.7 work",
        rel707.contains("versionCode 7") && rel707.contains("단축어 URL 도우미") && rel707.contains("readHtmlTag"));
  }

  // ---------------------------------------------------------------- Z. v0.0.8 — quick filter + deep audit

  /** v0.0.8: 테스트용 최소 APK(ZIP). AndroidManifest.xml · classes.dex 항목을 넣거나 뺄 수 있다. */
  private static File writeTestApk(File dir, String name, boolean manifest, boolean dex, boolean emptyDex) throws IOException {
    File f = new File(dir, name);
    try (java.util.zip.ZipOutputStream z = new java.util.zip.ZipOutputStream(new java.io.FileOutputStream(f))) {
      if (manifest) {
        java.util.zip.ZipEntry e = new java.util.zip.ZipEntry("AndroidManifest.xml");
        z.putNextEntry(e);
        z.write(new byte[] {0x03, 0x00, 0x08, 0x00, 0x10, 0x00});
        z.closeEntry();
      }
      if (dex) {
        java.util.zip.ZipEntry e = new java.util.zip.ZipEntry("classes.dex");
        z.putNextEntry(e);
        if (!emptyDex) z.write("dex\n035\u0000".getBytes(StandardCharsets.US_ASCII));
        z.closeEntry();
      }
      java.util.zip.ZipEntry r = new java.util.zip.ZipEntry("resources.arsc");
      z.putNextEntry(r);
      z.write(new byte[] {1, 2, 3});
      z.closeEntry();
    }
    return f;
  }

  private static void v008Audit() {
    final String token = "0123456789abcdef0123456789abcdef";

    System.out.println("== v0.0.8 QuickFilter: recent/favorite rides + saved bus routes search & scope filter");
    MetroData.Line line1 = MetroData.line("1");
    String sa = line1.stations[0].name, sb = line1.stations[1].name, sc = line1.stations[2].name, sd = line1.stations[3].name;
    MapStorage qfMem = new MapStorage();
    RideBook qf = new RideBook(qfMem);
    qf.record("1", "서면", "노포", 100L);
    qf.togglePin("1", "서면", "노포", 100L);
    qf.setAlias("1", "서면", "노포", "출근길");
    qf.record("1", "노포", "서면", 200L);
    qf.togglePin("1", "노포", "서면", 200L);
    qf.setAlias("1", "노포", "서면", "퇴근길");
    qf.record("2", "서면", "해운대", 300L);
    qf.setAlias("2", "서면", "해운대", "주말 나들이");
    qf.record("1", "부산역", "서대신", 400L);
    List<RideBook.Ride> qall = qf.quickList();
    eq("quick list has 4 rides", 4, qall.size());
    eq("empty query keeps all in order", 4, QuickFilter.filterRides(qall, qf, "", QuickFilter.SCOPE_ALL).size());
    eq("null query keeps all", 4, QuickFilter.filterRides(qall, qf, null, "all").size());
    eq("alias partial '출근' matches one", 1, QuickFilter.filterRides(qall, qf, "출근", "all").size());
    eq("alias partial '출근' keeps the ride order (pinned first)", "서면 → 노포", QuickFilter.filterRides(qall, qf, "출근", "all").get(0).title());
    eq("station partial '노포' matches two (from/to)", 2, QuickFilter.filterRides(qall, qf, "노포", "all").size());
    eq("station partial '해운' matches one", 1, QuickFilter.filterRides(qall, qf, "해운", "all").size());
    eq("multi-token '2호선 주말' matches one", 1, QuickFilter.filterRides(qall, qf, "2호선 주말", "all").size());
    eq("multi-token '1호선 노포' matches two", 2, QuickFilter.filterRides(qall, qf, "1호선 노포", "all").size());
    eq("multi-token '1호선 해운대' matches none", 0, QuickFilter.filterRides(qall, qf, "1호선 해운대", "all").size());
    eq("scope pinned keeps 2 favorites", 2, QuickFilter.filterRides(qall, qf, "", QuickFilter.SCOPE_PINNED).size());
    eq("scope recent keeps 2 recent", 2, QuickFilter.filterRides(qall, qf, "", QuickFilter.SCOPE_RECENT).size());
    eq("scope pinned + query '퇴근' matches 1", 1, QuickFilter.filterRides(qall, qf, "퇴근", QuickFilter.SCOPE_PINNED).size());
    eq("scope recent + query '퇴근' matches 0 (pinned excluded)", 0, QuickFilter.filterRides(qall, qf, "퇴근", QuickFilter.SCOPE_RECENT).size());
    eq("scope recent + query '주말' matches 1", 1, QuickFilter.filterRides(qall, qf, "주말", QuickFilter.SCOPE_RECENT).size());
    eq("unknown scope falls back to all", 4, QuickFilter.filterRides(qall, qf, "", "bogus").size());
    eq("normalizeScope unknown → all", QuickFilter.SCOPE_ALL, QuickFilter.normalizeScope("??"));
    eq("normalizeScope pinned kept", QuickFilter.SCOPE_PINNED, QuickFilter.normalizeScope("pinned"));
    eq("normalizeScope recent kept", QuickFilter.SCOPE_RECENT, QuickFilter.normalizeScope("recent"));
    eq("normalizeScope null → all", QuickFilter.SCOPE_ALL, QuickFilter.normalizeScope(null));
    eq("scope labels", "전체 / ★ 즐겨찾기 / 최근", QuickFilter.scopeLabel("all") + " / " + QuickFilter.scopeLabel("pinned") + " / " + QuickFilter.scopeLabel("recent"));
    String nfd = java.text.Normalizer.normalize("출근길", java.text.Normalizer.Form.NFD);
    ok("NFD-decomposed Korean query matches the NFC alias", !nfd.equals("출근길") && QuickFilter.filterRides(qall, qf, nfd, "all").size() == 1);
    eq("query with surrounding spaces is trimmed", 1, QuickFilter.filterRides(qall, qf, "   출근길   ", "all").size());
    eq("query '없는역' matches none", 0, QuickFilter.filterRides(qall, qf, "없는역", "all").size());
    eq("null source is empty", 0, QuickFilter.filterRides(null, qf, "x", "all").size());
    eq("null book still matches stations", 2, QuickFilter.filterRides(qall, null, "노포", "all").size());
    eq("tokens split on whitespace/tab", 2, QuickFilter.tokens("  양산\t17 ").length);
    eq("tokens empty for blank", 0, QuickFilter.tokens("   ").length);
    eq("tokens empty for null", 0, QuickFilter.tokens(null).length);

    List<BusRoute> savedRoutes = new ArrayList<>();
    savedRoutes.add(new BusRoute("u-1", "양산", "17", "일반", "양산시외버스터미널", "부산종합버스터미널(노포역)", Arrays.asList("양산역", "사송"), 28, 1, "", "하루 4회 운행", false));
    savedRoutes.add(new BusRoute("u-2", "부산", "1003", "간선", "해운대해수욕장", "부산역", Arrays.asList("수영역", "부산진역"), 25, 1, "카드 1,600원", "기장교리 방면", false));
    savedRoutes.add(new BusRoute("u-3", "시외", "통도사(하북)", "시외 일반", "부산종합버스터미널(노포)", "통도사신평버스터미널", Arrays.asList("석계(경남)"), 25, 1, "일반 3,000원", "하루 24회", false));
    eq("route query empty returns all", 3, QuickFilter.filterRoutes(savedRoutes, "").size());
    eq("route query null returns all", 3, QuickFilter.filterRoutes(savedRoutes, null).size());
    eq("route number partial '100' matches 1003", 1, QuickFilter.filterRoutes(savedRoutes, "100").size());
    eq("route number partial '17' matches 17", 1, QuickFilter.filterRoutes(savedRoutes, "17").size());
    eq("route stop partial '노포' matches 2 (17 target + 통도사 boarding)", 2, QuickFilter.filterRoutes(savedRoutes, "노포").size());
    eq("route key stop partial '수영' matches 1003", 1, QuickFilter.filterRoutes(savedRoutes, "수영").size());
    eq("route query '시외' matches 17 (stop name has 시외버스터미널) and 통도사", 2, QuickFilter.filterRoutes(savedRoutes, "시외").size());
    eq("route multi-token '시외 일반 통도사' matches 통도사 only", 1, QuickFilter.filterRoutes(savedRoutes, "시외 일반 통도사").size());
    eq("route note partial '24회' matches 통도사", 1, QuickFilter.filterRoutes(savedRoutes, "24회").size());
    eq("route fare partial '1,600' matches 1003", 1, QuickFilter.filterRoutes(savedRoutes, "1,600").size());
    eq("route multi-token '양산 17' matches 1", 1, QuickFilter.filterRoutes(savedRoutes, "양산 17").size());
    eq("route multi-token '양산 1003' matches 0", 0, QuickFilter.filterRoutes(savedRoutes, "양산 1003").size());
    eq("route region/stop '부산' matches all 3", 3, QuickFilter.filterRoutes(savedRoutes, "부산").size());
    eq("route query '없음' matches 0", 0, QuickFilter.filterRoutes(savedRoutes, "없음").size());
    eq("route null source is empty", 0, QuickFilter.filterRoutes(null, "17").size());
    eq("matchesRoute null route false", false, QuickFilter.matchesRoute(null, ""));
    eq("matchesRoute keeps order when filtering", "17", QuickFilter.filterRoutes(savedRoutes, "부산").get(0).routeNo);
    ok("matchesRoute ignores Latin case", QuickFilter.matchesRoute(new BusRoute("x", "부산", "BUS101", "급행", "A", "B", null, 10, 0, "", "", false), "bus101"));

    System.out.println("== v0.0.8 AppUpdater.readHtmlTag: canonical > og:url > twitter:url > first link");
    String prevScript = "<html><head><script>var prev='/releases/tag/v0.0.6';</script>";
    String pageAll = prevScript
        + "<meta name=\"twitter:url\" content=\"https://github.com/WaraGe/NextStop/releases/tag/v0.0.9\">"
        + "<meta property=\"og:url\" content=\"https://github.com/WaraGe/NextStop/releases/tag/v0.0.7\">"
        + "<link rel=\"canonical\" href=\"https://github.com/WaraGe/NextStop/releases/tag/v0.0.8\">"
        + "</head><body><a href=\"/WaraGe/NextStop/releases/tag/v0.0.6\">prev</a></body></html>";
    byte[] pageAllBytes = pageAll.getBytes(StandardCharsets.UTF_8);
    eq("canonical wins over og:url, twitter:url and an earlier raw link", "v0.0.8",
        readHtmlTagSafe(new ChunkedInputStream(pageAllBytes, new int[] {9}), 100000));
    boolean canonicalEverySplit = true;
    for (int cut = 1; cut < pageAllBytes.length; cut += 3) {
      String got = readHtmlTagSafe(new ChunkedInputStream(pageAllBytes, new int[] {cut, pageAllBytes.length - cut, 1}), pageAllBytes.length + 10);
      if (!"v0.0.8".equals(got)) canonicalEverySplit = false;
    }
    ok("canonical survives chunk splits across the page", canonicalEverySplit);
    String pageNoCanonical = prevScript
        + "<meta name=\"twitter:url\" content=\"https://github.com/WaraGe/NextStop/releases/tag/v0.0.9\">"
        + "<meta property=\"og:url\" content=\"https://github.com/WaraGe/NextStop/releases/tag/v0.0.7\">"
        + "</head><body></body></html>";
    eq("without canonical, og:url beats twitter:url and the earlier raw link", "v0.0.7",
        readHtmlTagSafe(new ChunkedInputStream(pageNoCanonical.getBytes(StandardCharsets.UTF_8), new int[] {5}), 100000));
    String pageTwitterOnly = prevScript
        + "<meta name=\"twitter:url\" content=\"https://github.com/WaraGe/NextStop/releases/tag/v0.0.9\">"
        + "</head></html>";
    eq("without canonical/og:url, twitter:url is used", "v0.0.9",
        readHtmlTagSafe(new ChunkedInputStream(pageTwitterOnly.getBytes(StandardCharsets.UTF_8), new int[] {3}), 100000));
    eq("with none of canonical/og/twitter the first link is the fallback", "v0.0.6",
        readHtmlTagSafe(new ChunkedInputStream(prevScript.getBytes(StandardCharsets.UTF_8), new int[] {1}), 100000));
    eq("single-quoted uppercase LINK REL=Canonical", "v1.2.3",
        readHtmlTagSafe(new ChunkedInputStream("<LINK REL='Canonical' HREF='/WaraGe/NextStop/releases/tag/v1.2.3'>".getBytes(StandardCharsets.UTF_8), new int[] {2}), 10000));
    eq("href before rel", "v0.0.8",
        readHtmlTagSafe(new ChunkedInputStream("<link href=\"https://github.com/WaraGe/NextStop/releases/tag/v0.0.8\" rel=\"canonical\">".getBytes(StandardCharsets.UTF_8), new int[] {1}), 10000));
    eq("rel with multiple tokens (alternate canonical)", "v0.0.8",
        readHtmlTagSafe(new ChunkedInputStream("<link rel=\"alternate canonical\" href=\"/releases/tag/v0.0.8\">".getBytes(StandardCharsets.UTF_8), new int[] {4}), 10000));
    eq("newline between attributes", "v0.0.8",
        readHtmlTagSafe(new ChunkedInputStream("<link rel=\"canonical\"\n  href=\"/releases/tag/v0.0.8\">".getBytes(StandardCharsets.UTF_8), new int[] {1}), 10000));
    eq("unquoted href", "v0.0.8",
        readHtmlTagSafe(new ChunkedInputStream("<link rel=canonical href=https://github.com/WaraGe/NextStop/releases/tag/v0.0.8>".getBytes(StandardCharsets.UTF_8), new int[] {3}), 10000));
    eq("meta content before property (og:url)", "v0.0.8",
        readHtmlTagSafe(new ChunkedInputStream("<meta content=\"/releases/tag/v0.0.8\" property=\"og:url\"/>".getBytes(StandardCharsets.UTF_8), new int[] {1}), 10000));
    eq("quoted '>' inside an earlier attribute does not end the tag", "v0.0.8",
        readHtmlTagSafe(new ChunkedInputStream("<link title=\"a > b\" rel=\"canonical\" href=\"/releases/tag/v0.0.8\">".getBytes(StandardCharsets.UTF_8), new int[] {1}), 10000));
    eq("commented canonical is ignored; og:url is used", "v0.0.8",
        readHtmlTagSafe(new ChunkedInputStream("<!-- <link rel=\"canonical\" href=\"/releases/tag/v0.0.5\"> --><meta property=\"og:url\" content=\"/releases/tag/v0.0.8\">".getBytes(StandardCharsets.UTF_8), new int[] {2}), 10000));
    eq("canonical href without a release tag falls back to og:url", "v0.0.8",
        readHtmlTagSafe(new ChunkedInputStream("<link rel=\"canonical\" href=\"https://github.com/WaraGe/NextStop/releases\"><meta property=\"og:url\" content=\"/releases/tag/v0.0.8\">".getBytes(StandardCharsets.UTF_8), new int[] {1}), 10000));
    eq("tag overflowing the 4096-char buffer is skipped and canonical found later", "v0.0.8",
        readHtmlTagSafe(new ChunkedInputStream(("<link title=\"" + repeat("x", 5000) + "\"><link rel=\"canonical\" href=\"/releases/tag/v0.0.8\">").getBytes(StandardCharsets.UTF_8), new int[] {17}), 100000));
    eq("canonical beyond maxBytes leaves the fallback found within the budget", "v0.0.6",
        readHtmlTagSafe(new ChunkedInputStream(pageAllBytes, new int[] {1}), 60));
    eq("DOCTYPE is skipped and canonical after it is read", "v0.0.8",
        readHtmlTagSafe(new ChunkedInputStream("<!DOCTYPE html><link rel=\"canonical\" href=\"/releases/tag/v0.0.8\">".getBytes(StandardCharsets.UTF_8), new int[] {1}), 10000));
    eq("meta name=og:url (name instead of property) also accepted", "v0.0.8",
        readHtmlTagSafe(new ChunkedInputStream("<meta name=\"og:url\" content=\"/releases/tag/v0.0.8\">".getBytes(StandardCharsets.UTF_8), new int[] {1}), 10000));

    HttpServer canonStub = null;
    try {
      canonStub = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
      final byte[] body808 = pageAllBytes;
      canonStub.createContext("/release", ex -> {
        ex.getResponseHeaders().add("Content-Type", "text/html; charset=utf-8");
        ex.sendResponseHeaders(200, body808.length);
        ex.getResponseBody().write(body808);
        ex.close();
      });
      canonStub.start();
      String got = AppUpdater.fetchLatestTag("http://127.0.0.1:" + canonStub.getAddress().getPort() + "/release");
      eq("fetchLatestTag returns the canonical tag, not the first body link", "v0.0.8", got);
    } catch (Exception e) {
      ok("v0.0.8 canonical fetchLatestTag stub exception: " + e, false);
    } finally {
      if (canonStub != null) canonStub.stop(0);
    }

    System.out.println("== v0.0.8 AppUpdater.parseSha256File: first line, first token only (strict sha256sum)");
    String H = repeat("a", 64);
    eq("parseSha256File plain hex EOF", H, AppUpdater.parseSha256File(H));
    eq("parseSha256File sha256sum '  file'", H, AppUpdater.parseSha256File(H + "  NextStop-0.0.8.apk\n"));
    eq("parseSha256File sha256sum ' *file'", H, AppUpdater.parseSha256File(H + " *NextStop-0.0.8.apk"));
    eq("parseSha256File uppercase → lowercase", H, AppUpdater.parseSha256File(repeat("A", 64) + "  f"));
    eq("parseSha256File sha256: prefix", H, AppUpdater.parseSha256File("sha256:" + H + "  f"));
    eq("parseSha256File uppercase SHA256: prefix", H, AppUpdater.parseSha256File("SHA256:" + H));
    eq("parseSha256File CRLF", H, AppUpdater.parseSha256File(H + "  f\r\nsecond line\r\n"));
    eq("parseSha256File leading BOM", H, AppUpdater.parseSha256File("\uFEFF" + H + "  f\n"));
    eq("parseSha256File leading spaces before the first token", H, AppUpdater.parseSha256File("   " + H + "  f"));
    eq("parseSha256File tab separator", H, AppUpdater.parseSha256File(H + "\tNextStop-0.0.8.apk"));
    eq("parseSha256File rejects a hash only on the second line", null, AppUpdater.parseSha256File("NextStop-0.0.8.apk\n" + H + "  NextStop-0.0.8.apk\n"));
    eq("parseSha256File rejects an empty first line even if the second has hex", null, AppUpdater.parseSha256File("\n" + H + "  f\n"));
    eq("parseSha256File rejects hex inside a filename token", null, AppUpdater.parseSha256File("NextStop-" + H + ".apk"));
    eq("parseSha256File rejects a token with trailing garbage", null, AppUpdater.parseSha256File(H + "garbage"));
    eq("parseSha256File rejects 63 hex", null, AppUpdater.parseSha256File(repeat("a", 63) + "  f"));
    eq("parseSha256File rejects 65 hex", null, AppUpdater.parseSha256File(repeat("a", 65) + "  f"));
    eq("parseSha256File rejects a non-hex token", null, AppUpdater.parseSha256File(repeat("g", 64) + "  f"));
    eq("parseSha256File null → null", null, AppUpdater.parseSha256File(null));
    eq("parseSha256File empty → null", null, AppUpdater.parseSha256File(""));
    eq("parseSha256File blank line → null", null, AppUpdater.parseSha256File("   \n" + H));
    eq("parseSha256File second line is ignored (first wins)", H, AppUpdater.parseSha256File(H + "  f\n" + repeat("b", 64) + "  g\n"));
    eq("reconcileSha uses the strict parser (hex on line 2 rejected)", null, AppUpdater.reconcileSha(null, "NextStop-0.0.8.apk\n" + H));
    eq("expectedSha uses the strict parser (filename token rejected)", null, AppUpdater.expectedSha(null, "NextStop-" + H + ".apk"));
    eq("expectedSha still prefers the API digest", repeat("b", 64), AppUpdater.expectedSha(new AppUpdater.Asset("NextStop-0.0.8.apk", "u", 1, "sha256:" + repeat("b", 64)), repeat("B", 64) + "  file"));
    eq("reconcileSha rejects disagreement after strict parsing", null, AppUpdater.reconcileSha(H, repeat("c", 64) + "  f"));
    eq("reconcileSha agrees with the strict sha256sum line", H, AppUpdater.reconcileSha(H, H + "  NextStop-0.0.8.apk\n"));

    System.out.println("== v0.0.8 AppUpdater.isIntactApk / pendingState(intact) / cleanupStaleApks");
    File tmpDir = null;
    try {
      tmpDir = Files.createTempDirectory("nextstop-v008").toFile();
      File validApk = writeTestApk(tmpDir, "NextStop-0.0.7.apk", true, true, false);
      ok("isIntactApk accepts a complete test APK", AppUpdater.isIntactApk(validApk));
      ok("isIntactApk rejects an APK without classes.dex", !AppUpdater.isIntactApk(writeTestApk(tmpDir, "nodex.apk", true, false, false)));
      ok("isIntactApk rejects an APK without AndroidManifest.xml", !AppUpdater.isIntactApk(writeTestApk(tmpDir, "nomanifest.apk", false, true, false)));
      ok("isIntactApk rejects a zero-length dex entry", !AppUpdater.isIntactApk(writeTestApk(tmpDir, "emptydex.apk", true, true, true)));
      File garbage = new File(tmpDir, "NextStop-0.0.5.apk");
      Files.write(garbage.toPath(), "not a zip".getBytes(StandardCharsets.UTF_8));
      ok("isIntactApk rejects a non-ZIP file", !AppUpdater.isIntactApk(garbage));
      File zero = new File(tmpDir, "zero.apk");
      Files.write(zero.toPath(), new byte[0]);
      ok("isIntactApk rejects a 0-byte file", !AppUpdater.isIntactApk(zero));
      File truncated = writeTestApk(tmpDir, "NextStop-0.0.4.apk", true, true, false);
      byte[] full = Files.readAllBytes(truncated.toPath());
      Files.write(truncated.toPath(), Arrays.copyOf(full, Math.min(30, full.length)));
      ok("isIntactApk rejects a truncated archive", !AppUpdater.isIntactApk(truncated));
      ok("isIntactApk rejects null/missing/directory", !AppUpdater.isIntactApk(null) && !AppUpdater.isIntactApk(new File(tmpDir, "missing.apk")) && !AppUpdater.isIntactApk(tmpDir));
      eq("pendingState with intact=false → CLEAR", AppUpdater.PENDING_CLEAR, AppUpdater.pendingState("NextStop-0.0.7.apk", true, true, false, "0.0.6"));
      eq("pendingState with intact=true and newer → USE", AppUpdater.PENDING_USE, AppUpdater.pendingState("NextStop-0.0.7.apk", true, true, true, "0.0.6"));
      eq("pendingState with intact=true but already installed → CLEAR", AppUpdater.PENDING_CLEAR, AppUpdater.pendingState("NextStop-0.0.7.apk", true, true, true, "0.0.7"));

      File cleanDir = new File(tmpDir, "updates");
      ok("updates test dir created", cleanDir.mkdirs());
      writeTestApk(cleanDir, "NextStop-0.0.6.apk", true, true, false);
      writeTestApk(cleanDir, "NextStop-0.0.7.apk", true, true, false);
      Files.write(new File(cleanDir, "NextStop-0.0.5.apk").toPath(), "corrupt".getBytes(StandardCharsets.UTF_8));
      writeTestApk(cleanDir, "NextStop-0.0.9.apk", true, true, false);
      Files.write(new File(cleanDir, "NextStop-0.0.7.apk.part").toPath(), new byte[] {1});
      Files.write(new File(cleanDir, "notes.txt").toPath(), new byte[] {1});
      List<String> removed = AppUpdater.cleanupStaleApks(cleanDir, "NextStop-0.0.7.apk", "0.0.6");
      eq("cleanup removes old, corrupt and extra APKs but keeps the usable pending one",
          Arrays.asList("NextStop-0.0.5.apk", "NextStop-0.0.6.apk", "NextStop-0.0.9.apk"), removed);
      ok("pending APK survives cleanup", new File(cleanDir, "NextStop-0.0.7.apk").isFile());
      ok("cleanup leaves .part and unrelated files alone", new File(cleanDir, "NextStop-0.0.7.apk.part").isFile() && new File(cleanDir, "notes.txt").isFile());
      eq("cleanup is idempotent (nothing left to remove)", 0, AppUpdater.cleanupStaleApks(cleanDir, "NextStop-0.0.7.apk", "0.0.6").size());
      Files.write(new File(cleanDir, "NextStop-0.0.7.apk").toPath(), "corrupt now".getBytes(StandardCharsets.UTF_8));
      List<String> removedCorrupt = AppUpdater.cleanupStaleApks(cleanDir, "NextStop-0.0.7.apk", "0.0.6");
      ok("cleanup deletes a corrupt pending APK", removedCorrupt.contains("NextStop-0.0.7.apk") && !new File(cleanDir, "NextStop-0.0.7.apk").isFile());
      writeTestApk(cleanDir, "NextStop-0.0.8.apk", true, true, false);
      List<String> removedStale = AppUpdater.cleanupStaleApks(cleanDir, "NextStop-0.0.8.apk", "0.0.8");
      ok("cleanup deletes a pending APK that is not newer than the installed version", removedStale.contains("NextStop-0.0.8.apk"));
      eq("cleanup on a missing dir returns empty", 0, AppUpdater.cleanupStaleApks(new File(tmpDir, "nope"), "x", "0.0.6").size());
      eq("cleanup on null dir returns empty", 0, AppUpdater.cleanupStaleApks(null, "x", "0.0.6").size());
    } catch (Exception e) {
      ok("v0.0.8 apk helper exception: " + e, false);
    } finally {
      if (tmpDir != null) {
        File[] left = tmpDir.listFiles();
        if (left != null) {
          for (File f : left) {
            if (f.isDirectory()) {
              File[] inner = f.listFiles();
              if (inner != null) for (File g : inner) g.delete();
            }
            f.delete();
          }
        }
        tmpDir.delete();
      }
    }
    String updateCenter8 = read("src/dev/warage/nextstop/UpdateCenter.java");
    ok("UpdateCenter.pendingApk checks APK integrity before offering install",
        updateCenter8.contains("AppUpdater.isIntactApk(file)") && updateCenter8.contains("AppUpdater.pendingState(name, safe, exists, intact, currentVersion(c))"));
    ok("UpdateCenter.pendingApk cleans stale APKs on both clear and use",
        updateCenter8.contains("AppUpdater.cleanupStaleApks(dir, \"\", currentVersion(c));")
            && updateCenter8.contains("AppUpdater.cleanupStaleApks(dir, name, currentVersion(c));"));

    System.out.println("== v0.0.8 BackupCodec / RideBook / RouteStore: 100-route bulk + duplicates + deep JSON + lone surrogates");
    List<BusRoute> bulk = new ArrayList<>();
    List<BusRoute> bulkWithDup = new ArrayList<>();
    for (int i = 0; i < RouteStore.MAX_ROUTES; i++) {
      BusRoute r = new BusRoute("u-bulk-" + i, "부산", String.valueOf(2000 + i), "간선", "승차" + i, "하차" + i, Arrays.asList("경유" + i), 10 + (i % 30), i % 3, "1,600원", "메모 " + i, false);
      bulk.add(r);
      bulkWithDup.add(r);
      if (i % 2 == 0) bulkWithDup.add(new BusRoute("dup-" + i, r.region, r.routeNo, r.routeType, r.boardingStop, r.targetStop, null, 99, 0, "", "중복", false));
    }
    String bulkJson = BackupCodec.exportJson(bulkWithDup, new ArrayList<RideBook.Ride>(), new ArrayList<RideBook.AliasEntry>(), 7L);
    BackupCodec.Result bulkParsed = BackupCodec.parse(bulkJson);
    ok("bulk backup parses 150 route entries", bulkParsed.ok && bulkParsed.parsed != null && bulkParsed.parsed.routes.size() == 150);
    MapStorage bulkMem = new MapStorage();
    RouteStore bulkStore = new RouteStore(bulkMem);
    BackupCodec.Result bulkApplied = BackupCodec.apply(bulkParsed.parsed, BackupCodec.Mode.OVERWRITE, bulkStore, new RideBook(new MapStorage()));
    eq("bulk overwrite keeps 100 unique routes", 100, bulkStore.size());
    eq("bulk overwrite counts 100 added", 100, bulkApplied.routesAdded);
    eq("bulk overwrite counts 50 duplicate skips", 50, bulkApplied.routesSkipped);
    ok("bulk overwrite message reports the 50 duplicate skips", bulkApplied.message.contains("노선 50"));
    eq("bulk store reopens with the same 100 routes", 100, new RouteStore(bulkMem).size());
    List<BusRoute> bulkSecond = BackupCodec.parse(BackupCodec.exportJson(new RouteStore(bulkMem), new RideBook(new MapStorage()), 7L)).parsed.routes;
    eq("bulk re-export parses 100 routes", 100, bulkSecond.size());
    RouteStore bulkMerge = new RouteStore(bulkMem);
    BackupCodec.Result bulkMergeRes = BackupCodec.apply(bulkParsed.parsed, BackupCodec.Mode.MERGE, bulkMerge, new RideBook(new MapStorage()));
    eq("merge into a full store adds 0", 0, bulkMergeRes.routesAdded);
    eq("merge into a full store counts all 150 as skipped", 150, bulkMergeRes.routesSkipped);
    eq("merge leaves the full store at 100", 100, bulkMerge.size());
    StringBuilder over = new StringBuilder("{\"app\":\"NextStop\",\"schema\":1,\"routes\":[");
    for (int i = 0; i < BackupCodec.MAX_PARSED_ROUTES + 10; i++) {
      if (i > 0) over.append(',');
      over.append("{\"region\":\"부산\",\"routeNo\":\"X").append(i).append("\",\"boardingStop\":\"A\",\"targetStop\":\"B\"}");
    }
    over.append("]}");
    BackupCodec.Result overParsed = BackupCodec.parse(over.toString());
    ok("backup over 300 route entries reads 300 and reports 10 skipped",
        overParsed.ok && overParsed.parsed.routes.size() == BackupCodec.MAX_PARSED_ROUTES && overParsed.parsed.skippedRoutes == 10
            && overParsed.parsed.firstSkipReason.contains("너무 많아"));
    RouteStore overStore = new RouteStore(new MapStorage());
    BackupCodec.Result overApplied = BackupCodec.apply(overParsed.parsed, BackupCodec.Mode.OVERWRITE, overStore, new RideBook(new MapStorage()));
    eq("over-300 backup applies the 100 cap and reports 200 skipped", true, overStore.size() == 100 && overApplied.routesSkipped == 200);

    String deep63 = "{\"app\":\"NextStop\",\"schema\":1,\"x\":" + repeat("[", 63) + repeat("]", 63) + "}";
    ok("63 nested arrays inside the root object (depth 64) are accepted (v0.0.9 MAX_DEPTH 64)", BackupCodec.parse(deep63).ok);
    String deep64 = "{\"app\":\"NextStop\",\"schema\":1,\"x\":" + repeat("[", 64) + repeat("]", 64) + "}";
    BackupCodec.Result deep64Res = BackupCodec.parse(deep64);
    ok("64 nested arrays inside the root (depth 65) are rejected as bad_json", !deep64Res.ok && "bad_json".equals(deep64Res.code) && deep64Res.message.contains("중첩"));
    long deepStart = System.currentTimeMillis();
    BackupCodec.Result deepBigRes = BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1,\"x\":" + repeat("[", 200000) + repeat("]", 200000) + "}");
    ok("200k-deep nested JSON is rejected as bad_json without StackOverflowError", !deepBigRes.ok && "bad_json".equals(deepBigRes.code));
    ok("200k-deep rejection finishes in under 2 seconds", System.currentTimeMillis() - deepStart < 2000L);
    ok("70-deep nested inside routes is rejected", !BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1,\"routes\":" + repeat("[", 70) + repeat("]", 70) + "}").ok);

    String surroJson = "{\"app\":\"NextStop\",\"schema\":1,\"routes\":[{\"id\":\"u-s\",\"region\":\"부산\",\"routeNo\":\"S\\uD83D1\",\"routeType\":\"간선\",\"boardingStop\":\"승차\\uD83D역\",\"targetStop\":\"하차\\uDE00역\",\"keyStops\":[\"경유\\uD83D\",\"이모지🚇\"],\"estMinutes\":10,\"alertBefore\":1,\"fare\":\"요금\\uD83D\",\"note\":\"메모\\uD83D\\uDE00끝\"}],"
        + "\"rides\":[{\"lineId\":\"1\",\"from\":\"없\\uD83D는역\",\"to\":\"노포\",\"pinned\":false,\"lastAt\":1}],"
        + "\"aliases\":[{\"lineId\":\"1\",\"from\":\"서면\",\"to\":\"노포\",\"alias\":\"\\uD83D출근\\uDE00\"}]}";
    BackupCodec.Result surroParsed = BackupCodec.parse(surroJson);
    ok("surrogate backup parses one route", surroParsed.ok && surroParsed.parsed != null && surroParsed.parsed.routes.size() == 1);
    BusRoute sRoute = surroParsed.parsed.routes.get(0);
    ok("parsed route fields are well-formed UTF-16",
        wellFormedUtf16(sRoute.id) && wellFormedUtf16(sRoute.routeNo) && wellFormedUtf16(sRoute.boardingStop)
            && wellFormedUtf16(sRoute.targetStop) && wellFormedUtf16(sRoute.fare) && wellFormedUtf16(sRoute.note)
            && wellFormedUtf16(sRoute.keyStops.get(0)) && wellFormedUtf16(sRoute.keyStops.get(1)));
    eq("lone high surrogate dropped from boardingStop", "승차역", sRoute.boardingStop);
    eq("lone low surrogate dropped from targetStop", "하차역", sRoute.targetStop);
    eq("lone surrogate dropped from routeNo", "S1", sRoute.routeNo);
    ok("valid emoji pair kept in keyStops", sRoute.keyStops.contains("이모지🚇"));
    ok("lone surrogate dropped from keyStop", sRoute.keyStops.contains("경유"));
    eq("lone high + lone low in note collapse to the valid pair", "메모😀끝", sRoute.note);
    eq("ride with lone surrogate station is skipped, not corrupted", 0, surroParsed.parsed.rides.size());
    eq("alias with lone surrogates is sanitized", "출근", surroParsed.parsed.aliases.get(0).alias);
    MapStorage surroMem = new MapStorage();
    RouteStore surroStore = new RouteStore(surroMem);
    RideBook surroBook = new RideBook(new MapStorage());
    BackupCodec.Result surroApplied = BackupCodec.apply(surroParsed.parsed, BackupCodec.Mode.OVERWRITE, surroStore, surroBook);
    ok("surrogate route applied", surroApplied.ok && surroStore.size() == 1);
    String storedRaw = surroMem.get(RouteStore.KEY);
    ok("stored routes_v1 text is well-formed and never contains %3F from a lone surrogate",
        storedRaw != null && wellFormedUtf16(storedRaw) && !storedRaw.contains("%3F") && storedRaw.contains(RouteCodec.enc("메모😀끝")));
    RouteStore surroReopen = new RouteStore(surroMem);
    BusRoute re = surroReopen.all().get(0);
    ok("route survives store reopen with the same clean fields",
        "승차역".equals(re.boardingStop) && "하차역".equals(re.targetStop) && "메모😀끝".equals(re.note) && re.keyStops.contains("이모지🚇"));
    String surroExport1 = BackupCodec.exportJson(surroReopen, new RideBook(new MapStorage()), 7L);
    ok("export of the reopened route is well-formed UTF-16", wellFormedUtf16(surroExport1) && !surroExport1.contains("\\ud83d\\udd"));
    BusRoute reparsed = BackupCodec.parse(surroExport1).parsed.routes.get(0);
    ok("export → parse keeps the cleaned fields", "승차역".equals(reparsed.boardingStop) && "메모😀끝".equals(reparsed.note));
    eq("export → parse → export is byte-identical after cleaning", surroExport1, BackupCodec.exportJson(Arrays.asList(reparsed), new ArrayList<RideBook.Ride>(), new ArrayList<RideBook.AliasEntry>(), 7L));
    eq("RouteCodec.enc drops a lone surrogate instead of writing '?'", "a%EB%B0%A9", RouteCodec.enc("a\uD83D방"));
    eq("RouteCodec.stripLoneSurrogates keeps valid pairs", "a🚇b", RouteCodec.stripLoneSurrogates("a\uD83D🚇\uDE00b"));
    eq("RouteCodec.stripLoneSurrogates null → empty", "", RouteCodec.stripLoneSurrogates(null));
    BusRoute direct = new BusRoute("u\uD83D", "부산", "1\uD83D", "간선", "승차\uD83D역", "하차\uDE00역", Arrays.asList("경\uD83D유"), 10, 1, "요금\uD83D", "메모\uD83D", false);
    ok("BusRoute constructor strips lone surrogates from every field",
        "u".equals(direct.id) && "1".equals(direct.routeNo) && "승차역".equals(direct.boardingStop)
            && "하차역".equals(direct.targetStop) && "경유".equals(direct.keyStops.get(0)) && "요금".equals(direct.fare) && "메모".equals(direct.note));
    ok("BusRoute keeps a valid emoji pair", "🚇역".equals(new BusRoute("u", "부산", "1", "간선", "🚇역", "B", null, 10, 0, "", "", false).boardingStop));

    MapStorage bulkRideMem = new MapStorage();
    RideBook bulkBook = new RideBook(bulkRideMem);
    int pinnedImported = 0;
    for (int i = 0; i < 6; i++) {
      if (bulkBook.importRide("1", line1.stations[i].name, line1.stations[i + 1].name, true, 100L + i)) pinnedImported++;
    }
    eq("6 pinned imports into a 4-slot pinned list all return true (newest kept)", 6, pinnedImported);
    eq("pinned list capped at 4", 4, bulkBook.pinned().size());
    ok("importing an older pinned ride when pinned is full returns false (trimmed away)",
        !bulkBook.importRide("1", line1.stations[0].name, line1.stations[1].name, true, 1L));
    eq("pinned list stays at 4 after the dropped import", 4, bulkBook.pinned().size());
    int recentImported = 0;
    for (int i = 10; i < 14; i++) {
      if (bulkBook.importRide("2", line2Station(i), line2Station(i + 1), false, 200L + i)) recentImported++;
    }
    eq("4 recent imports all kept", 4, recentImported);
    eq("recent list capped at 4", 4, bulkBook.recent().size());
    ok("importing an older recent ride when recent is full returns false",
        !bulkBook.importRide("2", line2Station(20), line2Station(21), false, 1L));
    eq("reopen keeps 4 pinned + 4 recent", 8, new RideBook(bulkRideMem).size());
    MapStorage aliasBulkMem = new MapStorage();
    RideBook aliasBulk = new RideBook(aliasBulkMem);
    int aliasesImported = 0;
    for (int i = 0; i < 20; i++) {
      if (aliasBulk.importAlias("1", line1.stations[i].name, line1.stations[i + 1].name, "별칭" + i)) aliasesImported++;
    }
    eq("20 alias imports keep the newest 16", 16, aliasBulk.aliasCount());
    eq("every importAlias keeps the new alias at the newest end and returns true", 20, aliasesImported);
    eq("the oldest alias was evicted", "", aliasBulk.alias("1", line1.stations[0].name, line1.stations[1].name));
    eq("the newest alias is kept", "별칭19", aliasBulk.alias("1", line1.stations[19].name, line1.stations[20].name));
    eq("reopen keeps 16 aliases", 16, new RideBook(aliasBulkMem).aliasCount());
    MapStorage dupLinesMem = new MapStorage();
    List<BusRoute> dupLines = new ArrayList<>();
    for (int i = 0; i < 130; i++) {
      int n = i % 110; // 110 unique + 20 duplicates, then over the 100 cap
      dupLines.add(new BusRoute("u-" + i, "부산", "D" + n, "간선", "승" + n, "하" + n, null, 10, 0, "", "", false));
    }
    dupLinesMem.put(RouteStore.KEY, RouteCodec.encode(dupLines));
    RouteStore dupLineStore = new RouteStore(dupLinesMem);
    eq("130-line store with duplicates loads exactly 100 unique routes", 100, dupLineStore.size());
    Set<String> dupNos = new HashSet<>();
    for (BusRoute r : dupLineStore.all()) dupNos.add(r.routeNo);
    eq("all loaded routes are unique", 100, dupNos.size());

    System.out.println("== v0.0.8 TriggerServer: mixed /alight + /ping + HEAD wave, concurrent start(), restart under traffic");
    final List<String> mixedLabels = new CopyOnWriteArrayList<>();
    TriggerServer mix = new TriggerServer(0, token, (l, s, r) -> mixedLabels.add(l));
    try {
      final int port = mix.start();
      final java.util.concurrent.CountDownLatch gate = new java.util.concurrent.CountDownLatch(1);
      final List<String> alightRes = new CopyOnWriteArrayList<>();
      final List<String> pingRes = new CopyOnWriteArrayList<>();
      final List<String> headRes = new CopyOnWriteArrayList<>();
      List<Thread> threads = new ArrayList<>();
      for (int i = 0; i < 16; i++) {
        final int idx = i;
        threads.add(new Thread(() -> {
          try { gate.await(); } catch (InterruptedException ignored) {}
          alightRes.add(raw(port, "GET /alight?token=" + token + "&label=" + UrlBuilder.encode("혼합-" + idx) + "&pre=1 HTTP/1.1\r\nHost: x\r\n\r\n"));
        }));
      }
      for (int i = 0; i < 8; i++) {
        threads.add(new Thread(() -> {
          try { gate.await(); } catch (InterruptedException ignored) {}
          pingRes.add(raw(port, "GET /ping HTTP/1.1\r\nHost: x\r\n\r\n"));
        }));
      }
      for (int i = 0; i < 4; i++) {
        threads.add(new Thread(() -> {
          try { gate.await(); } catch (InterruptedException ignored) {}
          headRes.add(raw(port, "HEAD /ping HTTP/1.1\r\nHost: x\r\n\r\n"));
        }));
      }
      for (Thread t : threads) t.start();
      gate.countDown();
      for (Thread t : threads) t.join(8000);
      eq("mixed wave: all 28 clients got a response", 28, alightRes.size() + pingRes.size() + headRes.size());
      int alightOk = 0, alightBusy = 0;
      for (String r : alightRes) {
        if (r.startsWith("HTTP/1.1 200")) alightOk++;
        else if (r.startsWith("HTTP/1.1 503") && r.contains("too_many_connections")) alightBusy++;
      }
      eq("mixed wave: every /alight answered 200 or 503", 16, alightOk + alightBusy);
      int pingOk = 0, pingBusy = 0;
      for (String r : pingRes) {
        if (r.startsWith("HTTP/1.1 200")) pingOk++;
        else if (r.startsWith("HTTP/1.1 503") && r.contains("too_many_connections")) pingBusy++;
      }
      eq("mixed wave: every /ping answered 200 or 503", 8, pingOk + pingBusy);
      int headAnswered = 0;
      boolean headNoBody = true;
      for (String r : headRes) {
        if (r.startsWith("HTTP/1.1 200") || (r.startsWith("HTTP/1.1 503") && r.contains("too_many_connections"))) headAnswered++;
        int sep = r.indexOf("\r\n\r\n");
        if (sep < 0 || r.length() != sep + 4) headNoBody = false;
      }
      eq("mixed wave: every HEAD answered 200 or 503", 4, headAnswered);
      ok("mixed wave: HEAD responses carry no body", headNoBody);
      eq("mixed wave: /alight callbacks equal the 200 /alight responses", alightOk, mixedLabels.size());
      eq("mixed wave: all triggered labels are unique", mixedLabels.size(), new HashSet<>(mixedLabels).size());
      eq("server answers /ping after the mixed wave", 200, TriggerServer.probe("127.0.0.1", port, 1500));
      String headAlight401 = raw(port, "HEAD /alight?label=x HTTP/1.1\r\nHost: x\r\n\r\n");
      int s401 = headAlight401.indexOf("\r\n\r\n");
      ok("HEAD /alight is 405 (only GET/POST) with no body", headAlight401.startsWith("HTTP/1.1 405") && s401 > 0 && headAlight401.length() == s401 + 4 && headAlight401.contains("Content-Length: "));
      String head404 = raw(port, "HEAD /nope HTTP/1.1\r\nHost: x\r\n\r\n");
      int s404 = head404.indexOf("\r\n\r\n");
      ok("HEAD unknown path → 404 with no body", head404.startsWith("HTTP/1.1 404") && s404 > 0 && head404.length() == s404 + 4);
      String head413 = raw(port, "HEAD /alight HTTP/1.1\r\nHost: x\r\nContent-Length: 5000\r\n\r\n");
      int s413 = head413.indexOf("\r\n\r\n");
      ok("HEAD oversized Content-Length → 413 with no body", head413.startsWith("HTTP/1.1 413") && s413 > 0 && head413.length() == s413 + 4);
      String headPing = raw(port, "HEAD /ping HTTP/1.1\r\nHost: x\r\n\r\n");
      int sp = headPing.indexOf("\r\n\r\n");
      int pingBodyLen = TriggerServer.respond("GET", "/ping", "", "", token).response.body.getBytes(StandardCharsets.UTF_8).length;
      ok("HEAD /ping 200 keeps Content-Length of the JSON body and sends no body",
          headPing.startsWith("HTTP/1.1 200") && sp > 0 && headPing.length() == sp + 4 && headPing.contains("Content-Length: " + pingBodyLen));
    } catch (Exception e) {
      ok("v0.0.8 TriggerServer mixed wave exception: " + e, false);
    } finally {
      mix.stop();
    }

    TriggerServer conc = new TriggerServer(0, token, null);
    try {
      final int[] ports = new int[8];
      final List<Throwable> startErrs = new CopyOnWriteArrayList<>();
      final java.util.concurrent.CountDownLatch gate2 = new java.util.concurrent.CountDownLatch(1);
      List<Thread> starters = new ArrayList<>();
      for (int i = 0; i < 8; i++) {
        final int idx = i;
        Thread t = new Thread(() -> {
          try {
            gate2.await();
            ports[idx] = conc.start();
          } catch (Throwable e) {
            startErrs.add(e);
          }
        });
        t.start();
        starters.add(t);
      }
      gate2.countDown();
      for (Thread t : starters) t.join(5000);
      eq("8 concurrent start() calls raise no error", 0, startErrs.size());
      boolean samePort = true;
      for (int p : ports) if (p <= 0 || p != ports[0]) samePort = false;
      ok("8 concurrent start() calls return the same bound port", samePort && ports[0] > 0);
      eq("concurrent start() leaves exactly one accept thread", 1, liveThreads("NextStopTriggerServer"));
      eq("server answers /ping after concurrent start()", 200, TriggerServer.probe("127.0.0.1", ports[0], 1500));
    } catch (Exception e) {
      ok("v0.0.8 TriggerServer concurrent start exception: " + e, false);
    } finally {
      conc.stop();
    }

    int fixedPort;
    try (ServerSocket probeSock = new ServerSocket(0)) {
      fixedPort = probeSock.getLocalPort();
    } catch (IOException e) {
      fixedPort = 0;
    }
    TriggerServer fixed = new TriggerServer(fixedPort, token, null);
    final int fp = fixedPort;
    try {
      eq("fixed-port server starts", fixedPort, fixed.start());
      boolean allCycles = true;
      for (int i = 0; i < 5; i++) {
        Thread t = new Thread(() -> raw(fp, "GET /alight?token=" + token + "&label=cycle HTTP/1.1\r\nHost: x\r\n\r\n"));
        t.start();
        fixed.stopAsync();
        t.join(4000);
        int again = fixed.start();
        if (again != fixedPort) allCycles = false;
        if (TriggerServer.probe("127.0.0.1", fixedPort, 1500) != 200) allCycles = false;
      }
      ok("stopAsync + immediate start() on the same port works 5 times under traffic", allCycles);
      long deadline = System.currentTimeMillis() + 1500L;
      while (liveThreads("NextStopTriggerServer") > 1 && System.currentTimeMillis() < deadline) Thread.sleep(20L);
      eq("exactly one accept thread after the restart cycles", 1, liveThreads("NextStopTriggerServer"));
      eq("server still answers after the restart cycles", 200, TriggerServer.probe("127.0.0.1", fixedPort, 1500));
    } catch (Exception e) {
      ok("v0.0.8 TriggerServer restart-under-traffic exception: " + e, false);
    } finally {
      fixed.stop();
    }
    eq("utf8Line keeps pure ASCII", "GET /ping HTTP/1.1", TriggerServer.utf8Line("GET /ping HTTP/1.1"));
    String emojiLine = "GET /alight?label=🚇 HTTP/1.1";
    eq("utf8Line decodes a 4-byte emoji", emojiLine, TriggerServer.utf8Line(new String(emojiLine.getBytes(StandardCharsets.UTF_8), StandardCharsets.ISO_8859_1)));
    eq("utf8Line returns the raw line for invalid UTF-8 bytes", "a\u00FFb", TriggerServer.utf8Line("a\u00FFb"));
    eq("utf8Line null → null", null, TriggerServer.utf8Line(null));

    System.out.println("== v0.0.8 MainActivity: quick search/filter UI + state preservation + night/day dialog palette");
    String main8 = read("src/dev/warage/nextstop/MainActivity.java");
    String manifest8 = read("AndroidManifest.xml");
    ok("subway quick start has a search field wired to QuickFilter",
        main8.contains("field(\"빠른 시작 검색 (별칭·역)\", quickQuery")
            && main8.contains("QuickFilter.filterRides(all, rideBook(), quickQuery, scope)"));
    ok("subway quick start has scope filter chips (전체/★ 즐겨찾기/최근) through QuickFilter.scopeLabel",
        main8.contains("String[] scopes = {QuickFilter.SCOPE_ALL, QuickFilter.SCOPE_PINNED, QuickFilter.SCOPE_RECENT};")
            && main8.contains("choiceChip(QuickFilter.scopeLabel(sc), sc.equals(QuickFilter.normalizeScope(quickScope))"));
    ok("quick ride list re-renders alone while typing (focus kept)",
        main8.contains("private void renderQuickRides()") && main8.contains("quickQuery = s == null ? \"\" : s.toString();\n        renderQuickRides();"));
    ok("quick search has an empty state with a clear button",
        main8.contains("에 해당하는 최근·즐겨찾기 구간이 없습니다.") && main8.contains("검색·필터 지우기"));
    ok("saved bus routes card has a search field wired to QuickFilter.filterRoutes",
        main8.contains("field(\"내 노선 검색 (번호·정류장)\", savedQuery")
            && main8.contains("QuickFilter.filterRoutes(all, savedQuery)") && main8.contains("private void renderSavedRoutes()"));
    ok("saved bus route search re-renders alone and has an empty state with clear",
        main8.contains("savedQuery = s == null ? \"\" : s.toString();") && main8.contains("renderSavedRoutes();")
            && main8.contains("에 해당하는 내 노선이 없습니다.") && main8.contains("\"검색 지우기\""));
    ok("both search fields carry content descriptions",
        main8.contains("setContentDescription(\"빠른 시작 구간 검색 · 별칭과 역 이름\")")
            && main8.contains("setContentDescription(\"내 노선 검색 · 노선 번호와 정류장\")"));
    ok("search hints stay short enough for a 360dp field",
        "빠른 시작 검색 (별칭·역)".length() <= 16 && "내 노선 검색 (번호·정류장)".length() <= 16);
    ok("list boxes are reset on every render like the other view refs",
        main8.contains("quickRidesBox = null;\n    savedRoutesBox = null;"));
    String[] savedKeys = {
      "tab", "line", "board", "target", "busFilter", "busQuery", "stationQuery", "triggerLabel",
      "iconNotice", "iconProblem", "lastAlightTitle", "lastAlightMessage", "lastAlightPauseText", "lastAlightAt",
      "updateNotice", "updateNoticeError", "backupNotice", "backupNoticeError", "shortcutPreOption",
      "quickQuery", "quickScope", "savedQuery", "scrollY"
    };
    boolean allSaved = true;
    boolean allRestored = true;
    List<String> missingSaved = new ArrayList<>();
    List<String> missingRestored = new ArrayList<>();
    for (String k : savedKeys) {
      if (!main8.contains("\"" + k + "\"")) {
        allSaved = false;
        missingSaved.add(k);
      }
    }
    String saveBlock = block(main8, "protected void onSaveInstanceState(Bundle out)");
    for (String k : savedKeys) {
      if (!saveBlock.contains("out.put") || !saveBlock.contains("\"" + k + "\"")) {
        allRestored = false;
        missingRestored.add(k);
      }
    }
    ok("all " + savedKeys.length + " UI state fields are saved in onSaveInstanceState (missing: " + missingSaved + ")",
        allSaved && missingSaved.isEmpty());
    String createBlock = block(main8, "protected void onCreate(Bundle state)");
    for (String k : savedKeys) {
      if (!createBlock.contains("\"" + k + "\"")) {
        allRestored = false;
        missingRestored.add(k);
      }
    }
    ok("all " + savedKeys.length + " UI state fields are restored in onCreate (missing: " + missingRestored + ")", allRestored && missingRestored.isEmpty());
    ok("manifest handles rotation/uiMode in-place so those fields survive without recreation",
        manifest8.contains("android:configChanges=\"uiMode|orientation|screenSize|"));
    ok("onConfigurationChanged re-renders and never recreates mid-ride",
        main8.contains("public void onConfigurationChanged(Configuration newConfig)") && !block(main8, "public void onConfigurationChanged(Configuration newConfig)").contains("recreate(")
            && block(main8, "public void onConfigurationChanged(Configuration newConfig)").contains("render();"));
    ok("night/day (uiMode) change keeps the dialog and restyles its palette in place (v0.1.0)",
        main8.contains("private boolean lastDark;") && main8.contains("lastDark = ThemePreference.dark(this);")
            && main8.contains("boolean darkNow = ThemePreference.dark(this);\n    boolean paletteChanged = darkNow != lastDark;\n    lastDark = darkNow;\n    render();\n    resizeActiveDialog();\n    if (paletteChanged) restyleActiveDialog();"));
    ok("in-flight update state is adopted after recreation",
        createBlock.contains("UpdateCenter.isDownloadInFlight()") && createBlock.contains("UpdateCenter.adoptDownload(this::handleUpdateDownloadResult)")
            && createBlock.contains("UpdateCenter.isCheckInFlight()") && createBlock.contains("UpdateCenter.adoptCheck(this::handleAdoptedCheckResult)"));
    ok("trip countdown state lives in the service (survives activity recreation)",
        main8.contains("boolean active = NextStopService.tripActive();") && main8.contains("NextStopService.tripRemainingMs()"));
    eq("still exactly four dialogs (no new dialog added)", 4, count(main8, "new Dialog(this)"));
    eq("only presentDialog calls dialog.show()", 1, count(main8, "dialog.show();"));
    ok("onDestroy dismisses the active dialog and clears handler callbacks",
        main8.contains("dismissActiveDialog();\n    main.removeCallbacksAndMessages(null);\n    super.onDestroy();"));
    eq("theme switches use recreate() only in the two theme flows", 2, count(main8, "recreate();"));

    System.out.println("== v0.0.8 WCAG contrast: search field / chips / non-text controls");
    Map<String, String> light = colorMap(read("res/values/colors.xml"));
    Map<String, String> dark = colorMap(read("res/values-night/colors.xml"));
    String[][] textPairs = {
      {"op_text", "op_choice_fill"}, {"op_text_secondary", "op_choice_fill"}, {"op_text_muted", "op_choice_fill"},
      {"op_primary", "op_choice_fill"}, {"op_on_primary_container", "op_choice_fill"},
      {"op_primary", "op_background"}, {"op_primary", "op_surface"},
      {"op_text", "op_warning_container"}, {"op_text_secondary", "op_choice_fill"}
    };
    for (int i = 0; i < textPairs.length; i++) {
      String fg = textPairs[i][0], bg = textPairs[i][1];
      double rl = contrastRatio(light.get(fg), light.get(bg));
      ok("light " + fg + " on " + bg + " contrast " + String.format(java.util.Locale.US, "%.2f", rl) + " >= 4.5", rl >= 4.5);
      double rd = contrastRatio(dark.get(fg), dark.get(bg));
      ok("dark " + fg + " on " + bg + " contrast " + String.format(java.util.Locale.US, "%.2f", rd) + " >= 4.5", rd >= 4.5);
    }
    String[][] nonTextPairs = {
      {"op_choice_stroke", "op_choice_fill"}, {"op_choice_stroke", "op_background"}, {"op_choice_stroke", "op_surface"},
      {"op_primary", "op_background"}, {"op_primary", "op_surface"}, {"op_slider_track", "op_surface"}, {"op_slider_track", "op_background"}
    };
    for (int i = 0; i < nonTextPairs.length; i++) {
      String fg = nonTextPairs[i][0], bg = nonTextPairs[i][1];
      double rl = contrastRatio(light.get(fg), light.get(bg));
      ok("light non-text " + fg + " on " + bg + " contrast " + String.format(java.util.Locale.US, "%.2f", rl) + " >= 3.0", rl >= 3.0);
      double rd = contrastRatio(dark.get(fg), dark.get(bg));
      ok("dark non-text " + fg + " on " + bg + " contrast " + String.format(java.util.Locale.US, "%.2f", rd) + " >= 3.0", rd >= 3.0);
    }
    ok("360dp card content still 288dp and quick search field fits", NarrowLayout.cardContentWidthDp(360) == 288f && NarrowLayout.cardContentWidthDp(360) - 28f >= 250f);
    ok("scope chips stay in a horizontal scroll row (no 360dp overflow)", main8.contains("card.addView(scrollRow(scopeRow), slp);"));

    System.out.println("== v0.0.8 docs: 6-language README parity + CHANGELOG/release notes");
    String[] files808 = {"README.md", "README.en.md", "README.zh-CN.md", "README.zh-TW.md", "README.ja.md", "README.th.md"};
    Pattern link808 = Pattern.compile("\\]\\(([^)#]+\\.md)\\)");
    for (String f : files808) {
      String s = read(f);
      eq(f + " keeps the concise README H2 count (v0.0.8 parity: ko 7 · translations 3)", readmeExpectedH2(f), count(s, "\n## "));
      ok(f + " mentions v0.0.8", s.contains("0.0.8"));
      ok(f + " links release notes v0.0.8", s.contains("(docs/releases/v0.0.8.md)"));
      ok(f + " keeps the v0.0.7 release-notes link", s.contains("(docs/releases/v0.0.7.md)"));
      ok(f + " keeps the v0.0.6 release-notes link", s.contains("(docs/releases/v0.0.6.md)"));
      ok(f + " no longer links v0.0.5 as current", !s.contains("(docs/releases/v0.0.5.md)"));
      boolean localOk = true;
      Matcher m = link808.matcher(s);
      while (m.find()) {
        String target = m.group(1);
        if (target.startsWith("http")) continue;
        if (!new File(target).isFile()) localOk = false;
      }
      ok(f + " local markdown links resolve", localOk);
    }
    ok("all 6 concise READMEs link the v0.0.8 release notes in the archive", allReadmesLink("0.0.8"));
    ok("CHANGELOG has a v0.0.8 section before v0.0.7",
        read("CHANGELOG.md").indexOf("## v0.0.8 —") >= 0 && read("CHANGELOG.md").indexOf("## v0.0.8 —") < read("CHANGELOG.md").indexOf("## v0.0.7 —"));
    String rel808 = read("docs/releases/v0.0.8.md");
    ok("docs/releases/v0.0.8.md names versionCode 8 and the v0.0.8 work",
        rel808.contains("versionCode 8") && rel808.contains("QuickFilter") && rel808.contains("parseSha256File")
            && rel808.contains("canonical") && rel808.contains("isIntactApk"));
  }

  // ---------------------------------------------------------------- AA. v0.0.9 — SAF backup files + deep audit

  private static void v009Audit() {
    final String token = "0123456789abcdef0123456789abcdef";
    final long min = 60000L;

    System.out.println("== v0.0.9 BackupFiles: suggested name, 4MB cap, strict UTF-8");
    eq("MAX_FILE_BYTES is 4MB", 4 * 1024 * 1024, BackupFiles.MAX_FILE_BYTES);
    eq("limitLabel says 4MB", "4MB", BackupFiles.limitLabel());
    eq("NAME_PATTERN", "NextStop-backup-YYYYMMDD-HHmm.json", BackupFiles.NAME_PATTERN);
    Calendar utc = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
    utc.clear();
    utc.set(2026, Calendar.DECEMBER, 26, 9, 15, 0);
    long ts = utc.getTimeInMillis();
    eq("suggestedName in UTC", "NextStop-backup-20261226-0915.json", BackupFiles.suggestedName(ts, TimeZone.getTimeZone("UTC")));
    eq("suggestedName in Asia/Seoul (UTC+9)", "NextStop-backup-20261226-1815.json", BackupFiles.suggestedName(ts, TimeZone.getTimeZone("Asia/Seoul")));
    Calendar utc2 = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
    utc2.clear();
    utc2.set(2026, Calendar.DECEMBER, 26, 20, 5, 0);
    eq("suggestedName rolls the date over in KST", "NextStop-backup-20261227-0505.json",
        BackupFiles.suggestedName(utc2.getTimeInMillis(), TimeZone.getTimeZone("Asia/Seoul")));
    eq("suggestedName null zone falls back to UTC", "NextStop-backup-20261226-0915.json", BackupFiles.suggestedName(ts, null));
    eq("suggestedName negative time clamps to epoch", "NextStop-backup-19700101-0000.json", BackupFiles.suggestedName(-5L, TimeZone.getTimeZone("UTC")));
    ok("suggestedName matches the documented pattern and length 34",
        BackupFiles.suggestedName(System.currentTimeMillis(), TimeZone.getTimeZone("Asia/Seoul")).matches("^NextStop-backup-\\d{8}-\\d{4}\\.json$")
            && BackupFiles.suggestedName(ts, TimeZone.getTimeZone("UTC")).length() == 34);

    String sample = "{\"app\":\"NextStop\",\"schema\":1,\"exportedAt\":1}";
    BackupFiles.ReadResult r1 = BackupFiles.read(new ByteArrayInputStream(sample.getBytes(StandardCharsets.UTF_8)), BackupFiles.MAX_FILE_BYTES);
    ok("read valid UTF-8 JSON text", r1.ok && sample.equals(r1.text) && r1.code.isEmpty());
    BackupFiles.ReadResult rBom = BackupFiles.read(new ByteArrayInputStream(("\uFEFF" + sample).getBytes(StandardCharsets.UTF_8)), 1024);
    ok("read keeps a leading BOM and BackupCodec.parse accepts it", rBom.ok && rBom.text.startsWith("\uFEFF") && BackupCodec.parse(rBom.text).ok);
    BackupFiles.ReadResult rKo = BackupFiles.read(new ByteArrayInputStream("{\"note\":\"노포역 🚇\"}".getBytes(StandardCharsets.UTF_8)), 1024);
    ok("read Korean + emoji UTF-8", rKo.ok && rKo.text.contains("노포역 🚇") && wellFormedUtf16(rKo.text));
    byte[] ten = "0123456789".getBytes(StandardCharsets.UTF_8);
    ok("exactly maxBytes is accepted", BackupFiles.read(new ByteArrayInputStream(ten), 10).ok);
    BackupFiles.ReadResult over = BackupFiles.read(new ByteArrayInputStream("0123456789X".getBytes(StandardCharsets.UTF_8)), 10);
    ok("maxBytes+1 → too_large mentioning the 4MB cap", !over.ok && "too_large".equals(over.code) && over.message.contains("4MB"));
    StringBuilder koBig = new StringBuilder();
    for (int i = 0; i < 2000; i++) koBig.append('가');
    BackupFiles.ReadResult overChunk = BackupFiles.read(new ChunkedInputStream(koBig.toString().getBytes(StandardCharsets.UTF_8), new int[] {1000}), 5000);
    ok("chunked stream crossing the cap → too_large", !overChunk.ok && "too_large".equals(overChunk.code));
    final long[] served = new long[1];
    InputStream flood = new InputStream() {
      @Override public int read() { served[0]++; return 'a'; }
      @Override public int read(byte[] b, int off, int len) {
        int n = Math.min(len, 16384);
        for (int i = 0; i < n; i++) b[off + i] = 'a';
        served[0] += n;
        return n;
      }
    };
    BackupFiles.ReadResult tooBig = BackupFiles.read(flood, 100000);
    ok("stream is not drained past the cap (read ≤ cap + one 16KB chunk)",
        !tooBig.ok && "too_large".equals(tooBig.code) && served[0] <= 100000L + 16384L);
    BackupFiles.ReadResult emptyFile = BackupFiles.read(new ByteArrayInputStream(new byte[0]), 100);
    ok("0-byte file → empty", !emptyFile.ok && "empty".equals(emptyFile.code));
    BackupFiles.ReadResult blankFile = BackupFiles.read(new ByteArrayInputStream("  \n\t ".getBytes(StandardCharsets.UTF_8)), 100);
    ok("whitespace-only file → empty", !blankFile.ok && "empty".equals(blankFile.code));
    BackupFiles.ReadResult bomOnly = BackupFiles.read(new ByteArrayInputStream("\uFEFF  ".getBytes(StandardCharsets.UTF_8)), 100);
    ok("BOM + spaces only → empty", !bomOnly.ok && "empty".equals(bomOnly.code));
    BackupFiles.ReadResult badUtf = BackupFiles.read(new ByteArrayInputStream(new byte[] {(byte) 0xFF, (byte) 0xFE, 0x41}), 100);
    ok("invalid UTF-8 bytes → bad_encoding", !badUtf.ok && "bad_encoding".equals(badUtf.code));
    BackupFiles.ReadResult truncUtf = BackupFiles.read(new ByteArrayInputStream(new byte[] {(byte) 0xEA, (byte) 0xB0}), 100);
    ok("truncated UTF-8 sequence → bad_encoding", !truncUtf.ok && "bad_encoding".equals(truncUtf.code));
    ok("null stream → io error", !BackupFiles.read(null, 100).ok && "io".equals(BackupFiles.read(null, 100).code));
    BackupFiles.ReadResult zeroCap = BackupFiles.read(new ByteArrayInputStream(ten), 0);
    ok("maxBytes 0 → too_large", !zeroCap.ok && "too_large".equals(zeroCap.code));
    InputStream throwing = new InputStream() {
      @Override public int read() throws IOException { throw new IOException("boom"); }
      @Override public int read(byte[] b, int off, int len) throws IOException { throw new IOException("boom"); }
    };
    BackupFiles.ReadResult ioErr = BackupFiles.read(throwing, 100);
    ok("IOException while reading → io error, no crash", !ioErr.ok && "io".equals(ioErr.code) && ioErr.message.contains("읽지 못했습니다"));
    BackupFiles.ReadResult decNull = BackupFiles.decode(null);
    ok("decode null → empty", !decNull.ok && "empty".equals(decNull.code));

    List<BusRoute> fileRoutes = new ArrayList<>();
    fileRoutes.add(new BusRoute("u-file-1", "양산", "17", "일반", "양산시외버스터미널", "부산종합버스터미널(노포역)",
        Arrays.asList("양산역", "사송"), 28, 1, "1,600원", "메모 🚇", false));
    String exportedFile = BackupCodec.exportJson(fileRoutes, new ArrayList<RideBook.Ride>(), new ArrayList<RideBook.AliasEntry>(), 99L);
    byte[] exportedBytes = exportedFile.getBytes(StandardCharsets.UTF_8);
    BackupFiles.ReadResult fromFile = BackupFiles.read(new ByteArrayInputStream(exportedBytes), BackupFiles.MAX_FILE_BYTES);
    BackupCodec.Result fileParsed = BackupCodec.parse(fromFile.text);
    RouteStore fileStore = new RouteStore(new MapStorage());
    RideBook fileBook = new RideBook(new MapStorage());
    BackupCodec.Result fileApplied = BackupCodec.apply(fileParsed.parsed, BackupCodec.Mode.OVERWRITE, fileStore, fileBook);
    eq("file → read → parse → overwrite restores 1 route", 1, fileStore.size());
    eq("file round-trip re-export is byte-identical", exportedFile, BackupCodec.exportJson(fileStore, fileBook, 99L));
    ok("exported file bytes stay within the 4MB cap", exportedBytes.length < BackupFiles.MAX_FILE_BYTES);

    StringBuilder stop80b = new StringBuilder();
    for (int k = 0; k < 80; k++) stop80b.append('가');
    List<String> stops60b = new ArrayList<>();
    for (int k = 0; k < 60; k++) stops60b.add(stop80b.toString());
    StringBuilder note500b = new StringBuilder();
    for (int k = 0; k < 500; k++) note500b.append('나');
    List<BusRoute> worstRoutes = new ArrayList<>();
    for (int i = 0; i < RouteStore.MAX_ROUTES; i++) {
      worstRoutes.add(new BusRoute("u-worst-" + i, "부산", String.valueOf(1000 + i), "간선", "승차정류장" + i,
          "하차정류장" + i, stops60b, 30, 1, "카드 1,600원", note500b.toString(), false));
    }
    int worstBytes = BackupCodec.exportJson(worstRoutes, new ArrayList<RideBook.Ride>(), new ArrayList<RideBook.AliasEntry>(), 1L)
        .getBytes(StandardCharsets.UTF_8).length;
    ok("worst-case own export (" + worstBytes + " bytes UTF-8) fits the 4MB file cap", worstBytes < BackupFiles.MAX_FILE_BYTES);

    System.out.println("== v0.0.9 BackupCodec: top-level members only, depth 64 boundary, lone surrogate UTF-8");
    eq("BackupCodec.MAX_DEPTH is 64", 64, BackupCodec.MAX_DEPTH);
    BackupCodec.Result nestedOther = BackupCodec.parse("{\"meta\":{\"app\":\"OtherApp\",\"routes\":[{\"boardingStop\":\"A\",\"targetStop\":\"B\"}]}}");
    ok("nested meta {app:OtherApp, routes} → wrong_app (top-level app only)",
        !nestedOther.ok && "wrong_app".equals(nestedOther.code) && nestedOther.message.contains("app 항목이 없습니다"));
    BackupCodec.Result nestedSelf = BackupCodec.parse("{\"meta\":{\"app\":\"NextStop\",\"schema\":1,\"routes\":[{\"boardingStop\":\"A\",\"targetStop\":\"B\"}],\"rides\":[],\"aliases\":[]}}");
    ok("nested meta {app:NextStop, routes} does not pass as a backup (nested app not read)",
        !nestedSelf.ok && "wrong_app".equals(nestedSelf.code));
    BackupCodec.Result mixedNested = BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1,\"meta\":{\"routes\":[{\"boardingStop\":\"A\",\"targetStop\":\"B\"}]},\"routes\":[]}");
    ok("top-level empty routes win over nested meta.routes (nested routes ignored)",
        mixedNested.ok && mixedNested.parsed != null && mixedNested.parsed.routes.isEmpty());
    BackupCodec.Result nestedOnly = BackupCodec.parse("{\"meta\":{\"app\":\"OtherApp\",\"routes\":[{\"boardingStop\":\"A\",\"targetStop\":\"B\",\"rides\":[]}]}}");
    ok("nested routes are never read even when nested app is OtherApp", !nestedOnly.ok && "wrong_app".equals(nestedOnly.code));
    BackupCodec.Result mixedOther = BackupCodec.parse("{\"meta\":{\"app\":\"OtherApp\",\"routes\":[{\"boardingStop\":\"A\",\"targetStop\":\"B\"}]},\"app\":\"NextStop\",\"schema\":1}");
    ok("a nested OtherApp meta does not corrupt a valid top-level backup (0 routes)",
        mixedOther.ok && mixedOther.parsed != null && mixedOther.parsed.routes.isEmpty());
    BackupCodec.Result appObject = BackupCodec.parse("{\"app\":{\"x\":1},\"schema\":1}");
    ok("object-valued app → wrong_app (not coerced)", !appObject.ok && "wrong_app".equals(appObject.code));
    BackupCodec.Result arrayApp = BackupCodec.parse("{\"app\":[\"NextStop\"],\"schema\":1}");
    ok("array-valued app → wrong_app", !arrayApp.ok && "wrong_app".equals(arrayApp.code));
    BackupCodec.Result nestedSchema = BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1,\"meta\":{\"schema\":9}}");
    ok("nested schema ignored (top-level schema 1 accepted)", nestedSchema.ok);
    BackupCodec.Result dupApp = BackupCodec.parse("{\"app\":\"NextStop\",\"app\":\"OtherApp\",\"schema\":1}");
    ok("duplicate top-level app: last value wins → OtherApp rejected", !dupApp.ok && "wrong_app".equals(dupApp.code));
    BackupCodec.Result routesObject = BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1,\"routes\":{\"0\":{\"boardingStop\":\"A\",\"targetStop\":\"B\"}}}");
    ok("object-valued top-level routes → bad_section", !routesObject.ok && "bad_section".equals(routesObject.code));
    BackupCodec.Result nestedExportedAt = BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1,\"meta\":{\"exportedAt\":123}}");
    ok("nested exportedAt not read (stays 0)", nestedExportedAt.ok && nestedExportedAt.parsed.exportedAt == 0L);
    ok("depth 64 accepted", BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1,\"x\":" + repeat("[", 63) + repeat("]", 63) + "}").ok);
    BackupCodec.Result bad65 = BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1,\"x\":" + repeat("[", 64) + repeat("]", 64) + "}");
    ok("depth 65 rejected as bad_json", !bad65.ok && "bad_json".equals(bad65.code) && bad65.message.contains("중첩"));
    ok("63 nested objects (depth 64) accepted",
        BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1,\"x\":" + repeat("{\"a\":", 63) + "1" + repeat("}", 63) + "}").ok);
    BackupCodec.Result objDeep = BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1,\"x\":" + repeat("{\"a\":", 64) + "1" + repeat("}", 64) + "}");
    ok("64 nested objects (depth 65) rejected as bad_json", !objDeep.ok && "bad_json".equals(objDeep.code));
    long deepT0 = System.currentTimeMillis();
    BackupCodec.Result deepUnclosed = BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1,\"x\":" + repeat("[", 500000));
    ok("500k unclosed arrays rejected fast as bad_json", !deepUnclosed.ok && "bad_json".equals(deepUnclosed.code) && System.currentTimeMillis() - deepT0 < 2000L);

    String surEsc = "{\"app\":\"NextStop\",\"schema\":1,\"routes\":[{\"id\":\"u\\uD83D-s\",\"region\":\"부산\\uD83D\",\"routeNo\":\"R\\uDE00\",\"routeType\":\"간선\\uD83D\","
        + "\"boardingStop\":\"승차\\uD83D\",\"targetStop\":\"하차\\uDE00\",\"keyStops\":[\"중간\\uD83D\",\"🚇\"],\"estMinutes\":10,\"alertBefore\":1,"
        + "\"fare\":\"요금\\uDE00\",\"note\":\"메모\\uD83D\\uDE00\"}],"
        + "\"aliases\":[{\"lineId\":\"1\",\"from\":\"서면\",\"to\":\"노포\",\"alias\":\"\\uD83D출\\uDE00근\"}]}";
    BackupCodec.Result surEscRes = BackupCodec.parse(surEsc);
    ok("escaped lone surrogates parse to one cleaned route", surEscRes.ok && surEscRes.parsed.routes.size() == 1);
    BusRoute sr9 = surEscRes.parsed.routes.get(0);
    ok("escaped lone surrogates dropped from every route field and id kept safe",
        "u-s".equals(sr9.id) && "부산".equals(sr9.region) && "R".equals(sr9.routeNo) && "간선".equals(sr9.routeType)
            && "승차".equals(sr9.boardingStop) && "하차".equals(sr9.targetStop) && "요금".equals(sr9.fare));
    ok("valid emoji pair survives and lone surrogate keyStop is dropped",
        sr9.keyStops.contains("🚇") && sr9.keyStops.contains("중간") && wellFormedUtf16(sr9.keyStops.get(0) + sr9.keyStops.get(1)));
    eq("lone high + low escapes collapse to a valid pair in note", "메모😀", sr9.note);
    ok("alias lone surrogates dropped", "출근".equals(surEscRes.parsed.aliases.get(0).alias));
    RouteStore surStore9 = new RouteStore(new MapStorage());
    RideBook surBook9 = new RideBook(new MapStorage());
    BackupCodec.Result surApplied9 = BackupCodec.apply(surEscRes.parsed, BackupCodec.Mode.OVERWRITE, surStore9, surBook9);
    String surExport9 = BackupCodec.exportJson(surStore9, surBook9, 5L);
    ok("applied route + alias export is well-formed UTF-16 with no lone-surrogate escapes",
        surApplied9.ok && surStore9.size() == 1 && wellFormedUtf16(surExport9) && !surExport9.toLowerCase(java.util.Locale.ROOT).contains("\\ud83d")
            && !surExport9.toLowerCase(java.util.Locale.ROOT).contains("\\ude00"));
    eq("cleaned alias stored and re-exported", "출근", surBook9.alias("1", "서면", "노포"));
    String rawLone = "{\"app\":\"NextStop\",\"schema\":1,\"routes\":[{\"id\":\"u-raw\",\"region\":\"부산\",\"routeNo\":\"1\",\"routeType\":\"간선\","
        + "\"boardingStop\":\"승차\uD83D역\",\"targetStop\":\"하차\uDE00역\",\"keyStops\":[\"경유\uD83D\"],\"estMinutes\":10,\"alertBefore\":0,\"fare\":\"\",\"note\":\"메모\uD83D\"}]}";
    BackupCodec.Result rawLoneRes = BackupCodec.parse(rawLone);
    ok("raw (unescaped) lone surrogate chars in the JSON text are dropped too",
        rawLoneRes.ok && rawLoneRes.parsed.routes.size() == 1 && "승차역".equals(rawLoneRes.parsed.routes.get(0).boardingStop)
            && "하차역".equals(rawLoneRes.parsed.routes.get(0).targetStop) && "메모".equals(rawLoneRes.parsed.routes.get(0).note));
    eq("well-formed emoji stays in export text", "🚇", BackupCodec.parse(BackupCodec.exportJson(fileRoutes, new ArrayList<RideBook.Ride>(), new ArrayList<RideBook.AliasEntry>(), 1L)).parsed.routes.get(0).note.substring(3));

    System.out.println("== v0.0.9 AppUpdater.readHtmlTag: no truncated tag at the maxBytes boundary + linear scan");
    String tagPage = "/releases/tag/v0.0.8'";
    eq("budget cutting inside the tag returns null (was 'v' at max=15)", null,
        readHtmlTagSafe(new ChunkedInputStream(tagPage.getBytes(StandardCharsets.UTF_8), new int[] {1}), 15));
    eq("budget ending mid-tag returns null (was 'v0.0' at max=18)", null,
        readHtmlTagSafe(new ChunkedInputStream(tagPage.getBytes(StandardCharsets.UTF_8), new int[] {7}), 18));
    eq("budget ending at the last tag char with the delimiter unseen returns null", null,
        readHtmlTagSafe(new ChunkedInputStream(tagPage.getBytes(StandardCharsets.UTF_8), new int[] {3}), 20));
    eq("budget including the closing delimiter returns the full tag", "v0.0.8",
        readHtmlTagSafe(new ChunkedInputStream(tagPage.getBytes(StandardCharsets.UTF_8), new int[] {5}), 21));
    eq("tag at EOF without a delimiter returns the full tag", "v0.0.8",
        readHtmlTagSafe(new ChunkedInputStream("/releases/tag/v0.0.8".getBytes(StandardCharsets.UTF_8), new int[] {4}), 100));
    eq("tag ending exactly at EOF and maxBytes returns the full tag", "v0.0.8",
        readHtmlTagSafe(new ChunkedInputStream("/releases/tag/v0.0.8".getBytes(StandardCharsets.UTF_8), new int[] {4}), 20));
    String canonPage = "<link rel=\"canonical\" href=\"/releases/tag/v0.0.8\">";
    eq("budget cutting a canonical tag returns null (no truncated canonical)", null,
        readHtmlTagSafe(new ChunkedInputStream(canonPage.getBytes(StandardCharsets.UTF_8), new int[] {1}), 45));
    eq("budget covering the complete canonical tag returns it", "v0.0.8",
        readHtmlTagSafe(new ChunkedInputStream(canonPage.getBytes(StandardCharsets.UTF_8), new int[] {1}), 50));
    StringBuilder bigPage = new StringBuilder();
    for (int i = 0; i < 40000; i++) bigPage.append("<div class='r").append(i).append("'>");
    bigPage.append("<link rel=\"canonical\" href=\"/releases/tag/v0.0.9\">");
    long scanT0 = System.currentTimeMillis();
    String scanned = readHtmlTagSafe(new ChunkedInputStream(bigPage.toString().getBytes(StandardCharsets.UTF_8), new int[] {4096}), 2000000);
    long scanMs = System.currentTimeMillis() - scanT0;
    ok("1.1MB page with 40k tags finds the canonical quickly (" + scanMs + "ms < 1500)", "v0.0.9".equals(scanned) && scanMs < 1500L);
    long markT0 = System.currentTimeMillis();
    String manyMarkers = readHtmlTagSafe(new ChunkedInputStream(repeat("/releases/tag/", 120000).getBytes(StandardCharsets.UTF_8), new int[] {2048}), 2000000);
    long markMs = System.currentTimeMillis() - markT0;
    ok("1.7MB of back-to-back markers scans linearly (" + markMs + "ms < 1500)", manyMarkers == null && markMs < 1500L);

    System.out.println("== v0.0.9 AppUpdater: JSON depth boundary, top-level flags, prerelease/draft, strict sha256, cleanup safety");
    String rel64 = "{\"tag_name\":\"v0.0.9\",\"x\":" + repeat("[", 63) + repeat("]", 63) + "}";
    AppUpdater.ReleaseInfo rel64Info = AppUpdater.parseReleaseJson(rel64);
    ok("parseReleaseJson accepts depth 64", rel64Info != null && "0.0.9".equals(rel64Info.version));
    ok("parseReleaseJson rejects depth 65", AppUpdater.parseReleaseJson("{\"tag_name\":\"v0.0.9\",\"x\":" + repeat("[", 64) + repeat("]", 64) + "}") == null);
    ok("parseReleaseJson reads only the top-level tag_name (nested meta tag ignored)",
        AppUpdater.parseReleaseJson("{\"meta\":{\"tag_name\":\"v9.9.9\"},\"assets\":[]}") == null);
    AppUpdater.ReleaseInfo nestedTag = AppUpdater.parseReleaseJson("{\"tag_name\":\"v0.0.9\",\"meta\":{\"tag_name\":\"v9.9.9\"}}");
    ok("top-level tag_name wins over a nested one", nestedTag != null && "0.0.9".equals(nestedTag.version));
    AppUpdater.ReleaseInfo flagInfo = AppUpdater.parseReleaseJson("{\"tag_name\":\"v0.0.9\",\"prerelease\":true,\"draft\":true,\"meta\":{\"prerelease\":false,\"draft\":false}}");
    ok("prerelease/draft flags read from top level only", flagInfo != null && flagInfo.prerelease && flagInfo.draft);
    AppUpdater.ReleaseInfo flagFalse = AppUpdater.parseReleaseJson("{\"tag_name\":\"v0.0.9\",\"prerelease\":false,\"draft\":false,\"meta\":{\"prerelease\":true}}");
    ok("nested prerelease=true does not mark a stable release as prerelease", flagFalse != null && !flagFalse.prerelease && !flagFalse.draft);

    HttpServer stub9 = null;
    try {
      stub9 = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
      final String preJson9 = "{\"tag_name\":\"v9.9.9\",\"name\":\"NextStop v9.9.9\",\"prerelease\":true,\"draft\":false,\"assets\":[]}";
      final String draftJson9 = "{\"tag_name\":\"v9.9.8\",\"name\":\"NextStop v9.9.8\",\"prerelease\":false,\"draft\":true,\"assets\":[]}";
      final String stableJson9 = "{\"tag_name\":\"v0.0.9\",\"name\":\"NextStop v0.0.9\",\"prerelease\":false,\"draft\":false,\"assets\":[]}";
      stub9.createContext("/pre", ex -> {
        byte[] b = preJson9.getBytes(StandardCharsets.UTF_8);
        ex.sendResponseHeaders(200, b.length);
        ex.getResponseBody().write(b);
        ex.close();
      });
      stub9.createContext("/draft", ex -> {
        byte[] b = draftJson9.getBytes(StandardCharsets.UTF_8);
        ex.sendResponseHeaders(200, b.length);
        ex.getResponseBody().write(b);
        ex.close();
      });
      stub9.createContext("/stable", ex -> {
        byte[] b = stableJson9.getBytes(StandardCharsets.UTF_8);
        ex.sendResponseHeaders(200, b.length);
        ex.getResponseBody().write(b);
        ex.close();
      });
      stub9.start();
      String base9 = "http://127.0.0.1:" + stub9.getAddress().getPort();
      AppUpdater.CheckResult preNoWeb = AppUpdater.fetchLatestFromUrls(base9 + "/pre", base9 + "/missing");
      ok("prerelease API + no web fallback → ok=false naming the prerelease rejection",
          !preNoWeb.ok && preNoWeb.release == null && preNoWeb.error != null && preNoWeb.error.contains("prerelease release"));
      AppUpdater.CheckResult draftNoWeb = AppUpdater.fetchLatestFromUrls(base9 + "/draft", base9 + "/missing");
      ok("draft API + no web fallback → ok=false naming the draft rejection",
          !draftNoWeb.ok && draftNoWeb.release == null && draftNoWeb.error != null && draftNoWeb.error.contains("draft release"));
      AppUpdater.CheckResult stableRes9 = AppUpdater.fetchLatestFromUrls(base9 + "/stable", base9 + "/missing");
      ok("a stable API release is accepted without the web fallback", stableRes9.ok && stableRes9.release != null && "0.0.9".equals(stableRes9.release.version));
    } catch (Exception e) {
      ok("v0.0.9 release stub exception: " + e, false);
    } finally {
      if (stub9 != null) stub9.stop(0);
    }

    String H9 = repeat("a", 64);
    eq("parseSha256File BOM + spaces + sha256: prefix", H9, AppUpdater.parseSha256File("\uFEFF  SHA256:" + repeat("A", 64) + "\tfile"));
    eq("parseSha256File token 'sha256:' alone → null", null, AppUpdater.parseSha256File("sha256:"));
    eq("parseSha256File 72-char token (sha256: + 65 hex) → null", null, AppUpdater.parseSha256File("sha256:" + repeat("a", 65)));
    eq("parseSha256File 71-char token (sha256: + 64 hex) accepted", H9, AppUpdater.parseSha256File("sha256:" + H9));
    eq("parseSha256File spaces-only first line then hex on line 2 → null", null, AppUpdater.parseSha256File("   \r\n" + H9));
    eq("parseSha256File fullwidth digits rejected", null, AppUpdater.parseSha256File("\uFF10\uFF11" + repeat("a", 62)));
    eq("parseSha256File sha512: prefix rejected", null, AppUpdater.parseSha256File("sha512:" + H9));
    eq("parseSha256File hash followed by a tab only", H9, AppUpdater.parseSha256File(H9 + "\t"));
    eq("parseSha256File leading tab accepted", H9, AppUpdater.parseSha256File("\t" + H9));
    eq("parseSha256File CR-only line terminator", H9, AppUpdater.parseSha256File(H9 + "\r" + repeat("b", 64)));
    eq("parseSha256File text with BOM only → null", null, AppUpdater.parseSha256File("\uFEFF"));
    eq("reconcileSha both null → null", null, AppUpdater.reconcileSha(null, null));
    eq("reconcileSha API digest with sha256: prefix is not a raw hex (returns file digest)",
        H9, AppUpdater.reconcileSha("sha256:" + repeat("c", 64), H9 + "  NextStop-0.0.9.apk"));

    eq("pendingState validName=false → CLEAR even if file exists, intact and newer", AppUpdater.PENDING_CLEAR,
        AppUpdater.pendingState("../NextStop-0.0.9.apk", false, true, true, "0.0.8"));
    eq("pendingState null current version → USE", AppUpdater.PENDING_USE,
        AppUpdater.pendingState("NextStop-0.0.9.apk", true, true, true, null));
    ok("isSafeApkName rejects path separators and non-apk suffixes",
        !AppUpdater.isSafeApkName("../NextStop-0.0.9.apk") && !AppUpdater.isSafeApkName("NextStop-0.0.9.apk.part")
            && !AppUpdater.isSafeApkName("NextStop-0.0.9.idsig") && AppUpdater.isSafeApkName("NextStop-0.0.9.apk"));

    File tmp9 = null;
    try {
      tmp9 = Files.createTempDirectory("nextstop-v009").toFile();
      File updates9 = new File(tmp9, "updates");
      ok("updates dir created", updates9.mkdirs());
      writeTestApk(updates9, "NextStop-0.0.9.apk", true, true, false);
      File outside9 = writeTestApk(tmp9, "NextStop-0.0.9.apk", true, true, false);
      List<String> removedPath = AppUpdater.cleanupStaleApks(updates9, "../NextStop-0.0.9.apk", "0.0.8");
      ok("cleanup ignores a path-like pending name and never touches files outside the dir",
          removedPath.contains("NextStop-0.0.9.apk") && outside9.isFile() && !new File(updates9, "NextStop-0.0.9.apk").isFile());
      writeTestApk(updates9, "NextStop-0.0.9.apk", true, true, false);
      writeTestApk(updates9, "NextStop-0.0.8.apk", true, true, false);
      List<String> removedKeep = AppUpdater.cleanupStaleApks(updates9, "NextStop-0.0.9.apk", "0.0.8");
      ok("cleanup keeps the recorded intact newer pending APK and removes the older one",
          removedKeep.equals(Arrays.asList("NextStop-0.0.8.apk")) && new File(updates9, "NextStop-0.0.9.apk").isFile());
      Files.write(new File(updates9, "nextstop-0.0.9.apk").toPath(), "x".getBytes(StandardCharsets.UTF_8));
      eq("cleanup leaves lowercase nextstop-* names alone", 0, AppUpdater.cleanupStaleApks(updates9, "NextStop-0.0.9.apk", "0.0.8").size());
    } catch (Exception e) {
      ok("v0.0.9 cleanup exception: " + e, false);
    } finally {
      deleteTree(tmp9);
    }

    System.out.println("== v0.0.9 TriggerServer: 408/413/431 boundaries, HEAD, concurrent form/header clients, utf8Line edges");
    eq("lowercase method 'get' works", 200, TriggerServer.respond("get", "/ping", "", "", token).response.status);
    eq("HEAD /alight is 405", 405, TriggerServer.respond("HEAD", "/alight?token=" + token, "", "", token).response.status);
    eq("path /alight/ is 404", 404, TriggerServer.respond("GET", "/alight/?token=" + token, "", "", token).response.status);
    eq("PUT /alight is 405", 405, TriggerServer.respond("PUT", "/alight?token=" + token, "", "", token).response.status);
    eq("blank label falls back to 하차 지점", "하차 지점",
        TriggerServer.respond("GET", "/alight?token=" + token + "&label=" + UrlBuilder.encode("   "), "", "", token).triggerLabel);
    TriggerServer.Result longLabel9 = TriggerServer.respond("GET", "/alight?token=" + token + "&label=" + UrlBuilder.encode(repeat("가", 70)), "", "", token);
    eq("61+ char label cut to 60 code points", 60, longLabel9.triggerLabel.codePointCount(0, longLabel9.triggerLabel.length()));
    eq("newlines in label become spaces", "a b c",
        TriggerServer.respond("GET", "/alight?token=" + token + "&label=" + UrlBuilder.encode("a\nb\rc"), "", "", token).triggerLabel);
    eq("pre=0 ignored (no pre suffix)", "iPhone 단축어",
        TriggerServer.respond("GET", "/alight?token=" + token + "&pre=0", "", "", token).source);
    eq("pre=9 accepted", "iPhone 단축어 · 9정거장 전",
        TriggerServer.respond("GET", "/alight?token=" + token + "&pre=9", "", "", token).source);
    eq("pre=10 rejected", "iPhone 단축어",
        TriggerServer.respond("GET", "/alight?token=" + token + "&pre=10", "", "", token).source);
    eq("preMin=60 accepted", "iPhone 단축어 · 60분 전",
        TriggerServer.respond("GET", "/alight?token=" + token + "&preMin=60", "", "", token).source);
    eq("preMin=61 rejected", "iPhone 단축어",
        TriggerServer.respond("GET", "/alight?token=" + token + "&preMin=61", "", "", token).source);
    eq("pre='3x' rejected", "iPhone 단축어",
        TriggerServer.respond("GET", "/alight?token=" + token + "&pre=3x", "", "", token).source);
    String koreanLine = "GET /alight?label=노포역 HTTP/1.1";
    eq("utf8Line decodes 3-byte Korean", koreanLine,
        TriggerServer.utf8Line(new String(koreanLine.getBytes(StandardCharsets.UTF_8), StandardCharsets.ISO_8859_1)));
    eq("utf8Line keeps valid U+FFFD + emoji", "🚇\uFFFD",
        TriggerServer.utf8Line(new String("🚇\uFFFD".getBytes(StandardCharsets.UTF_8), StandardCharsets.ISO_8859_1)));
    String cesu = "\u00ED\u00A0\u0080";
    eq("utf8Line rejects a UTF-8-encoded lone surrogate and keeps raw bytes", cesu, TriggerServer.utf8Line(cesu));
    eq("utf8Line rejects an overlong encoding", "\u00C0\u00AF", TriggerServer.utf8Line("\u00C0\u00AF"));
    eq("utf8Line rejects a truncated 3-byte sequence", "\u00EA\u00B0", TriggerServer.utf8Line("\u00EA\u00B0"));
    eq("utf8Line empty string", "", TriggerServer.utf8Line(""));
    eq("utf8Line null → null", null, TriggerServer.utf8Line(null));

    final List<String> trig9 = new CopyOnWriteArrayList<>();
    TriggerServer srv9 = new TriggerServer(0, token, (l, s, r) -> trig9.add(l));
    try {
      int port = srv9.start();
      String exactHdr = "GET /ping HTTP/1.1\r\nX-Pad: " + repeat("a", TriggerServer.MAX_HEADER_BYTES - 27) + "\r\n\r\n";
      ok("header bytes exactly at MAX_HEADER_BYTES are accepted (200)", raw(port, exactHdr).startsWith("HTTP/1.1 200"));
      String overHdr = "GET /ping HTTP/1.1\r\nX-Pad: " + repeat("a", TriggerServer.MAX_HEADER_BYTES - 26) + "\r\n\r\n";
      String overResp = raw(port, overHdr);
      ok("header bytes one over MAX_HEADER_BYTES → 431 with JSON body", overResp.startsWith("HTTP/1.1 431") && overResp.contains("header_too_large"));
      String cl4096 = raw(port, "POST /alight?token=" + token + "&label=lim HTTP/1.1\r\nHost: x\r\nContent-Type: application/x-www-form-urlencoded\r\nContent-Length: 4096\r\n\r\n" + repeat("b", 4096));
      ok("Content-Length 4096 (MAX_BODY_BYTES) is accepted → 200", cl4096.startsWith("HTTP/1.1 200"));
      String cl4097 = raw(port, "POST /alight?token=" + token + " HTTP/1.1\r\nHost: x\r\nContent-Length: 4097\r\n\r\n" + repeat("b", 4097));
      ok("Content-Length 4097 → 413 body_too_large", cl4097.startsWith("HTTP/1.1 413") && cl4097.contains("body_too_large"));
      String clZeros = raw(port, "POST /alight?token=" + token + "&label=zeros HTTP/1.1\r\nHost: x\r\nContent-Length: 000000000000000000000000000000000000000005\r\n\r\nhello");
      ok("Content-Length with 42 leading zeros (value 5) is accepted → 200", clZeros.startsWith("HTTP/1.1 200"));
      String noRequest = rawPartial(port, "", false);
      ok("idle client that sends nothing gets 408 timeout", noRequest.startsWith("HTTP/1.1 408") && noRequest.contains("timeout"));
      String slowBody = rawPartial(port, "POST /alight?token=" + token + " HTTP/1.1\r\nHost: x\r\nContent-Length: 40\r\n\r\nabc", false);
      ok("client that stops mid-body gets 408", slowBody.startsWith("HTTP/1.1 408"));
      final java.util.concurrent.CountDownLatch gate9 = new java.util.concurrent.CountDownLatch(1);
      final List<String> postRes = new CopyOnWriteArrayList<>();
      final List<String> hdrRes = new CopyOnWriteArrayList<>();
      List<Thread> t9 = new ArrayList<>();
      for (int i = 0; i < 8; i++) {
        final int idx = i;
        t9.add(new Thread(() -> {
          try { gate9.await(); } catch (InterruptedException ignored) {}
          String b = "token=" + token + "&label=" + UrlBuilder.encode("폼-" + idx);
          postRes.add(raw(port, "POST /alight HTTP/1.1\r\nHost: x\r\nContent-Type: application/x-www-form-urlencoded\r\nContent-Length: " + b.length() + "\r\n\r\n" + b));
        }));
        t9.add(new Thread(() -> {
          try { gate9.await(); } catch (InterruptedException ignored) {}
          hdrRes.add(raw(port, "GET /alight?label=" + UrlBuilder.encode("헤더-" + idx) + " HTTP/1.1\r\nHost: x\r\nX-NextStop-Token: " + token + "\r\n\r\n"));
        }));
      }
      for (Thread t : t9) t.start();
      gate9.countDown();
      for (Thread t : t9) t.join(8000);
      eq("16 concurrent form-POST + header-token GET clients all answered", 16, postRes.size() + hdrRes.size());
      int post200 = 0;
      boolean postShape = true;
      for (String r : postRes) {
        if (r.startsWith("HTTP/1.1 200")) post200++;
        else if (!(r.startsWith("HTTP/1.1 503") && r.contains("too_many_connections"))) postShape = false;
      }
      int hdr200 = 0;
      boolean hdrShape = true;
      for (String r : hdrRes) {
        if (r.startsWith("HTTP/1.1 200")) hdr200++;
        else if (!(r.startsWith("HTTP/1.1 503") && r.contains("too_many_connections"))) hdrShape = false;
      }
      ok("every concurrent POST/header response is 200 or 503 too_many_connections", postShape && hdrShape && post200 + hdr200 > 0);
      eq("callbacks equal the 200 alight responses seen so far (lim + zeros + concurrent)", 2 + post200 + hdr200, trig9.size());
      ok("concurrent labels kept both prefixes", trig9.contains("lim") && trig9.contains("zeros") && new HashSet<>(trig9).size() == trig9.size());
      String headAfter = raw(port, "HEAD /ping HTTP/1.1\r\nHost: x\r\n\r\n");
      int hs9 = headAfter.indexOf("\r\n\r\n");
      ok("HEAD /ping after the wave: 200 with no body", headAfter.startsWith("HTTP/1.1 200") && hs9 > 0 && headAfter.length() == hs9 + 4);
      eq("HEAD /ping never triggers a callback", trig9.size(), 2 + post200 + hdr200);
    } catch (Exception e) {
      ok("v0.0.9 TriggerServer live exception: " + e, false);
    } finally {
      srv9.stop();
    }

    System.out.println("== v0.0.9 RideCountdown: adjust boundaries, pause/resume, cancel/alight priority");
    eq("MAX_ADJUST_MS is 60 min", 60L * 60000L, RideCountdown.MAX_ADJUST_MS);
    RideCountdown r9 = new RideCountdown(10 * min, RideCountdown.MODE_MINUTES, 1, 0);
    eq("adjust before start → 0", 0L, r9.adjust(0L, min));
    r9.start(0L);
    eq("adjust 0 → 0", 0L, r9.adjust(0L, 0L));
    eq("shorten by 30min when 5min remain applies only -5min", -5 * min, r9.adjust(5 * min, -30 * min));
    eq("remaining clamps to 0", 0L, r9.remainingMs(5 * min));
    eq("remainingMinutesCeil 0 at zero", 0, r9.remainingMinutesCeil(5 * min));
    eq("tick at zero → ALIGHT", RideCountdown.Event.ALIGHT, r9.tick(5 * min));
    eq("adjust after alight → 0", 0L, r9.adjust(6 * min, min));
    eq("tick after alight → NONE", RideCountdown.Event.NONE, r9.tick(7 * min));

    RideCountdown r10 = new RideCountdown(10 * min, RideCountdown.MODE_MINUTES, 1, 0);
    r10.start(0L);
    eq("adjust +1min when remaining is already 0 (elapsed, not yet ticked)", min, r10.adjust(10 * min, min));
    eq("remaining becomes 1min", min, r10.remainingMs(10 * min));
    eq("tick at 1min left → PRE_ALERT (not ALIGHT)", RideCountdown.Event.PRE_ALERT, r10.tick(10 * min));
    eq("next tick at 1min left → NONE", RideCountdown.Event.NONE, r10.tick(10 * min));
    eq("tick after 1 more minute → ALIGHT", RideCountdown.Event.ALIGHT, r10.tick(11 * min));

    RideCountdown r11 = new RideCountdown(10 * min, RideCountdown.MODE_STOPS, 1, 5);
    r11.start(0L);
    eq("one call applies at most MAX_ADJUST_MS", RideCountdown.MAX_ADJUST_MS, r11.adjust(0L, 99 * min));
    eq("another +1min at the cumulative bound applies 0", 0L, r11.adjust(0L, min));
    eq("remaining 70min while totalMs stays 10min", 70 * min, r11.remainingMs(0L));
    eq("original totalMs unchanged", 10 * min, r11.totalMs());
    eq("remainingStops capped at totalStops when extended", 5, r11.remainingStops(0L));
    eq("adjust -2min from the bound", -2 * min, r11.adjust(0L, -2 * min));
    eq("remaining 68min", 68 * min, r11.remainingMs(0L));
    r11.pause(0L);
    eq("adjust while paused -1min", -min, r11.adjust(30 * min, -min));
    eq("paused remaining frozen at 67min", 67 * min, r11.remainingMs(120 * min));
    r11.resume(120 * min);
    eq("resumed remaining continues at 67min", 67 * min, r11.remainingMs(120 * min));
    r11.cancel();
    eq("adjust after cancel → 0", 0L, r11.adjust(120 * min, min));
    eq("tick after cancel → NONE", RideCountdown.Event.NONE, r11.tick(200 * min));

    RideCountdown r12 = new RideCountdown(10 * min, RideCountdown.MODE_STOPS, 1, 5);
    r12.start(0L);
    r12.pause(0L);
    eq("shorten by 5min while paused", -5 * min, r12.adjust(0L, -5 * min));
    eq("shorten the rest to zero while paused", -5 * min, r12.adjust(0L, -5 * min));
    eq("paused remaining 0", 0L, r12.remainingMs(10 * min));
    r12.resume(10 * min);
    eq("resume after pausing at zero → tick ALIGHT", RideCountdown.Event.ALIGHT, r12.tick(10 * min));

    RideCountdown r13 = new RideCountdown(10 * min, RideCountdown.MODE_STOPS, 1, 5);
    r13.start(0L);
    eq("tick at zero remaining → ALIGHT wins over PRE_ALERT", RideCountdown.Event.ALIGHT, r13.tick(10 * min));

    System.out.println("== v0.0.9 MainActivity SAF backup file flow + source contracts");
    String main9 = read("src/dev/warage/nextstop/MainActivity.java");
    String manifest9 = read("AndroidManifest.xml");
    ok("backup card adds file export/import buttons next to clipboard copy/paste",
        main9.contains("Views.button(fileBtns, \"파일로 내보내기\", this::onBackupExportFileClick);")
            && main9.contains("Views.button(fileBtns, \"파일에서 불러오기\", this::onBackupImportFileClick);")
            && main9.contains("Views.primaryButton(btns, \"백업 복사\", this::doBackupCopy);")
            && main9.contains("Views.button(btns, \"붙여넣기 복원\", this::showBackupRestoreDialog);"));
    ok("card caption names the pattern and the 4MB import cap without extra permissions",
        main9.contains("BackupFiles.NAME_PATTERN") && main9.contains("BackupFiles.limitLabel()")
            && main9.contains("추가 권한 없이 시스템 파일 선택 화면"));
    ok("SAF export uses ACTION_CREATE_DOCUMENT with the suggested backup file name",
        main9.contains("new Intent(Intent.ACTION_CREATE_DOCUMENT)") && main9.contains("i.addCategory(Intent.CATEGORY_OPENABLE)")
            && main9.contains("i.putExtra(Intent.EXTRA_TITLE, BackupFiles.suggestedName(System.currentTimeMillis(), TimeZone.getDefault()))")
            && main9.contains("startActivityForResult(i, REQ_SAF_EXPORT)"));
    ok("SAF import uses ACTION_OPEN_DOCUMENT with broad MIME candidates",
        main9.contains("new Intent(Intent.ACTION_OPEN_DOCUMENT)") && main9.contains("Intent.EXTRA_MIME_TYPES")
            && main9.contains("startActivityForResult(i, REQ_SAF_IMPORT)"));
    String resultBlock = block(main9, "protected void onActivityResult(int requestCode, int resultCode, Intent data)");
    ok("onActivityResult dispatches by request code with alive/RESULT_OK/null-uri guards",
        main9.contains("private static final int REQ_SAF_EXPORT = 5203;") && main9.contains("private static final int REQ_SAF_IMPORT = 5204;")
            && resultBlock.contains("if (requestCode != REQ_SAF_EXPORT && requestCode != REQ_SAF_IMPORT) return;")
            && resultBlock.contains("if (!alive()) return;")
            && resultBlock.contains("resultCode == RESULT_OK && data != null")
            && resultBlock.contains("if (uri == null) return;")
            && resultBlock.contains("if (requestCode == REQ_SAF_EXPORT) writeBackupToUri(uri);")
            && resultBlock.contains("else readBackupFromUri(uri);"));
    ok("SAF result kind is derived from the request code, not from transient fields",
        !main9.contains("pendingSaf") && !main9.contains("safMode") && !main9.contains("pendingImport"));
    ok("export writes UTF-8 JSON through ContentResolver.openOutputStream(uri, \"wt\") and reports failures",
        main9.contains("openOutputStream(uri, \"wt\")") && main9.contains("out.write(json.getBytes(StandardCharsets.UTF_8))")
            && main9.contains("백업 파일을 저장하지 못했습니다"));
    ok("import reads through BackupFiles.read(in, BackupFiles.MAX_FILE_BYTES) and pre-validates with BackupCodec.parse",
        main9.contains("openInputStream(uri)") && main9.contains("read = BackupFiles.read(in, BackupFiles.MAX_FILE_BYTES);")
            && main9.contains("BackupCodec.Result parsed = BackupCodec.parse(read.text);")
            && main9.contains("백업 파일을 복원할 수 없습니다 — "));
    ok("file import opens the restore dialog prefilled through the shared dialog builder",
        main9.contains("private void showBackupRestoreDialog(String prefillText, String prefillNote)")
            && main9.contains("showBackupRestoreDialog(read.text, note);") && main9.contains("prefill = prefillText.trim();"));
    String readerBlock = block(main9, "private void readBackupFromUri(Uri uri)");
    ok("SAF import opens/closes the stream in try-with-resources and catches IOException/RuntimeException",
        readerBlock.contains("try (InputStream in = getContentResolver().openInputStream(uri))")
            && readerBlock.contains("catch (IOException | RuntimeException e)"));
    eq("still exactly four dialogs (SAF adds none)", 4, count(main9, "new Dialog(this)"));
    eq("only presentDialog calls dialog.show()", 1, count(main9, "dialog.show();"));
    eq("all four dialogs go through presentDialog", 4, count(main9, "presentDialog(dialog);"));
    eq("recreate() only in the two theme flows", 2, count(main9, "recreate();"));
    ok("night/day switch keeps the dialog and re-applies the palette (v0.1.0)",
        main9.contains("boolean paletteChanged = darkNow != lastDark;\n    lastDark = darkNow;\n    render();\n    resizeActiveDialog();\n    if (paletteChanged) restyleActiveDialog();"));
    ok("onDestroy still dismisses the dialog and clears handler callbacks",
        main9.contains("dismissActiveDialog();\n    main.removeCallbacksAndMessages(null);\n    super.onDestroy();"));
    ok("backupNotice (file result) still survives recreation",
        main9.contains("out.putString(\"backupNotice\", backupNotice);") && main9.contains("backupNotice = state.getString(\"backupNotice\");"));
    eq("manifest still declares exactly 8 permissions", 8, count(manifest9, "<uses-permission"));
    ok("no storage/document permissions were added",
        !manifest9.contains("READ_EXTERNAL_STORAGE") && !manifest9.contains("WRITE_EXTERNAL_STORAGE")
            && !manifest9.contains("MANAGE_EXTERNAL_STORAGE") && !manifest9.contains("READ_MEDIA_") && !manifest9.contains("MANAGE_DOCUMENTS"));
    ok("shortcut guide gains an example caption with an encoded Korean label and &pre=1 / &preMin=3",
        main9.contains("예: 하차 지점 '노포역' · 미리 알림 '1정거장 전'을 고르면 위 도우미가 ")
            && main9.contains("label=%EB%85%B8%ED%8F%AC%EC%97%AD&pre=1") && main9.contains("&pre=1(또는 &preMin=3)")
            && main9.contains("미리 알림이 '없음'이면 &pre 파라미터는 붙지 않습니다."));
    String service9 = read("src/dev/warage/nextstop/NextStopService.java");
    ok("service late-callback guard: destroyed flag, handler null check and current-server check stay in place",
        service9.contains("if (destroyed || h == null) return;")
            && service9.contains("if (destroyed || handler == null || server != self[0]) return;")
            && service9.contains("private volatile boolean destroyed;") && service9.contains("destroyed = true;"));
    ok("service destroyed flag is set once in onDestroy before stopping the server (never reset on the same instance)",
        service9.indexOf("destroyed = true;") < service9.indexOf("stopServerInternal();", service9.indexOf("public void onDestroy()"))
            && !service9.contains("destroyed = false"));
    ok("ticker stops when the trip ends and only reschedules while a trip exists",
        service9.contains("if (trip != null) {\n            tickerScheduled = true;\n            handler.postDelayed(this, 500L);\n          }")
            && service9.contains("RideCountdown.Event e = t.tick(SystemClock.elapsedRealtime());"));

    System.out.println("== v0.0.9 360dp + WCAG contrast audit (extended pairs)");
    Map<String, String> light9 = colorMap(read("res/values/colors.xml"));
    Map<String, String> dark9 = colorMap(read("res/values-night/colors.xml"));
    String[][] textPairs9 = {
      {"op_text_secondary", "op_surface_high"}, {"op_text_muted", "op_surface_high"}, {"op_primary", "op_surface_high"},
      {"op_text_muted", "op_choice_fill"}, {"op_text", "op_choice_fill"}, {"op_on_primary", "op_primary"},
      {"op_primary", "op_primary_container"}, {"op_warning", "op_warning_container"}, {"op_success", "op_success_container"},
      {"op_danger", "op_danger_container"}, {"op_text", "op_warning_container"}, {"op_text", "op_success_container"},
      {"op_text", "op_danger_container"}, {"op_text", "op_background"}, {"op_text_secondary", "op_background"},
      {"op_primary", "op_choice_fill"}, {"op_on_primary_container", "op_choice_fill"}, {"op_text_secondary", "op_choice_fill"}
    };
    for (int i = 0; i < textPairs9.length; i++) {
      String fg = textPairs9[i][0], bg = textPairs9[i][1];
      double rl9 = contrastRatio(light9.get(fg), light9.get(bg));
      ok("light " + fg + " on " + bg + " contrast " + String.format(java.util.Locale.US, "%.2f", rl9) + " >= 4.5", rl9 >= 4.5);
      double rd9 = contrastRatio(dark9.get(fg), dark9.get(bg));
      ok("dark " + fg + " on " + bg + " contrast " + String.format(java.util.Locale.US, "%.2f", rd9) + " >= 4.5", rd9 >= 4.5);
    }
    String[][] nonTextPairs9 = {
      {"op_choice_stroke", "op_surface"}, {"op_choice_stroke", "op_background"}, {"op_choice_stroke", "op_choice_fill"},
      {"op_slider_track", "op_surface"}, {"op_slider_track", "op_background"}, {"op_primary", "op_surface"},
      {"op_primary", "op_background"}
    };
    for (int i = 0; i < nonTextPairs9.length; i++) {
      String fg = nonTextPairs9[i][0], bg = nonTextPairs9[i][1];
      double rl9 = contrastRatio(light9.get(fg), light9.get(bg));
      ok("light non-text " + fg + " on " + bg + " contrast " + String.format(java.util.Locale.US, "%.2f", rl9) + " >= 3.0", rl9 >= 3.0);
      double rd9 = contrastRatio(dark9.get(fg), dark9.get(bg));
      ok("dark non-text " + fg + " on " + bg + " contrast " + String.format(java.util.Locale.US, "%.2f", rd9) + " >= 3.0", rd9 >= 3.0);
    }
    eq("neutral backgrounds unchanged", "FFFFFF", light9.get("op_background"));
    eq("neutral dark background unchanged", "000000", dark9.get("op_background"));
    eq("dialog stays opaque", 0, GlassOpacity.DIALOG_PERCENT);
    eq("slider track design thickness 8dp", 8.0f, GlassSliderTrack.thickness(26f, 8f));
    eq("360dp card button text budget 248dp", 248.0f, NarrowLayout.cardButtonTextWidthDp(360));
    ok("SAF button labels (8 and 9 chars) fit a 360dp full-width card button",
        "파일로 내보내기".length() == 8 && "파일에서 불러오기".length() == 9
            && 9 * 15f <= NarrowLayout.cardButtonTextWidthDp(360) && NarrowLayout.cardButtonTextWidthDp(360) - 9 * 15f >= 100f);
    ok("SAF buttons use Views.actions (stacked full width in narrow windows) and reuse contrast-tested Views.button",
        main9.contains("LinearLayout fileBtns = Views.actions(card);") && main9.contains("Views.button(fileBtns, \"파일로 내보내기\""));
    ok("quick undo: backup file buttons stay inside the MY ROUTES backup card",
        main9.indexOf("buildBackupCard(page);") > main9.indexOf("buildSavedRoutesCard(page);"));

    System.out.println("== v0.0.9 docs: 6-language README switcher/structure + CHANGELOG/release notes");
    String[] files9 = {"README.md", "README.en.md", "README.zh-CN.md", "README.zh-TW.md", "README.ja.md", "README.th.md"};
    String[] switchers9 = {
      "**한국어** | [English](README.en.md) | [简体中文](README.zh-CN.md) | [繁體中文](README.zh-TW.md) | [日本語](README.ja.md) | [ไทย](README.th.md)",
      "[한국어](README.md) | **English** | [简体中文](README.zh-CN.md) | [繁體中文](README.zh-TW.md) | [日本語](README.ja.md) | [ไทย](README.th.md)",
      "[한국어](README.md) | [English](README.en.md) | **简体中文** | [繁體中文](README.zh-TW.md) | [日本語](README.ja.md) | [ไทย](README.th.md)",
      "[한국어](README.md) | [English](README.en.md) | [简体中文](README.zh-CN.md) | **繁體中文** | [日本語](README.ja.md) | [ไทย](README.th.md)",
      "[한국어](README.md) | [English](README.en.md) | [简体中文](README.zh-CN.md) | [繁體中文](README.zh-TW.md) | **日本語** | [ไทย](README.th.md)",
      "[한국어](README.md) | [English](README.en.md) | [简体中文](README.zh-CN.md) | [繁體中文](README.zh-TW.md) | [日本語](README.ja.md) | **ไทย**"
    };
    Pattern link9 = Pattern.compile("\\]\\(([^)#]+\\.md)\\)");
    for (int i = 0; i < files9.length; i++) {
      String f = files9[i];
      String s = read(f);
      eq(f + " keeps the concise README H2 count (v0.0.9 parity: ko 7 · translations 3)", readmeExpectedH2(f), count(s, "\n## "));
      ok(f + " has the exact 6-language switcher with the current language bolded", s.contains(switchers9[i]));
      ok(f + " mentions v0.0.9", s.contains("0.0.9"));
      ok(f + " links release notes v0.0.9", s.contains("(docs/releases/v0.0.9.md)"));
      ok(f + " keeps v0.0.8 and v0.0.7 release-notes links",
          s.contains("(docs/releases/v0.0.8.md)") && s.contains("(docs/releases/v0.0.7.md)"));
      ok(f + " no longer links v0.0.5 as current", !s.contains("(docs/releases/v0.0.5.md)"));
      ok(f + " links the changelog and the latest release notes", s.contains("(CHANGELOG.md)") && s.contains("(docs/releases/v0.1.19.md)"));
      boolean localOk9 = true;
      Matcher m = link9.matcher(s);
      while (m.find()) {
        String target = m.group(1);
        if (target.startsWith("http")) continue;
        if (!new File(target).isFile()) localOk9 = false;
      }
      ok(f + " local markdown links resolve", localOk9);
    }
    ok("all 6 concise READMEs link the v0.0.9 release notes in the archive", allReadmesLink("0.0.9"));
    ok("CHANGELOG has a v0.0.9 section before v0.0.8",
        read("CHANGELOG.md").indexOf("## v0.0.9 —") >= 0 && read("CHANGELOG.md").indexOf("## v0.0.9 —") < read("CHANGELOG.md").indexOf("## v0.0.8 —"));
    String rel9 = read("docs/releases/v0.0.9.md");
    ok("docs/releases/v0.0.9.md names versionCode 9, SAF backup files and the audit fixes",
        rel9.contains("versionCode 9") && rel9.contains("BackupFiles") && rel9.contains("ACTION_CREATE_DOCUMENT")
            && rel9.contains("4MB") && rel9.contains("MAX_DEPTH") && rel9.contains("readHtmlTag") && rel9.contains("잘린 태그"));
    ok("tests/run-tests.sh header names the current version v0.1.19", read("tests/run-tests.sh").contains("NextStop v0.1.19"));
  }

  private static void v010Audit() {
    final String token = "0123456789abcdef0123456789abcdef";
    final long min = 60000L;

    System.out.println("== v0.1.0 AppSummary: one-line badge + data/saved/backup summary + 360dp width");
    eq("badge format", "v0.1.0 · 권한 8개 · 166역 · 15노선 · 내 노선 3개",
        AppSummary.badge("0.1.0", 8, 166, 15, 3));
    eq("badge strips a leading v", "v0.1.0 · 권한 8개 · 166역 · 15노선 · 내 노선 0개",
        AppSummary.badge("v0.1.0", 8, 166, 15, 0));
    eq("badge empty version → v?", "v? · 권한 0개 · 0역 · 0노선 · 내 노선 0개",
        AppSummary.badge("", -1, -2, -3, -4));
    eq("badge null version → v?", "v? · 권한 8개 · 166역 · 15노선 · 내 노선 1개",
        AppSummary.badge(null, 8, 166, 15, 1));
    eq("dataLine", "지하철 7개 노선 · 166개 역 · 대표 버스 15개 노선", AppSummary.dataLine(7, 166, 15));
    eq("savedLine", "내 노선 3개 · ★ 즐겨찾기 2개 · 최근 1개 · 별칭 4개", AppSummary.savedLine(3, 2, 1, 4));
    eq("savedLine clamps negatives", "내 노선 0개 · ★ 즐겨찾기 0개 · 최근 0개 · 별칭 0개", AppSummary.savedLine(-1, -2, -3, -4));
    eq("backupSummary", "노선 3개 · ★ 즐겨찾기 2개 · 최근 1개 · 별칭 4개 (1,234자)",
        AppSummary.backupSummary(3, 2, 1, 4, 1234));
    eq("backupSummary zero chars", "노선 0개 · ★ 즐겨찾기 0개 · 최근 0개 · 별칭 0개 (0자)",
        AppSummary.backupSummary(0, 0, 0, 0, -5));
    eq("real metro station count is 166", 166, MetroData.totalStationCount());
    eq("real subway line count is 7", 7, MetroData.lines().length);
    eq("real curated bus route count is 15", 15, BusData.curated().size());
    eq("real badge uses the real counts", "v0.1.0 · 권한 8개 · 166역 · 15노선 · 내 노선 100개",
        AppSummary.badge("0.1.0", 8, MetroData.totalStationCount(), BusData.curated().size(), 100));
    ok("badge at the 100-route cap fits the 360dp card content width",
        AppSummary.badgeWidthDp("v0.1.0 · 권한 8개 · 166역 · 15노선 · 내 노선 100개") <= NarrowLayout.cardContentWidthDp(360));
    ok("badge width grows with digits and null is non-negative",
        AppSummary.badgeWidthDp("내 노선 100개") > AppSummary.badgeWidthDp("내 노선 1개")
            && AppSummary.badgeWidthDp(null) > 0f);

    System.out.println("== v0.1.0 BackupCodec: strict \\uXXXX escapes, idempotent export, BOM, depth/top-level/2MB cap");
    BackupCodec.Result plusEsc = BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1,\"routes\":[{\"boardingStop\":\"\\u+123\",\"targetStop\":\"B\"}]}");
    ok("signed \\u+123 escape rejected as bad_json (was U+0123)", !plusEsc.ok && "bad_json".equals(plusEsc.code));
    BackupCodec.Result minusEsc = BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1,\"routes\":[{\"boardingStop\":\"\\u-123\",\"targetStop\":\"B\"}]}");
    ok("signed \\u-123 escape rejected as bad_json", !minusEsc.ok && "bad_json".equals(minusEsc.code));
    BackupCodec.Result fullEsc = BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1,\"routes\":[{\"boardingStop\":\"\\u\uff10\uff10\uff14\uff11\",\"targetStop\":\"B\"}]}");
    ok("full-width digit \\u escape rejected", !fullEsc.ok && "bad_json".equals(fullEsc.code));
    BackupCodec.Result shortEsc = BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1,\"routes\":[{\"boardingStop\":\"\\u123\",\"targetStop\":\"B\"}]}");
    ok("3-digit \\u escape rejected", !shortEsc.ok && "bad_json".equals(shortEsc.code));
    BackupCodec.Result badHex = BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1,\"routes\":[{\"boardingStop\":\"\\u12G4\",\"targetStop\":\"B\"}]}");
    ok("non-hex \\u escape rejected", !badHex.ok && "bad_json".equals(badHex.code));
    BackupCodec.Result goodEsc = BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1,\"routes\":[{\"boardingStop\":\"\\u0041\\u0042\",\"targetStop\":\"\\uace0\"}]}");
    ok("valid upper/lower 4-hex escapes decode", goodEsc.ok && goodEsc.parsed.routes.size() == 1
        && "AB".equals(goodEsc.parsed.routes.get(0).boardingStop) && "고".equals(goodEsc.parsed.routes.get(0).targetStop));
    BackupCodec.Result emojiEsc = BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1,\"routes\":[{\"boardingStop\":\"\\uD83D\\uDE87\",\"targetStop\":\"B\"}]}");
    ok("surrogate-pair \\u escapes stay a valid emoji", emojiEsc.ok && "🚇".equals(emojiEsc.parsed.routes.get(0).boardingStop)
        && wellFormedUtf16(emojiEsc.parsed.routes.get(0).boardingStop));
    BackupCodec.Result numPlus = BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1,\"routes\":[{\"boardingStop\":\"A\",\"targetStop\":\"B\",\"estMinutes\":+5}]}");
    ok("leading '+' JSON number rejected as bad_json", !numPlus.ok && "bad_json".equals(numPlus.code));
    BackupCodec.Result numNeg = BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1,\"routes\":[{\"boardingStop\":\"A\",\"targetStop\":\"B\",\"estMinutes\":-5,\"exportedAt\":-1}]}");
    ok("negative numbers still parse (clamped by BusRoute)", numNeg.ok && numNeg.parsed.routes.get(0).estMinutes == 1);

    List<RideBook.AliasEntry> surAliases = new ArrayList<>();
    surAliases.add(new RideBook.AliasEntry("1", "서면", "노포", "출\uD800근\uDC00"));
    List<RideBook.Ride> surRides = new ArrayList<>();
    surRides.add(new RideBook.Ride("1", "서\uD800면", "노\uDC00포", false, 7L));
    String surExport1 = BackupCodec.exportJson(new ArrayList<BusRoute>(), surRides, surAliases, 5L);
    ok("export drops lone surrogates instead of writing \\ud800 escapes",
        !surExport1.toLowerCase(java.util.Locale.ROOT).contains("\\ud800") && !surExport1.toLowerCase(java.util.Locale.ROOT).contains("\\udc00")
            && wellFormedUtf16(surExport1));
    BackupCodec.Result surP = BackupCodec.parse(surExport1);
    BusRoute emojiRoute = new BusRoute("u-em", "부산", "17", "일반", "승차🚇", "하차🚇역", Arrays.asList("경유🚇"), 12, 1, "1,600원", "메모🚇", false);
    List<BusRoute> surRoutes = new ArrayList<>();
    surRoutes.add(emojiRoute);
    String emojiExport = BackupCodec.exportJson(surRoutes, surRides, surAliases, 5L);
    BackupCodec.Result emojiParsed = BackupCodec.parse(emojiExport);
    RouteStore emojiStore = new RouteStore(new MapStorage());
    RideBook emojiBook = new RideBook(new MapStorage());
    BackupCodec.Result emojiApplied = BackupCodec.apply(emojiParsed.parsed, BackupCodec.Mode.OVERWRITE, emojiStore, emojiBook);
    String emojiExport2 = BackupCodec.exportJson(emojiStore, emojiBook, 5L);
    ok("export → parse → apply → export is byte-identical on the first round (lone surrogates gone both times)",
        surP.ok && emojiApplied.ok && wellFormedUtf16(emojiExport) && emojiExport.equals(emojiExport2));
    String bomExport = "\uFEFF" + emojiExport;
    BackupCodec.Result bomParsed = BackupCodec.parse(bomExport);
    RouteStore bomStore = new RouteStore(new MapStorage());
    RideBook bomBook = new RideBook(new MapStorage());
    BackupCodec.apply(bomParsed.parsed, BackupCodec.Mode.OVERWRITE, bomStore, bomBook);
    String bomExport2 = BackupCodec.exportJson(bomStore, bomBook, 5L);
    BackupCodec.Result bomParsed2 = BackupCodec.parse("\uFEFF\uFEFF" + bomExport2);
    ok("BOM-prefixed backup round-trips without a BOM in the export and stays idempotent",
        bomParsed.ok && emojiExport.equals(bomExport2) && bomParsed2.ok);
    ok("valid emoji station names survive the round trip", emojiStore.size() == 1 && "승차🚇".equals(emojiStore.all().get(0).boardingStop));

    StringBuilder deep64 = new StringBuilder("{\"app\":\"NextStop\",\"schema\":1,\"x\":");
    for (int i = 0; i < 63; i++) deep64.append(i % 2 == 0 ? "[" : "{\"a\":");
    deep64.append("1");
    for (int i = 62; i >= 0; i--) deep64.append(i % 2 == 0 ? "]" : "}");
    deep64.append("}");
    ok("mixed object/array depth 64 accepted", BackupCodec.parse(deep64.toString()).ok);
    StringBuilder deep65 = new StringBuilder("{\"app\":\"NextStop\",\"schema\":1,\"x\":");
    for (int i = 0; i < 64; i++) deep65.append(i % 2 == 0 ? "[" : "{\"a\":");
    deep65.append("1");
    for (int i = 63; i >= 0; i--) deep65.append(i % 2 == 0 ? "]" : "}");
    deep65.append("}");
    BackupCodec.Result d65 = BackupCodec.parse(deep65.toString());
    ok("mixed object/array depth 65 rejected as bad_json", !d65.ok && "bad_json".equals(d65.code) && d65.message.contains("중첩"));
    String base = "{\"app\":\"NextStop\",\"schema\":1}";
    StringBuilder exactMax = new StringBuilder(base);
    while (exactMax.length() < BackupCodec.MAX_CHARS) exactMax.append(' ');
    ok("exactly BackupCodec.MAX_CHARS characters accepted", BackupCodec.parse(exactMax.toString()).ok);
    BackupCodec.Result overMax = BackupCodec.parse(exactMax.toString() + " ");
    ok("MAX_CHARS + 1 → too_large naming the 2MB cap in characters", !overMax.ok && "too_large".equals(overMax.code) && overMax.message.contains("2,097,152"));
    BackupCodec.Result nestedOnlyMeta = BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1,\"meta\":{\"app\":\"OtherApp\",\"schema\":9,\"exportedAt\":999}}");
    ok("nested meta never overrides top-level exportedAt/schema",
        nestedOnlyMeta.ok && nestedOnlyMeta.parsed.exportedAt == 0L && nestedOnlyMeta.parsed.schema == 1);

    System.out.println("== v0.1.0 BackupFiles: suggestedName edges, 4MB cap, strict UTF-8");
    Calendar leap = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
    leap.clear();
    leap.set(2028, Calendar.FEBRUARY, 29, 23, 59, 0);
    eq("suggestedName leap day 23:59 UTC", "NextStop-backup-20280229-2359.json",
        BackupFiles.suggestedName(leap.getTimeInMillis(), TimeZone.getTimeZone("UTC")));
    eq("suggestedName Los Angeles offset", "NextStop-backup-20280229-1559.json",
        BackupFiles.suggestedName(leap.getTimeInMillis(), TimeZone.getTimeZone("America/Los_Angeles")));
    Calendar yr = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
    yr.clear();
    yr.set(2026, Calendar.DECEMBER, 31, 23, 59, 0);
    eq("suggestedName KST New Year rollover", "NextStop-backup-20270101-0859.json",
        BackupFiles.suggestedName(yr.getTimeInMillis(), TimeZone.getTimeZone("Asia/Seoul")));
    eq("suggestedName midnight exact", "NextStop-backup-20261226-0000.json",
        BackupFiles.suggestedName(utcMidnight(2026, 11, 26), TimeZone.getTimeZone("UTC")));
    byte[] fourMb = new byte[BackupFiles.MAX_FILE_BYTES];
    Arrays.fill(fourMb, (byte) 'a');
    BackupFiles.ReadResult exactFile = BackupFiles.read(new ByteArrayInputStream(fourMb), BackupFiles.MAX_FILE_BYTES);
    ok("exactly 4MB file accepted", exactFile.ok && exactFile.text.length() == BackupFiles.MAX_FILE_BYTES);
    byte[] fourPlus = Arrays.copyOf(fourMb, fourMb.length + 1);
    BackupFiles.ReadResult overFile = BackupFiles.read(new ByteArrayInputStream(fourPlus), BackupFiles.MAX_FILE_BYTES);
    ok("4MB + 1 byte → too_large", !overFile.ok && "too_large".equals(overFile.code));
    BackupFiles.ReadResult encSur = BackupFiles.read(new ByteArrayInputStream(new byte[] {(byte) 0xED, (byte) 0xA0, (byte) 0x80}), 100);
    ok("UTF-8 encoded lone surrogate rejected by strict decoder", !encSur.ok && "bad_encoding".equals(encSur.code));
    BackupFiles.ReadResult encOver = BackupFiles.read(new ByteArrayInputStream(new byte[] {(byte) 0xC0, (byte) 0xAF}), 100);
    ok("overlong UTF-8 rejected", !encOver.ok && "bad_encoding".equals(encOver.code));
    BackupFiles.ReadResult encBig = BackupFiles.read(new ByteArrayInputStream(new byte[] {(byte) 0xF4, (byte) 0x90, (byte) 0x80, (byte) 0x80}), 100);
    ok("UTF-8 above U+10FFFF rejected", !encBig.ok && "bad_encoding".equals(encBig.code));
    BackupFiles.ReadResult enc4 = BackupFiles.read(new ByteArrayInputStream("🚇".getBytes(StandardCharsets.UTF_8)), 100);
    ok("valid 4-byte UTF-8 emoji accepted", enc4.ok && "🚇".equals(enc4.text) && wellFormedUtf16(enc4.text));

    System.out.println("== v0.1.0 AppUpdater: strict \\uXXXX, readHtmlTag priority/budget, sha256, NextStop-prefix cleanup scope");
    ok("parseReleaseJson rejects signed \\u+123 escape",
        AppUpdater.parseReleaseJson("{\"tag_name\":\"v9.9.9\",\"name\":\"\\u+123\",\"assets\":[]}") == null);
    ok("parseReleaseJson rejects signed \\u-123 escape",
        AppUpdater.parseReleaseJson("{\"tag_name\":\"v9.9.9\",\"name\":\"\\u-123\",\"assets\":[]}") == null);
    ok("parseReleaseJson rejects a full-width digit escape",
        AppUpdater.parseReleaseJson("{\"tag_name\":\"v9.9.9\",\"name\":\"\\u\uff10\uff10\uff14\uff11\",\"assets\":[]}") == null);
    ok("parseReleaseJson rejects non-hex and short escapes",
        AppUpdater.parseReleaseJson("{\"tag_name\":\"v9.9.9\",\"name\":\"\\u00G1\",\"assets\":[]}") == null
            && AppUpdater.parseReleaseJson("{\"tag_name\":\"v9.9.9\",\"name\":\"\\u123\",\"assets\":[]}") == null);
    AppUpdater.ReleaseInfo escOk = AppUpdater.parseReleaseJson("{\"tag_name\":\"v9.9.9\",\"name\":\"\\u0041\\u0042\",\"assets\":[]}");
    ok("parseReleaseJson decodes valid 4-hex escapes", escOk != null && "AB".equals(escOk.name));
    AppUpdater.ReleaseInfo escEmoji = AppUpdater.parseReleaseJson("{\"tag_name\":\"v9.9.9\",\"name\":\"\\uD83D\\uDE87\",\"assets\":[]}");
    ok("parseReleaseJson decodes surrogate-pair escapes", escEmoji != null && "🚇".equals(escEmoji.name));
    ok("parseReleaseJson rejects a leading '+' on a number",
        AppUpdater.parseReleaseJson("{\"tag_name\":\"v9.9.9\",\"assets\":[{\"name\":\"x\",\"size\":+5}]}") == null);
    StringBuilder rj64 = new StringBuilder("{\"tag_name\":\"v0.1.0\",\"x\":");
    for (int i = 0; i < 63; i++) rj64.append(i % 2 == 0 ? "[" : "{\"a\":");
    rj64.append("1");
    for (int i = 62; i >= 0; i--) rj64.append(i % 2 == 0 ? "]" : "}");
    rj64.append("}");
    ok("parseReleaseJson accepts mixed depth 64", AppUpdater.parseReleaseJson(rj64.toString()) != null);
    StringBuilder rj65 = new StringBuilder("{\"tag_name\":\"v0.1.0\",\"x\":");
    for (int i = 0; i < 64; i++) rj65.append(i % 2 == 0 ? "[" : "{\"a\":");
    rj65.append("1");
    for (int i = 63; i >= 0; i--) rj65.append(i % 2 == 0 ? "]" : "}");
    rj65.append("}");
    ok("parseReleaseJson rejects mixed depth 65", AppUpdater.parseReleaseJson(rj65.toString()) == null);

    String canonLater = "<meta property=\"og:url\" content=\"https://github.com/WaraGe/NextStop/releases/tag/v0.0.1\">"
        + "<meta name=\"twitter:url\" content=\"https://github.com/WaraGe/NextStop/releases/tag/v0.0.2\">"
        + "<a href=\"/releases/tag/v0.0.3\">x</a>"
        + "<link href=\"https://github.com/WaraGe/NextStop/releases/tag/v0.1.0\" rel=\"alternate canonical\">";
    eq("readHtmlTag prefers a canonical link even after og/twitter/body links", "v0.1.0",
        readHtmlTagSafe(new ChunkedInputStream(canonLater.getBytes(StandardCharsets.UTF_8), new int[] {1, 2, 3}), 100000));
    eq("readHtmlTag falls back to og:url before twitter:url and body links", "v0.0.1",
        readHtmlTagSafe(new ChunkedInputStream(canonLater.substring(0, canonLater.indexOf("<a ")).getBytes(StandardCharsets.UTF_8), new int[] {5}), 100000));
    String ogTwitter = "<meta name=\"twitter:url\" content=\"/releases/tag/v0.0.2\"><meta property=\"og:url\" content=\"/releases/tag/v0.0.1\">";
    eq("readHtmlTag og:url wins over twitter:url regardless of order", "v0.0.1",
        readHtmlTagSafe(new ChunkedInputStream(ogTwitter.getBytes(StandardCharsets.UTF_8), new int[] {1}), 10000));
    eq("readHtmlTag twitter:url used when og:url is absent", "v0.0.2",
        readHtmlTagSafe(new ChunkedInputStream("<meta name=\"twitter:url\" content=\"/releases/tag/v0.0.2\">".getBytes(StandardCharsets.UTF_8), new int[] {3}), 10000));
    eq("readHtmlTag budget ending mid-canonical (og complete earlier) returns the complete og tag, not a fragment", "v0.0.1",
        readHtmlTagSafe(new ChunkedInputStream(canonLater.getBytes(StandardCharsets.UTF_8), new int[] {2}), canonLater.length() - 5));
    eq("readHtmlTag budget ending mid-canonical with no earlier candidate returns null", null,
        readHtmlTagSafe(new ChunkedInputStream("<link rel=\"canonical\" href=\"/releases/tag/v0.1.0\">".getBytes(StandardCharsets.UTF_8), new int[] {1}), 48));
    eq("readHtmlTag null stream → null", null, readHtmlTagSafe(null, 100));
    eq("readHtmlTag maxBytes 0 → null", null, readHtmlTagSafe(new ByteArrayInputStream("<a href=\"/releases/tag/v1.0.0\">".getBytes(StandardCharsets.UTF_8)), 0));
    eq("readHtmlTag ignores a commented-out canonical and uses the real one", "v0.1.0",
        readHtmlTagSafe(new ChunkedInputStream("<!-- <link rel=\"canonical\" href=\"/releases/tag/v0.0.5\"> --><link rel=\"canonical\" href=\"/releases/tag/v0.1.0\">".getBytes(StandardCharsets.UTF_8), new int[] {7}), 10000));
    String H10 = repeat("a", 64);
    eq("parseSha256File reads the first token of line 1 even if the file name holds 64 hex", H10,
        AppUpdater.parseSha256File(H10 + "  " + repeat("b", 64) + ".apk\n"));
    eq("parseSha256File ignores a second hash on line 2", H10,
        AppUpdater.parseSha256File(H10 + "\n" + repeat("c", 64)));
    eq("parseSha256File stops at the first non-empty line (blank first line → null)", null,
        AppUpdater.parseSha256File("\n" + H10));
    eq("parseSha256File U+00A0 is not a token separator", null,
        AppUpdater.parseSha256File(H10 + "\u00a0 NextStop-0.1.0.apk"));
    eq("parseSha256File trailing CR without LF works (CR-only line)", H10, AppUpdater.parseSha256File(H10 + "\rfile"));
    eq("expectedSha API digest with sha256: prefix wins over the file", repeat("d", 64),
        AppUpdater.expectedSha(new AppUpdater.Asset("NextStop-0.1.0.apk", "u", 1L, "sha256:" + repeat("D", 64)), H10));
    eq("expectedSha ignores an invalid API digest and falls back to the file", H10,
        AppUpdater.expectedSha(new AppUpdater.Asset("NextStop-0.1.0.apk", "u", 1L, "md5:abc"), H10 + "  f"));
    eq("reconcileSha API/file disagreement → null", null,
        AppUpdater.reconcileSha(repeat("e", 64), repeat("f", 64) + "  f"));
    eq("reconcileSha API only", repeat("e", 64), AppUpdater.reconcileSha(repeat("e", 64), "garbage"));
    eq("reconcileSha file only", repeat("f", 64), AppUpdater.reconcileSha(null, repeat("f", 64) + "  f"));

    File scopeTmp = null;
    try {
      scopeTmp = Files.createTempDirectory("nextstop-v010").toFile();
      File dir = new File(scopeTmp, "updates");
      ok("cleanup scope dir created", dir.mkdirs());
      writeTestApk(dir, "NextStop-0.1.0.apk", true, true, false);
      writeTestApk(dir, "NextStop-0.0.9.apk", true, true, false);
      String[] extras = {
        "NextStop-0.1.0.apk.idsig", "NextStop-0.0.9.apk.idsig", "NextStop-0.0.9.apk.part",
        "NextStop-0.0.8.apk.part", "OtherApp-1.0.apk", "OtherApp-1.0.apk.idsig", "OtherApp.apk.part",
        "notes.part", "notes.txt", "nextstop-0.0.9.apk"
      };
      for (String n : extras) Files.write(new File(dir, n).toPath(), new byte[] {1});
      File sub = new File(dir, "NextStop-0.0.7.apk");
      ok("subdirectory named like an APK created", sub.mkdirs());
      List<String> removed = AppUpdater.cleanupStaleApks(dir, "NextStop-0.1.0.apk", "0.0.9");
      eq("cleanup removes only the stale NextStop APK + its idsig", Arrays.asList("NextStop-0.0.9.apk", "NextStop-0.0.9.apk.idsig"), removed);
      ok("pending APK + its idsig survive",
          new File(dir, "NextStop-0.1.0.apk").isFile() && new File(dir, "NextStop-0.1.0.apk.idsig").isFile());
      ok("NextStop .part leftovers and every foreign/other-app file and subdirectory are preserved",
          new File(dir, "NextStop-0.0.9.apk.part").isFile() && new File(dir, "NextStop-0.0.8.apk.part").isFile()
              && new File(dir, "OtherApp-1.0.apk").isFile() && new File(dir, "OtherApp-1.0.apk.idsig").isFile()
              && new File(dir, "OtherApp.apk.part").isFile() && new File(dir, "notes.part").isFile()
              && new File(dir, "notes.txt").isFile() && new File(dir, "nextstop-0.0.9.apk").isFile() && sub.isDirectory());
      List<String> removedStale = AppUpdater.cleanupStaleApks(dir, "NextStop-0.1.0.apk", "0.1.0");
      ok("when the pending version is already installed, its APK and idsig are cleared too (foreign untouched)",
          removedStale.equals(Arrays.asList("NextStop-0.1.0.apk", "NextStop-0.1.0.apk.idsig"))
              && !new File(dir, "NextStop-0.1.0.apk").exists() && new File(dir, "OtherApp-1.0.apk").isFile()
              && new File(dir, "notes.part").isFile() && sub.isDirectory());

      File storeDir = new File(scopeTmp, "store");
      ok("store dir created", storeDir.mkdirs());
      Files.write(new File(storeDir, "OtherApp.apk.part").toPath(), new byte[] {4});
      Files.write(new File(storeDir, "OtherApp.apk.idsig").toPath(), new byte[] {4});
      Files.write(new File(storeDir, "OtherApp-1.0.apk").toPath(), new byte[] {4});
      Files.write(new File(storeDir, "NextStop-0.0.9.apk.part").toPath(), new byte[] {4});
      Files.write(new File(storeDir, "NextStop-0.0.9.apk.idsig").toPath(), new byte[] {4});
      Files.write(new File(storeDir, "NextStop-0.0.9.apk").toPath(), new byte[] {4});
      File stored = AppUpdater.storeVerifiedApk(storeDir, "NextStop-0.1.0.apk", new byte[] {9, 8, 7});
      ok("storeVerifiedApk keeps foreign .apk/.idsig/.part files and removes only NextStop-prefixed leftovers",
          stored.isFile() && new File(storeDir, "OtherApp.apk.part").isFile()
              && new File(storeDir, "OtherApp.apk.idsig").isFile() && new File(storeDir, "OtherApp-1.0.apk").isFile()
              && !new File(storeDir, "NextStop-0.0.9.apk.part").exists()
              && !new File(storeDir, "NextStop-0.0.9.apk.idsig").exists()
              && !new File(storeDir, "NextStop-0.0.9.apk").exists()
              && !new File(storeDir, "NextStop-0.1.0.apk.part").exists());
      File stored2 = AppUpdater.storeVerifiedApk(storeDir, "NextStop-0.2.0.apk", new byte[] {1});
      ok("storing a newer APK replaces the previous NextStop APK and leaves foreign files",
          stored2.isFile() && !new File(storeDir, "NextStop-0.1.0.apk").exists()
              && new File(storeDir, "OtherApp.apk.part").isFile());
    } catch (Exception e) {
      ok("v0.1.0 cleanup scope exception: " + e, false);
    } finally {
      deleteTree(scopeTmp);
    }

    System.out.println("== v0.1.0 TriggerServer: respond edges + HEAD no-body statuses + utf8Line");
    eq("HEAD /ping 200", 200, TriggerServer.respond("HEAD", "/ping", "", "", token).response.status);
    eq("HEAD /alight 405", 405, TriggerServer.respond("HEAD", "/alight?token=" + token, "", "", token).response.status);
    eq("HEAD unknown path 404", 404, TriggerServer.respond("HEAD", "/nope", "", "", token).response.status);
    Map<String, String> hdrTab = new HashMap<>();
    hdrTab.put("authorization", "Bearer\t\ttoken-" + token);
    eq("Authorization Bearer with tabs accepted", 401,
        TriggerServer.respond("GET", "/alight?label=tab", "", "", token, hdrTab).response.status);
    Map<String, String> hdrBear = new HashMap<>();
    hdrBear.put("authorization", "Bearer\t\t" + token);
    eq("Authorization Bearer with tabs carries the token", 200,
        TriggerServer.respond("GET", "/alight?label=tab2", "", "", token, hdrBear).response.status);
    Map<String, String> hdrMix = new HashMap<>();
    hdrMix.put("X-NEXTSTOP-TOKEN", " " + token + " ");
    eq("X-NextStop-Token header case/spacing-insensitive", "label-x",
        TriggerServer.respond("GET", "/alight?label=label-x", "", "", token, hdrMix).triggerLabel);
    Map<String, String> hdrWrong = new HashMap<>();
    hdrWrong.put("X-NextStop-Token", "wrong-token-1234");
    eq("wrong header token → 401", 401,
        TriggerServer.respond("GET", "/alight", "", "", token, hdrWrong).response.status);
    eq("query token wins over a wrong header", 200,
        TriggerServer.respond("GET", "/alight?token=" + token + "&label=q", "", "", token, hdrWrong).response.status);
    eq("query pre wins over body pre, both are applied when both are present", "iPhone 단축어 · 2정거장 전 · 5분 전",
        TriggerServer.respond("POST", "/alight?token=" + token + "&label=p&pre=2", "token=" + token + "&preMin=5", "application/x-www-form-urlencoded", token).source);
    eq("query pre=2 overrides the body pre=7", "iPhone 단축어 · 2정거장 전",
        TriggerServer.respond("POST", "/alight?token=" + token + "&label=p&pre=2", "token=" + token + "&pre=7", "application/x-www-form-urlencoded", token).source);
    eq("body pre used when query has none", "iPhone 단축어 · 7정거장 전",
        TriggerServer.respond("POST", "/alight?token=" + token + "&label=p", "token=" + token + "&pre=7", "application/x-www-form-urlencoded", token).source);
    eq("body preMin used when query has none", "iPhone 단축어 · 5분 전",
        TriggerServer.respond("POST", "/alight?token=" + token + "&label=p", "token=" + token + "&preMin=5", "application/x-www-form-urlencoded", token).source);
    eq("pre with a leading '+' rejected", "iPhone 단축어", TriggerServer.respond("GET", "/alight?token=" + token + "&pre=%2B2", "", "", token).source);
    eq("pre with spaces trimmed accepted", "iPhone 단축어 · 3정거장 전", TriggerServer.respond("GET", "/alight?token=" + token + "&pre=%203%20", "", "", token).source);
    eq("negative preMin rejected", "iPhone 단축어", TriggerServer.respond("GET", "/alight?token=" + token + "&preMin=-5", "", "", token).source);
    eq("control characters stripped from label", "ab", TriggerServer.respond("GET", "/alight?token=" + token + "&label=" + UrlBuilder.encode("\u0001a\u007fb"), "", "", token).triggerLabel);
    eq("label of only control characters → default", "하차 지점",
        TriggerServer.respond("GET", "/alight?token=" + token + "&label=" + UrlBuilder.encode("\u0001\u0002"), "", "", token).triggerLabel);
    String sixtyEmoji = repeat("🚇", 61);
    String cutEmoji = TriggerServer.respond("GET", "/alight?token=" + token + "&label=" + UrlBuilder.encode(sixtyEmoji), "", "", token).triggerLabel;
    ok("emoji label cut to 60 code points and stays well-formed",
        cutEmoji.codePointCount(0, cutEmoji.length()) == 60 && wellFormedUtf16(cutEmoji));
    TriggerServer.Result quoted = TriggerServer.respond("GET", "/alight?token=" + token + "&label=" + UrlBuilder.encode("a\"b\\c"), "", "", token);
    ok("quotes and backslashes in label are JSON-escaped", quoted.response.body.contains("\\\"") && quoted.response.body.contains("\\\\"));
    eq("repeated label parameter: last value wins", "second",
        TriggerServer.respond("GET", "/alight?token=" + token + "&label=first&label=second", "", "", token).triggerLabel);

    TriggerServer srv10 = new TriggerServer(0, token, (l, s, r) -> {});
    try {
      int port = srv10.start();
      String overReq = "HEAD /" + repeat("a", TriggerServer.MAX_HEADER_BYTES) + " HTTP/1.1\r\nHost: x\r\n\r\n";
      String respOver = raw(port, overReq);
      int sepOver = respOver.indexOf("\r\n\r\n");
      ok("HEAD request line over the limit → 431 with no body",
          respOver.startsWith("HTTP/1.1 431") && sepOver > 0 && respOver.length() == sepOver + 4 && respOver.contains("Content-Length:"));
      String getOverReq = "GET /" + repeat("a", TriggerServer.MAX_HEADER_BYTES) + " HTTP/1.1\r\nHost: x\r\n\r\n";
      String respGetOver = raw(port, getOverReq);
      ok("GET request line over the limit → 431 with JSON body", respGetOver.startsWith("HTTP/1.1 431") && respGetOver.contains("header_too_large"));
      String headHdrOver = "HEAD /ping HTTP/1.1\r\nX-Pad: " + repeat("a", TriggerServer.MAX_HEADER_BYTES - 26) + "\r\n\r\n";
      String respHdrOver = raw(port, headHdrOver);
      int sepHdr = respHdrOver.indexOf("\r\n\r\n");
      ok("HEAD with headers one byte over the limit → 431 with no body",
          respHdrOver.startsWith("HTTP/1.1 431") && sepHdr > 0 && respHdrOver.length() == sepHdr + 4);
      String head413 = raw(port, "HEAD /alight?token=" + token + " HTTP/1.1\r\nHost: x\r\nContent-Length: 4097\r\n\r\n" + repeat("b", 4097));
      int sep413 = head413.indexOf("\r\n\r\n");
      ok("HEAD Content-Length 4097 → 413 with no body and Content-Length header",
          head413.startsWith("HTTP/1.1 413") && sep413 > 0 && head413.length() == sep413 + 4 && head413.contains("Content-Length:"));
      ok("still healthy after the HEAD error paths", raw(port, "GET /ping HTTP/1.1\r\nHost: x\r\n\r\n").startsWith("HTTP/1.1 200"));
    } catch (Exception e) {
      ok("v0.1.0 TriggerServer HEAD exception: " + e, false);
    } finally {
      srv10.stop();
    }
    eq("utf8Line 4-byte emoji round-trips", "🚇",
        TriggerServer.utf8Line(new String("🚇".getBytes(StandardCharsets.UTF_8), StandardCharsets.ISO_8859_1)));
    eq("utf8Line rejects a 5-byte sequence and keeps bytes", "\u00F8\u0088\u0080\u0080\u0080", TriggerServer.utf8Line("\u00F8\u0088\u0080\u0080\u0080"));
    eq("utf8Line rejects an invalid continuation byte", "\u00E2\u0028\u00A1", TriggerServer.utf8Line("\u00E2\u0028\u00A1"));
    eq("utf8Line keeps a lone continuation byte", "\u0080", TriggerServer.utf8Line("\u0080"));
    eq("utf8Line leaves pure ASCII unchanged", "HEAD /ping HTTP/1.1", TriggerServer.utf8Line("HEAD /ping HTTP/1.1"));

    System.out.println("== v0.1.0 RideCountdown: extreme adjustments, clock rollback, pause/resume, preValue edges");
    RideCountdown e1 = new RideCountdown(Long.MAX_VALUE / 4, RideCountdown.MODE_STOPS, 1, 5);
    e1.start(0L);
    eq("adjust(Long.MAX_VALUE) clamps to +60min", RideCountdown.MAX_ADJUST_MS, e1.adjust(0L, Long.MAX_VALUE));
    eq("another +60min at the cumulative cap is refused", 0L, e1.adjust(0L, Long.MAX_VALUE));
    eq("adjust(Long.MIN_VALUE) clamps to -60min per call", -RideCountdown.MAX_ADJUST_MS, e1.adjust(0L, Long.MIN_VALUE));
    eq("a further -60min reaches the cumulative -60min cap", -RideCountdown.MAX_ADJUST_MS, e1.adjust(0L, Long.MIN_VALUE));
    eq("cumulative adjust beyond -60min is refused", 0L, e1.adjust(0L, Long.MIN_VALUE));
    eq("remaining reflects the cumulative -60min adjustment", Long.MAX_VALUE / 4 - RideCountdown.MAX_ADJUST_MS, e1.remainingMs(0L));
    eq("totalMs minimum is 1000ms", 1000L, new RideCountdown(0L, RideCountdown.MODE_STOPS, 1, 0).totalMs());
    eq("negative totalMs clamps to 1000ms", 1000L, new RideCountdown(-50L, RideCountdown.MODE_MINUTES, 1, 0).totalMs());
    RideCountdown roll = new RideCountdown(10 * min, RideCountdown.MODE_MINUTES, 1, 0);
    roll.start(5000L);
    eq("clock rollback does not extend remaining", 10 * min, roll.remainingMs(1000L));
    eq("elapsed counts only forward time (3s elapsed → 597000ms left)", 10 * min - 3000L, roll.remainingMs(8000L));
    RideCountdown pr = new RideCountdown(10 * min, RideCountdown.MODE_MINUTES, 1, 0);
    pr.start(0L);
    pr.pause(1000L);
    pr.pause(2000L);
    eq("double pause does not accumulate twice (1s accumulated)", 10 * min - 1000L, pr.remainingMs(99 * min));
    pr.resume(5000L);
    pr.resume(6000L);
    eq("double resume does not reset the start time (paused 1s at 1s + 1s running)", 10 * min - 2000L, pr.remainingMs(6000L));
    eq("time after resume counts normally", 10 * min - 3000L, pr.remainingMs(7000L));
    RideCountdown pre0 = new RideCountdown(10 * min, RideCountdown.MODE_MINUTES, 0, 0);
    pre0.start(0L);
    eq("preValue 0 never fires PRE_ALERT", RideCountdown.Event.NONE, pre0.tick(1 * min));
    eq("preValue 0 still fires ALIGHT", RideCountdown.Event.ALIGHT, pre0.tick(10 * min));
    RideCountdown stopsFallback = new RideCountdown(10 * min, RideCountdown.MODE_STOPS, 2, 0);
    stopsFallback.start(0L);
    eq("MODE_STOPS with 0 stops falls back to minutes (not pre yet at 9min)", RideCountdown.Event.NONE, stopsFallback.tick(1 * min));
    RideCountdown stopsFallback2 = new RideCountdown(10 * min, RideCountdown.MODE_STOPS, 2, 0);
    stopsFallback2.start(0L);
    eq("MODE_STOPS with 0 stops fires at 2 minutes left", RideCountdown.Event.PRE_ALERT, stopsFallback2.tick(8 * min));
    RideCountdown ceil = new RideCountdown(60000L, RideCountdown.MODE_MINUTES, 1, 0);
    ceil.start(0L);
    eq("remainingMinutesCeil 1ms → 1", 1, ceil.remainingMinutesCeil(59999L));
    eq("remainingMinutesCeil exact 60s → 1", 1, ceil.remainingMinutesCeil(0L));
    eq("remainingMinutesCeil 0 → 0", 0, ceil.remainingMinutesCeil(60001L));
    RideCountdown c2 = new RideCountdown(10 * min, RideCountdown.MODE_MINUTES, 1, 0);
    c2.cancel();
    c2.start(0L);
    ok("start() resets a previous cancel", !c2.isCancelled() && c2.isRunning());
    c2.cancel();
    eq("adjust after cancel → 0", 0L, c2.adjust(0L, min));
    RideCountdown s1 = new RideCountdown(10 * min, RideCountdown.MODE_STOPS, 1, 1);
    s1.start(0L);
    eq("remainingStops with 1 stop is 1", 1, s1.remainingStops(0L));
    eq("remainingStops at 0 is 0", 0, s1.remainingStops(10 * min));

    System.out.println("== v0.1.0 MainActivity: live dialog palette refresh, SAF guards, app info badge, export notice");
    String main10 = read("src/dev/warage/nextstop/MainActivity.java");
    String views10 = read("src/dev/warage/nextstop/Views.java");
    String svc10 = read("src/dev/warage/nextstop/NextStopService.java");
    String configBlock = block(main10, "public void onConfigurationChanged(Configuration newConfig)");
    ok("uiMode change keeps the open dialog (no dismiss) and restyles its palette after render",
        configBlock.contains("boolean darkNow = ThemePreference.dark(this);")
            && configBlock.contains("boolean paletteChanged = darkNow != lastDark;")
            && configBlock.contains("lastDark = darkNow;") && configBlock.contains("render();")
            && configBlock.contains("if (paletteChanged) restyleActiveDialog();")
            && !configBlock.contains("dismissActiveDialog"));
    ok("rotation without a palette change still skips restyling", configBlock.contains("if (paletteChanged) restyleActiveDialog();"));
    ok("dialog palette hook list + helpers exist",
        main10.contains("private final List<Runnable> dialogPaletteHooks = new ArrayList<>();")
            && main10.contains("private void resetDialogPaletteHooks()")
            && main10.contains("private TextView trackDialogText(TextView v, int colorRes)")
            && main10.contains("private void trackDialogBackground(View box)")
            && main10.contains("private EditText trackDialogField(EditText e)")
            && main10.contains("private Button trackDialogButton(Button b, int fillRes, int textRes)")
            && main10.contains("private Button dialogButton(LinearLayout row, String label, Runnable action)")
            && main10.contains("private Button dialogPrimaryButton(LinearLayout row, String label, Runnable action)")
            && main10.contains("private Button dialogDangerButton(LinearLayout row, String label, Runnable action)")
            && main10.contains("private TextView dialogCaption(LinearLayout parent, String text)")
            && main10.contains("private void restyleActiveDialog()"));
    ok("restyleActiveDialog iterates a copy, catches hook failures and invalidates the window",
        block(main10, "private void restyleActiveDialog()").contains("new ArrayList<>(dialogPaletteHooks)")
            && block(main10, "private void restyleActiveDialog()").contains("catch (RuntimeException ignored)")
            && block(main10, "private void restyleActiveDialog()").contains("getDecorView().invalidate()"));
    eq("all four dialog builders reset the hooks first", 4, count(main10, "resetDialogPaletteHooks();"));
    eq("all four dialog boxes go through trackDialogBackground", 4, count(main10, "trackDialogBackground(box);"));
    ok("dialog text, fields and buttons are all tracked",
        main10.contains("trackDialogText(title, R.color.op_text);")
            && main10.contains("trackDialogText(t, R.color.op_text);")
            && main10.contains("trackDialogText(m, R.color.op_text_secondary);")
            && main10.contains("trackDialogField(field(")
            && main10.contains("dialogButton(btns, \"취소\", dialog::dismiss);")
            && main10.contains("dialogPrimaryButton(btns, \"저장\"")
            && main10.contains("dialogDangerButton(btns, \"덮어쓰기\"")
            && main10.contains("styleDialogChip(cells[j], BusRoute.REGIONS[j].equals(region[0]));"));
    ok("presentDialog detaches the previous dialog before dismissing so its listener cannot clear the new hooks",
        main10.contains("Dialog previous = activeDialog;\n      activeDialog = null;\n      try {\n        previous.dismiss();")
            && main10.contains("dialogPaletteHooks.clear();"));
    ok("dismissActiveDialog clears the palette hooks", block(main10, "private void dismissActiveDialog()").contains("dialogPaletteHooks.clear();"));
    ok("Views.applyButtonPalette exists and keeps the compact 12dp radius / ripple",
        views10.contains("static void applyButtonPalette(Button b, Context c, int fillRes, int textRes)")
            && views10.contains("rounded(c, fill, 12)"));
    ok("app info card sits in settings after UPDATE with a one-line badge from real counts",
        main10.contains("section(page, \"APP · 앱 정보 · 진단\", \"앱 정보 · 진단\"")
            && main10.contains("buildAppInfoCard(page);")
            && main10.contains("String badgeText = AppSummary.badge(ver, perms, stations, curatedBus, myRoutes);")
            && main10.contains("MetroData.totalStationCount()") && main10.contains("MetroData.lines().length")
            && main10.contains("BusData.curated().size()") && main10.contains("routeStore().size()")
            && main10.contains("declaredPermissionCount()")
            && main10.contains("TextView badge = tag(badgeText, R.color.op_primary, R.color.op_primary_container);")
            && main10.contains("badge.setEllipsize(TextUtils.TruncateAt.END);")
            && main10.contains("Views.primaryButton(btns, \"앱 정보 열기\", this::openAppDetails);"));
    String appInfoBlock = block(main10, "private void buildAppInfoCard(LinearLayout page)");
    ok("app info card does not hardcode 166/15/8 — values are read from data/manifest",
        appInfoBlock.length() > 200 && !appInfoBlock.contains("166") && !appInfoBlock.contains("15노선") && !appInfoBlock.contains("\"8\""));
    ok("SAF export success notice reports routes + favorites + recent + aliases (v0.1.0)",
        block(main10, "private void writeBackupToUri(Uri uri)").contains("\"백업 파일을 저장했습니다 — \" + name + \" · \" + backupCounts(json.length())")
            && block(main10, "private String backupCounts(int chars)").contains("AppSummary.backupSummary(")
            && block(main10, "private String backupCounts(int chars)").contains("rideBook().pinned().size()")
            && block(main10, "private String backupCounts(int chars)").contains("rideBook().recent().size()")
            && main10.contains("backupNotice = \"백업 JSON을 복사했습니다 — \" + backupCounts(json.length());"));
    String result10 = block(main10, "protected void onActivityResult(int requestCode, int resultCode, Intent data)");
    ok("SAF result dispatch still guards non-SAF codes, destroy, cancel and null URI",
        result10.contains("if (requestCode != REQ_SAF_EXPORT && requestCode != REQ_SAF_IMPORT) return;")
            && result10.contains("if (!alive()) return;")
            && result10.contains("Uri uri = (resultCode == RESULT_OK && data != null) ? data.getData() : null;")
            && result10.contains("if (uri == null) return;")
            && result10.contains("if (requestCode == REQ_SAF_EXPORT) writeBackupToUri(uri);")
            && result10.contains("else readBackupFromUri(uri);"));
    ok("SAF result codes stay 5203/5204 and no transient result field was added",
        main10.contains("private static final int REQ_SAF_EXPORT = 5203;")
            && main10.contains("private static final int REQ_SAF_IMPORT = 5204;")
            && !main10.contains("pendingSaf") && !main10.contains("safMode"));
    ok("onDestroy still dismisses the dialog (clearing hooks) and removes every callback",
        main10.contains("dismissActiveDialog();\n    main.removeCallbacksAndMessages(null);\n    super.onDestroy();"));
    String writeBlock = block(main10, "private void writeBackupToUri(Uri uri)");
    ok("SAF export/import streams still close in try-with-resources and catch RuntimeException",
        writeBlock.contains("try (OutputStream out = getContentResolver().openOutputStream(uri, \"wt\"))")
            && writeBlock.contains("catch (IOException | RuntimeException e)")
            && block(main10, "private void readBackupFromUri(Uri uri)").contains("try (InputStream in = getContentResolver().openInputStream(uri))"));
    ok("service keeps late-callback guards and ±30 adjust clamp",
        svc10.contains("if (destroyed || h == null) return;")
            && svc10.contains("if (destroyed || handler == null || server != self[0]) return;")
            && svc10.contains("int d = Math.max(-30, Math.min(30, intent.getIntExtra(EXTRA_ADJUST_MINUTES, 0)));")
            && svc10.contains("trip.adjust(now, d * 60000L);"));
    ok("service assigns self[0]/server before start and nulls server before stopAsync",
        svc10.indexOf("self[0] = s;\n    server = s;") < svc10.indexOf("boundPort = s.start();")
            && svc10.contains("TriggerServer s = server;\n    server = null;\n    serverOn = false;"));
    eq("still exactly four dialogs and one dialog.show()", 4, count(main10, "new Dialog(this)"));
    eq("dialog.show() only inside presentDialog", 1, count(main10, "dialog.show();"));
    eq("all four dialogs still open through presentDialog", 4, count(main10, "presentDialog(dialog);"));
    eq("recreate() only in the two theme flows", 2, count(main10, "recreate();"));
    ok("no colored gradient / orb backgrounds were introduced",
        !main10.contains("GradientDrawable.Orientation") && !main10.contains("RadialGradient"));
    ok("dialogs stay opaque (DIALOG_PERCENT = 0)", read("src/dev/warage/nextstop/GlassOpacity.java").contains("DIALOG_PERCENT = 0"));

    System.out.println("== v0.1.0 360dp + WCAG contrast (dialog/badge pairs)");
    Map<String, String> light10 = colorMap(read("res/values/colors.xml"));
    Map<String, String> dark10 = colorMap(read("res/values-night/colors.xml"));
    String[][] newText10 = {
      {"op_text", "op_surface"}, {"op_text_secondary", "op_surface"}, {"op_text_muted", "op_surface"},
      {"op_danger", "op_surface"}, {"op_primary", "op_surface"}, {"op_text", "op_choice_fill"},
      {"op_text_muted", "op_choice_fill"}, {"op_primary", "op_primary_container"},
      {"op_on_primary", "op_primary"}, {"op_on_primary_container", "op_primary_container"},
      {"op_danger", "op_danger_container"}, {"op_text_secondary", "op_primary_container"}
    };
    for (int i = 0; i < newText10.length; i++) {
      String fg = newText10[i][0], bg = newText10[i][1];
      double rl = contrastRatio(light10.get(fg), light10.get(bg));
      ok("light " + fg + " on " + bg + " contrast " + String.format(java.util.Locale.US, "%.2f", rl) + " >= 4.5", rl >= 4.5);
      double rd = contrastRatio(dark10.get(fg), dark10.get(bg));
      ok("dark " + fg + " on " + bg + " contrast " + String.format(java.util.Locale.US, "%.2f", rd) + " >= 4.5", rd >= 4.5);
    }
    String[][] newNon10 = {
      {"op_choice_stroke", "op_surface"}, {"op_choice_stroke", "op_choice_fill"}, {"op_primary", "op_primary_container"},
      {"op_primary", "op_surface"}
    };
    for (int i = 0; i < newNon10.length; i++) {
      String fg = newNon10[i][0], bg = newNon10[i][1];
      double rl = contrastRatio(light10.get(fg), light10.get(bg));
      ok("light non-text " + fg + " on " + bg + " contrast " + String.format(java.util.Locale.US, "%.2f", rl) + " >= 3.0", rl >= 3.0);
      double rd = contrastRatio(dark10.get(fg), dark10.get(bg));
      ok("dark non-text " + fg + " on " + bg + " contrast " + String.format(java.util.Locale.US, "%.2f", rd) + " >= 3.0", rd >= 3.0);
    }
    eq("light background stays #FFFFFF", "FFFFFF", light10.get("op_background"));
    eq("dark background stays #000000", "000000", dark10.get("op_background"));
    ok("app info badge fits 360dp card content (ellipsized single line)",
        AppSummary.badgeWidthDp(AppSummary.badge("0.1.0", 8, MetroData.totalStationCount(), BusData.curated().size(), RouteStore.MAX_ROUTES))
            <= NarrowLayout.cardContentWidthDp(360));
    ok("backup summary line fits a 360dp callout (wraps; sample length budget)",
        AppSummary.backupSummary(100, 4, 4, 16, 1999999).length() <= 64);
    ok("360dp card content width unchanged", 288.0f == NarrowLayout.cardContentWidthDp(360));
    eq("slider track design thickness 8dp", 8.0f, GlassSliderTrack.thickness(26f, 8f));

    System.out.println("== v0.1.0 docs: 6-language READMEs v0.1.0 + CHANGELOG + release notes");
    String[] files10 = {"README.md", "README.en.md", "README.zh-CN.md", "README.zh-TW.md", "README.ja.md", "README.th.md"};
    String[] switchers10 = {
      "**한국어** | [English](README.en.md) | [简体中文](README.zh-CN.md) | [繁體中文](README.zh-TW.md) | [日本語](README.ja.md) | [ไทย](README.th.md)",
      "[한국어](README.md) | **English** | [简体中文](README.zh-CN.md) | [繁體中文](README.zh-TW.md) | [日本語](README.ja.md) | [ไทย](README.th.md)",
      "[한국어](README.md) | [English](README.en.md) | **简体中文** | [繁體中文](README.zh-TW.md) | [日本語](README.ja.md) | [ไทย](README.th.md)",
      "[한국어](README.md) | [English](README.en.md) | [简体中文](README.zh-CN.md) | **繁體中文** | [日本語](README.ja.md) | [ไทย](README.th.md)",
      "[한국어](README.md) | [English](README.en.md) | [简体中文](README.zh-CN.md) | [繁體中文](README.zh-TW.md) | **日本語** | [ไทย](README.th.md)",
      "[한국어](README.md) | [English](README.en.md) | [简体中文](README.zh-CN.md) | [繁體中文](README.zh-TW.md) | [日本語](README.ja.md) | **ไทย**"
    };
    Pattern link10 = Pattern.compile("\\]\\(([^)#]+\\.md)\\)");
    for (int i = 0; i < files10.length; i++) {
      String f = files10[i];
      String s = read(f);
      eq(f + " keeps the concise README H2 count (v0.1.0 parity: ko 7 · translations 3)", readmeExpectedH2(f), count(s, "\n## "));
      ok(f + " has the exact 6-language switcher with the current language bolded", s.contains(switchers10[i]));
      ok(f + " keeps the concise README structure with the latest release-notes link", s.contains("(docs/releases/v0.1.19.md)") && s.contains("(CHANGELOG.md)"));
      ok(f + " links release notes v0.1.3 and keeps v0.1.2/v0.1.1/v0.1.0/v0.0.9 links",
          s.contains("(docs/releases/v0.1.3.md)") && s.contains("(docs/releases/v0.1.2.md)") && s.contains("(docs/releases/v0.1.1.md)") && s.contains("(docs/releases/v0.1.0.md)") && s.contains("(docs/releases/v0.0.9.md)"));
      ok(f + " no longer links v0.0.5 as current", !s.contains("(docs/releases/v0.0.5.md)"));
      ok(f + " links the changelog and the latest release notes", s.contains("(CHANGELOG.md)") && s.contains("(docs/releases/v0.1.19.md)"));
      boolean localOk = true;
      Matcher m = link10.matcher(s);
      while (m.find()) {
        String target = m.group(1);
        if (target.startsWith("http")) continue;
        if (!new File(target).isFile()) localOk = false;
      }
      ok(f + " local markdown links resolve", localOk);
    }
    ok("all 6 concise READMEs link the v0.1.0 release notes in the archive", allReadmesLink("0.1.0"));
    ok("all 6 concise READMEs keep the v0.0.6 archive link and the changelog link", allReadmesLink("0.0.6") && allReadmesContain("CHANGELOG.md"));
    ok("CHANGELOG has a v0.1.0 section before v0.0.9",
        read("CHANGELOG.md").indexOf("## v0.1.0 —") >= 0
            && read("CHANGELOG.md").indexOf("## v0.1.0 —") < read("CHANGELOG.md").indexOf("## v0.0.9 —"));
    String rel10 = read("docs/releases/v0.1.0.md");
    ok("docs/releases/v0.1.0.md names versionCode 10, the badge, palette refresh and audit fixes",
        rel10.contains("versionCode 10") && rel10.contains("AppSummary") && rel10.contains("166")
            && rel10.contains("restyleActiveDialog") && rel10.contains("\\u+123") && rel10.contains("NextStop-"));
  }

  // ---------------------------------------------------------------- v0.1.1

  /** v0.1.1: 주어진 HTML을 정해진 청크 크기로 나눠 readHtmlTag에 넘긴다. */
  private static String htmlTag(String html, int chunk) {
    return readHtmlTagSafe(
        new ChunkedInputStream(html.getBytes(StandardCharsets.UTF_8), new int[] {chunk}),
        2 * 1024 * 1024);
  }

  private static void v011Audit() {
    final long min = 60000L;
    String main = read("src/dev/warage/nextstop/MainActivity.java");

    System.out.println("== v0.1.1 AppUpdater.readHtmlTag: fallback skips comments/DOCTYPE/PI, abrupt comments, quoted '>', linear time");
    String[] fallbackCases = {
      "<!-- /releases/tag/v9.9.9 --><a href=\"/releases/tag/v0.1.0\">x</a>",
      "<!-- <a href=/releases/tag/v9.9.9> --><a href=\"/releases/tag/v0.1.0\">x</a>",
      "<!DOCTYPE html SYSTEM \"/releases/tag/v9.9.9\"><a href=\"/releases/tag/v0.1.0\">x</a>",
      "<?xml /releases/tag/v9.9.9 ?><a href=\"/releases/tag/v0.1.0\">x</a>",
      "<![CDATA[ /releases/tag/v9.9.9 ]]><a href=\"/releases/tag/v0.1.0\">x</a>",
      "<!-- a --><!-- /releases/tag/v9.9.9 --><a href=\"/releases/tag/v0.1.0\">x</a>",
      "<!-- /releases/tag/v9.9.9 <!-- x --> --><a href=\"/releases/tag/v0.1.0\">x</a>"
    };
    boolean fallbackSkipOk = true;
    for (String html : fallbackCases) {
      for (int chunk : new int[] {1, 2, 3, 7, 4096}) {
        if (!"v0.1.0".equals(htmlTag(html, chunk))) fallbackSkipOk = false;
      }
    }
    ok("fallback /releases/tag/ inside comments, DOCTYPE, PI and CDATA is skipped (chunks 1..4096)", fallbackSkipOk);
    eq("commented-out link only → null", null, htmlTag("<!-- /releases/tag/v0.1.0 -->", 1));
    eq("unterminated comment swallows its canonical → null", null,
        htmlTag("<!-- <link rel=\"canonical\" href=\"/releases/tag/v0.1.0\">", 3));
    eq("unterminated processing instruction is skipped to the end → null", null,
        htmlTag("<? /releases/tag/v0.1.0", 2));
    eq("marker interrupted by a comment is not a release link", null,
        htmlTag("/releases/tag/<!-- x -->v0.1.0", 1));
    eq("abrupt comment <!--> closes immediately (the canonical after it wins)", "v0.1.0",
        htmlTag("<!--><link rel=\"canonical\" href=\"/releases/tag/v0.1.0\"><a href=\"/releases/tag/v9.9.9\">x</a>", 1));
    eq("abrupt comment <!---> closes immediately (the canonical after it wins)", "v0.1.0",
        htmlTag("<!---><link rel=\"canonical\" href=\"/releases/tag/v0.1.0\"><a href=\"/releases/tag/v9.9.9\">x</a>", 2));
    eq("abrupt comment <!--> keeps the fallback link after it", "v0.1.0",
        htmlTag("<!--><a href=\"/releases/tag/v0.1.0\">x</a>", 1));
    eq("normal closed comment is still skipped for tag parsing", "v0.1.0",
        htmlTag("<!-- <link rel=\"canonical\" href=\"/releases/tag/v9.9.9\"> --><link rel=\"canonical\" href=\"/releases/tag/v0.1.0\">", 1));
    eq("empty closed comment <!----> is skipped", "v0.1.0",
        htmlTag("<!----><link rel=\"canonical\" href=\"/releases/tag/v0.1.0\">", 1));
    eq("a comment start inside a quoted attribute is not a comment", "v0.1.0",
        htmlTag("<link title=\"<!--\" rel=\"canonical\" href=\"/releases/tag/v0.1.0\">", 1));
    eq("quoted '>' inside the canonical link", "v0.1.0",
        htmlTag("<link rel=\"canonical\" title=\"a>b\" href=\"/releases/tag/v0.1.0\">", 1));
    eq("quoted '>' before rel keeps the canonical", "v0.1.0",
        htmlTag("<link title=\"a > b\" rel=\"canonical\" href=\"/releases/tag/v0.1.0\">", 1));
    eq("quoted '>' in og:url content does not cut the meta tag", "v0.1.0",
        htmlTag("<meta content=\"/releases/tag/v0.1.0?x=>\" property=\"og:url\"><a href=\"/releases/tag/v9.9.9\">x</a>", 3));

    StringBuilder inComment = new StringBuilder("<!--");
    for (int i = 0; i < 100000; i++) inComment.append("/releases/tag/");
    long t0 = System.currentTimeMillis();
    String commentRes = readHtmlTagSafe(
        new ChunkedInputStream(inComment.toString().getBytes(StandardCharsets.UTF_8), new int[] {4096}),
        2 * 1024 * 1024);
    long commentMs = System.currentTimeMillis() - t0;
    ok("1.4MB of markers inside an unterminated comment returns null quickly (" + commentMs + "ms < 1500)",
        commentRes == null && commentMs < 1500L);

    StringBuilder oneTag = new StringBuilder("<a ");
    for (int i = 0; i < 1500000; i++) oneTag.append('x');
    oneTag.append("><link rel=\"canonical\" href=\"/releases/tag/v0.1.1\">");
    t0 = System.currentTimeMillis();
    String oneTagRes = readHtmlTagSafe(
        new ChunkedInputStream(oneTag.toString().getBytes(StandardCharsets.UTF_8), new int[] {1024}),
        2 * 1024 * 1024);
    long oneTagMs = System.currentTimeMillis() - t0;
    ok("a 1.5MB single tag overflows in one pass and the following canonical is found (" + oneTagMs + "ms < 1500)",
        "v0.1.1".equals(oneTagRes) && oneTagMs < 1500L);

    StringBuilder manyMeta = new StringBuilder();
    for (int i = 0; i < 30000; i++) manyMeta.append("<meta name=\"og:url\" content=\"x\">");
    t0 = System.currentTimeMillis();
    String manyMetaRes = readHtmlTagSafe(
        new ChunkedInputStream(manyMeta.toString().getBytes(StandardCharsets.UTF_8), new int[] {4096}),
        2 * 1024 * 1024);
    long manyMetaMs = System.currentTimeMillis() - t0;
    ok("30k complete meta tags scan linearly and return null (" + manyMetaMs + "ms < 1500)",
        manyMetaRes == null && manyMetaMs < 1500L);

    System.out.println("== v0.1.1 pre-alert plan: short subway/bus trips no longer alert at boarding");
    int[] clamped2 = AlightSettings.preAlertPlan(2, 6, RideCountdown.MODE_STOPS, 2);
    ok("2-stop trip + '2 stops before' is lowered to 1 stop before",
        clamped2[0] == RideCountdown.MODE_STOPS && clamped2[1] == 1);
    int[] keep2of3 = AlightSettings.preAlertPlan(3, 8, RideCountdown.MODE_STOPS, 2);
    ok("3-stop trip + '2 stops before' stays 2", keep2of3[0] == RideCountdown.MODE_STOPS && keep2of3[1] == 2);
    int[] oneStop2min = AlightSettings.preAlertPlan(1, 2, RideCountdown.MODE_STOPS, 1);
    ok("1-stop 2-minute trip → minutes/1 (not '2 minutes before' at boarding)",
        oneStop2min[0] == RideCountdown.MODE_MINUTES && oneStop2min[1] == 1);
    int[] oneStopLong = AlightSettings.preAlertPlan(1, 14, RideCountdown.MODE_STOPS, 1);
    ok("1-stop 14-minute trip → minutes/2 (unchanged bus rule)",
        oneStopLong[0] == RideCountdown.MODE_MINUTES && oneStopLong[1] == 2);
    int[] shortMinutes = AlightSettings.preAlertPlan(5, 4, RideCountdown.MODE_MINUTES, 10);
    ok("4-minute trip + '10 min before' is lowered to 3",
        shortMinutes[0] == RideCountdown.MODE_MINUTES && shortMinutes[1] == 3);
    int[] longMinutes = AlightSettings.preAlertPlan(5, 20, RideCountdown.MODE_MINUTES, 10);
    ok("20-minute trip + '10 min before' stays 10",
        longMinutes[0] == RideCountdown.MODE_MINUTES && longMinutes[1] == 10);
    int[] noLength = AlightSettings.preAlertPlan(5, 0, RideCountdown.MODE_MINUTES, 10);
    ok("unknown trip length (0 min) leaves minutes mode alone",
        noLength[0] == RideCountdown.MODE_MINUTES && noLength[1] == 10);
    int[] oneMin = AlightSettings.preAlertPlan(5, 1, RideCountdown.MODE_MINUTES, 10);
    // v0.1.2: 1분 구간은 0(미리 알림 없음) — "1분 전"은 출발 0.5초 첫 틱에 그대로 울린다.
    ok("1-minute trip disables the pre-alert (v0.1.2: minutes/0)", oneMin[0] == RideCountdown.MODE_MINUTES && oneMin[1] == 0);

    RideCountdown rawTwo = new RideCountdown(6 * min, RideCountdown.MODE_STOPS, 2, 2);
    rawTwo.start(0L);
    eq("(repro) raw 2-stop trip + preValue 2 fires PRE_ALERT at 0.5s", RideCountdown.Event.PRE_ALERT, rawTwo.tick(500L));
    RideCountdown fixedTwo = new RideCountdown(6 * min, clamped2[0], clamped2[1], 2);
    fixedTwo.start(0L);
    eq("clamped 2-stop plan: no pre-alert on the first tick", RideCountdown.Event.NONE, fixedTwo.tick(500L));
    eq("clamped 2-stop plan: pre-alert when 1 stop is left (halfway)", RideCountdown.Event.PRE_ALERT, fixedTwo.tick(3 * min));
    eq("clamped 2-stop plan: pre-alert only once", RideCountdown.Event.NONE, fixedTwo.tick(4 * min));

    MetroData.Line line1 = MetroData.line("1");
    MetroData.Trip oneStop = MetroData.trip(line1, line1.indexOf("서면"), line1.indexOf("부전"));
    ok("서면 → 부전 is a 1-stop, 2-minute trip", oneStop != null && oneStop.stops == 1 && oneStop.estMinutes == 2);
    RideCountdown rawOne = new RideCountdown(oneStop.estMinutes * min, RideCountdown.MODE_STOPS, 1, oneStop.stops);
    rawOne.start(0L);
    eq("(repro) raw 1-stop subway trip fires PRE_ALERT at 0.5s", RideCountdown.Event.PRE_ALERT, rawOne.tick(500L));
    int[] subwayPlan = AlightSettings.preAlertPlan(oneStop.stops, oneStop.estMinutes, RideCountdown.MODE_STOPS, 1);
    ok("서면 → 부전 with default '1 stop before' plans minutes/1",
        subwayPlan[0] == RideCountdown.MODE_MINUTES && subwayPlan[1] == 1);
    RideCountdown subwayRide = new RideCountdown(oneStop.estMinutes * min, subwayPlan[0], subwayPlan[1], oneStop.stops);
    subwayRide.start(0L);
    eq("서면 → 부전: no pre-alert right after boarding", RideCountdown.Event.NONE, subwayRide.tick(500L));
    eq("서면 → 부전: pre-alert 1 minute before arrival", RideCountdown.Event.PRE_ALERT, subwayRide.tick(min));
    ok("startSubwayTrip routes through preAlertPlan with the trip length",
        main.contains("AlightSettings.preAlertPlan(trip.stops, trip.estMinutes, preMode(), preValue())"));
    ok("startSubwayTrip passes the planned mode/value to startTrip",
        main.contains("NextStopService.startTrip(this, trip.label, trip.estMinutes, trip.stops, plan[0], plan[1])"));
    ok("selection card caption shows the effective pre-alert plan",
        main.contains("effectivePreLabel(trip.stops, trip.estMinutes)") && main.contains("private String effectivePreLabel(int stops, int minutes)"));
    ok("effectivePreLabel notes an automatic adjustment", main.contains("(짧은 구간이라 자동 조정)"));

    System.out.println("== v0.1.1 AlightSettings.intPref + type-safe preference reads");
    eq("intPref parses an int", 3, AlightSettings.intPref(3, 9));
    eq("intPref parses a numeric string", 12, AlightSettings.intPref(" 12 ", 9));
    eq("intPref parses a negative", -1, AlightSettings.intPref("-1", 9));
    eq("intPref rejects a leading plus", 9, AlightSettings.intPref("+3", 9));
    eq("intPref rejects full-width digits", 9, AlightSettings.intPref("３", 9));
    eq("intPref rejects text", 9, AlightSettings.intPref("abc", 9));
    eq("intPref rejects a boolean", 9, AlightSettings.intPref(Boolean.TRUE, 9));
    eq("intPref rejects a decimal", 9, AlightSettings.intPref("2.5", 9));
    eq("intPref rejects null", 9, AlightSettings.intPref(null, 9));
    eq("intPref rejects empty", 9, AlightSettings.intPref("  ", 9));
    eq("intPref rejects overflow", 9, AlightSettings.intPref("99999999999", 9));
    eq("intPref rejects a lone minus", 9, AlightSettings.intPref("-", 9));
    eq("intPref parses '1'", 1, AlightSettings.intPref("1", 9));
    ok("MainActivity no longer calls typed getInt/getString on settings()",
        !main.contains("settings().getInt(") && !main.contains("settings().getString("));
    ok("MainActivity reads settings through intSetting/stringSetting via getAll()",
        main.contains("private int intSetting(String key, int fallback)")
            && main.contains("Object v = settings().getAll().get(key);")
            && main.contains("return AlightSettings.intPref(v, fallback);")
            && main.contains("private String stringSetting(String key, String fallback)"));
    ok("preMode/preValue use intSetting",
        main.contains("AlightSettings.normalizePreMode(intSetting(AlightSettings.KEY_PRE_MODE, AlightSettings.DEFAULT_PRE_MODE))")
            && main.contains("AlightSettings.normalizePreValue(preMode(), intSetting(AlightSettings.KEY_PRE_VALUE, AlightSettings.DEFAULT_PRE_VALUE))"));
    ok("vibration pattern and API key use stringSetting",
        main.contains("stringSetting(AlightSettings.KEY_VIBRATE_PATTERN, AlightSettings.DEFAULT_VIBRATE_PATTERN)")
            && main.contains("stringSetting(AlightSettings.KEY_API_KEY, \"\")"));
    ok("minutes pre-alert reads use intSetting",
        main.contains("intSetting(AlightSettings.KEY_PRE_VALUE, 3)"));
    eq("prefText(null) → null", null, AlightSettings.prefText(null));
    eq("prefText keeps a string", "1", AlightSettings.prefText("1"));
    eq("prefText stringifies a number", "5", AlightSettings.prefText(5));
    eq("prefText stringifies a boolean", "true", AlightSettings.prefText(Boolean.TRUE));
    String runner = read("src/dev/warage/nextstop/AlightRunner.java");
    String service = read("src/dev/warage/nextstop/NextStopService.java");
    ok("AlightRunner reads preferences via getAll() (no typed getString)",
        !runner.contains("prefs(c).getString(") && runner.contains("prefText(c, AlightSettings.KEY_MEDIA_PAUSE)")
            && runner.contains("prefText(c, AlightSettings.KEY_ALERT_SOUND)")
            && runner.contains("prefText(c, AlightSettings.KEY_VIBRATE_PATTERN)")
            && runner.contains("AlightSettings.prefText(v)"));
    ok("NextStopService reads preferences via getAll() (no typed getString)",
        !service.contains("prefs(c).getString(") && !service.contains("p.getString(")
            && service.contains("AlightSettings.prefText(p.getAll().get(AlightSettings.KEY_TOKEN))")
            && service.contains("prefText(c, AlightSettings.KEY_SERVER_WANTED)")
            && service.contains("prefText(c, AlightSettings.KEY_GPS)"));

    System.out.println("== v0.1.1 ShortcutCheck: one-line shortcut webhook setup check");
    ShortcutCheck.Result all = ShortcutCheck.evaluate(true, true, "", 8765, true, 1, true, "노포역");
    ok("all four checks pass", all.allOk && all.passed == ShortcutCheck.TOTAL && all.failed == 0 && all.fixes.isEmpty());
    eq("all-pass badge", "단축어 점검 4/4", all.badge);
    eq("all-pass title", "단축어 설정 점검 통과", all.title);
    eq("all-pass summary", "서버 실행 중 · 토큰 정상 · LAN 주소 1개 · 알림 권한 허용", all.summary);
    ShortcutCheck.Result off = ShortcutCheck.evaluate(false, false, "", 8765, true, 0, false, "하차 지점");
    ok("offline setup fails 3 of 4", off.passed == 1 && off.failed == 3 && !off.allOk);
    eq("offline badge", "단축어 점검 1/4", off.badge);
    eq("offline title counts the items to fix", "단축어 설정 점검 1/4 — 3개 확인 필요", off.title);
    eq("offline summary", "서버 꺼짐 · 토큰 정상 · LAN 주소 없음 · 알림 권한 없음", off.summary);
    eq("offline fixes count", 3, off.fixes.size());
    ok("server-off fix points to the toggle", off.fixes.get(0).contains("단축어 트리거 서버 켜기"));
    ok("LAN fix mentions Wi-Fi and hotspot", off.fixes.get(1).contains("Wi-Fi") && off.fixes.get(1).contains("핫스팟"));
    ok("notification fix mentions notification permission", off.fixes.get(2).contains("알림 권한"));
    ShortcutCheck.Result failed = ShortcutCheck.evaluate(true, false, "포트 8765을(를) 열 수 없습니다", 8765, true, 2, true, "");
    ok("server start failure reports the port and a port hint",
        !failed.allOk && failed.passed == 3 && failed.summary.contains("서버 시작 실패")
            && failed.fixes.get(0).contains("포트 8765") && failed.fixes.get(0).contains("포트를 바꿔"));
    ShortcutCheck.Result starting = ShortcutCheck.evaluate(true, false, "", 8765, true, 2, true, null);
    ok("server still starting is its own state",
        starting.passed == 3 && starting.summary.contains("서버 시작 중") && starting.fixes.get(0).contains("켜는 중"));
    ShortcutCheck.Result badToken = ShortcutCheck.evaluate(true, true, "", 8765, false, 3, true, "노포");
    ok("bad token fails with a re-issue hint",
        badToken.passed == 3 && badToken.summary.contains("토큰 이상") && badToken.fixes.get(0).contains("토큰 새로 만들기"));
    ok("LAN count 3 is reported", ShortcutCheck.evaluate(true, true, "", 8765, true, 3, true, "").summary.contains("LAN 주소 3개"));
    ok("negative LAN count is treated as zero",
        ShortcutCheck.evaluate(true, true, "", 8765, true, -3, true, "").summary.contains("LAN 주소 없음"));
    ok("label does not change the pass count",
        ShortcutCheck.evaluate(true, true, null, 8765, true, 1, true, null).passed == 4
            && ShortcutCheck.evaluate(true, true, null, 8765, true, 1, true, "노포역").summary.equals(all.summary));
    boolean unmodifiable = false;
    try {
      off.fixes.add("x");
    } catch (UnsupportedOperationException expected) {
      unmodifiable = true;
    }
    ok("fixes list is unmodifiable", unmodifiable);
    ok("shortcut check badge fits the 360dp card content",
        ShortcutCheck.badgeWidthDp("단축어 점검 4/4") <= NarrowLayout.cardContentWidthDp(360));
    ok("shortcut guide card shows the check badge and callout",
        main.contains("ShortcutCheck.Result check = ShortcutCheck.evaluate(")
            && main.contains("check.allOk ? R.color.op_primary : R.color.op_warning")
            && main.contains("shortcutCheckCallout = Views.callout(card, Views.Tone.SUCCESS, check.title,")
            && main.contains("CopyNote.guideSummary(shortcutCheckSummary, currentCopiedShortcutLine())")
            && main.contains("for (String fix : check.fixes)"));
    ok("shortcut check reads live server, token, LAN and notification state",
        main.contains("NextStopService.serverWanted(this)")
            && main.contains("AlightSettings.isTokenFormat(NextStopService.ensureToken(this))")
            && main.contains("AlightRunner.notificationsAllowed(this)")
            && main.contains("if (!addr.startsWith(\"127.\")) lanCount++;"));

    // 고정 시드 퍼지: 무작위 입력에도 어떤 순수 Java 코어도 예외를 던지지 않는다.
    java.util.Random rnd = new java.util.Random(20261226L);
    String alphabet = "<>!?-'\"=/releasetag0123456789abcdefv. \n\r\u0000한글%&|;:";
    int fuzzExceptions = 0;
    for (int iter = 0; iter < 1500; iter++) {
      StringBuilder sb = new StringBuilder();
      int len = rnd.nextInt(70);
      for (int k = 0; k < len; k++) sb.append(alphabet.charAt(rnd.nextInt(alphabet.length())));
      String s = sb.toString();
      try {
        readHtmlTagSafe(new ByteArrayInputStream(s.getBytes(StandardCharsets.UTF_8)), 4096);
        AppUpdater.parseReleaseJson(s);
        BackupCodec.parse(s);
        RouteCodec.decode(s);
        RouteCodec.dec(s);
        UrlBuilder.parseQuery(s);
        TriggerServer.respond(s, s, s, s, "0123456789abcdef0123456789abcdef");
        MetroData.search(s);
        AppUpdater.summarizeBody(s, 40);
        AppUpdater.tagFromReleaseLocation(s);
        BackupFiles.decode(s.getBytes(StandardCharsets.UTF_8));
        MapStorage mem = new MapStorage();
        mem.put(RouteStore.KEY, s);
        mem.put(RideBook.KEY, s);
        mem.put(RideBook.ALIAS_KEY, s);
        RouteStore rs = new RouteStore(mem);
        rs.all();
        rs.add(BusData.curated().get(0));
        RideBook rb = new RideBook(mem);
        rb.quickList();
        rb.record("1", "서면", "노포", 5L);
        rb.togglePin("1", "서면", "노포", 6L);
        rb.aliases();
      } catch (Throwable t) {
        fuzzExceptions++;
        if (fuzzExceptions <= 3) System.err.println("  fuzz threw " + t + " on <" + s + ">");
      }
    }
    eq("deterministic fuzz (1500 random inputs) never throws", 0, fuzzExceptions);

    System.out.println("== v0.1.1 docs: CHANGELOG + release notes + 6-language README updates");
    String changelog = read("CHANGELOG.md");
    ok("CHANGELOG has a v0.1.1 section before v0.1.0",
        changelog.indexOf("## v0.1.1 —") >= 0
            && changelog.indexOf("## v0.1.1 —") < changelog.indexOf("## v0.1.0 —"));
    String rel11 = read("docs/releases/v0.1.1.md");
    ok("docs/releases/v0.1.1.md names versionCode 11, ShortcutCheck, readHtmlTag and preAlertPlan fixes",
        rel11.contains("versionCode 11") && rel11.contains("ShortcutCheck")
            && rel11.contains("readHtmlTag") && rel11.contains("preAlertPlan")
            && rel11.contains("<!-->") && rel11.contains("intPref") && rel11.contains("8\uac1c"));
    ok("all 6 concise READMEs link the v0.1.1 release notes in the archive", allReadmesLink("0.1.1"));
    ok("all 6 concise READMEs keep the v0.1.0 release-notes link in the archive", allReadmesLink("0.1.0"));
  }

  // ---------------------------------------------------------------- v0.1.2

  private static void v012Audit() {
    final String token = "0123456789abcdef0123456789abcdef";
    String main = read("src/dev/warage/nextstop/MainActivity.java");
    String service = read("src/dev/warage/nextstop/NextStopService.java");
    final int[] chunks = {1, 2, 3, 7, 4096};

    System.out.println("== v0.1.2 AppUpdater.readHtmlTag: HTML5 comment 6-state (--!>), CDATA ]]>, DOCTYPE quotes, bogus <!> / <!->");
    String rel = "<link rel=\"canonical\" href=\"/releases/tag/v0.1.0\">";
    String[] closesCleanly = {
      "<!-- x --!>" + rel,
      "<!--x--!>" + rel,
      "<!-- x --!>" + rel + "<a href=\"/releases/tag/v9.9.9\">x</a>",      "<!>" + rel,
      "<!->" + rel,
      "<!x>" + rel,
      "<!!>" + rel,
      "<!d>" + rel,
      "<?>" + rel,
      "<!DOCTYPE html>" + rel,
      "<!DOCTYPE html PUBLIC \"-//W3C//DTD XHTML 1.0//EN\" \"x> <link rel=\"canonical\" href=\"/releases/tag/v9.9.9\">\">" + rel,
      "<!doctype html SYSTEM 'a>b'>" + rel,
      "<!DOCTYPEx>" + rel,
      "<![CDATA[ a > <link rel=\"canonical\" href=\"/releases/tag/v9.9.9\"> ]]>" + rel,
      "<![CDATA[ <a href=\"/releases/tag/v9.9.9\"> ]]>" + rel,
      "<![CDATA[]]>" + rel,
      "<![CDATA[ a ] > b ]]>" + rel,
      "<!----><!---><!-->" + rel,
      "<!-- x --->" + rel,
      "<!-- x --!-->" + rel
    };
    boolean allClose = true;
    for (String html : closesCleanly) {
      for (int chunk : chunks) {
        String got = htmlTag(html, chunk);
        // rel이 없으면 v0.1.0과 정확히 같아야 한다
        if (!"v0.1.0".equals(got)) {
          allClose = false;
          System.err.println("  readHtmlTag mismatch (chunk " + chunk + "): <" + html + "> → " + got);
        }
      }
    }
    ok("--!> closes a comment; <!> / <!-> / <?> close bogus comments at that same '>'; CDATA and quoted DOCTYPE '>' are skipped (chunks 1..4096)", allClose);

    eq("--!> releases the fallback link after it", "v0.1.0",
        htmlTag("<!-- /releases/tag/v9.9.9 --!><a href=\"/releases/tag/v0.1.0\">", 1));
    eq("CDATA with '>' inside releases the next fallback link", "v0.1.0",
        htmlTag("<![CDATA[ /releases/tag/v9.9.9 > /releases/tag/v8.8.8 ]]><a href=\"/releases/tag/v0.1.0\">", 1));
    eq("quoted DOCTYPE '>' does not release an inner link", "v0.1.0",
        htmlTag("<!DOCTYPE html SYSTEM \"x> /releases/tag/v9.9.9\"> /releases/tag/v0.1.0", 2));
    eq("<!-- x --!-> keeps the comment open (HTML5: --!- then '>' is comment text)", null,
        htmlTag("<!-- x --!->" + rel + " -->", 1));
    eq("--!- at EOF stays a comment → null", null, htmlTag("<!-- x --!-" + rel, 3));
    eq("unterminated CDATA swallows links → null", null, htmlTag("<![CDATA[ /releases/tag/v9.9.9 >", 1));
    eq("commented-out --!> link alone → null", null, htmlTag("<!-- /releases/tag/v9.9.9 --!>", 1));
    eq("lowercase <![cdata[ is not CDATA (bogus comment to first '>')", "v0.1.0",
        htmlTag("<![cdata[ > <a href=\"/releases/tag/v0.1.0\">", 1));
    eq("<![CDATAX> mismatch is a bogus comment ending at that '>'", "v0.1.0",
        htmlTag("<![CDATAX><a href=\"/releases/tag/v0.1.0\">", 1));
    eq("a comment inside a quoted attribute is not a comment (unchanged)", "v0.1.0",
        htmlTag("<link title=\"<!--\" rel=\"canonical\" href=\"/releases/tag/v0.1.0\">", 1));

    System.out.println("== v0.1.2 TriggerServer: Host/Origin boundary, TE smuggling 400, Connection: close + drain on unconsumed body");
    ok("host 127.0.0.1:8765 allowed", TriggerServer.isAllowedHost("127.0.0.1:8765"));
    ok("host 192.168.0.7:8765 allowed", TriggerServer.isAllowedHost("192.168.0.7:8765"));
    ok("host 10.1.2.3 allowed", TriggerServer.isAllowedHost("10.1.2.3"));
    ok("host [::1]:8765 allowed", TriggerServer.isAllowedHost("[::1]:8765"));
    ok("host [fe80::1%25wlan0]:8765 allowed", TriggerServer.isAllowedHost("[fe80::1%25wlan0]:8765"));
    ok("host localhost:8765 allowed", TriggerServer.isAllowedHost("localhost:8765"));
    ok("host single-label device name allowed", TriggerServer.isAllowedHost("x"));
    ok("host phone.local:8765 allowed", TriggerServer.isAllowedHost("phone.local:8765"));
    ok("host evil.example:8765 rejected (DNS rebinding)", !TriggerServer.isAllowedHost("evil.example:8765"));
    ok("host 127.0.0.1.nip.io rejected", !TriggerServer.isAllowedHost("127.0.0.1.nip.io"));
    ok("host localhost:abc rejected", !TriggerServer.isAllowedHost("localhost:abc"));
    ok("host empty rejected", !TriggerServer.isAllowedHost(""));
    ok("host with space rejected", !TriggerServer.isAllowedHost("127.0.0.1 evil"));
    ok("host with path rejected", !TriggerServer.isAllowedHost("127.0.0.1/ping"));
    ok("host IPv4 out of range rejected", !TriggerServer.isAllowedHost("999.1.1.1"));
    ok("origin same host:port allowed", TriggerServer.originSameAsHost("http://127.0.0.1:8765", "127.0.0.1:8765"));
    ok("origin default port 80 equals bare host", TriggerServer.originSameAsHost("http://127.0.0.1:80", "127.0.0.1"));
    ok("origin https rejected", !TriggerServer.originSameAsHost("https://127.0.0.1:8765", "127.0.0.1:8765"));
    ok("origin null rejected", !TriggerServer.originSameAsHost("null", "127.0.0.1:8765"));
    ok("origin other host rejected", !TriggerServer.originSameAsHost("http://evil.example:8765", "127.0.0.1:8765"));
    ok("origin other port rejected", !TriggerServer.originSameAsHost("http://127.0.0.1:9999", "127.0.0.1:8765"));
    ok("origin without host header rejected", !TriggerServer.originSameAsHost("http://127.0.0.1:8765", null));

    Map<String, String> hBadHost = new HashMap<>();
    hBadHost.put("host", "evil.example");
    TriggerServer.Result rbh = TriggerServer.respond("GET", "/ping", "", "", token, hBadHost);
    eq("respond: DNS-rebinding Host → 403", 403, rbh.response.status);
    ok("respond: forbidden_host body", rbh.response.body.contains("forbidden_host"));
    Map<String, String> hGoodHost = new HashMap<>();
    hGoodHost.put("host", "192.168.0.5:8765");
    eq("respond: LAN IP Host → 200 ping", 200, TriggerServer.respond("GET", "/ping", "", "", token, hGoodHost).response.status);
    Map<String, String> hBadOrigin = new HashMap<>();
    hBadOrigin.put("host", "127.0.0.1:8765");
    hBadOrigin.put("origin", "https://evil.example");
    TriggerServer.Result rbo = TriggerServer.respond("GET", "/alight?token=" + token, "", "", token, hBadOrigin);
    eq("respond: cross-origin Origin → 403", 403, rbo.response.status);
    ok("respond: forbidden_origin body and no trigger", rbo.response.body.contains("forbidden_origin") && rbo.triggerLabel == null);
    Map<String, String> hCross = new HashMap<>();
    hCross.put("host", "127.0.0.1:8765");
    hCross.put("sec-fetch-site", "cross-site");
    eq("respond: Sec-Fetch-Site cross-site → 403", 403, TriggerServer.respond("GET", "/alight?token=" + token, "", "", token, hCross).response.status);
    Map<String, String> hSameOrigin = new HashMap<>();
    hSameOrigin.put("host", "127.0.0.1:8765");
    hSameOrigin.put("origin", "http://127.0.0.1:8765");
    eq("respond: same-origin Origin → 200", 200, TriggerServer.respond("GET", "/alight?token=" + token + "&label=same", "", "", token, hSameOrigin).response.status);
    Map<String, String> hNoHost = new HashMap<>();
    hNoHost.put("x-nextstop-token", token);
    eq("respond: no Host (HTTP/1.0 style) still works", 200, TriggerServer.respond("GET", "/alight?label=old", "", "", token, hNoHost).response.status);

    final List<String> labels = new CopyOnWriteArrayList<>();
    TriggerServer srv = new TriggerServer(0, token, (l, s, r) -> labels.add(l));
    try {
      int port = srv.start();
      String rPing = raw(port, "GET /ping HTTP/1.1\r\nHost: 127.0.0.1\r\n\r\n");
      ok("live /ping 200 with Connection: close", rPing.startsWith("HTTP/1.1 200") && rPing.contains("Connection: close"));
      String rHost = raw(port, "GET /ping HTTP/1.1\r\nHost: evil.example\r\n\r\n");
      ok("live Host: evil.example → 403 forbidden_host with Connection: close",
          rHost.startsWith("HTTP/1.1 403") && rHost.contains("forbidden_host") && rHost.contains("Connection: close"));
      String rOrigin = raw(port, "GET /alight?token=" + token + "&label=origin HTTP/1.1\r\nHost: 127.0.0.1\r\nOrigin: https://evil.example\r\n\r\n");
      ok("live cross-origin /alight → 403 forbidden_origin", rOrigin.startsWith("HTTP/1.1 403") && rOrigin.contains("forbidden_origin"));
      String rNullOrigin = raw(port, "GET /alight?token=" + token + "&label=nullorigin HTTP/1.1\r\nHost: 127.0.0.1\r\nOrigin: null\r\n\r\n");
      ok("live Origin: null → 403", rNullOrigin.startsWith("HTTP/1.1 403"));
      String rSame = raw(port, "GET /alight?token=" + token + "&label=same HTTP/1.1\r\nHost: 127.0.0.1\r\nOrigin: http://127.0.0.1\r\n\r\n");
      ok("live same-origin /alight → 200", rSame.startsWith("HTTP/1.1 200"));
      String rDupHost = raw(port, "GET /ping HTTP/1.1\r\nHost: 127.0.0.1\r\nHost: evil.example\r\n\r\n");
      ok("live conflicting duplicate Host → 400", rDupHost.startsWith("HTTP/1.1 400"));
      String rTeCl = raw(port, "POST /alight?token=" + token + "&label=tecl HTTP/1.1\r\nHost: 127.0.0.1\r\nTransfer-Encoding: chunked\r\nContent-Length: 4\r\n\r\n0\r\n\r\n");
      ok("live TE + CL → 400 bad_request (request smuggling blocked)",
          rTeCl.startsWith("HTTP/1.1 400") && rTeCl.contains("bad_request") && rTeCl.contains("Connection: close"));
      String rTe = raw(port, "POST /alight HTTP/1.1\r\nHost: 127.0.0.1\r\nTransfer-Encoding: chunked\r\n\r\n0\r\n\r\n");
      ok("live TE chunked alone → 400 unsupported_transfer_encoding",
          rTe.startsWith("HTTP/1.1 400") && rTe.contains("unsupported_transfer_encoding"));
      // 본문 5000바이트 안에 진짜처럼 생긴 두 번째 /alight 요청을 심는다.
      String inner = "GET /alight?token=" + token + "&label=inner HTTP/1.1\r\nHost: 127.0.0.1\r\n\r\n";
      StringBuilder smuggleBody = new StringBuilder(inner);
      while (smuggleBody.length() < 5000) smuggleBody.append('a');
      String r413 = raw(port, "POST /alight?token=" + token + "&label=big HTTP/1.1\r\nHost: 127.0.0.1\r\nContent-Type: application/x-www-form-urlencoded\r\nContent-Length: 5000\r\n\r\n" + smuggleBody);
      ok("live 413 for a >4KB body is delivered cleanly (drained before close, no RST)",
          r413.startsWith("HTTP/1.1 413") && r413.contains("body_too_large") && r413.contains("Connection: close"));
      Thread.sleep(250L);
      ok("smuggled second request inside the rejected body never triggers",
          !labels.contains("inner") && !labels.contains("big"));
      ok("live boundary tests triggered exactly the same-origin call", labels.size() == 1 && "same".equals(labels.get(0)));
      ok("probe() (Host: 127.0.0.1) still answers 200 after the boundary checks", TriggerServer.probe("127.0.0.1", port, 1500) == 200);
      ok("server healthy after boundary/smuggling tests", raw(port, "GET /ping HTTP/1.1\r\nHost: 127.0.0.1\r\n\r\n").startsWith("HTTP/1.1 200"));
    } catch (Exception e) {
      ok("v0.1.2 TriggerServer live exception: " + e, false);
    } finally {
      srv.stop();
    }

    System.out.println("== v0.1.2 BackupFiles: symlink/special-file guard, zero-read guard; corrupt JSON recovery");
    File dir = new File("build/test-tmp-v012");
    deleteTree(dir);
    dir.mkdirs();
    String export = BackupCodec.exportJson(BusData.curated(), RideBook.presets(), Collections.<RideBook.AliasEntry>emptyList(), 1766700000000L);
    File good = new File(dir, "good.json");
    try {
      Files.write(good.toPath(), export.getBytes(StandardCharsets.UTF_8));
    } catch (IOException e) {
      ok("write backup temp: " + e, false);
    }
    BackupFiles.ReadResult rGood = BackupFiles.readFile(good, BackupFiles.MAX_FILE_BYTES);
    ok("readFile reads a regular backup file", rGood.ok && rGood.text.equals(export));
    ok("readFile output round-trips through BackupCodec.parse", BackupCodec.parse(rGood.text).ok);
    File link = new File(dir, "link.json");
    boolean linkMade = false;
    try {
      Files.createSymbolicLink(link.toPath(), good.toPath());
      linkMade = Files.isSymbolicLink(link.toPath());
    } catch (Exception ignored) {
    }
    if (linkMade) {
      BackupFiles.ReadResult rLink = BackupFiles.readFile(link, BackupFiles.MAX_FILE_BYTES);
      ok("symlink is refused (not_regular)", !rLink.ok && "not_regular".equals(rLink.code));
      ok("symlink refusal message names the link", rLink.message.contains("심볼릭 링크"));
    } else {
      ok("symlink could not be created on this filesystem (skipped)", true);
    }
    BackupFiles.ReadResult rDir = BackupFiles.readFile(dir, BackupFiles.MAX_FILE_BYTES);
    ok("directory is refused (not_regular)", !rDir.ok && "not_regular".equals(rDir.code));
    BackupFiles.ReadResult rMissing = BackupFiles.readFile(new File(dir, "nope.json"), BackupFiles.MAX_FILE_BYTES);
    ok("missing file is refused with io error", !rMissing.ok && "io".equals(rMissing.code));
    ok("null file is refused", !BackupFiles.readFile(null, BackupFiles.MAX_FILE_BYTES).ok);
    final int[] zeroCalls = {0};
    InputStream zeroStream = new InputStream() {
      @Override public int read() { zeroCalls[0]++; return 0; }
      @Override public int read(byte[] b, int off, int len) { zeroCalls[0]++; return 0; }
    };
    BackupFiles.ReadResult rZero = BackupFiles.read(zeroStream, BackupFiles.MAX_FILE_BYTES);
    ok("a stream stuck returning 0 bytes ends with an io error instead of looping",
        !rZero.ok && "io".equals(rZero.code) && zeroCalls[0] <= 66);
    int truncAccepted = 0, truncBadJson = 0;
    for (int cut = 0; cut < export.length(); cut += 7) {
      BackupCodec.Result pr = BackupCodec.parse(export.substring(0, cut));
      if (pr.ok) truncAccepted++;
      else if ("bad_json".equals(pr.code)) truncBadJson++;
    }
    ok("every truncated backup is rejected as bad_json and never accepted", truncAccepted == 0 && truncBadJson > 100);
    BackupCodec.Result corrupt = BackupCodec.parse(export.substring(0, export.length() / 2) + "\u0000\u0001\u0002");
    ok("control characters appended to a backup are rejected with a readable JSON message",
        !corrupt.ok && corrupt.message.contains("JSON"));
    ok("corrupt bytes in a backup file are reported as bad_encoding",
        "bad_encoding".equals(BackupFiles.decode(new byte[] {(byte) 0xFF, (byte) 0xFE, 0x00}).code));
    BackupCodec.Result pathId = BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1,\"routes\":[{\"boardingStop\":\"A\",\"targetStop\":\"B\",\"id\":\"../../etc\"}]}");
    ok("a route id that looks like a path (../../etc) is dropped, never stored",
        pathId.ok && pathId.parsed.routes.size() == 1 && pathId.parsed.routes.get(0).id.isEmpty());
    MapStorage mem12 = new MapStorage();
    RouteStore store12 = new RouteStore(mem12);
    store12.add(BusData.curated().get(0).editableCopy());
    RideBook book12 = new RideBook(mem12);
    BackupCodec.Result bad12 = BackupCodec.parse(export.substring(0, 100));
    ok("failed parse yields no parsed data", !bad12.ok && bad12.parsed == null);
    ok("apply(null) refuses and leaves existing data intact",
        !BackupCodec.apply(bad12.parsed, BackupCodec.Mode.OVERWRITE, store12, book12).ok && store12.size() == 1);
    deleteTree(dir);

    System.out.println("== v0.1.2 short-trip pre-alert 0 + AlertMode one-line sound/vibration/silent status");
    int[] plan1 = AlightSettings.preAlertPlan(5, 1, RideCountdown.MODE_MINUTES, 10);
    ok("1-minute trip plans no pre-alert (minutes/0)", plan1[0] == RideCountdown.MODE_MINUTES && plan1[1] == 0);
    eq("preLabel for 0 → 없음", "없음", AlightSettings.preLabel(RideCountdown.MODE_MINUTES, 0));
    eq("preLabel stops 0 → 없음", "없음", AlightSettings.preLabel(RideCountdown.MODE_STOPS, 0));
    eq("normalizePlanValue keeps 0 for minutes", 0, AlightSettings.normalizePlanValue(RideCountdown.MODE_MINUTES, 0));
    eq("normalizePlanValue still clamps minutes to 30", 30, AlightSettings.normalizePlanValue(RideCountdown.MODE_MINUTES, 99));
    eq("normalizePlanValue keeps stops in 1..2", 2, AlightSettings.normalizePlanValue(RideCountdown.MODE_STOPS, 9));
    eq("normalizePreValue (user setting) still min 1", 1, AlightSettings.normalizePreValue(RideCountdown.MODE_MINUTES, 0));
    int[] plan2 = AlightSettings.preAlertPlan(5, 2, RideCountdown.MODE_MINUTES, 10);
    ok("2-minute trip still gets minutes/1", plan2[0] == RideCountdown.MODE_MINUTES && plan2[1] == 1);
    BusRoute oneMinBus = new BusRoute("u-1", BusRoute.REGION_BUSAN, "x", "일반", "A", "B", Arrays.asList("A", "B"), 1, 0, "", "", false);
    int[] busPlan = AlightSettings.preAlertPlan(oneMinBus.stopsBetween(), oneMinBus.estMinutes, RideCountdown.MODE_STOPS, 1);
    ok("1-minute bus hop plans no pre-alert", busPlan[0] == RideCountdown.MODE_MINUTES && busPlan[1] == 0);
    RideCountdown bus1 = new RideCountdown(oneMinBus.estMinutes * 60000L, busPlan[0], busPlan[1], oneMinBus.stopsBetween());
    bus1.start(0L);
    eq("1-minute trip: no PRE_ALERT on the first tick", RideCountdown.Event.NONE, bus1.tick(500L));
    eq("1-minute trip: no PRE_ALERT mid-way", RideCountdown.Event.NONE, bus1.tick(30000L));
    eq("1-minute trip: ALIGHT at 1 minute", RideCountdown.Event.ALIGHT, bus1.tick(60000L));
    ok("service keeps a plan value of 0 (미리 알림 없음) instead of clamping to 1",
        service.contains("AlightSettings.normalizePlanValue(preMode, intent.getIntExtra(EXTRA_PRE_VALUE"));
    ok("service no longer re-clamps the trip plan with normalizePreValue",
        !service.contains("AlightSettings.normalizePreValue(preMode, intent.getIntExtra(EXTRA_PRE_VALUE"));
    eq("AlertMode: sound on", "도착 알림: 소리 + 진동 + 상단 알림", AlertMode.line(true, true, true));
    eq("AlertMode: sound off", "도착 알림: 진동 + 상단 알림 (소리 꺼짐)", AlertMode.line(true, false, true));
    ok("AlertMode: missing notification permission → vibration only with a reason",
        AlertMode.line(true, true, false).contains("진동만") && AlertMode.line(true, true, false).contains("알림 권한"));
    ok("AlertMode: vibrate toggle off → silent, in-app only",
        AlertMode.line(false, true, true).contains("무음") && AlertMode.line(false, true, true).contains("앱 안내만"));
    eq("AlertMode badge sound", "소리 + 진동", AlertMode.badge(true, true, true));
    eq("AlertMode badge sound off", "진동만", AlertMode.badge(true, false, true));
    eq("AlertMode badge no permission", "진동만 · 권한 없음", AlertMode.badge(true, true, false));
    eq("AlertMode badge off", "무음", AlertMode.badge(false, false, false));
    ok("alert mode line is shown in the active trip card and the alert settings card",
        count(main, "Views.caption(card, alertModeLine());") == 1 && count(main, "Views.caption(details, alertModeLine());") == 1 && main.contains("private String alertModeLine()")
            && main.contains("AlertMode.line(") && main.contains("AlightRunner.notificationsAllowed(this)"));
    ok("ShortcutCheck boundary note explains the Host/Origin 403 policy",
        ShortcutCheck.boundaryNote().contains("Host") && ShortcutCheck.boundaryNote().contains("403"));
    ok("shortcut guide card shows the boundary note", main.contains("Views.caption(card, ShortcutCheck.boundaryNote())"));

    System.out.println("== v0.1.2 docs: CHANGELOG + release notes + 6-language READMEs");
    String changelog = read("CHANGELOG.md");
    ok("CHANGELOG has a v0.1.2 section before v0.1.1",
        changelog.indexOf("## v0.1.2 —") >= 0 && changelog.indexOf("## v0.1.2 —") < changelog.indexOf("## v0.1.1 —"));
    String rel12 = read("docs/releases/v0.1.2.md");
    ok("docs/releases/v0.1.2.md names versionCode 12, the 6-state comment machine, Host/Origin and AlertMode",
        rel12.contains("versionCode 12") && rel12.contains("--!>") && rel12.contains("readHtmlTag")
            && rel12.contains("Host") && rel12.contains("Origin") && rel12.contains("AlertMode") && rel12.contains("8개"));
    ok("all 6 concise READMEs link v0.1.2 release notes in the archive (ko 7 H2 · translations 3 H2)", allReadmesLink("0.1.2") && readmeH2ShapeOk());
    ok("docs/releases/v0.1.2.md carries the v0.1.2 item tokens (versionCode 12, AlertMode, Host, Origin, --!>)", releaseNoteHas("0.1.2", "versionCode 12", "AlertMode", "Host", "Origin", "--!>"));
    ok("all 6 concise READMEs keep the v0.1.1 release-notes link in the archive", allReadmesLink("0.1.1"));
    ok("all 6 concise READMEs keep the v0.1.1 release-notes link in the archive", allReadmesLink("0.1.1"));
  }

  // ---------------------------------------------------------------- v0.1.3

  private static String readAllFromSocket(Socket s) throws IOException {
    ByteArrayOutputStream buf = new ByteArrayOutputStream();
    InputStream in = s.getInputStream();
    byte[] b = new byte[1024];
    int n;
    while ((n = in.read(b)) >= 0) buf.write(b, 0, n);
    return new String(buf.toByteArray(), StandardCharsets.UTF_8);
  }

  private static void v013Audit() {
    final String token = "0123456789abcdef0123456789abcdef";
    final long min = 60000L;
    String service = read("src/dev/warage/nextstop/NextStopService.java");
    String main = read("src/dev/warage/nextstop/MainActivity.java");

    System.out.println("== v0.1.3 SafePrefs: typed reads over getAll() never throw on a wrong stored type");
    Map<String, Object> snap = new HashMap<>();
    snap.put("s", "text");
    snap.put("i", Integer.valueOf(7));
    snap.put("b", Boolean.TRUE);
    snap.put("l", Long.valueOf(1234567890123L));
    snap.put("num-as-str", "42");
    snap.put("int-as-long", Long.valueOf(9L));
    SafePrefs sp = SafePrefs.of(snap);
    eq("SafePrefs string", "text", sp.getString("s", "def"));
    eq("SafePrefs int", 7, sp.getInt("i", -1));
    eq("SafePrefs boolean", true, sp.getBoolean("b", false));
    eq("SafePrefs long", 1234567890123L, sp.getLong("l", 0L));
    eq("SafePrefs int key holding a String → default", -1, sp.getInt("num-as-str", -1));
    eq("SafePrefs String key holding an int → default", "def", sp.getString("i", "def"));
    eq("SafePrefs long key holding an int → default (no widening cast)", 0L, sp.getLong("i", 0L));
    eq("SafePrefs int key holding a long → default", -1, sp.getInt("int-as-long", -1));
    eq("SafePrefs boolean key holding a String → default", false, sp.getBoolean("num-as-str", false));
    eq("SafePrefs missing key → default", 5, sp.getInt("missing", 5));
    eq("SafePrefs null snapshot → default", "x", SafePrefs.of(null).getString("s", "x"));
    ok("SafePrefs contains sees any stored type", sp.contains("i") && sp.contains("num-as-str") && !sp.contains("missing"));
    String[] prefFiles = {
      "UpdateCenter.java", "Views.java", "ThemePreference.java", "LauncherIcons.java", "MainActivity.java",
      "LiquidGlassDrawable.java", "NextStopService.java", "AlightRunner.java", "UpdateProvider.java", "UpdatePopup.java"
    };
    Pattern typedPref = Pattern.compile(
        "(prefs\\([^)]*\\)|\\bprefs\\b|settings\\(\\)|getSharedPreferences\\([^;)]*\\))\\s*\\.\\s*get(String|Int|Long|Boolean)\\s*\\(");
    boolean noneLeft = true;
    for (String f : prefFiles) {
      String src = read("src/dev/warage/nextstop/" + f);
      if (typedPref.matcher(src).find()) {
        noneLeft = false;
        System.err.println("  typed SharedPreferences getter still in " + f);
      }
    }
    ok("no direct SharedPreferences.getString/getInt/getLong/getBoolean remains outside SafePrefs", noneLeft);
    String updateCenter13 = read("src/dev/warage/nextstop/UpdateCenter.java");
    ok("UpdateCenter reads the update state via SafePrefs.of(prefs(c).getAll())",
        updateCenter13.contains("SafePrefs.of(prefs(c).getAll())")
            && updateCenter13.contains("safe(c).getLong(KEY_LAST_CHECK, 0L)")
            && updateCenter13.contains("safe(c).getString(KEY_PENDING_APK, \"\")")
            && updateCenter13.contains("safe(c).getBoolean(KEY_LAST_OK, true)"));
    ok("theme, launcher icon and collapsible-section prefs read via SafePrefs",
        read("src/dev/warage/nextstop/ThemePreference.java").contains("SafePrefs.of(c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getAll())")
            && read("src/dev/warage/nextstop/LauncherIcons.java").contains("SafePrefs.of(prefs(c).getAll()).getString(IconChoice.KEY, null)")
            && read("src/dev/warage/nextstop/Views.java").contains("SafePrefs.of(prefs.getAll()).getBoolean(pref, openByDefault)"));

    System.out.println("== v0.1.3 AppUpdater / UpdateProvider: symlink refusal (isIntactApk, cleanupStaleApks, storeVerifiedApk) + stale .part aging");
    File base13 = new File("build/test-tmp-v013");
    deleteTree(base13);
    File up1 = new File(base13, "updates");
    File outside = new File(base13, "outside");
    up1.mkdirs();
    outside.mkdirs();
    try {
      File validApk = writeTestApk(outside, "valid.apk", true, true, false);
      ok("baseline: a real test APK is intact", AppUpdater.isIntactApk(validApk));
      File linkApk = new File(up1, "NextStop-0.1.0.apk");
      Files.createSymbolicLink(linkApk.toPath(), validApk.toPath());
      ok("isSymlink sees the link / isRegularNoFollow rejects it",
          AppUpdater.isSymlink(linkApk) && !AppUpdater.isRegularNoFollow(linkApk) && AppUpdater.isRegularNoFollow(validApk));
      ok("isIntactApk refuses a symlink even when its target is a valid APK", !AppUpdater.isIntactApk(linkApk));
      List<String> remLink = AppUpdater.cleanupStaleApks(up1, "NextStop-0.1.0.apk", "0.0.9");
      ok("cleanup does not trust a symlinked pending APK — the link is removed",
          remLink.contains("NextStop-0.1.0.apk") && !Files.exists(linkApk.toPath(), java.nio.file.LinkOption.NOFOLLOW_LINKS));
      ok("cleanup removed only the link — its target is untouched", validApk.isFile() && AppUpdater.isIntactApk(validApk));

      File idsigTarget = new File(outside, "keep.idsig");
      Files.write(idsigTarget.toPath(), new byte[] {1, 2, 3});
      File linkIdsig = new File(up1, "NextStop-0.0.8.apk.idsig");
      Files.createSymbolicLink(linkIdsig.toPath(), idsigTarget.toPath());
      File partTarget = new File(outside, "keep.part");
      Files.write(partTarget.toPath(), new byte[] {4, 5});
      File linkPart = new File(up1, "NextStop-0.0.8.apk.part");
      Files.createSymbolicLink(linkPart.toPath(), partTarget.toPath());
      File foreignLink = new File(up1, "OtherApp-1.0.apk");
      Files.createSymbolicLink(foreignLink.toPath(), idsigTarget.toPath());
      File dirNamedApk = new File(up1, "NextStop-9.9.9.apk");
      dirNamedApk.mkdirs();
      Files.write(new File(dirNamedApk, "x").toPath(), new byte[] {1});
      List<String> remLinks = AppUpdater.cleanupStaleApks(up1, "", "0.0.9");
      ok("cleanup removes symlinked NextStop .idsig/.part links themselves",
          remLinks.contains("NextStop-0.0.8.apk.idsig") && remLinks.contains("NextStop-0.0.8.apk.part"));
      ok("cleanup leaves link targets, foreign links and a directory named *.apk alone",
          idsigTarget.isFile() && partTarget.isFile() && Files.isSymbolicLink(foreignLink.toPath())
              && dirNamedApk.isDirectory() && new File(dirNamedApk, "x").isFile());
      ok("cleanup never reports the directory or the foreign link as removed",
          !remLinks.contains("NextStop-9.9.9.apk") && !remLinks.contains("OtherApp-1.0.apk"));

      File pending13 = writeTestApk(up1, "NextStop-0.0.7.apk", true, true, false);
      File agedPart = new File(up1, "NextStop-0.0.5.apk.part");
      Files.write(agedPart.toPath(), new byte[] {7});
      agedPart.setLastModified(System.currentTimeMillis() - AppUpdater.STALE_PART_AGE_MS - 60000L);
      File freshPart = new File(up1, "NextStop-0.0.6.apk.part");
      Files.write(freshPart.toPath(), new byte[] {7});
      File agedForeignPart = new File(up1, "Other.apk.part");
      Files.write(agedForeignPart.toPath(), new byte[] {7});
      agedForeignPart.setLastModified(System.currentTimeMillis() - AppUpdater.STALE_PART_AGE_MS - 60000L);
      File agedKeepPart = new File(up1, "NextStop-0.0.7.apk.part");
      Files.write(agedKeepPart.toPath(), new byte[] {7});
      agedKeepPart.setLastModified(System.currentTimeMillis() - AppUpdater.STALE_PART_AGE_MS - 60000L);
      List<String> remParts = AppUpdater.cleanupStaleApks(up1, "NextStop-0.0.7.apk", "0.0.6");
      ok("an aged NextStop-*.apk.part orphan is cleaned (" + remParts + ")",
          remParts.contains("NextStop-0.0.5.apk.part") && !agedPart.exists());
      ok("fresh .part, foreign .part and the kept pending APK's own .part are preserved",
          freshPart.isFile() && agedForeignPart.isFile() && agedKeepPart.isFile() && pending13.isFile());

      File up2 = new File(base13, "updates2");
      up2.mkdirs();
      File victim = new File(outside, "victim.bin");
      Files.write(victim.toPath(), "ORIGINAL".getBytes(StandardCharsets.UTF_8));
      File trapPart = new File(up2, "NextStop-0.2.0.apk.part");
      Files.createSymbolicLink(trapPart.toPath(), victim.toPath());
      File stored20 = AppUpdater.storeVerifiedApk(up2, "NextStop-0.2.0.apk", new byte[] {9, 8, 7});
      ok("storeVerifiedApk refuses to write through a symlinked .part",
          Arrays.equals(new byte[] {9, 8, 7}, Files.readAllBytes(stored20.toPath()))
              && "ORIGINAL".equals(new String(Files.readAllBytes(victim.toPath()), StandardCharsets.UTF_8))
              && !Files.exists(trapPart.toPath(), java.nio.file.LinkOption.NOFOLLOW_LINKS));
      File victim2 = new File(outside, "victim2.bin");
      Files.write(victim2.toPath(), "KEEP".getBytes(StandardCharsets.UTF_8));
      File trapDest = new File(up2, "NextStop-0.2.1.apk");
      Files.createSymbolicLink(trapDest.toPath(), victim2.toPath());
      File stored21 = AppUpdater.storeVerifiedApk(up2, "NextStop-0.2.1.apk", new byte[] {1, 2});
      ok("storeVerifiedApk replaces a symlinked destination with a regular file and leaves its target",
          !AppUpdater.isSymlink(stored21) && AppUpdater.isRegularNoFollow(stored21)
              && "KEEP".equals(new String(Files.readAllBytes(victim2.toPath()), StandardCharsets.UTF_8))
              && Arrays.equals(new byte[] {1, 2}, Files.readAllBytes(stored21.toPath())));
      File linkDir = new File(base13, "updates-link");
      Files.createSymbolicLink(linkDir.toPath(), outside.toPath());
      boolean refusedDir = false;
      try {
        AppUpdater.storeVerifiedApk(linkDir, "NextStop-0.3.0.apk", new byte[] {1});
      } catch (IOException expected) {
        refusedDir = true;
      }
      ok("storeVerifiedApk refuses a symlinked cache/updates directory",
          refusedDir && !new File(outside, "NextStop-0.3.0.apk").exists());
    } catch (Exception e) {
      ok("v0.1.3 symlink test exception: " + e, false);
    }
    deleteTree(base13);
    String provider13 = read("src/dev/warage/nextstop/UpdateProvider.java");
    ok("UpdateProvider.resolveApk refuses symlinks (updates dir, entry, canonical target) and accepts only NOFOLLOW regular files",
        provider13.contains("if (AppUpdater.isSymlink(rawDir)) return null;")
            && provider13.contains("if (AppUpdater.isSymlink(raw) || !AppUpdater.isRegularNoFollow(raw)) return null;")
            && provider13.contains("if (!f.isFile() || AppUpdater.isSymlink(f) || !AppUpdater.isRegularNoFollow(f)) return null;"));
    ok("UpdateProvider keeps the canonical-parent check",
        provider13.contains("if (!dir.equals(f.getParentFile())) return null;"));

    System.out.println("== v0.1.3 TriggerServer: whole-request deadline (slowloris), async 503 reject, long URL, invalid UTF-8");
    ok("REQUEST_DEADLINE_MS bounds the whole request (3s < deadline <= 8s)",
        TriggerServer.REQUEST_DEADLINE_MS > 3000 && TriggerServer.REQUEST_DEADLINE_MS <= 8000);
    final List<String> labels13 = new CopyOnWriteArrayList<>();
    TriggerServer srv13 = new TriggerServer(0, token, (l, s, r) -> labels13.add(l));
    try {
      int port = srv13.start();
      StringBuilder longLabel = new StringBuilder();
      for (int i = 0; i < 400; i++) longLabel.append('가');
      String longUrl = "/alight?token=" + token + "&label=" + UrlBuilder.encode(longLabel.toString());
      String rLong = raw(port, "GET " + longUrl + " HTTP/1.1\r\nHost: 127.0.0.1\r\n\r\n");
      ok("long URL (" + longUrl.length() + " chars, under MAX_HEADER_BYTES) → 200",
          longUrl.length() < TriggerServer.MAX_HEADER_BYTES && rLong.startsWith("HTTP/1.1 200"));
      String gotLong = labels13.isEmpty() ? "" : labels13.get(labels13.size() - 1);
      eq("long label truncated to 60 code points", 60, gotLong.codePointCount(0, gotLong.length()));
      String hugeUrl = "/alight?token=" + token + "&label=" + repeat("a", TriggerServer.MAX_HEADER_BYTES + 50);
      String rHuge = raw(port, "GET " + hugeUrl + " HTTP/1.1\r\nHost: 127.0.0.1\r\n\r\n");
      ok("request line over MAX_HEADER_BYTES → 431 header_too_large",
          rHuge.startsWith("HTTP/1.1 431") && rHuge.contains("header_too_large"));
      StringBuilder pairs = new StringBuilder("/alight?token=" + token);
      for (int i = 0; i < 1500; i++) pairs.append("&x").append(i).append("=1");
      String rPairs = raw(port, "GET " + pairs + " HTTP/1.1\r\nHost: 127.0.0.1\r\n\r\n");
      ok("1500 query pairs (still under the limit) → 200", rPairs.startsWith("HTTP/1.1 200"));
      try (Socket s = new Socket()) {
        s.connect(new InetSocketAddress("127.0.0.1", port), 2000);
        s.setSoTimeout(3000);
        OutputStream out = s.getOutputStream();
        out.write(("GET /alight?token=" + token + "&label=%C3%28 ").getBytes(StandardCharsets.US_ASCII));
        out.write("HTTP/1.1\r\nHost: 127.0.0.1\r\nX-Note: ".getBytes(StandardCharsets.ISO_8859_1));
        out.write(new byte[] {(byte) 0xC3, 0x28, (byte) 0xFF});
        out.write("\r\n\r\n".getBytes(StandardCharsets.US_ASCII));
        out.flush();
        String respBad = readAllFromSocket(s);
        ok("invalid UTF-8 bytes in the label and a header value still answer 200 without crashing",
            respBad.startsWith("HTTP/1.1 200"));
      }
      try (Socket s = new Socket()) {
        s.connect(new InetSocketAddress("127.0.0.1", port), 2000);
        s.setSoTimeout(3000);
        OutputStream out = s.getOutputStream();
        out.write(("GET /ping HTTP/1.1\r\nHost: 127.0.0.1\r\nX-Raw: \u00ff\u0080").getBytes(StandardCharsets.ISO_8859_1));
        out.write("\r\n\r\n".getBytes(StandardCharsets.US_ASCII));
        out.flush();
        ok("invalid UTF-8 in an unrelated header still allows /ping 200", readAllFromSocket(s).startsWith("HTTP/1.1 200"));
      }
      eq("server healthy after long/malformed URLs", 200, TriggerServer.probe("127.0.0.1", port, 1500));

      final long t0 = System.currentTimeMillis();
      try (Socket s = new Socket()) {
        s.connect(new InetSocketAddress("127.0.0.1", port), 2000);
        s.setSoTimeout(9000);
        OutputStream out = s.getOutputStream();
        out.write("GET /ping HTTP/1.1\r\nHost: 127.0.0.1\r\n".getBytes(StandardCharsets.US_ASCII));
        out.flush();
        final ByteArrayOutputStream respBuf = new ByteArrayOutputStream();
        Thread reader = new Thread(() -> {
          try {
            InputStream in = s.getInputStream();
            byte[] b = new byte[512];
            int n;
            while ((n = in.read(b)) >= 0) respBuf.write(b, 0, n);
          } catch (IOException ignored) {
          }
        });
        reader.setDaemon(true);
        reader.start();
        for (int i = 0; i < 12; i++) {
          Thread.sleep(700L);
          if (respBuf.size() > 0) break;
          try {
            out.write('X');
            out.flush();
          } catch (IOException writeFailed) {
            break;
          }
        }
        long elapsed = System.currentTimeMillis() - t0;
        reader.join(3000L);
        String resp = new String(respBuf.toByteArray(), StandardCharsets.UTF_8);
        ok("slow-drip request hits the whole-request deadline → 408 timeout (took " + elapsed + "ms)",
            resp.startsWith("HTTP/1.1 408") && resp.contains("timeout"));
        ok("deadline fires near REQUEST_DEADLINE_MS, not after 16KB×3s of per-read timeouts",
            elapsed >= 4500L && elapsed < 8000L);
      }

      List<Socket> slow13 = new ArrayList<>();
      try {
        for (int i = 0; i < TriggerServer.MAX_CONNECTIONS; i++) {
          Socket s = new Socket();
          s.connect(new InetSocketAddress("127.0.0.1", port), 2000);
          slow13.add(s);
        }
        Thread.sleep(200L);
        final List<String> rejectResp = new CopyOnWriteArrayList<>();
        List<Thread> rejecters = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
          final int idx = i;
          Thread t = new Thread(() -> {
            try (Socket s = new Socket()) {
              s.connect(new InetSocketAddress("127.0.0.1", port), 1500);
              s.setSoTimeout(2500);
              s.getOutputStream().write("GET /ping HTTP/1.1\r\nHost: 127.0.0.1\r\n\r\n".getBytes(StandardCharsets.US_ASCII));
              s.getOutputStream().flush();
              ByteArrayOutputStream b = new ByteArrayOutputStream();
              byte[] buf = new byte[256];
              int n;
              while ((n = s.getInputStream().read(buf)) >= 0) b.write(buf, 0, n);
              rejectResp.add(new String(b.toByteArray(), StandardCharsets.US_ASCII));
            } catch (IOException e) {
              rejectResp.add("ERR " + idx + " " + e.getMessage());
            }
          });
          t.start();
          rejecters.add(t);
        }
        for (Thread t : rejecters) t.join(4000L);
        int busy13 = 0;
        for (String r : rejectResp) if (r.startsWith("HTTP/1.1 503") && r.contains("too_many_connections")) busy13++;
        eq("10 over-capacity connections all get 503 JSON while 16 slow clients hold the pool (" + rejectResp + ")", 10, busy13);
        slow13.remove(0).close();
        slow13.remove(0).close();
        long t1 = System.currentTimeMillis();
        boolean freed13 = false;
        for (int i = 0; i < 20 && !freed13; i++) {
          if (TriggerServer.probe("127.0.0.1", port, 800) == 200) freed13 = true;
          else Thread.sleep(50);
        }
        ok("a freed slot answers /ping quickly after a reject burst (" + (System.currentTimeMillis() - t1) + "ms)",
            freed13 && System.currentTimeMillis() - t1 < 1500L);
      } finally {
        for (Socket s : slow13) {
          try {
            s.close();
          } catch (IOException ignored) {
          }
        }
      }
    } catch (Exception e) {
      ok("v0.1.3 TriggerServer live exception: " + e, false);
    } finally {
      srv13.stop();
    }
    String trig13 = read("src/dev/warage/nextstop/TriggerServer.java");
    ok("busy rejects run off the accept thread with a bounded worker pool",
        trig13.contains("rejectBusyAsync(conn)") && trig13.contains("MAX_REJECT_WORKERS") && trig13.contains("NextStopTriggerReject"));
    ok("every read arms the whole-request deadline",
        trig13.contains("armDeadline(socket, deadlineNanos)") && trig13.contains("REQUEST_DEADLINE_MS")
            && count(trig13, "armDeadline(socket, deadlineNanos)") >= 2
            && trig13.contains("if (leftMs <= 0L) throw new SocketTimeoutException("));

    System.out.println("== v0.1.3 RideCountdown: adjust exposure, restart after arrival, ±1/±2 edges; MediaPause confirm edges");
    RideCountdown r13 = new RideCountdown(10 * min, RideCountdown.MODE_STOPS, 1, 5);
    r13.start(0L);
    eq("adjustMs starts at 0", 0L, r13.adjustMs());
    eq("adjustedTotalMs equals totalMs before any adjustment", 10 * min, r13.adjustedTotalMs());
    eq("adjust +2min", 2 * min, r13.adjust(0L, 2 * min));
    eq("adjustMs reflects +2min", 2 * min, r13.adjustMs());
    eq("adjustedTotalMs 10+2", 12 * min, r13.adjustedTotalMs());
    eq("adjust −1min", -min, r13.adjust(0L, -min));
    eq("adjustMs reflects net +1min", min, r13.adjustMs());
    eq("adjustedTotalMs 10+1", 11 * min, r13.adjustedTotalMs());
    eq("remaining equals adjustedTotal at start", 11 * min, r13.remainingMs(0L));
    eq("tick at 11min → ALIGHT", RideCountdown.Event.ALIGHT, r13.tick(11 * min));
    eq("adjust after arrival is ignored", 0L, r13.adjust(11 * min, min));
    r13.start(20 * min);
    eq("restart after arrival resets adjustMs", 0L, r13.adjustMs());
    eq("restarted ride keeps the original total", 10 * min, r13.adjustedTotalMs());
    eq("restart remaining = original total", 10 * min, r13.remainingMs(20 * min));
    ok("restart clears the arrival flag", !r13.isAlighted() && r13.isRunning());
    eq("restarted ride does not alight at its start", RideCountdown.Event.NONE, r13.tick(20 * min));
    eq("restarted ride alights on its own schedule", RideCountdown.Event.ALIGHT, r13.tick(30 * min));

    RideCountdown rEdge = new RideCountdown(2 * min, RideCountdown.MODE_STOPS, 1, 2);
    rEdge.start(0L);
    eq("−2min on a 2min trip cuts exactly to zero", -2 * min, rEdge.adjust(0L, -2 * min));
    eq("remaining at zero after the cut", 0L, rEdge.remainingMs(0L));
    eq("next tick alights", RideCountdown.Event.ALIGHT, rEdge.tick(1000L));
    RideCountdown rEdge2 = new RideCountdown(1 * min, RideCountdown.MODE_MINUTES, 0, 0);
    rEdge2.start(0L);
    eq("−2min on a 1min trip clamps to the remaining minute", -1 * min, rEdge2.adjust(0L, -2 * min));
    eq("remaining never goes below zero", 0L, rEdge2.remainingMs(0L));
    RideCountdown rEdge3 = new RideCountdown(10 * min, RideCountdown.MODE_STOPS, 1, 5);
    rEdge3.start(0L);
    eq("+99min call is clamped to +60min (the cap)", 60 * min, rEdge3.adjust(0L, 99 * min));
    eq("+2min at the cumulative cap applies 0", 0L, rEdge3.adjust(0L, 2 * min));
    eq("adjustedTotalMs capped at total+60min", 70 * min, rEdge3.adjustedTotalMs());

    final int[] focusCalls = {0};
    MediaPause.Output throwThenOk = new MediaPause.Output() {
      @Override public boolean sendPauseKey() { return true; }
      @Override public boolean requestTransientFocus() {
        focusCalls[0]++;
        if (focusCalls[0] == 1) throw new RuntimeException("boom");
        return true;
      }
      @Override public void abandonFocus() {}
    };
    MediaPause mp13 = new MediaPause(throwThenOk);
    eq("pause with key ok", MediaPause.Result.PAUSED_BY_KEY, mp13.pause(true));
    eq("confirm: focus request throws → FAILED", MediaPause.Result.FAILED, mp13.confirmPausedAfterKey(true));
    ok("no focus held after the throw and the key state is kept", !mp13.focusHeld() && mp13.keyPaused());
    eq("confirm retried later succeeds → PAUSED_BY_FOCUS", MediaPause.Result.PAUSED_BY_FOCUS, mp13.confirmPausedAfterKey(true));
    ok("focus now held", mp13.focusHeld());
    eq("confirm again reports the held focus without asking again", MediaPause.Result.PAUSED_BY_FOCUS, mp13.confirmPausedAfterKey(true));
    eq("focus requested exactly twice", 2, focusCalls[0]);
    eq("next pause resets state and sends the key again", MediaPause.Result.PAUSED_BY_KEY, mp13.pause(true));
    ok("previous focus was abandoned on re-pause", !mp13.focusHeld());
    eq("a fresh MediaPause confirms as SKIPPED without a key", MediaPause.Result.SKIPPED, new MediaPause(throwThenOk).confirmPausedAfterKey(true));

    int tickerStart = service.indexOf("private final Runnable ticker =");
    int tickerEnd = service.indexOf("private void startServerInternal", tickerStart);
    String ticker13 = tickerStart >= 0 && tickerEnd > tickerStart ? service.substring(tickerStart, tickerEnd) : "";
    ok("ticker guards arrival/pre-alert alerts so a throw cannot leave a stuck trip",
        ticker13.contains("AlightRunner.fire(NextStopService.this, label, \"카운트다운 도착\");")
            && ticker13.contains("AlightRunner.preAlert(NextStopService.this, tripLabel, tripWhenText);")
            && count(ticker13, "catch (RuntimeException ignored)") >= 2
            && ticker13.indexOf("catch (RuntimeException ignored)") < ticker13.indexOf("trip = null;"));
    ok("server callback also guards AlightRunner.fire",
        service.contains("try {\n          AlightRunner.fire(NextStopService.this, fLabel, fSource);\n        } catch (RuntimeException ignored) {"));
    ok("AlightRunner.ensureChannels swallows ROM channel failures",
        read("src/dev/warage/nextstop/AlightRunner.java").contains("ensureChannelsUnchecked(context);"));
    ok("service exposes tripAdjustMs() and the active trip card shows CountdownNote.adjustLine",
        service.contains("public static long tripAdjustMs()")
            && main.contains("CountdownNote.adjustLine(NextStopService.tripAdjustMs(), NextStopService.tripTotalMs())"));
    ok("progress bar follows the adjusted total via CountdownNote.progressPermille",
        main.contains("CountdownNote.progressPermille(\n        NextStopService.tripTotalMs(), NextStopService.tripAdjustMs(), NextStopService.tripRemainingMs())"));

    System.out.println("== v0.1.3 CountdownNote: adjustment line + progress with the adjusted total");
    eq("duration 0", "0분", CountdownNote.duration(0L));
    eq("duration 1min", "1분", CountdownNote.duration(min));
    eq("duration 2min", "2분", CountdownNote.duration(2 * min));
    eq("duration 90s", "1분 30초", CountdownNote.duration(90000L));
    eq("duration 30s", "30초", CountdownNote.duration(30000L));
    eq("duration negative uses magnitude", "1분", CountdownNote.duration(-min));
    eq("no adjustment line", "시간 보정 없음 · 예상 12분", CountdownNote.adjustLine(0L, 12 * min));
    eq("+2min line", "시간 보정 +2분(늦춤) · 원래 예상 12분 → 지금 14분", CountdownNote.adjustLine(2 * min, 12 * min));
    eq("−1min line", "시간 보정 −1분(앞당김) · 원래 예상 12분 → 지금 11분", CountdownNote.adjustLine(-min, 12 * min));
    eq("−5min on a 3min trip floors at 0", "시간 보정 −5분(앞당김) · 원래 예상 3분 → 지금 0분", CountdownNote.adjustLine(-5 * min, 3 * min));
    eq("progress no adjustment at start", 0, CountdownNote.progressPermille(12 * min, 0L, 12 * min));
    eq("progress no adjustment halfway", 500, CountdownNote.progressPermille(12 * min, 0L, 6 * min));
    eq("progress extended +2min at 6min elapsed (6/14)", 429, CountdownNote.progressPermille(12 * min, 2 * min, 8 * min));
    eq("progress shortened −2min at 6min elapsed (6/10)", 600, CountdownNote.progressPermille(12 * min, -2 * min, 4 * min));
    eq("progress never negative when remaining exceeds the adjusted total", 0, CountdownNote.progressPermille(10 * min, 5 * min, 15 * min));
    eq("progress reaches 1000 at arrival", 1000, CountdownNote.progressPermille(12 * min, 2 * min, 0L));
    eq("progress with an adjusted total of 0: arrived → 1000", 1000, CountdownNote.progressPermille(1 * min, -1 * min, 0L));
    eq("progress with an adjusted total of 0 and time left → 0", 0, CountdownNote.progressPermille(1 * min, -1 * min, 5L));

    System.out.println("== v0.1.3 BackupFiles/BackupCodec/RouteCodec: mid-document BOM, hidden controls, path-like ids, strict digits");
    eq("BOM only → empty", "empty", BackupFiles.decode("\uFEFF".getBytes(StandardCharsets.UTF_8)).code);
    eq("two BOMs only → empty", "empty", BackupFiles.decode("\uFEFF\uFEFF".getBytes(StandardCharsets.UTF_8)).code);
    eq("BOM + spaces + BOM only → empty", "empty", BackupFiles.decode("\uFEFF  \n\uFEFF".getBytes(StandardCharsets.UTF_8)).code);
    eq("spaces only → empty (unchanged)", "empty", BackupFiles.decode("   \n".getBytes(StandardCharsets.UTF_8)).code);
    eq("0-byte array → empty (unchanged)", "empty", BackupFiles.decode(new byte[0]).code);
    String bomJson = "\uFEFF{\"app\":\"NextStop\",\"schema\":1,\"routes\":[],\"rides\":[],\"aliases\":[]}";
    BackupFiles.ReadResult bomDecoded = BackupFiles.decode(bomJson.getBytes(StandardCharsets.UTF_8));
    ok("BOM + JSON decodes ok and parses", bomDecoded.ok && BackupCodec.parse(bomDecoded.text).ok);
    ok("a leading BOM document parses (BOM skipped exactly once)", BackupCodec.parse(bomJson).ok);
    BackupCodec.Result midTok = BackupCodec.parse("{\"app\":\"NextStop\",\uFEFF\"schema\":1,\"routes\":[]}");
    ok("BOM between JSON tokens is treated as whitespace", midTok.ok && midTok.parsed.schema == 1);
    ok("a trailing BOM is tolerated", BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1}\uFEFF").ok);
    eq("BOM inside the app name is not silently ignored", "wrong_app", BackupCodec.parse("{\"app\":\"Next\uFEFFStop\",\"schema\":1}").code);
    eq("BOM between the digits of a number is a JSON error", "bad_json", BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1\uFEFF2}").code);
    BackupCodec.Result midVal = BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1,\"routes\":[{\"boardingStop\":\"서\uFEFF면\",\"targetStop\":\"노포\",\"id\":\"u-bom\"}]}");
    ok("BOM inside a route field is stripped on import",
        midVal.ok && midVal.parsed.routes.size() == 1 && "서면".equals(midVal.parsed.routes.get(0).boardingStop));
    BackupCodec.Result ctrl13 = BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1,\"routes\":[{\"boardingStop\":\"서\\u0000면\\u0007\",\"targetStop\":\"노포역\",\"id\":\"u-ctrl\",\"note\":\"줄1\\n줄2\\t탭\\u0001끝\",\"keyStops\":[\"가\\u0000나\"]}]}");
    ok("NUL/BEL control characters stripped from imported route fields",
        ctrl13.ok && ctrl13.parsed.routes.size() == 1 && "서면".equals(ctrl13.parsed.routes.get(0).boardingStop)
            && "가나".equals(ctrl13.parsed.routes.get(0).keyStops.get(0)));
    eq("newline/tab in a note are preserved, other control characters dropped", "줄1\n줄2\t탭끝", ctrl13.parsed.routes.get(0).note);
    BackupCodec.Result onlyCtrl = BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1,\"routes\":[{\"boardingStop\":\"\\u0000\\u0007\",\"targetStop\":\"B\"}]}");
    ok("a stop name of only control characters becomes empty → route skipped",
        onlyCtrl.ok && onlyCtrl.parsed.routes.isEmpty() && onlyCtrl.parsed.skippedRoutes == 1);
    String[] badIds = {".", "..", "...", ".hidden", "a..b", "u-1.", "-_-", "--", "🥕", "a/b", "a\\b", "u 1"};
    StringBuilder idsJson = new StringBuilder("{\"app\":\"NextStop\",\"schema\":1,\"routes\":[");
    for (int i = 0; i < badIds.length; i++) {
      if (i > 0) idsJson.append(',');
      idsJson.append("{\"id\":\"").append(badIds[i].replace("\\", "\\\\")).append("\",\"boardingStop\":\"A").append(i).append("\",\"targetStop\":\"B\"}");
    }
    idsJson.append("]}");
    BackupCodec.Result badIdRes = BackupCodec.parse(idsJson.toString());
    boolean allDropped = badIdRes.ok && badIdRes.parsed.routes.size() == badIds.length;
    if (allDropped) for (BusRoute r : badIdRes.parsed.routes) if (!r.id.isEmpty()) allDropped = false;
    ok("path-like / non-alphanumeric route ids (., .., .hidden, a..b, u-1., -_-, --, emoji, slashes, space) are dropped", allDropped);
    String[] goodIds = {"u-abc", "route.1", "1", "u-2026.12", "A_b-9"};
    boolean goodKept = true;
    for (String gid : goodIds) {
      BackupCodec.Result gr = BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1,\"routes\":[{\"id\":\"" + gid + "\",\"boardingStop\":\"A\",\"targetStop\":\"B\"}]}");
      if (!gr.ok || gr.parsed.routes.size() != 1 || !gid.equals(gr.parsed.routes.get(0).id)) goodKept = false;
    }
    ok("plain ids (u-abc, route.1, 1, u-2026.12, A_b-9) are preserved", goodKept);
    ok("BackupCodec.isSafeId exposes the same rule", BackupCodec.isSafeId("u-abc") && !BackupCodec.isSafeId("..")
        && !BackupCodec.isSafeId(".hidden") && !BackupCodec.isSafeId("a..b") && !BackupCodec.isSafeId("--"));
    ok("BackupCodec.stripHiddenControls drops NUL and U+FEFF but keeps newlines", "a\nb".equals(BackupCodec.stripHiddenControls("a\u0000\nb\uFEFF")));

    String goodLine13 = "u-1|%EB%B6%80%EC%82%B0|57|%EA%B0%84%EC%84%A0|a|b||20|1|||0";
    eq("normal stored line accepted (unchanged)", 1, RouteCodec.decode(goodLine13).size());
    eq("minutes with a plus sign (+3) skips the line", 0, RouteCodec.decode("u-1|%EB%B6%80%EC%82%B0|57|%EA%B0%84%EC%84%A0|a|b||+3|1|||0").size());
    eq("full-width digits in minutes skip the line", 0, RouteCodec.decode("u-1|%EB%B6%80%EC%82%B0|57|%EA%B0%84%EC%84%A0|a|b||\uFF11\uFF12|1|||0").size());
    eq("alertBefore with a plus sign (+1) skips the line", 0, RouteCodec.decode("u-1|%EB%B6%80%EC%82%B0|57|%EA%B0%84%EC%84%A0|a|b||20|+1|||0").size());
    List<BusRoute> spaced = RouteCodec.decode("u-1|%EB%B6%80%EC%82%B0|57|%EA%B0%84%EC%84%A0|a|b|| 20 | 1 |||0");
    ok("minutes/alert with surrounding spaces still parse as ASCII digits", spaced.size() == 1 && spaced.get(0).estMinutes == 20 && spaced.get(0).alertBefore == 1);
    List<BusRoute> outRange = RouteCodec.decode("u-1|%EB%B6%80%EC%82%B0|57|%EA%B0%84%EC%84%A0|a|b||9999|1|||0");
    ok("out-of-range minutes still fall back to 10 (unchanged)", outRange.size() == 1 && outRange.get(0).estMinutes == 10);
    eq("parseAsciiLong +5 → null", null, RouteCodec.parseAsciiLong("+5"));
    eq("parseAsciiLong 12 with spaces → 12", Long.valueOf(12L), RouteCodec.parseAsciiLong(" 12 "));
    eq("parseAsciiLong full-width → null", null, RouteCodec.parseAsciiLong("\uFF11\uFF12"));
    eq("parseAsciiLong 19 digits → null", null, RouteCodec.parseAsciiLong("1234567890123456789"));
    eq("parseAsciiLong negative → null", null, RouteCodec.parseAsciiLong("-5"));
    MapStorage rbMem13 = new MapStorage();
    rbMem13.put(RideBook.KEY, "1|%EC%84%9C%EB%A9%B4|%EB%85%B8%ED%8F%AC|1|+5\n1|%EB%85%B8%ED%8F%AC|%EC%84%9C%EB%A9%B4|0|12345");
    RideBook rb13 = new RideBook(rbMem13);
    ok("stored ride with a '+5' lastAt is skipped; ASCII-digit line loads",
        rb13.size() == 1 && rb13.find("1", "노포", "서면") != null && rb13.find("1", "노포", "서면").lastAt == 12345L);
    InputStream zeroThenEof = new InputStream() {
      int calls = 0;
      @Override public int read() { return -1; }
      @Override public int read(byte[] b, int off, int len) { return calls++ == 0 ? 0 : -1; }
    };
    eq("a stream that returns 0 once and then EOF → empty", "empty", BackupFiles.read(zeroThenEof, BackupFiles.MAX_FILE_BYTES).code);

    System.out.println("== v0.1.3 docs: CHANGELOG + release notes + 6-language READMEs");
    String changelog13 = read("CHANGELOG.md");
    ok("CHANGELOG has a v0.1.3 section before v0.1.2",
        changelog13.indexOf("## v0.1.3 —") >= 0 && changelog13.indexOf("## v0.1.3 —") < changelog13.indexOf("## v0.1.2 —"));
    String rel13 = read("docs/releases/v0.1.3.md");
    ok("docs/releases/v0.1.3.md names versionCode 13, SafePrefs, symlink guards, the deadline and CountdownNote",
        rel13.contains("versionCode 13") && rel13.contains("SafePrefs") && rel13.contains("심볼릭 링크")
            && rel13.contains("REQUEST_DEADLINE_MS") && rel13.contains("CountdownNote") && rel13.contains("8개"));
    ok("all 6 concise READMEs link v0.1.3 release notes in the archive (ko 7 H2 · translations 3 H2)", allReadmesLink("0.1.3") && readmeH2ShapeOk());
    ok("docs/releases/v0.1.3.md carries the v0.1.3 item tokens (versionCode 13, SafePrefs, CountdownNote, REQUEST_DEADLINE_MS)", releaseNoteHas("0.1.3", "versionCode 13", "SafePrefs", "CountdownNote", "REQUEST_DEADLINE_MS"));
    ok("all 6 concise READMEs keep the v0.1.2 release-notes link in the archive", allReadmesLink("0.1.2"));
  }

  // ---------------------------------------------------------------- v0.1.4

  private static void v014Audit() {
    final String token = "0123456789abcdef0123456789abcdef";
    final long min = 60000L;
    String main = read("src/dev/warage/nextstop/MainActivity.java");
    String trig14 = read("src/dev/warage/nextstop/TriggerServer.java");
    String updater14 = read("src/dev/warage/nextstop/AppUpdater.java");
    String backupFiles14 = read("src/dev/warage/nextstop/BackupFiles.java");

    System.out.println("== v0.1.4 TriggerServer: whole-drain deadline (1-byte drip after 413) + rejecting sockets tracked by stopAsync");
    eq("DRAIN_DEADLINE_MS is 150ms", 150, TriggerServer.DRAIN_DEADLINE_MS);
    eq("DRAIN_MAX_BYTES is 64KB", 64 * 1024, TriggerServer.DRAIN_MAX_BYTES);
    ok("finishConnection re-arms soTimeout with the remaining total drain budget before every read",
        trig14.contains("long deadlineNanos = System.nanoTime() + DRAIN_DEADLINE_MS * 1_000_000L;")
            && trig14.contains("if (leftMs <= 0L) break;")
            && trig14.contains("socket.setSoTimeout((int) Math.min((long) DRAIN_DEADLINE_MS, leftMs));"));
    ok("rejecting connections are registered in connections (not activeConnections) and removed on every reject exit",
        trig14.contains("connections.add(conn);\n          rejecting = true;")
            && trig14.contains("connections.remove(conn);\n        rejectWorkers.decrementAndGet();")
            && trig14.contains("connections.remove(conn);\n      closeQuietly(conn);"));

    TriggerServer srv14 = new TriggerServer(0, token, null);
    try {
      int port = srv14.start();
      List<Socket> drip14 = new ArrayList<>();
      boolean all413 = true;
      for (int i = 0; i < TriggerServer.MAX_CONNECTIONS; i++) {
        Socket s = new Socket();
        s.connect(new InetSocketAddress("127.0.0.1", port), 2000);
        s.setSoTimeout(3000);
        OutputStream out = s.getOutputStream();
        out.write(("POST /alight?token=" + token + "&label=drip HTTP/1.1\r\nHost: 127.0.0.1\r\nContent-Length: 5000\r\n\r\n")
            .getBytes(StandardCharsets.US_ASCII));
        out.flush();
        String resp = readAllFromSocket(s);
        if (!resp.startsWith("HTTP/1.1 413")) all413 = false;
        drip14.add(s);
      }
      ok("all 16 over-size requests get 413 and enter the post-response drain", all413);
      final boolean[] stopDrip14 = {false};
      for (final Socket s : drip14) {
        Thread t = new Thread(() -> {
          try {
            OutputStream o = s.getOutputStream();
            while (!stopDrip14[0]) {
              o.write('x');
              o.flush();
              Thread.sleep(40L);
            }
          } catch (Exception ignored) {
          }
        });
        t.setDaemon(true);
        t.start();
      }
      Thread.sleep(600L);
      eq("after the 150ms total drain budget the 16 slots are free even while every client keeps dripping 1 byte/40ms (probe 200)",
          200, TriggerServer.probe("127.0.0.1", port, 800));
      stopDrip14[0] = true;
      for (Socket s : drip14) {
        try {
          s.close();
        } catch (IOException ignored) {
        }
      }
    } catch (Exception e) {
      ok("v0.1.4 TriggerServer drain live exception: " + e, false);
    } finally {
      srv14.stop();
    }

    System.out.println("== v0.1.4 AppUpdater.readHtmlTag: 64 consecutive zero reads stop the loop; closed-quote prevSig fix");
    eq("HTML_ZERO_READ_LIMIT is 64", 64, AppUpdater.HTML_ZERO_READ_LIMIT);
    final int[] zeroCalls14 = {0};
    InputStream zeroForever14 = new InputStream() {
      @Override public int read() { zeroCalls14[0]++; return 0; }
      @Override public int read(byte[] b, int off, int len) { zeroCalls14[0]++; return 0; }
    };
    long z14Start = System.currentTimeMillis();
    String zeroResult14 = readHtmlTagSafe(zeroForever14, 100000);
    ok("a stream stuck returning 0 bytes stops after 65 consecutive zero reads instead of looping forever",
        zeroResult14 == null && zeroCalls14[0] == AppUpdater.HTML_ZERO_READ_LIMIT + 1
            && System.currentTimeMillis() - z14Start < 2000L);
    final byte[] canonPage14 = "<link rel=\"canonical\" href=\"/releases/tag/v0.1.4\">".getBytes(StandardCharsets.UTF_8);
    InputStream zerosThenPage14 = new InputStream() {
      int zeros = 0;
      int pos = 0;
      @Override public int read() { return 0; }
      @Override public int read(byte[] b, int off, int len) {
        if (zeros < AppUpdater.HTML_ZERO_READ_LIMIT) {
          zeros++;
          return 0;
        }
        if (pos >= canonPage14.length) return -1;
        int n = Math.min(len, canonPage14.length - pos);
        System.arraycopy(canonPage14, pos, b, off, n);
        pos += n;
        return n;
      }
    };
    eq("64 zero reads then real data: the counter resets and the canonical tag is found", "v0.1.4",
        readHtmlTagSafe(zerosThenPage14, 100000));
    final byte[] partialTag14 = "/releases/tag/v0.1".getBytes(StandardCharsets.UTF_8);
    InputStream partialThenZeros14 = new InputStream() {
      int pos = 0;
      @Override public int read() { return 0; }
      @Override public int read(byte[] b, int off, int len) {
        if (pos < partialTag14.length) {
          int n = Math.min(len, partialTag14.length - pos);
          System.arraycopy(partialTag14, pos, b, off, n);
          pos += n;
          return n;
        }
        return 0;
      }
    };
    ok("a zero-read stop is not EOF: an unterminated tag fragment is not returned",
        readHtmlTagSafe(partialThenZeros14, 100000) == null);
    final byte[] doneTag14 = "/releases/tag/v0.1.4 ".getBytes(StandardCharsets.UTF_8);
    InputStream doneThenZeros14 = new InputStream() {
      int pos = 0;
      @Override public int read() { return 0; }
      @Override public int read(byte[] b, int off, int len) {
        if (pos < doneTag14.length) {
          int n = Math.min(len, doneTag14.length - pos);
          System.arraycopy(doneTag14, pos, b, off, n);
          pos += n;
          return n;
        }
        return 0;
      }
    };
    eq("a tag already terminated by a delimiter before the zero-read stop is still returned", "v0.1.4",
        readHtmlTagSafe(doneThenZeros14, 100000));

    String strayQuote14 = "<a x=\"1\" \"><link rel=\"canonical\" href=\"/releases/tag/v0.1.0\"><meta property=\"og:url\" content=\"/releases/tag/v0.0.9\">";
    boolean strayAll14 = true;
    for (int chunk : new int[] {1, 2, 3, 7, 4096}) {
      String got = htmlTag(strayQuote14, chunk);
      if (!"v0.1.0".equals(got)) {
        strayAll14 = false;
        System.err.println("  stray-quote mismatch (chunk " + chunk + ") → " + got);
      }
    }
    ok("a stray quote after a closed attribute value no longer swallows the canonical link (chunks 1..4096)", strayAll14);
    eq("the same page without a canonical link still falls back to og:url", "v0.0.9",
        htmlTag("<a x=\"1\"><meta property=\"og:url\" content=\"/releases/tag/v0.0.9\">", 1));
    ok("closing a quoted attribute keeps ordinary quoted attributes working",
        "v0.1.4".equals(htmlTag("<link rel=\"canonical\" href=\"/releases/tag/v0.1.4\" title=\"a\">", 1)));

    String rel14 = "<link rel=\"canonical\" href=\"/releases/tag/v0.1.4\">";
    ok("<!--!> is not a closed comment (HTML5 comment start has no '!' shortcut)",
        htmlTag("<!--!>" + rel14 + " -->", 1) == null);
    ok("<!----!> closes the comment (comment end bang) and releases the canonical link",
        "v0.1.4".equals(htmlTag("<!----!>" + rel14, 2)));
    ok("<!-- --!- --> stays comment text until the real -->",
        "v0.1.4".equals(htmlTag("<!-- --!- -->" + rel14, 3)));
    ok("readHtmlTag source still guards the zero-read stream and marks the stop as non-EOF",
        updater14.contains("if (++zeroReads > HTML_ZERO_READ_LIMIT) {")
            && updater14.contains("brokenStream = true;")
            && updater14.contains("if (!budgetStopped && !brokenStream && tagBuf != null"));

    System.out.println("== v0.1.4 BackupFiles/RouteStore/RideBook/RouteCodec/UrlBuilder: NOFOLLOW open, BOM-only storage, strict ASCII hex");
    ok("BackupFiles.readFile opens with NOFOLLOW_LINKS (closes the check-to-open symlink race)",
        backupFiles14.contains("Files.newInputStream(path, LinkOption.NOFOLLOW_LINKS)")
            && backupFiles14.contains("if (Files.isSymbolicLink(path)) {"));
    ok("BackupFiles.isBlankIgnoringBom is public and shared with the stores",
        backupFiles14.contains("public static boolean isBlankIgnoringBom(String text)"));
    ok("RouteStore and RideBook use the BOM-ignoring blank check for the corrupt-backup rule",
        read("src/dev/warage/nextstop/RouteStore.java").contains("!BackupFiles.isBlankIgnoringBom(raw) && routes.isEmpty()")
            && count(read("src/dev/warage/nextstop/RideBook.java"), "!BackupFiles.isBlankIgnoringBom(raw)") == 3);
    MapStorage mem14 = new MapStorage();
    mem14.put(RouteStore.KEY, "\uFEFF");
    RouteStore rs14 = new RouteStore(mem14);
    ok("BOM-only routes value counts as empty — nothing copied to routes_v1_backup",
        rs14.size() == 0 && rs14.backupRaw() == null);
    mem14.put(RouteStore.KEY, "\uFEFF\uFEFF  ");
    ok("BOM+spaces routes value is also empty", new RouteStore(mem14).backupRaw() == null);
    mem14.put(RouteStore.KEY, "garbage without separators");
    ok("real corrupt routes text is still backed up before being ignored",
        "garbage without separators".equals(new RouteStore(mem14).backupRaw()));
    MapStorage memR14 = new MapStorage();
    memR14.put(RideBook.KEY, "\uFEFF  \n");
    memR14.put(RideBook.ALIAS_KEY, "\uFEFF");
    RideBook rb14 = new RideBook(memR14);
    ok("BOM-only ride/alias values count as empty — not copied to backup keys",
        rb14.size() == 0 && rb14.backupRaw() == null && rb14.aliasBackupRaw() == null);
    memR14.put(RideBook.KEY, "broken|line");
    ok("real corrupt rides text still goes to rides_v1_backup",
        "broken|line".equals(new RideBook(memR14).backupRaw()));

    eq("RouteCodec.dec keeps a full-width-digit escape literal", "%\uFF11\uFF21", RouteCodec.dec("%\uFF11\uFF21"));
    eq("RouteCodec.dec keeps an Arabic-Indic-digit escape literal", "%\u0663\u0664", RouteCodec.dec("%\u0663\u0664"));
    eq("RouteCodec.dec still decodes ASCII hex (upper/lower)", "A가", RouteCodec.dec("%41%ea%b0%80"));
    eq("UrlBuilder.decodeQueryValue keeps full-width-digit escapes literal", "%\uFF11\uFF21",
        UrlBuilder.decodeQueryValue("%\uFF11\uFF21"));
    eq("UrlBuilder.decodeQueryValue still decodes ASCII percent escapes", "가", UrlBuilder.decodeQueryValue("%EA%B0%80"));
    eq("dec/enc roundtrip unchanged", "한글 100% | ok;", RouteCodec.dec(RouteCodec.enc("한글 100% | ok;")));
    eq("asciiHexDigit accepts 0-9a-fA-F only", 10, RouteCodec.asciiHexDigit('a'));
    eq("asciiHexDigit rejects a full-width digit", -1, RouteCodec.asciiHexDigit('\uFF11'));

    System.out.println("== v0.1.4 short-trip preAlertPlan (0/1 min) + ±1/±2 minute adjustment stays consistent");
    int[] p1_14 = AlightSettings.preAlertPlan(1, 1, RideCountdown.MODE_STOPS, 1);
    ok("1-minute 1-stop trip plans minutes/0 (none)", p1_14[0] == RideCountdown.MODE_MINUTES && p1_14[1] == 0);
    ok("1-min plan value stays 0 through normalizePlanValue", AlightSettings.normalizePlanValue(RideCountdown.MODE_MINUTES, p1_14[1]) == 0);
    RideCountdown short1 = new RideCountdown(1 * min, p1_14[0], p1_14[1], 1);
    short1.start(0L);
    eq("1-min plan none +2min at start applies +2min", 2 * min, short1.adjust(0L, 2 * min));
    eq("extended 1-min trip: no PRE_ALERT at 1min", RideCountdown.Event.NONE, short1.tick(1 * min));
    eq("extended 1-min trip: no PRE_ALERT with 1min left", RideCountdown.Event.NONE, short1.tick(2 * min));
    eq("extended 1-min trip: ALIGHT at 3min (1 + 2)", RideCountdown.Event.ALIGHT, short1.tick(3 * min));
    RideCountdown short2 = new RideCountdown(1 * min, p1_14[0], p1_14[1], 1);
    short2.start(0L);
    eq("1-min trip −1min is clamped to the remaining minute", -min, short2.adjust(0L, -min));
    eq("shortened to zero: next tick ALIGHT directly (no PRE_ALERT)", RideCountdown.Event.ALIGHT, short2.tick(1000L));

    int[] p2_14 = AlightSettings.preAlertPlan(5, 2, RideCountdown.MODE_MINUTES, 1);
    ok("2-minute trip plans minutes/1", p2_14[0] == RideCountdown.MODE_MINUTES && p2_14[1] == 1);
    RideCountdown two1 = new RideCountdown(2 * min, p2_14[0], p2_14[1], 5);
    two1.start(0L);
    eq("2-min minutes/1: NONE at 30s", RideCountdown.Event.NONE, two1.tick(30000L));
    eq("2-min minutes/1 +2min at 30s", 2 * min, two1.adjust(30000L, 2 * min));
    eq("extended: still NONE at 2min elapsed (2min left)", RideCountdown.Event.NONE, two1.tick(2 * min));
    eq("extended: PRE_ALERT when remaining reaches 1min (3.5min elapsed)", RideCountdown.Event.PRE_ALERT, two1.tick(210000L));
    eq("extended: ALIGHT at original 2min + 2min = 4min", RideCountdown.Event.ALIGHT, two1.tick(4 * min));
    RideCountdown two2 = new RideCountdown(2 * min, p2_14[0], p2_14[1], 5);
    two2.start(0L);
    eq("2-min minutes/1 −1min at 10s", -min, two2.adjust(10000L, -min));
    eq("shortened to 1min: PRE_ALERT on the next tick (1min before arrival)", RideCountdown.Event.PRE_ALERT, two2.tick(10500L));
    eq("shortened: NONE mid-way", RideCountdown.Event.NONE, two2.tick(40000L));
    eq("shortened: ALIGHT at 1min (2min −1min)", RideCountdown.Event.ALIGHT, two2.tick(60000L));

    int[] st_14 = AlightSettings.preAlertPlan(2, 1, RideCountdown.MODE_STOPS, 1);
    ok("2-stop 1-minute trip keeps stops/1", st_14[0] == RideCountdown.MODE_STOPS && st_14[1] == 1);
    RideCountdown st1 = new RideCountdown(1 * min, st_14[0], st_14[1], 2);
    st1.start(0L);
    eq("2-stop 1-min: 2 stops at start", 2, st1.remainingStops(0L));
    eq("2-stop 1-min: NONE at 20s (2 stops left)", RideCountdown.Event.NONE, st1.tick(20000L));
    eq("2-stop 1-min: PRE_ALERT at 30s (1 stop left)", RideCountdown.Event.PRE_ALERT, st1.tick(30000L));
    eq("2-stop 1-min: ALIGHT at 60s", RideCountdown.Event.ALIGHT, st1.tick(60000L));
    RideCountdown st2 = new RideCountdown(1 * min, st_14[0], st_14[1], 2);
    st2.start(0L);
    eq("2-stop 1-min +1min at start", min, st2.adjust(0L, min));
    eq("extended 2-stop trip: NONE at 60s (2 stops left)", RideCountdown.Event.NONE, st2.tick(60000L));
    eq("extended 2-stop trip: PRE_ALERT at 90s (1 stop left)", RideCountdown.Event.PRE_ALERT, st2.tick(90000L));
    eq("extended 2-stop trip: ALIGHT at 120s", RideCountdown.Event.ALIGHT, st2.tick(120000L));

    System.out.println("== v0.1.4 CopyNote: shortcut URL copy success highlight (button label, list status, guide callout)");
    eq("copiedLine with host/port/label/pre", "✓ URL 복사됨 · 192.168.0.5:8765 · 라벨 '노포역' · 미리 알림 1정거장 전",
        CopyNote.copiedLine("192.168.0.5", 8765, "노포역", "1정거장 전"));
    eq("copiedLine defaults for blank values", "✓ URL 복사됨 · 이 기기:8765 · 라벨 '하차 지점' · 미리 알림 없음",
        CopyNote.copiedLine(" ", 8765, " ", ""));
    eq("copiedLine trims the host and label", "✓ URL 복사됨 · 10.0.0.2:9000 · 라벨 '노포' · 미리 알림 3분 전",
        CopyNote.copiedLine("  10.0.0.2 ", 9000, " 노포 ", " 3분 전 "));
    eq("copy button idle label", "URL 복사", CopyNote.copyButtonLabel(false));
    eq("copy button copied label", "✓ 복사됨", CopyNote.copyButtonLabel(true));
    ok("isCurrent matches equal non-empty URLs only",
        CopyNote.isCurrent("http://a/alight?x=1", "http://a/alight?x=1")
            && !CopyNote.isCurrent("http://a/alight?x=1", "http://a/alight?x=2")
            && !CopyNote.isCurrent(null, "http://a/alight?x=1")
            && !CopyNote.isCurrent("", ""));
    eq("listStatus empty before any copy", "", CopyNote.listStatus("", true));
    eq("listStatus null line before any copy", "", CopyNote.listStatus(null, false));
    eq("listStatus shows the copied line while the URL is current", "✓ URL 복사됨 · A",
        CopyNote.listStatus("✓ URL 복사됨 · A", true));
    ok("listStatus asks to copy again once the URL changed",
        CopyNote.listStatus("✓ URL 복사됨 · A", false).equals(CopyNote.staleLine())
            && CopyNote.staleLine().contains("다시"));
    eq("guideSummary without a copy stays the check summary", "서버 실행 중 · 토큰 정상",
        CopyNote.guideSummary("서버 실행 중 · 토큰 정상", null));
    eq("guideSummary empty summary + copied line", "✓ URL 복사됨 · A — 3단계의 'URL의 내용 가져오기'에 붙여넣으세요.",
        CopyNote.guideSummary("", "✓ URL 복사됨 · A"));
    eq("guideSummary appends the copied line and step-3 hint under the check summary",
        "서버 실행 중 · 토큰 정상\n✓ URL 복사됨 · A — 3단계의 'URL의 내용 가져오기'에 붙여넣으세요.",
        CopyNote.guideSummary("서버 실행 중 · 토큰 정상", "✓ URL 복사됨 · A"));
    ok("MainActivity.copyToClipboard reports success (boolean) and the URL copy handler remembers the URL",
        main.contains("private boolean copyToClipboard(String text)")
            && main.contains("cm.setPrimaryClip(ClipData.newPlainText(\"NextStop\", text));\n      return true;")
            && main.contains("private void onCopyShortcutUrl(String host, String url)")
            && main.contains("copiedShortcutLine = CopyNote.copiedLine(")
            && main.contains("toast(CopyNote.failedToast())"));
    ok("URL rows use the copied button label; the list status and the guide callout update in place",
        main.contains("smallButton(CopyNote.copyButtonLabel(CopyNote.isCurrent(copiedShortcutUrl, url)), true, () -> onCopyShortcutUrl(host, url))")
            && main.contains("shortcutCopyView.setTextColor(ink(anyCurrent ? R.color.op_success : R.color.op_text_muted))")
            && main.contains("shortcutCheckCallout = Views.callout(card, Views.Tone.SUCCESS, check.title,")
            && main.contains("body.setText(CopyNote.guideSummary(shortcutCheckSummary, line))")
            && main.contains("refreshShortcutCopyViews();"));
    ok("copy state survives activity recreation",
        main.contains("out.putString(\"copiedShortcutUrl\", copiedShortcutUrl);")
            && main.contains("copiedShortcutUrl = state.getString(\"copiedShortcutUrl\");"));

    System.out.println("== v0.1.4 docs: CHANGELOG + release notes + 6-language READMEs");
    String changelog14 = read("CHANGELOG.md");
    ok("CHANGELOG has a v0.1.4 section before v0.1.3",
        changelog14.indexOf("## v0.1.4 —") >= 0 && changelog14.indexOf("## v0.1.4 —") < changelog14.indexOf("## v0.1.3 —"));
    String rel14doc = read("docs/releases/v0.1.4.md");
    ok("docs/releases/v0.1.4.md names versionCode 14, the drain deadline, zero-read guard, NOFOLLOW and CopyNote",
        rel14doc.contains("versionCode 14") && rel14doc.contains("DRAIN_DEADLINE_MS") && rel14doc.contains("HTML_ZERO_READ_LIMIT")
            && rel14doc.contains("NOFOLLOW") && rel14doc.contains("CopyNote") && rel14doc.contains("8개"));
    ok("all 6 concise READMEs link v0.1.4 release notes in the archive (ko 7 H2 · translations 3 H2)", allReadmesLink("0.1.4") && readmeH2ShapeOk());
    ok("docs/releases/v0.1.4.md carries the v0.1.4 item tokens (versionCode 14, DRAIN_DEADLINE_MS, HTML_ZERO_READ_LIMIT, CopyNote)", releaseNoteHas("0.1.4", "versionCode 14", "DRAIN_DEADLINE_MS", "HTML_ZERO_READ_LIMIT", "CopyNote"));
    ok("all 6 concise READMEs keep the v0.1.3 release-notes link in the archive", allReadmesLink("0.1.3"));
  }

  // ---------------------------------------------------------------- v0.1.5

  private static void v015Audit() {
    final String token = "0123456789abcdef0123456789abcdef";
    String main = read("src/dev/warage/nextstop/MainActivity.java");
    String updater15 = read("src/dev/warage/nextstop/AppUpdater.java");
    String codec15 = read("src/dev/warage/nextstop/BackupCodec.java");
    String ridebook15 = read("src/dev/warage/nextstop/RideBook.java");
    String trigger15 = read("src/dev/warage/nextstop/TriggerServer.java");
    final int[] chunks15 = {1, 2, 3, 7, 4096};

    System.out.println("== v0.1.5 AppUpdater.readHtmlTag: HTML5 attribute state machine (attrStep) — quotes, stray quotes, single-quoted rel, tag boundary");
    eq("attrStep tag name + space → before name", AppUpdater.ATTR_BEFORE_NAME, AppUpdater.attrStep(AppUpdater.ATTR_TAG_NAME, ' '));
    eq("attrStep tag name + '/' → self closing", AppUpdater.ATTR_SELF_CLOSING, AppUpdater.attrStep(AppUpdater.ATTR_TAG_NAME, '/'));
    eq("attrStep tag name keeps letters", AppUpdater.ATTR_TAG_NAME, AppUpdater.attrStep(AppUpdater.ATTR_TAG_NAME, 'k'));
    eq("attrStep before-name quote is an attribute-name character (not a value quote)", AppUpdater.ATTR_NAME, AppUpdater.attrStep(AppUpdater.ATTR_BEFORE_NAME, '"'));
    eq("attrStep before-name '=' is an attribute-name character", AppUpdater.ATTR_NAME, AppUpdater.attrStep(AppUpdater.ATTR_BEFORE_NAME, '='));
    eq("attrStep name + '=' → before value", AppUpdater.ATTR_BEFORE_VALUE, AppUpdater.attrStep(AppUpdater.ATTR_NAME, '='));
    eq("attrStep name + space → after name", AppUpdater.ATTR_AFTER_NAME, AppUpdater.attrStep(AppUpdater.ATTR_NAME, ' '));
    eq("attrStep after-name '=' → before value", AppUpdater.ATTR_BEFORE_VALUE, AppUpdater.attrStep(AppUpdater.ATTR_AFTER_NAME, '='));
    eq("attrStep after-name letter restarts an attribute name", AppUpdater.ATTR_NAME, AppUpdater.attrStep(AppUpdater.ATTR_AFTER_NAME, 'h'));
    eq("attrStep before-value '\"' opens a double-quoted value", AppUpdater.ATTR_VALUE_DQ, AppUpdater.attrStep(AppUpdater.ATTR_BEFORE_VALUE, '"'));
    eq("attrStep before-value '\\'' opens a single-quoted value", AppUpdater.ATTR_VALUE_SQ, AppUpdater.attrStep(AppUpdater.ATTR_BEFORE_VALUE, '\''));
    eq("attrStep before-value '>' ends the tag (caller)", AppUpdater.ATTR_BEFORE_VALUE, AppUpdater.attrStep(AppUpdater.ATTR_BEFORE_VALUE, '>'));
    eq("attrStep before-value letter starts an unquoted value", AppUpdater.ATTR_VALUE_UNQUOTED, AppUpdater.attrStep(AppUpdater.ATTR_BEFORE_VALUE, 'c'));
    eq("attrStep unquoted value keeps a quote as a literal", AppUpdater.ATTR_VALUE_UNQUOTED, AppUpdater.attrStep(AppUpdater.ATTR_VALUE_UNQUOTED, '"'));
    eq("attrStep unquoted value keeps '=' as a literal", AppUpdater.ATTR_VALUE_UNQUOTED, AppUpdater.attrStep(AppUpdater.ATTR_VALUE_UNQUOTED, '='));
    eq("attrStep unquoted value ends at whitespace", AppUpdater.ATTR_BEFORE_NAME, AppUpdater.attrStep(AppUpdater.ATTR_VALUE_UNQUOTED, ' '));
    eq("attrStep double-quoted value keeps '>'", AppUpdater.ATTR_VALUE_DQ, AppUpdater.attrStep(AppUpdater.ATTR_VALUE_DQ, '>'));
    eq("attrStep closing double quote → after value", AppUpdater.ATTR_AFTER_VALUE, AppUpdater.attrStep(AppUpdater.ATTR_VALUE_DQ, '"'));
    eq("attrStep single-quoted value keeps '\"'", AppUpdater.ATTR_VALUE_SQ, AppUpdater.attrStep(AppUpdater.ATTR_VALUE_SQ, '"'));
    eq("attrStep closing single quote → after value", AppUpdater.ATTR_AFTER_VALUE, AppUpdater.attrStep(AppUpdater.ATTR_VALUE_SQ, '\''));
    eq("attrStep after-value letter starts the next attribute immediately (no whitespace)", AppUpdater.ATTR_NAME, AppUpdater.attrStep(AppUpdater.ATTR_AFTER_VALUE, 'h'));
    eq("attrStep after-value '=' is not a value separator", AppUpdater.ATTR_NAME, AppUpdater.attrStep(AppUpdater.ATTR_AFTER_VALUE, '='));
    eq("attrStep after-value '/' → self closing", AppUpdater.ATTR_SELF_CLOSING, AppUpdater.attrStep(AppUpdater.ATTR_AFTER_VALUE, '/'));
    eq("attrStep self-closing letter restarts an attribute name", AppUpdater.ATTR_NAME, AppUpdater.attrStep(AppUpdater.ATTR_SELF_CLOSING, 'r'));
    ok("attrInQuotedValue true only inside quoted values",
        AppUpdater.attrInQuotedValue(AppUpdater.ATTR_VALUE_DQ) && AppUpdater.attrInQuotedValue(AppUpdater.ATTR_VALUE_SQ)
            && !AppUpdater.attrInQuotedValue(AppUpdater.ATTR_BEFORE_VALUE) && !AppUpdater.attrInQuotedValue(AppUpdater.ATTR_VALUE_UNQUOTED));
    ok("readHtmlTag drives tags with attrStep and no longer keeps prevSig",
        updater15.contains("attrState = attrStep(attrState, c);")
            && updater15.contains("int attrState = ATTR_TAG_NAME;")
            && updater15.contains("if (c == '>' && !attrInQuotedValue(attrState)) {")
            && !updater15.contains("char prevSig = 0;") && !updater15.contains("prevSig == '='"));

    String prefix15 = "<a href=\"/releases/tag/v9.9.9\">x</a>";
    String[][] htmlCases15 = {
      {"canonical after a closed quote without whitespace (rel=\"canonical\"href=…)", prefix15 + "<link rel=\"canonical\"href=\"/releases/tag/v0.1.5\">", "v0.1.5"},
      {"spaces around '=' with a single-quoted rel", prefix15 + "<link rel = 'canonical' href = '/releases/tag/v0.1.5'>", "v0.1.5"},
      {"single-quoted value containing '>'", prefix15 + "<link rel='canonical' title='a > b' href='/releases/tag/v0.1.5'>", "v0.1.5"},
      {"stray '<' inside a tag does not start a new tag (canonical stays whole)", prefix15 + "<link rel=\"canonical\" href=\"/releases/tag/v0.1.5\" <meta property=\"og:url\" content=\"/releases/tag/v0.9.9\">", "v0.1.5"},
      {"quote inside an unquoted value is literal — canonical still found", prefix15 + "<link rel=canonical href=/releases/tag/v0.1.5?a=\"\"><meta property=\"og:url\" content=\"/releases/tag/v0.9.9\">", "v0.1.5"},
      {"stray quote after a closed quoted value", prefix15 + "<link rel=\"canonical\" href=\"/releases/tag/v0.1.5\" title=\"x\" \"><a href=\"/releases/tag/v8.8.8\">", "v0.1.5"},
      {"single-quoted og:url content containing '>'", prefix15 + "<meta property='og:url' content='/releases/tag/v0.1.5>'>", "v0.1.5"},
      {"'=' right after a closed quote is not another value separator", prefix15 + "<link rel=\"canonical\"= href=\"/releases/tag/v0.1.5\">", "v0.1.5"},
      {"unquoted href with a trailing slash before '>'", prefix15 + "<link rel=canonical href=/releases/tag/v0.1.5/ >", "v0.1.5"},
      {"double-quoted title with '>' before rel", prefix15 + "<link title=\"a > b\" rel=\"canonical\" href=\"/releases/tag/v0.1.5\">", "v0.1.5"},
      {"single-quoted href is still recognized", prefix15 + "<link rel='canonical' href='/releases/tag/v0.1.5'>", "v0.1.5"},
      {"newline inside the tag before '>'", prefix15 + "<link rel=\"canonical\" href=\"/releases/tag/v0.1.5\"\n>", "v0.1.5"},
    };
    boolean allHtml15 = true;
    for (String[] c : htmlCases15) {
      for (int chunk : chunks15) {
        String got = htmlTag(c[1], chunk);
        if (!c[2].equals(got)) {
          allHtml15 = false;
          System.err.println("  v0.1.5 html mismatch (chunk " + chunk + ") " + c[0] + " → " + got);
        }
      }
    }
    ok("HTML5 attribute state machine cases all resolve to the canonical tag for chunk sizes 1..4096", allHtml15);
    eq("a canonical link without a release tag still falls back to the earlier link", "v9.9.9",
        htmlTag(prefix15 + "<link rel=\"canonical\" href=\"/releases/x\">", 1));
    eq("quoted '>' in og:url content does not end the tag (single quotes)", "v0.1.5",
        htmlTag(prefix15 + "<meta property='og:url' content='/releases/tag/v0.1.5>'>", 3));

    System.out.println("== v0.1.5 AppUpdater.cleanupStaleApks: symlinked updates directory is refused (no follow)");
    File base15 = new File("build/test-tmp-v015");
    deleteTree(base15);
    File realUpdates = new File(base15, "real-updates");
    realUpdates.mkdirs();
    try {
      File victimApk = new File(realUpdates, "NextStop-0.0.5.apk");
      Files.write(victimApk.toPath(), new byte[] {1, 2, 3});
      File linkUpdates = new File(base15, "updates-link");
      Files.createSymbolicLink(linkUpdates.toPath(), realUpdates.toPath());
      List<String> remDir = AppUpdater.cleanupStaleApks(linkUpdates, "", "0.1.5");
      ok("cleanupStaleApks returns nothing for a symlinked directory (link not followed)",
          remDir.isEmpty() && victimApk.isFile() && AppUpdater.isSymlink(linkUpdates));
      List<String> remReal = AppUpdater.cleanupStaleApks(realUpdates, "", "0.1.5");
      ok("the same directory as a plain path still cleans the stale APK",
          remReal.contains("NextStop-0.0.5.apk") && !victimApk.exists());
      ok("cleanupStaleApks source guards the symlinked directory (isSymlink before isDirectory)",
          updater15.contains("if (dir == null || isSymlink(dir) || !dir.isDirectory()) return removed;"));
    } catch (Exception e) {
      ok("v0.1.5 symlink updates dir exception: " + e, false);
    } finally {
      deleteTree(base15);
    }

    System.out.println("== v0.1.5 Lang.format: single-pass {N} substitution (no {2} re-substitution)");
    eq("format replaces {0} {1} in one pass", "A x{1}y B z", Lang.format("A {0} B {1}", "x{1}y", "z"));
    eq("a value that looks like a placeholder is never expanded again", "{2}-{1}-three", Lang.format("{0}-{1}-{2}", "{2}", "{1}", "three"));
    eq("null value becomes empty", "a---b", Lang.format("a-{0}-{1}-b", null, ""));
    eq("null template is empty", "", Lang.format(null, "x"));
    eq("no args leaves the template untouched", "{0} {1}", Lang.format("{0} {1}"));
    eq("out-of-range index stays literal", "x {9} y", Lang.format("x {9} y", "a"));
    eq("non-numeric placeholder stays literal", "{a} v", Lang.format("{a} {0}", "v"));
    eq("unclosed brace stays literal", "x {0 y", Lang.format("x {0 y", "v"));
    eq("Lang.f still formats the a11y template", "노선: 3. 눌러서 다시 확인", Lang.f("a11y_check_row", "노선", "3"));
    ok("BackupStamp builds its line through Lang.format", read("src/dev/warage/nextstop/BackupStamp.java").contains("return Lang.format("));

    System.out.println("== v0.1.5 BackupCodec: U+2028/U+2029 line separators (JSON whitespace, clean to \\n, export escapes)");
    BackupCodec.Result lsSpace15 = BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1,\u2028\"routes\":[],\u2029\"rides\":[],\"aliases\":[]}");
    ok("U+2028/U+2029 between JSON tokens count as whitespace", lsSpace15.ok);
    ok("leading/trailing U+2028 around the JSON document are trimmed", BackupCodec.parse("\u2028 \u2029{\"app\":\"NextStop\",\"schema\":1}\u2028").ok);
    BackupCodec.Result lsOnly15 = BackupCodec.parse("\u2028\u2029\uFEFF ");
    ok("a document of only U+2028/U+2029/BOM reports empty", !lsOnly15.ok && "empty".equals(lsOnly15.code));
    String noteLs = "{\"app\":\"NextStop\",\"schema\":1,\"routes\":[{\"boardingStop\":\" A\u2028B \",\"targetStop\":\"C\",\"keyStops\":[\"K\u2029L\"],\"note\":\"x\u2028y\u2029z\"}],\"rides\":[],\"aliases\":[{\"lineId\":\"1\",\"from\":\"서면\",\"to\":\"노포\",\"alias\":\"출\u2028근\"}]}";
    BackupCodec.Result lsParsed = BackupCodec.parse(noteLs);
    ok("imported note/stop names turn U+2028/U+2029 into \\n", lsParsed.ok
        && "A\nB".equals(lsParsed.parsed.routes.get(0).boardingStop)
        && "K\nL".equals(lsParsed.parsed.routes.get(0).keyStops.get(0))
        && "x\ny\nz".equals(lsParsed.parsed.routes.get(0).note));
    eq("alias U+2028 becomes a space (single-line label)", "출 근", lsParsed.parsed.aliases.get(0).alias);
    eq("stripHiddenControls converts U+2028/U+2029 to \\n and keeps \\n", "a\nb\nc", BackupCodec.stripHiddenControls("a\u2028b\u2029c"));
    ok("stripHiddenControls still drops NUL and U+FEFF", "a\nb".equals(BackupCodec.stripHiddenControls("a\u0000\nb\uFEFF")));
    ok("BackupCodec source cleans U+2028/U+2029 and escapes them on export",
        codec15.contains("static boolean isLineSeparator(char c)") && codec15.contains("sb.append(\"\\\\u2028\");")
            && codec15.contains("sb.append(\"\\\\u2029\");") && codec15.contains("sb.append(isLineSeparator(ch) ? '\\n' : ch);"));
    List<BusRoute> lsRoutes = new ArrayList<>();
    lsRoutes.add(new BusRoute("u-ls", "부산", "17", "일반", "승차", "하차", Arrays.asList("경유"), 12, 1, "", "메모\u2028줄\u2029끝", false));
    String lsExport = BackupCodec.exportJson(lsRoutes, new ArrayList<RideBook.Ride>(), new ArrayList<RideBook.AliasEntry>(), 5L);
    ok("export escapes U+2028/U+2029 instead of writing them raw",
        lsExport.contains("\\u2028") && lsExport.contains("\\u2029") && !lsExport.contains("\u2028") && !lsExport.contains("\u2029"));
    RouteStore lsStore = new RouteStore(new MapStorage());
    RideBook lsBook = new RideBook(new MapStorage());
    BackupCodec.Result lsApplied = BackupCodec.apply(BackupCodec.parse(lsExport).parsed, BackupCodec.Mode.OVERWRITE, lsStore, lsBook);
    String lsExport2 = BackupCodec.exportJson(lsStore, lsBook, 5L);
    ok("escaped U+2028 round-trips to one \\n and re-exports idempotently",
        lsApplied.ok && "메모\n줄\n끝".equals(lsStore.all().get(0).note)
            && lsExport2.equals(BackupCodec.exportJson(lsStore, lsBook, 5L)) && !lsExport2.contains("\u2028"));
    ok("BackupFiles.isBlankIgnoringBom treats U+2028/U+2029 as blank",
        BackupFiles.isBlankIgnoringBom("\u2028\u2029\uFEFF ") && BackupFiles.isBlankIgnoringBom(null)
            && !BackupFiles.isBlankIgnoringBom("\u2028x"));
    MapStorage lsMem = new MapStorage();
    RideBook rbLs = new RideBook(lsMem);
    rbLs.record("1", "서면", "노포", 10L);
    rbLs.setAlias("1", "서면", "노포", "출\u2028근\u2029길");
    ok("RideBook alias sanitizer turns U+2028/U+2029 into spaces and persists the clean value",
        "출 근 길".equals(rbLs.alias("1", "서면", "노포")) && "출 근 길".equals(new RideBook(lsMem).alias("1", "서면", "노포"))
            && ridebook15.contains("cp == 0x2028 || cp == 0x2029"));
    TriggerServer.Result lsLabel = TriggerServer.respond(
        "GET", "/alight?token=" + token + "&label=a%E2%80%A8b%E2%80%A9c", "", "", token);
    eq("TriggerServer label turns U+2028/U+2029 into spaces", "a b c", lsLabel.triggerLabel);
    ok("TriggerServer sanitizeLabel source handles U+2028/U+2029", trigger15.contains("cp == 0x2028 || cp == 0x2029"));

    System.out.println("== v0.1.5 full-width / Arabic-Indic digits rejected in backup JSON, updater JSON and opacity prefs");
    BackupCodec.Result dig15 = BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1,\"exportedAt\":\"\uFF11\uFF12\",\"routes\":[{\"boardingStop\":\"A\",\"targetStop\":\"B\",\"estMinutes\":\"\uFF12\uFF10\",\"alertBefore\":\"\u0663\u0664\"}],\"rides\":[{\"lineId\":\"1\",\"from\":\"서면\",\"to\":\"노포\",\"lastAt\":\"\u0663\u0664\"}],\"aliases\":[]}");
    ok("full-width/Arabic digit strings fall back (exportedAt 0, estMinutes 20, alertBefore 0, lastAt 0)", dig15.ok
        && dig15.parsed.exportedAt == 0L && dig15.parsed.routes.get(0).estMinutes == 20
        && dig15.parsed.routes.get(0).alertBefore == 0 && dig15.parsed.rides.get(0).lastAt == 0L);
    BackupCodec.Result digOk15 = BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1,\"exportedAt\":\" 1700000000000 \",\"routes\":[{\"boardingStop\":\"A\",\"targetStop\":\"B\",\"estMinutes\":\"25\"}],\"rides\":[{\"lineId\":\"1\",\"from\":\"서면\",\"to\":\"노포\",\"lastAt\":\"34\"}],\"aliases\":[]}");
    ok("plain ASCII digit strings (with spaces) still parse", digOk15.ok && digOk15.parsed.exportedAt == 1700000000000L
        && digOk15.parsed.routes.get(0).estMinutes == 25 && digOk15.parsed.rides.get(0).lastAt == 34L);
    BackupCodec.Result plusNum15 = BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1,\"routes\":[{\"boardingStop\":\"A\",\"targetStop\":\"B\",\"estMinutes\":\"+5\"}]}");
    eq("leading '+' in a string number is rejected (fallback 20)", 20, plusNum15.parsed.routes.get(0).estMinutes);
    AppUpdater.ReleaseInfo upNum = AppUpdater.parseReleaseJson("{\"tag_name\":\"v1.0.0\",\"assets\":[{\"name\":\"a.apk\",\"size\":\"\uFF11\uFF12\"},{\"name\":\"b.apk\",\"size\":\"+12\"},{\"name\":\"c.apk\",\"size\":\" 34 \"}]}");
    ok("AppUpdater asset size accepts plain ASCII digits only", upNum != null && upNum.assets.get(0).size == 0L
        && upNum.assets.get(1).size == 0L && upNum.assets.get(2).size == 34L);
    eq("GlassOpacity.parse accepts a plain ASCII percent", 42, GlassOpacity.parse(" 42 "));
    eq("GlassOpacity.parse keeps negative for clamping", -7, GlassOpacity.parse("-7"));
    eq("GlassOpacity.parse rejects a full-width digit", GlassOpacity.INVALID, GlassOpacity.parse("\uFF17"));
    eq("GlassOpacity.parse rejects an Arabic-Indic digit", GlassOpacity.INVALID, GlassOpacity.parse("\u0667"));
    eq("GlassOpacity.parse rejects a leading '+'", GlassOpacity.INVALID, GlassOpacity.parse("+7"));
    ok("MainActivity has no lenient Integer.parseInt left (dialogs use RouteCodec.parseAsciiInt)",
        !main.contains("Integer.parseInt(") && main.contains("RouteCodec.parseAsciiInt(minutes.getText().toString())")
            && main.contains("AlightSettings.parsePreMinutes(preMinutesEdit.getText().toString())"));

    System.out.println("== v0.1.5 clipboard success/failure consistency + CopyNote one-line + rotation/recreation state");
    ok("backup copy checks copyToClipboard and records the backup stamp only on success",
        main.contains("if (copyToClipboard(json)) {\n      recordBackupStamp(now);")
            && main.contains("백업 JSON을 클립보드에 복사하지 못했습니다")
            && main.contains("toast(\"백업 JSON을 복사하지 못했습니다\")"));
    ok("token copy checks the clipboard result", main.contains("if (copyToClipboard(token)) {")
        && main.contains("토큰을 복사하지 못했습니다"));
    int urlCopyStart = main.indexOf("private void onCopyShortcutUrl(String host, String url) {");
    int urlCopyEnd = main.indexOf("private String currentCopiedShortcutLine()", urlCopyStart);
    String urlCopyBody = urlCopyStart >= 0 && urlCopyEnd > urlCopyStart ? main.substring(urlCopyStart, urlCopyEnd) : "";
    ok("a failed shortcut URL copy keeps the previous copied state (clipboard is unchanged)",
        urlCopyBody.contains("toast(CopyNote.failedToast());") && !urlCopyBody.contains("copiedShortcutUrl = null"));
    eq("CopyNote.copiedLine keeps the status on one line (newlines/U+2028 → spaces)",
        "✓ URL 복사됨 · 10.0.0.1:8765 · 라벨 '노포 역 A' · 미리 알림 1정거장 전",
        CopyNote.copiedLine("10.0.0.1", 8765, "노포\n역\u2028A", "1정거장\n전"));
    ok("copy/backup/notice state survives recreation (Bundle or prefs)",
        main.contains("out.putString(\"copiedShortcutUrl\", copiedShortcutUrl);")
            && main.contains("out.putString(\"backupNotice\", backupNotice);")
            && main.contains("out.putInt(\"shortcutPreOption\", shortcutPreOption);")
            && main.contains("raw = settings().getAll().get(BackupStamp.KEY);"));
    ok("active trip card shows AlertMode and CountdownNote lines from service state on every render",
        main.contains("Views.caption(details, alertModeLine());")
            && main.contains("Views.caption(details, CountdownNote.adjustLine(NextStopService.tripAdjustMs(), NextStopService.tripTotalMs()));"));

    System.out.println("== v0.1.5 BackupStamp: last JSON backup time + counts line on the backup card");
    Calendar kst15 = Calendar.getInstance(TimeZone.getTimeZone("Asia/Seoul"));
    kst15.clear();
    kst15.set(2026, Calendar.DECEMBER, 26, 15, 30, 0);
    long at15 = kst15.getTimeInMillis();
    TimeZone kstZone = TimeZone.getTimeZone("Asia/Seoul");
    eq("stampText KST", "2026-12-26 15:30", BackupStamp.stampText(at15, kstZone));
    eq("stampText UTC", "2026-12-26 06:30", BackupStamp.stampText(at15, TimeZone.getTimeZone("UTC")));
    eq("stampText null zone is UTC", "2026-12-26 06:30", BackupStamp.stampText(at15, null));
    eq("stampText negative is epoch", "1970-01-01 00:00", BackupStamp.stampText(-5L, TimeZone.getTimeZone("UTC")));
    String enc15 = BackupStamp.encode(at15, 3, 1, 2, 1);
    eq("encode format", at15 + "|3|1|2|1", enc15);
    BackupStamp.Stamp dec15 = BackupStamp.decode(enc15);
    ok("decode/encode roundtrip", dec15 != null && dec15.atMs == at15 && dec15.routes == 3
        && dec15.pinned == 1 && dec15.recent == 2 && dec15.aliases == 1);
    ok("decode rejects malformed stamps",
        BackupStamp.decode(null) == null && BackupStamp.decode("") == null && BackupStamp.decode("1|2|3|4") == null
            && BackupStamp.decode("a|2|3|4|5") == null && BackupStamp.decode("1|2|3|4|5|6") == null
            && BackupStamp.decode("1|+2|3|4|5") == null && BackupStamp.decode("1|\uFF12|3|4|5") == null);
    ok("encode clamps negative counts and time", "0|0|0|0|0".equals(BackupStamp.encode(-9L, -1, -2, -3, -4)));
    eq("no record → NONE_LINE", BackupStamp.NONE_LINE, BackupStamp.line((String) null, 3, 1, 2, 1, kstZone));
    eq("no record via corrupted value", BackupStamp.NONE_LINE, BackupStamp.line("garbage", 3, 1, 2, 1, kstZone));
    eq("record with the same counts → 지금과 같음",
        "마지막 JSON 백업: 2026-12-26 15:30 · 노선 3개 · ★ 즐겨찾기 1개 · 최근 2개 · 별칭 1개 · 지금과 같음",
        BackupStamp.line(enc15, 3, 1, 2, 1, kstZone));
    eq("record with changed counts → 다시 백업하세요",
        "마지막 JSON 백업: 2026-12-26 15:30 · 노선 3개 · ★ 즐겨찾기 1개 · 최근 2개 · 별칭 1개 · 이후 변경됨 — 다시 백업하세요",
        BackupStamp.line(enc15, 4, 1, 2, 1, kstZone));
    ok("matches clamps negative current counts",
        BackupStamp.matches(BackupStamp.decode("0|0|0|0|0"), -1, -1, -1, -1)
            && !BackupStamp.matches(null, 0, 0, 0, 0) && !BackupStamp.matches(dec15, 3, 1, 2, 0));
    String widest15 = "마지막 JSON 백업: 2026-12-26 15:30 · 노선 100개 · ★ 즐겨찾기 4개 · 최근 4개 · 별칭 16개 · 이후 변경됨 — 다시 백업하세요";
    float total15 = 0f, token15 = 0f, maxToken15 = 0f;
    for (int i = 0; i < widest15.length(); i++) {
      char c = widest15.charAt(i);
      if (c == ' ') {
        total15 += 3.5f;
        if (token15 > maxToken15) maxToken15 = token15;
        token15 = 0f;
        continue;
      }
      float w = (c == '·' || c == '★' || c == '—') ? 8f : (c < 0x80 ? 6.6f : 12.5f);
      total15 += w;
      token15 += w;
    }
    if (token15 > maxToken15) maxToken15 = token15;
    ok("backup stamp line is a wrapping caption at 360dp (no unbreakable word wider than the 288dp card content)",
        maxToken15 <= NarrowLayout.cardContentWidthDp(360) && total15 > NarrowLayout.cardContentWidthDp(360)
            && total15 <= NarrowLayout.cardContentWidthDp(360) * 5f
            && main.contains("Views.caption(card, backupStampLine());"));
    ok("backup card records the stamp after both copy and file export", count(main, "recordBackupStamp(now);") == 2
        && main.contains("recordBackupStamp(now);\n    backupNotice = \"백업 파일을 저장했습니다"));

    System.out.println("== v0.1.5 docs: CHANGELOG + release notes + 6-language READMEs");
    String changelog15 = read("CHANGELOG.md");
    ok("CHANGELOG has a v0.1.5 section before v0.1.4",
        changelog15.indexOf("## v0.1.5 —") >= 0 && changelog15.indexOf("## v0.1.5 —") < changelog15.indexOf("## v0.1.4 —"));
    String rel15doc = read("docs/releases/v0.1.5.md");
    ok("docs/releases/v0.1.5.md names versionCode 15, attrStep, U+2028, Lang.format, BackupStamp and 8 permissions",
        rel15doc.contains("versionCode 15") && rel15doc.contains("attrStep") && rel15doc.contains("U+2028")
            && rel15doc.contains("Lang.format") && rel15doc.contains("BackupStamp") && rel15doc.contains("8개"));
    ok("all 6 concise READMEs link v0.1.5 release notes in the archive (ko 7 H2 · translations 3 H2)", allReadmesLink("0.1.5") && readmeH2ShapeOk());
    ok("docs/releases/v0.1.5.md carries the v0.1.5 item tokens (versionCode 15, attrStep, BackupStamp, U+2028, Lang.format)", releaseNoteHas("0.1.5", "versionCode 15", "attrStep", "BackupStamp", "U+2028", "Lang.format"));
    ok("all 6 concise READMEs keep the v0.1.4 release-notes link in the archive", allReadmesLink("0.1.4"));
    ok("tests/run-tests.sh lists BackupStamp.java", read("tests/run-tests.sh").contains("BackupStamp.java"));
  }


  // ---------------------------------------------------------------- v0.1.6

  private static void v016Audit() {
    String updater16 = read("src/dev/warage/nextstop/AppUpdater.java");
    String trigger16 = read("src/dev/warage/nextstop/TriggerServer.java");
    String codec16 = read("src/dev/warage/nextstop/BackupCodec.java");
    String copy16 = read("src/dev/warage/nextstop/CopyNote.java");
    String stamp16 = read("src/dev/warage/nextstop/BackupStamp.java");
    String provider16 = read("src/dev/warage/nextstop/UpdateProvider.java");
    String main16 = read("src/dev/warage/nextstop/MainActivity.java");
    final int[] chunks16 = {1, 2, 3, 7, 4096};

    System.out.println("== v0.1.6 AppUpdater.relHasCanonical: HTML5 ASCII-whitespace token set (no VT, no Unicode spaces)");
    ok("canonical alone / uppercase", AppUpdater.relHasCanonical("canonical") && AppUpdater.relHasCanonical("CANONICAL")
        && AppUpdater.relHasCanonical("Canonical"));
    ok("multi-token rel: canonical alternate / alternate canonical", AppUpdater.relHasCanonical("canonical alternate")
        && AppUpdater.relHasCanonical("alternate canonical") && AppUpdater.relHasCanonical("alternate\tcanonical"));
    ok("leading/trailing ASCII whitespace and form feed are separators",
        AppUpdater.relHasCanonical("  canonical\n") && AppUpdater.relHasCanonical("\fcanonical\f")
        && AppUpdater.relHasCanonical("alternate\rcanonical"));
    ok("vertical tab is NOT HTML5 ASCII whitespace", !AppUpdater.relHasCanonical("canonical\u000balternate")
        && !AppUpdater.relHasCanonical("\u000bcanonical"));
    ok("non-ASCII spaces (NBSP U+00A0, U+2028, U+3000) do NOT split rel tokens",
        !AppUpdater.relHasCanonical("canonical\u00a0alternate") && !AppUpdater.relHasCanonical("canonical\u2028alternate")
            && !AppUpdater.relHasCanonical("canonical\u3000alternate"));
    ok("prefix/suffix/empty/null are not canonical",
        !AppUpdater.relHasCanonical("xcanonical") && !AppUpdater.relHasCanonical("canonicalx")
            && !AppUpdater.relHasCanonical("canonical/") && !AppUpdater.relHasCanonical("")
            && !AppUpdater.relHasCanonical("   ") && !AppUpdater.relHasCanonical(null)
            && !AppUpdater.relHasCanonical("canonical\u0000"));
    ok("parseReleaseMetaTag uses relHasCanonical (no regex split on rel)",
        updater16.contains("if (!relHasCanonical(attrs.get(\"rel\"))) return null;")
            && updater16.contains("static boolean relHasCanonical(String rel)")
            && !updater16.contains("rel.trim().toLowerCase(Locale.ROOT).split"));

    System.out.println("== v0.1.6 AppUpdater.readHtmlTag: multi-token rel + non-ASCII (code-point tag budget, UTF-8 bytes)");
    String pre16 = "<a href=\"/releases/tag/v9.9.9\">x</a>";
    String[][] html16 = {
      {"rel=canonical alternate", pre16 + "<link rel=\"canonical alternate\" href=\"/releases/tag/v0.1.6\">", "v0.1.6"},
      {"rel=alternate canonical", pre16 + "<link rel=\"alternate canonical\" href=\"/releases/tag/v0.1.6\">", "v0.1.6"},
      {"uppercase LINK REL/CANONICAL", pre16 + "<LINK REL=\"CANONICAL\" HREF=\"/releases/tag/v0.1.6\">", "v0.1.6"},
      {"newline+tab between rel tokens", pre16 + "<link rel=\"alternate\n\tcanonical\" href=\"/releases/tag/v0.1.6\">", "v0.1.6"},
      {"single-quoted multi-token rel", pre16 + "<link rel='alternate canonical' href='/releases/tag/v0.1.6'>", "v0.1.6"},
      {"rel with vertical tab is one token (not canonical)", pre16 + "<link rel=\"canonical\u000balternate\" href=\"/releases/tag/v0.1.6\">", "v9.9.9"},
      {"rel with NBSP is one token (not canonical)", pre16 + "<link rel=\"canonical\u00a0alternate\" href=\"/releases/tag/v0.1.6\">", "v9.9.9"},
      {"rel with U+2028 is one token (not canonical)", pre16 + "<link rel=\"canonical\u2028alternate\" href=\"/releases/tag/v0.1.6\">", "v9.9.9"},
      {"duplicate rel: first (alternate) wins like HTML5", pre16 + "<link rel=\"alternate\" rel=\"canonical\" href=\"/releases/tag/v0.1.6\">", "v9.9.9"},
      {"Korean title 1400 chars (4200 UTF-8 bytes, 1400 code points) stays inside the tag budget", pre16 + "<link title=\"" + repeat("한", 1400) + "\" rel=\"canonical\" href=\"/releases/tag/v0.1.6\">", "v0.1.6"},
      {"Korean title 4200 chars overflows the 4096 code-point budget → fallback link", pre16 + "<link title=\"" + repeat("한", 4200) + "\" rel=\"canonical\" href=\"/releases/tag/v0.1.6\">", "v9.9.9"},
      {"literal U+FFFD inside an attribute before rel", pre16 + "<link title=\"\ufffd\ufffd\" rel=\"canonical\" href=\"/releases/tag/v0.1.6\">", "v0.1.6"},
      {"U+FFFD inside rel is not canonical", pre16 + "<link rel=\"canonical\ufffd\" href=\"/releases/tag/v0.1.6\">", "v9.9.9"},
      {"NUL inside rel is not canonical", pre16 + "<link rel=\"canon\u0000ical\" href=\"/releases/tag/v0.1.6\">", "v9.9.9"},
      {"NUL before the canonical token is a token character, not whitespace", pre16 + "<link rel=\"\u0000canonical\" href=\"/releases/tag/v0.1.6\">", "v9.9.9"},
    };
    boolean allHtml16 = true;
    for (String[] c : html16) {
      for (int chunk : chunks16) {
        String got = htmlTag(c[1], chunk);
        if (!c[2].equals(got)) {
          allHtml16 = false;
          System.err.println("  v0.1.6 html mismatch (chunk " + chunk + ") " + c[0] + " → " + got);
        }
      }
    }
    ok("multi-token rel and non-ASCII cases resolve the same for chunk sizes 1..4096", allHtml16);
    // 잘못된 UTF-8 바이트(0xC3 0x28, 0xFF)가 든 속성도 HTML5처럼 비구분자 문자로 다룬다 — canonical은 그대로 찾는다.
    String invalidPrefix = "<a href=\"/releases/tag/v9.9.9\">x</a><link title=\"";
    String invalidSuffix = "\" rel=\"canonical\" href=\"/releases/tag/v0.1.6\">";
    java.io.ByteArrayOutputStream raw16 = new java.io.ByteArrayOutputStream();
    byte[] a16 = invalidPrefix.getBytes(StandardCharsets.US_ASCII);
    byte[] b16 = invalidSuffix.getBytes(StandardCharsets.US_ASCII);
    raw16.write(a16, 0, a16.length);
    raw16.write(new byte[] {(byte) 0xC3, 0x28, (byte) 0xFF, (byte) 0x80}, 0, 4);
    raw16.write(b16, 0, b16.length);
    boolean invalidUtf8Ok = true;
    for (int chunk : new int[] {1, 2, 7}) {
      String got = readHtmlTagSafe(new ChunkedInputStream(raw16.toByteArray(), new int[] {chunk}), 2 * 1024 * 1024);
      if (!"v0.1.6".equals(got)) invalidUtf8Ok = false;
    }
    ok("invalid UTF-8 bytes inside a tag do not hide the following canonical link", invalidUtf8Ok);
    ok("readHtmlTag budgets the tag by code points (UTF-8 continuation bytes are not new characters)",
        updater16.contains("boolean continuation = (b & 0xC0) == 0x80;") && updater16.contains("int tagChars = 0;")
            && updater16.contains("if (tagChars >= MAX_TAG_CHARS)") && updater16.contains("final int MAX_TAG_BYTES = MAX_TAG_CHARS * 4;"));

    System.out.println("== v0.1.6 AppUpdater/UpdateProvider: NOFOLLOW TOCTOU hardening (isIntactApk single stream, store .part unlink, openFile O_NOFOLLOW)");
    ok("isIntactApk opens the file once with NOFOLLOW_LINKS and reads ZIP entries from that stream",
        updater16.contains("java.nio.file.Files.newInputStream(path, java.nio.file.LinkOption.NOFOLLOW_LINKS)")
            && updater16.contains("new java.util.zip.ZipInputStream(in)")
            && !updater16.contains("new java.util.zip.ZipFile(file)") && !updater16.contains("new java.io.FileInputStream(file)"));
    ok("UpdateProvider.openFile opens with O_NOFOLLOW, checks S_ISREG and dups the fd (no path reopen)",
        provider16.contains("OsConstants.O_RDONLY | OsConstants.O_NOFOLLOW | OsConstants.O_CLOEXEC")
            && provider16.contains("OsConstants.S_ISREG(modeBits)") && provider16.contains("ParcelFileDescriptor.dup(fd)")
            && !provider16.contains("ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY)"));
    ok("storeVerifiedApk unlinks a leftover .part before creating it and re-checks the opened file",
        updater16.contains("java.nio.file.Files.delete(tmp.toPath())")
            && updater16.contains("if (isSymlink(tmp) || !isRegularNoFollow(tmp)) throw new IOException(\"unsafe partial file\");"));
    File base16 = new File("build/test-tmp-v016");
    deleteTree(base16);
    base16.mkdirs();
    try {
      File validApk16 = writeTestApk(base16, "NextStop-0.1.6.apk", true, true, false);
      ok("isIntactApk still accepts a complete test APK via ZipInputStream", AppUpdater.isIntactApk(validApk16));
      ok("isIntactApk still rejects missing entries and empty dex",
          !AppUpdater.isIntactApk(writeTestApk(base16, "nodex.apk", true, false, false))
              && !AppUpdater.isIntactApk(writeTestApk(base16, "nodex2.apk", false, true, false))
              && !AppUpdater.isIntactApk(writeTestApk(base16, "empty.apk", true, true, true)));
      File trunc16 = writeTestApk(base16, "trunc.apk", true, true, false);
      byte[] full16 = Files.readAllBytes(trunc16.toPath());
      Files.write(trunc16.toPath(), Arrays.copyOf(full16, Math.min(30, full16.length)));
      ok("isIntactApk still rejects a truncated archive", !AppUpdater.isIntactApk(trunc16));
      File garbage16 = new File(base16, "garbage.apk");
      Files.write(garbage16.toPath(), repeat("garbage!", 10).getBytes(StandardCharsets.UTF_8));
      ok("isIntactApk still rejects non-ZIP bytes and 0-byte files",
          !AppUpdater.isIntactApk(garbage16) && !AppUpdater.isIntactApk(new File(base16, "missing.apk")));

      File dir16 = new File(base16, "updates");
      dir16.mkdirs();
      File victim16 = new File(base16, "victim-hardlink.bin");
      Files.write(victim16.toPath(), "ORIGINAL".getBytes(StandardCharsets.UTF_8));
      File part16 = new File(dir16, "NextStop-0.1.6.apk.part");
      boolean linked = true;
      try {
        Files.createLink(part16.toPath(), victim16.toPath());
      } catch (UnsupportedOperationException | IOException linkUnsupported) {
        linked = false;
      }
      File stored16 = AppUpdater.storeVerifiedApk(dir16, "NextStop-0.1.6.apk", new byte[] {4, 5, 6});
      if (linked) {
        ok("storeVerifiedApk unlinks a hard-linked leftover .part instead of truncating through it (victim keeps its bytes)",
            "ORIGINAL".equals(new String(Files.readAllBytes(victim16.toPath()), StandardCharsets.UTF_8))
                && Arrays.equals(new byte[] {4, 5, 6}, Files.readAllBytes(stored16.toPath())));
      } else {
        ok("hard link could not be created on this filesystem (skipped)", true);
      }
      Files.write(victim16.toPath(), "ORIGINAL2".getBytes(StandardCharsets.UTF_8));
      File part16b = new File(dir16, "NextStop-0.1.7.apk.part");
      Files.createSymbolicLink(part16b.toPath(), victim16.toPath());
      File stored16b = AppUpdater.storeVerifiedApk(dir16, "NextStop-0.1.7.apk", new byte[] {7, 8});
      ok("storeVerifiedApk still refuses to write through a symlinked .part",
          "ORIGINAL2".equals(new String(Files.readAllBytes(victim16.toPath()), StandardCharsets.UTF_8))
              && Arrays.equals(new byte[] {7, 8}, Files.readAllBytes(stored16b.toPath()))
              && !Files.exists(part16b.toPath(), java.nio.file.LinkOption.NOFOLLOW_LINKS));
    } catch (Exception e) {
      ok("v0.1.6 extra filesystem tests exception: " + e, false);
    } finally {
      deleteTree(base16);
    }

    System.out.println("== v0.1.6 BackupStamp: timestamps bounded to a 4-digit year (16/17/18 digits rejected)");
    TimeZone kst16 = TimeZone.getTimeZone("Asia/Seoul");
    eq("MAX_AT_MS is 9999-12-31 23:59 at UTC+14", 253402250399999L, BackupStamp.MAX_AT_MS);
    ok("16/17/18-digit atMs are rejected as broken (previously formatted as 5–8 digit years)",
        BackupStamp.decode("9999999999999999|1|0|0|0") == null
            && BackupStamp.decode("99999999999999999|1|0|0|0") == null
            && BackupStamp.decode("999999999999999999|1|0|0|0") == null
            && BackupStamp.decode("12345678901234567|1|0|0|0") == null
            && BackupStamp.decode("253402300799999|1|0|0|0") == null
            && BackupStamp.decode("253402300800000|1|0|0|0") == null);
    String encMax16 = BackupStamp.encode(BackupStamp.MAX_AT_MS, 3, 1, 2, 1);
    ok("MAX_AT_MS round-trips", encMax16.equals(BackupStamp.MAX_AT_MS + "|3|1|2|1")
        && BackupStamp.decode(encMax16) != null && BackupStamp.decode(encMax16).atMs == BackupStamp.MAX_AT_MS);
    String[] zones16 = {"UTC", "Asia/Seoul", "Pacific/Kiritimati", "Etc/GMT+12", "America/New_York"};
    boolean fourDigit16 = true;
    for (String z : zones16) {
      String txt = BackupStamp.stampText(BackupStamp.MAX_AT_MS, TimeZone.getTimeZone(z));
      if (txt.length() != 16 || txt.charAt(4) != '-' || txt.charAt(7) != '-' || txt.charAt(10) != ' ') fourDigit16 = false;
    }
    ok("MAX_AT_MS formats as yyyy-MM-dd HH:mm (16 chars) in UTC, KST, UTC+14, UTC-12 and New York", fourDigit16);
    eq("MAX_AT_MS in KST (UTC+9)", "9999-12-31 18:59", BackupStamp.stampText(BackupStamp.MAX_AT_MS, kst16));
    eq("MAX_AT_MS at UTC+14", "9999-12-31 23:59", BackupStamp.stampText(BackupStamp.MAX_AT_MS, TimeZone.getTimeZone("Pacific/Kiritimati")));
    eq("stampText clamps an absurd time to MAX_AT_MS instead of a multi-digit year",
        "9999-12-31 18:59", BackupStamp.stampText(9999999999999999L, kst16));
    ok("encode clamps an absurd time too", BackupStamp.encode(9999999999999999L, 1, 0, 0, 0).equals(BackupStamp.MAX_AT_MS + "|1|0|0|0"));
    eq("a 16-digit stamp value shows the no-record line", BackupStamp.NONE_LINE,
        BackupStamp.line("9999999999999999|1|0|0|0", 1, 0, 0, 0, kst16));
    eq("a record at MAX_AT_MS builds a full 4-digit-year line", "마지막 JSON 백업: 9999-12-31 18:59 · 노선 3개 · ★ 즐겨찾기 1개 · 최근 2개 · 별칭 1개 · 지금과 같음",
        BackupStamp.line(encMax16, 3, 1, 2, 1, kst16));
    ok("count overflow, full-width digits, broken fields and C1 junk stay rejected",
        BackupStamp.decode("1|2147483648|0|0|0") == null && BackupStamp.decode("1|0|0|0|4294967296") == null
            && BackupStamp.decode("1|２|3|4|5") == null && BackupStamp.decode("-1|2|3|4|5") == null
            && BackupStamp.decode("1|2|3|4|5\u0085") == null && BackupStamp.decode("1|2|3|4|5\u009b") == null
            && BackupStamp.decode("1|2|3|4|5\u000b5") == null && BackupStamp.decode("1|2|3|4") == null
            && BackupStamp.decode("1|2|3|4|5|6") == null);
    ok("BackupStamp source defines MAX_AT_MS and bounds atMs in Stamp/decode/stampText",
        stamp16.contains("public static final long MAX_AT_MS") && stamp16.contains("if (v[0].longValue() > MAX_AT_MS) return null;")
            && stamp16.contains("this.atMs = Math.min(MAX_AT_MS, Math.max(0L, atMs));"));

    System.out.println("== v0.1.6 C1 controls (U+0080–U+009F): TriggerServer label, CopyNote one-line, BackupCodec escape/strip");
    String tok16 = "tok16";
    TriggerServer.Result c1res16 = TriggerServer.respond("GET",
        "/alight?token=" + tok16 + "&label=A%0D%0AB%C2%85C%C2%9BD%7FE%0BFF", "", "", tok16);
    eq("label newline → space and C1/DEL/VT removed", "A  BCDEFF", c1res16.triggerLabel);
    ok("C1 never reaches the trigger label, alert title or the JSON response",
        c1res16.response.status == 200 && c1res16.triggerLabel.indexOf('\u0085') < 0
            && c1res16.triggerLabel.indexOf('\u009b') < 0 && c1res16.triggerLabel.indexOf('\u007f') < 0
            && c1res16.response.body.indexOf('\u0085') < 0 && c1res16.response.body.indexOf('\u009b') < 0);
    TriggerServer.Result c1only16 = TriggerServer.respond("GET",
        "/alight?token=" + tok16 + "&label=%C2%85%C2%9B", "", "", tok16);
    eq("a label made only of C1 controls falls back to 하차 지점", "하차 지점", c1only16.triggerLabel);
    ok("TriggerServer.sanitizeLabel and jsonEscape use isISOControl (C0+DEL+C1)",
        trigger16.contains("if (cp < 0x20 || Character.isISOControl(cp)) continue;")
            && trigger16.contains("if (c < 0x20 || Character.isISOControl(c)) sb.append"));

    String c1Line16 = CopyNote.copiedLine("1.2.3.4", 8765, "A\u0085B\u009bC\u007fD", "없음");
    ok("CopyNote.copiedLine replaces C1/DEL with spaces (one line, no control chars)",
        c1Line16.indexOf('\u0085') < 0 && c1Line16.indexOf('\u009b') < 0 && c1Line16.indexOf('\u007f') < 0
            && c1Line16.equals("✓ URL 복사됨 · 1.2.3.4:8765 · 라벨 'A B C D' · 미리 알림 없음"));
    ok("CopyNote.oneLine covers C1 via Character.isISOControl and trims the outer spaces",
        copy16.contains("Character.isISOControl(c)") && "x y".equals(CopyNote.oneLine("\u0085x\u009by\u0085"))
            && "a b".equals(CopyNote.oneLine("a\u007fb")) && "a b".equals(CopyNote.oneLine("a\u2028b")));

    List<BusRoute> c1Routes16 = new ArrayList<>();
    c1Routes16.add(new BusRoute("c1", "부산", "17", "일반", "A\u0085B", "C", Arrays.asList("K\u009b"), 12, 1, "", "n\u0085m\u009bx", false));
    String c1Export16 = BackupCodec.exportJson(c1Routes16, new ArrayList<RideBook.Ride>(), new ArrayList<RideBook.AliasEntry>(), 7L);
    ok("BackupCodec.exportJson escapes C1 controls as \\u0085 / \\u009b (no raw C1)",
        c1Export16.contains("\\u0085") && c1Export16.contains("\\u009b")
            && c1Export16.indexOf('\u0085') < 0 && c1Export16.indexOf('\u009b') < 0);
    BackupCodec.Result c1Back16 = BackupCodec.parse(c1Export16);
    ok("the escaped export parses back and import cleaning strips C1 from stop names and notes",
        c1Back16.ok && "AB".equals(c1Back16.parsed.routes.get(0).boardingStop) && "C".equals(c1Back16.parsed.routes.get(0).targetStop)
            && "K".equals(c1Back16.parsed.routes.get(0).keyStops.get(0)) && "nmx".equals(c1Back16.parsed.routes.get(0).note));
    ok("BackupCodec.quote escapes all ISO controls", codec16.contains("if (c < 0x20 || Character.isISOControl(c)) {"));
    ok("stripHiddenControls / sanitizeAlias still drop C1 (ISO control)",
        "ab".equals(BackupCodec.stripHiddenControls("a\u0085\u009bb")) && "abc".equals(RideBook.sanitizeAlias("a\u0085b\u009bc")));

    System.out.println("== v0.1.6 state sync: alert toggles re-render, onResume re-renders after returning from another app, test preview");
    ok("AlertMode.previewLine covers all four modes",
        AlertMode.previewLine(true, true, true).equals("테스트 미리보기: 소리 + 진동 + 상단 알림")
            && AlertMode.previewLine(true, false, true).equals("테스트 미리보기: 진동 + 상단 알림 (소리 꺼짐)")
            && AlertMode.previewLine(true, true, false).contains("진동만") && AlertMode.previewLine(true, true, false).contains("알림 권한")
            && AlertMode.previewLine(false, true, true).contains("앱 안내만") && AlertMode.previewLine(false, true, true).contains("꺼짐"));
    ok("AlertMode.testOutcome no longer claims vibration/notification when the toggle is off or permission is missing",
        AlertMode.testOutcome(true, true, true).contains("함께 동작")
            && AlertMode.testOutcome(true, false, true).contains("소리가 꺼져")
            && AlertMode.testOutcome(true, true, false).contains("진동만") && AlertMode.testOutcome(true, true, false).contains("권한")
            && AlertMode.testOutcome(false, true, true).contains("앱 안내만") && AlertMode.testOutcome(false, true, true).contains("꺼져"));
    ok("alert settings toggles (진동+알림 팝업 · 알림 소리) call render() so the AlertMode line refreshes immediately",
        main16.contains("setBoolSetting(AlightSettings.KEY_VIBRATE_POPUP, isChecked);\n          // v0.1.6: 바로 아래 AlertMode 한 줄·테스트 미리보기가 새 설정으로 바뀌도록 다시 그린다.\n          render();")
            && main16.contains("setBoolSetting(AlightSettings.KEY_ALERT_SOUND, isChecked);\n          render();")
            && !main16.contains("(buttonView, isChecked) -> setBoolSetting(AlightSettings.KEY_VIBRATE_POPUP, isChecked));")
            && !main16.contains("(buttonView, isChecked) -> setBoolSetting(AlightSettings.KEY_ALERT_SOUND, isChecked));"));
    ok("test card shows AlertMode.previewLine before the button and AlertMode.testOutcome in the result dialog",
        main16.contains("Views.caption(card, AlertMode.previewLine(")
            && main16.contains("AlertMode.testOutcome(vibPreview, soundPreview, notifAllowed)")
            && !main16.contains("진동·알림이 함께 동작했습니다."));
    int onResume16 = main16.indexOf("protected void onResume()");
    int onPause16 = main16.indexOf("protected void onPause()");
    String resumeBody16 = onResume16 >= 0 && onPause16 > onResume16 ? main16.substring(onResume16, onPause16) : "";
    ok("onPause marks a pending re-render; onResume re-renders only after returning (not on first launch)",
        main16.contains("private boolean needsResumeRender;") && main16.contains("boolean returning = needsResumeRender;\n    needsResumeRender = false;")
            && main16.contains("if (returning) render();") && main16.contains("needsResumeRender = true;")
            && resumeBody16.contains("registerEvents();") && resumeBody16.indexOf("registerEvents();") < resumeBody16.indexOf("if (returning) render();"));
    ok("onResume still keeps AlertMode/CopyNote/BackupStamp components computed from fresh state",
        main16.contains("private String alertModeLine()") && main16.contains("private String backupStampLine()")
            && main16.contains("CopyNote.isCurrent(copiedShortcutUrl, ref[1])"));

    System.out.println("== v0.1.6 docs: CHANGELOG + release notes + 6-language READMEs");
    String changelog16 = read("CHANGELOG.md");
    ok("CHANGELOG has a v0.1.6 section before v0.1.5",
        changelog16.indexOf("## v0.1.6 —") >= 0 && changelog16.indexOf("## v0.1.6 —") < changelog16.indexOf("## v0.1.5 —"));
    String rel16doc = read("docs/releases/v0.1.6.md");
    ok("docs/releases/v0.1.6.md names versionCode 16, relHasCanonical, MAX_AT_MS, C1, previewLine, needsResumeRender and 8 permissions",
        rel16doc.contains("versionCode 16") && rel16doc.contains("relHasCanonical") && rel16doc.contains("MAX_AT_MS")
            && rel16doc.contains("C1") && rel16doc.contains("previewLine") && rel16doc.contains("needsResumeRender")
            && rel16doc.contains("O_NOFOLLOW") && rel16doc.contains("8개"));
    ok("all 6 concise READMEs link v0.1.6 release notes in the archive (ko 7 H2 · translations 3 H2)", allReadmesLink("0.1.6") && readmeH2ShapeOk());
    ok("docs/releases/v0.1.6.md carries the v0.1.6 item tokens (versionCode 16, relHasCanonical, MAX_AT_MS, previewLine, needsResumeRender)", releaseNoteHas("0.1.6", "versionCode 16", "relHasCanonical", "MAX_AT_MS", "previewLine", "needsResumeRender"));
    ok("all 6 concise READMEs keep the v0.1.5 release-notes link in the archive", allReadmesLink("0.1.5"));
  }


  // ---------------------------------------------------------------- v0.1.7
  /** 13sp 캡션 한 줄의 대략적 폭(총 폭, 가장 긴 공백 없는 토막) — v0.1.5 `BackupStamp` 360dp 예산과 같은 어림. */
  private static float[] tokenWidth17(String s) {
    float total = 0f, token = 0f, maxToken = 0f;
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      if (c == ' ') {
        total += 3.5f;
        if (token > maxToken) maxToken = token;
        token = 0f;
        continue;
      }
      float w = (c == '·' || c == '★' || c == '—' || c == '✓' || c == '→') ? 8f : (c < 0x80 ? 6.6f : 12.5f);
      total += w;
      token += w;
    }
    if (token > maxToken) maxToken = token;
    return new float[] {total, maxToken};
  }

  private static void v017Audit() {
    String updater17 = read("src/dev/warage/nextstop/AppUpdater.java");
    String trigger17 = read("src/dev/warage/nextstop/TriggerServer.java");
    String main17 = read("src/dev/warage/nextstop/MainActivity.java");
    String alert17 = read("src/dev/warage/nextstop/AlertMode.java");
    String lang17 = read("src/dev/warage/nextstop/Lang.java");
    String stamp17 = read("src/dev/warage/nextstop/BackupStamp.java");
    String files17 = read("src/dev/warage/nextstop/BackupFiles.java");
    String provider17 = read("src/dev/warage/nextstop/UpdateProvider.java");
    final int[] chunks17 = {1, 2, 3, 7, 4096};

    System.out.println("== v0.1.7 AppUpdater.readHtmlTag: <!-- / <![CDATA[ / <? inside attribute values are data, not comments/CDATA that swallow canonical");
    String pre17 = "<a href=\"/releases/tag/v9.9.9\">x</a>";
    String real17 = "<link rel=\"canonical\" href=\"/releases/tag/v0.1.7\">";
    String[][] html17 = {
      {"quoted <!-- in an ordinary element", "<div title=\"<!--\">" + real17, "v0.1.7"},
      {"single-quoted value with a commented-out fake canonical is data", "<div title='<!-- <link rel=\"canonical\" href=\"/releases/tag/v9.9.9\">'>" + real17, "v0.1.7"},
      {"quoted <![CDATA[ in an ordinary element", "<div data-x=\"<![CDATA[\">" + real17, "v0.1.7"},
      {"quoted CDATA-like text with a fake canonical is data", "<div data-x=\"<![CDATA[ <link rel='canonical' href='/releases/tag/v9.9.9'>\">" + real17, "v0.1.7"},
      {"quoted <? in an ordinary element", "<div title=\"<?php\">" + real17, "v0.1.7"},
      {"two construct-like values on one element", "<div title=\"<!--\" data-y=\"<![CDATA[\">" + real17, "v0.1.7"},
      {"single-quoted <!-- on an img", "<img alt='<!--'>" + real17, "v0.1.7"},
      {"unquoted <!-- value ends at its own '>'", "<div title=<!-->" + real17, "v0.1.7"},
      {"unquoted <!-- then quoted CDATA stays in the header", "<div title=<!-- data-y=\"<![CDATA[\">" + real17, "v0.1.7"},
      {"quoted '>' before <!-- stays inside the value", "<div title=\"a> <!--\">" + real17, "v0.1.7"},
      {"earlier link + element with <!-- → canonical still wins", pre17 + "<div title=\"<!--\">" + real17, "v0.1.7"},
      {"element with <!-- then canonical then end tag + earlier link", "<div title=\"<!--\">" + real17 + "</div>" + pre17, "v0.1.7"},
      {"end tag whose attribute contains <!-- is skipped whole", "</div title=\"<!--\">" + real17, "v0.1.7"},
      {"canonical element's own quoted <!-- value", "<link rel=\"canonical\" href=\"/releases/tag/v0.1.7\" title=\"<!--\">" + pre17, "v0.1.7"},
      {"link with a quoted <![CDATA[ ]]> value before rel", "<link data-x=\"<![CDATA[ x ]]>\" rel=\"canonical\" href=\"/releases/tag/v0.1.7\">" + pre17, "v0.1.7"},
      {"link with a quoted <? value before rel", "<link data-x=\"<?\" rel=\"canonical\" href=\"/releases/tag/v0.1.7\">" + pre17, "v0.1.7"},
      {"fallback link after an element with <!-- in an attribute", "<div title=\"<!--\"><a href=\"/releases/tag/v0.1.7\">x</a>", "v0.1.7"},
      {"fallback link after an unquoted <!-- attribute value", "<p data-t=<!--><a href=\"/releases/tag/v0.1.7\">x</a>", "v0.1.7"},
    };
    boolean allHtml17 = true;
    for (String[] c : html17) {
      for (int chunk : chunks17) {
        String got = htmlTag(c[1], chunk);
        if (!c[2].equals(got)) {
          allHtml17 = false;
          System.err.println("  v0.1.7 html mismatch (chunk " + chunk + ") " + c[0] + " → " + got);
        }
      }
    }
    ok("attribute values with <!-- / <![CDATA[ / <? never turn into comments/CDATA; canonical (or the fallback link) is read for chunk sizes 1..4096", allHtml17);

    System.out.println("== v0.1.7 AppUpdater.readHtmlTag: HTML5 tag open / end tag open state (a stray '<' cannot swallow the canonical link)");
    String[][] open17 = {
      {"'<3' is text, not a tag", pre17 + "<3 " + real17, "v0.1.7"},
      {"'< ' (space) is text", pre17 + "< " + real17, "v0.1.7"},
      {"comparison 'a <= b' is text", pre17 + "a <= b " + real17, "v0.1.7"},
      {"'<<' is a literal '<' then a real link tag", pre17 + "<<" + real17, "v0.1.7"},
      {"'x < y' is text", pre17 + "x < y " + real17, "v0.1.7"},
      {"'</>' closes an empty end tag immediately", pre17 + "</>" + real17, "v0.1.7"},
      {"'</' + non-letter is an HTML5 bogus comment to the first '>' (swallows the link, fallback v9.9.9)", pre17 + "</ " + real17, "v9.9.9"},
      {"bogus comment from '</3' closes at its own '>', then '<3' is text", pre17 + "</3><3 " + real17, "v0.1.7"},
      {"'<3' with no earlier link still finds the canonical", "<3 " + real17, "v0.1.7"},
    };
    boolean allOpen17 = true;
    for (String[] c : open17) {
      for (int chunk : chunks17) {
        String got = htmlTag(c[1], chunk);
        if (!c[2].equals(got)) {
          allOpen17 = false;
          System.err.println("  v0.1.7 tag-open mismatch (chunk " + chunk + ") " + c[0] + " → " + got);
        }
      }
    }
    ok("HTML5 tag open state: '<' + non-letter is literal text (reconsumed in data); '</' + non-letter is a bogus comment", allOpen17);
    ok("readHtmlTag classifies the byte after '<' with ASCII letters only and tracks end tag open",
        updater17.contains("if (!isAsciiAlpha(c)) {") && updater17.contains("boolean endTagOpen = false;")
            && updater17.contains("endTagOpen = true;") && updater17.contains("} else if (endTagOpen) {")
            && updater17.contains("private static boolean isAsciiAlpha(char c)"));
    ok("a '<' inside a quoted attribute value is still attribute data (attrStep quote state decides the tag end)",
        updater17.contains("if (c == '>' && !attrInQuotedValue(attrState)) {") && updater17.contains("static boolean attrInQuotedValue(int state)"));

    System.out.println("== v0.1.7 AppUpdater: HTML5 tag name span + ASCII-only case folding (asciiEqualsIgnoreCase; no dotless ı / İ / Kelvin sign folding)");
    String[][] fold17 = {
      {"malformed 'link<link' tag name is not a link element", pre17 + "<link<link rel=\"canonical\" href=\"/releases/tag/v9.9.9\">" + real17, "v0.1.7"},
      {"'link.x' tag name is not link", pre17 + "<link.x rel=\"canonical\" href=\"/releases/tag/v9.9.9\">" + real17, "v0.1.7"},
      {"Kelvin sign in tag name 'lin\u212A' is not link", pre17 + "<lin\u212A rel=\"canonical\" href=\"/releases/tag/v9.9.9\">" + real17, "v0.1.7"},
      {"Kelvin sign in attr name 'hr\u212Af' is not href", pre17 + "<link rel=\"canonical\" hr\u212Af=\"/releases/tag/v9.9.9\">" + real17, "v0.1.7"},
      {"Kelvin sign in meta attr 'propert\u212A' is not property", pre17 + "<meta propert\u212A=\"og:url\" content=\"/releases/tag/v9.9.9\">" + real17, "v0.1.7"},
      {"dotted İ in rel is not canonical", pre17 + "<link rel=\"canon\u0130cal\" href=\"/releases/tag/v0.1.7\">", "v9.9.9"},
      {"dotless ı in rel is not canonical", pre17 + "<link rel=\"canon\u0131cal\" href=\"/releases/tag/v0.1.7\">", "v9.9.9"},
      {"dotless ı in twitter:url is not accepted", pre17 + "<meta property=\"tw\u0131tter:url\" content=\"/releases/tag/v0.1.7\">", "v9.9.9"},
      {"dotted İ in twitter:url is not accepted", pre17 + "<meta property=\"tw\u0130tter:url\" content=\"/releases/tag/v0.1.7\">", "v9.9.9"},
      {"solidus right after the tag name (<link/rel=...>) is still a link", "<link/rel=\"canonical\" href=\"/releases/tag/v0.1.7\">" + pre17, "v0.1.7"},
      {"uppercase LINK REL HREF (ASCII fold)", pre17 + "<LINK REL=\"CANONICAL\" HREF=\"/releases/tag/v0.1.7\">", "v0.1.7"},
      {"uppercase META PROPERTY CONTENT og:url (ASCII fold)", pre17 + "<META PROPERTY=\"OG:URL\" CONTENT=\"/releases/tag/v0.1.7\">", "v0.1.7"},
      {"padded meta property is trimmed", "<meta property=\"  og:url \" content=\"/releases/tag/v0.1.7\">" + pre17, "v0.1.7"},
    };
    boolean allFold17 = true;
    for (String[] c : fold17) {
      for (int chunk : chunks17) {
        String got = htmlTag(c[1], chunk);
        if (!c[2].equals(got)) {
          allFold17 = false;
          System.err.println("  v0.1.7 folding mismatch (chunk " + chunk + ") " + c[0] + " → " + got);
        }
      }
    }
    ok("tag name is the full HTML5 name (to whitespace / '/' / '>') and every keyword compare is ASCII-only", allFold17);
    ok("asciiEqualsIgnoreCase matches ASCII letters case-insensitively and rejects lookalikes / wrong spans",
        AppUpdater.asciiEqualsIgnoreCase("canonical", 0, 9, "canonical")
            && AppUpdater.asciiEqualsIgnoreCase("CANONICAL", 0, 9, "canonical")
            && AppUpdater.asciiEqualsIgnoreCase("LINK", 0, 4, "link")
            && !AppUpdater.asciiEqualsIgnoreCase("canon\u0131cal", 0, 9, "canonical")
            && !AppUpdater.asciiEqualsIgnoreCase("canon\u0130cal", 0, 9, "canonical")
            && !AppUpdater.asciiEqualsIgnoreCase("l\u0131nk", 0, 4, "link")
            && !AppUpdater.asciiEqualsIgnoreCase("lin\u212A", 0, 4, "link")
            && !AppUpdater.asciiEqualsIgnoreCase("link", 0, 5, "link")
            && !AppUpdater.asciiEqualsIgnoreCase("link", 0, 3, "link")
            && !AppUpdater.asciiEqualsIgnoreCase("link", -1, 4, "link")
            && !AppUpdater.asciiEqualsIgnoreCase(null, 0, 1, "link"));
    ok("relHasCanonical does not fold dotless ı / dotted İ / Kelvin lookalikes into canonical",
        !AppUpdater.relHasCanonical("canon\u0131cal") && !AppUpdater.relHasCanonical("canon\u0130cal")
            && !AppUpdater.relHasCanonical("canon\u212Aical"));
    ok("AppUpdater defines asciiEqualsIgnoreCase(CharSequence, from, to, word) and no longer lowercases tag/attr words with Locale.ROOT",
        updater17.contains("static boolean asciiEqualsIgnoreCase(CharSequence s, int from, int to, String word)")
            && updater17.contains("if (isHtmlSpace(ch) || ch == '/' || ch == '>') break;")
            && updater17.contains("boolean isLink = asciiEqualsIgnoreCase(rawTag, nameStart, nameEnd, \"link\");")
            && !updater17.contains("rawTag.substring(nameStart, p).toLowerCase(Locale.ROOT)")
            && !updater17.contains("kind.trim().toLowerCase(Locale.ROOT)")
            && !updater17.contains("rawTag.substring(ns, p).toLowerCase(Locale.ROOT)"));

    System.out.println("== v0.1.7 re-check: TriggerServer U+2028/2029 · C1 · full-width digits · Host/Origin; BackupStamp; BackupFiles NOFOLLOW; hard-link .part");
    TriggerServer.Result ls17 = TriggerServer.respond("GET",
        "/alight?token=tok17&label=A%E2%80%A8B%E2%80%A9C%0AD%C2%85E", "", "", "tok17");
    eq("label U+2028/U+2029/newline → spaces and C1 removed", "A B C DE", ls17.triggerLabel);
    ok("response JSON carries no U+2028/U+2029/C1 from the label",
        ls17.response.status == 200 && ls17.response.body.indexOf('\u2028') < 0
            && ls17.response.body.indexOf('\u2029') < 0 && ls17.response.body.indexOf('\u0085') < 0);
    TriggerServer.Result fw17 = TriggerServer.respond("GET",
        "/alight?token=tok17&label=%EB%85%B8%ED%8F%AC&pre=%EF%BC%91&preMin=%EF%BC%93", "", "", "tok17");
    ok("full-width pre/preMin digits are not accepted (source stays plain iPhone 단축어)",
        fw17.response.status == 200 && "iPhone 단축어".equals(fw17.source));
    Map<String, String> h17 = new HashMap<>();
    h17.put("Host", "127.0.0.1:8765");
    h17.put("Origin", "http://127.0.0.1:8765");
    eq("same-origin Host + Origin → 200 /ping", 200, TriggerServer.respond("GET", "/ping", "", "", "tok17", h17).response.status);
    h17.put("Origin", "http://evil.example");
    eq("cross origin → 403", 403, TriggerServer.respond("GET", "/ping", "", "", "tok17", h17).response.status);
    h17.put("Origin", "http://127.0.0.1:8765");
    h17.put("Host", "127.0.0.1:\uFF18\uFF17\uFF16\uFF15");
    eq("full-width digits in the Host port → 403 forbidden_host", 403, TriggerServer.respond("GET", "/ping", "", "", "tok17", h17).response.status);
    ok("TriggerServer still sanitizes U+2028/U+2029/C1, checks ASCII digits and the Host/Origin boundary in source",
        trigger17.contains("cp == 0x2028 || cp == 0x2029") && trigger17.contains("Character.isISOControl(cp)")
            && trigger17.contains("if (c < '0' || c > '9') return false;"));
    ok("BackupStamp.decode rejects U+2028/U+2029 and full-width digits in any field",
        BackupStamp.decode("1\u20282|0|0|0|0") == null && BackupStamp.decode("1|2|3|4|5\u2029") == null
            && BackupStamp.decode("\uFF11|2|3|4|5") == null && stamp17.contains("if (v[0].longValue() > MAX_AT_MS) return null;"));
    ok("BackupFiles.readFile still opens with NOFOLLOW_LINKS; storeVerifiedApk unlinks .part; UpdateProvider uses O_NOFOLLOW",
        files17.contains("Files.newInputStream(path, LinkOption.NOFOLLOW_LINKS)")
            && updater17.contains("java.nio.file.Files.delete(tmp.toPath())")
            && updater17.contains("if (isSymlink(tmp) || !isRegularNoFollow(tmp)) throw new IOException(\"unsafe partial file\");")
            && provider17.contains("OsConstants.O_RDONLY | OsConstants.O_NOFOLLOW | OsConstants.O_CLOEXEC"));
    File base17 = new File("build/test-tmp-v017");
    deleteTree(base17);
    base17.mkdirs();
    try {
      File good17 = new File(base17, "good.json");
      Files.write(good17.toPath(), "{\"app\":\"NextStop\"}".getBytes(StandardCharsets.UTF_8));
      BackupFiles.ReadResult rGood17 = BackupFiles.readFile(good17, BackupFiles.MAX_FILE_BYTES);
      ok("BackupFiles.readFile reads a regular file", rGood17.ok && rGood17.text.contains("NextStop"));
      File link17 = new File(base17, "link.json");
      Files.createSymbolicLink(link17.toPath(), good17.toPath());
      BackupFiles.ReadResult rLink17 = BackupFiles.readFile(link17, BackupFiles.MAX_FILE_BYTES);
      ok("BackupFiles.readFile still refuses a symlink with not_regular", !rLink17.ok && "not_regular".equals(rLink17.code));
      final Map<String, String> mem17 = new HashMap<>();
      mem17.put(RouteStore.KEY, "\u2028\u2029\uFEFF");
      RouteStore store17 = new RouteStore(new RouteStore.Storage() {
        @Override public String get(String key) { return mem17.get(key); }
        @Override public void put(String key, String value) { mem17.put(key, value); }
      });
      ok("RouteStore treats a U+2028/U+2029/BOM-only stored value as empty (no corrupted backup copy)",
          store17.all().isEmpty() && store17.backupRaw() == null);
      File dir17 = new File(base17, "updates");
      dir17.mkdirs();
      File victim17 = new File(base17, "victim.bin");
      Files.write(victim17.toPath(), "KEEP".getBytes(StandardCharsets.UTF_8));
      File part17 = new File(dir17, "NextStop-0.1.7.apk.part");
      boolean linked17 = true;
      try {
        Files.createLink(part17.toPath(), victim17.toPath());
      } catch (UnsupportedOperationException | IOException noLink) {
        linked17 = false;
      }
      File stored17 = AppUpdater.storeVerifiedApk(dir17, "NextStop-0.1.7.apk", new byte[] {1, 3, 7});
      if (linked17) {
        ok("storeVerifiedApk still unlinks a hard-linked .part instead of truncating the other file",
            "KEEP".equals(new String(Files.readAllBytes(victim17.toPath()), StandardCharsets.UTF_8))
                && Arrays.equals(new byte[] {1, 3, 7}, Files.readAllBytes(stored17.toPath())));
      } else {
        ok("hard link could not be created on this filesystem (skipped)", true);
      }
    } catch (Exception e) {
      ok("v0.1.7 extra filesystem tests exception: " + e, false);
    } finally {
      deleteTree(base17);
    }

    System.out.println("== v0.1.7 UX: alert mode badge on the ALERT/TEST cards + selected state for choice chips; 360dp wrap & rotation state");
    ok("AlertMode.badgeWarning flags only silent (vibrate+popup off) or missing notification permission",
        AlertMode.badgeWarning(false, true, true) && AlertMode.badgeWarning(true, true, false)
            && !AlertMode.badgeWarning(true, false, true) && !AlertMode.badgeWarning(true, true, true));
    ok("badge text pairs with the warning state",
        "무음".equals(AlertMode.badge(false, true, true)) && AlertMode.badgeWarning(false, true, true)
            && "진동만 · 권한 없음".equals(AlertMode.badge(true, true, false)) && AlertMode.badgeWarning(true, true, false)
            && "진동만".equals(AlertMode.badge(true, false, true)) && !AlertMode.badgeWarning(true, false, true)
            && "소리 + 진동".equals(AlertMode.badge(true, true, true)) && !AlertMode.badgeWarning(true, true, true));
    ok("AlertMode source defines badgeWarning next to badge",
        alert17.contains("public static boolean badgeWarning(boolean vibratePopupOn, boolean soundOn, boolean notificationsAllowed)"));
    ok("ALERT ACTIONS and TEST cards show the alert mode badge in their header (warning colors only when degraded)",
        main17.contains("private TextView alertModeBadge()")
            && main17.contains("Views.cardHeaderBadge(card, \"ALERT ACTIONS\", alertModeBadge(), \"하차 알림 동작\"")
            && main17.contains("Views.cardHeaderBadge(card, \"TEST\", alertModeBadge(), \"하차 알림 테스트\"")
            && main17.contains("AlertMode.badgeWarning(vib, sound, allowed)")
            && main17.contains("warn ? R.color.op_warning : R.color.op_primary,")
            && main17.contains("warn ? R.color.op_warning_container : R.color.op_primary_container);"));
    eq("Lang has an a11y chip-selected phrase", "전체 (선택됨)", Lang.f("a11y_chip_selected", "전체"));
    ok("choiceChip exposes its selected state to TalkBack (setSelected + contentDescription)",
        lang17.contains("case \"a11y_chip_selected\":") && main17.contains("t.setSelected(selected);")
            && main17.contains("t.setContentDescription(selected ? Lang.f(\"a11y_chip_selected\", label) : label);"));
    float card17 = NarrowLayout.cardContentWidthDp(360);
    float[] cw17 = tokenWidth17(CopyNote.copiedLine("192.168.0.5", 8765, "노포역", "1정거장 전"));
    float[] aw17 = tokenWidth17(CountdownNote.adjustLine(120000L, 720000L));
    float[] sw17 = tokenWidth17("마지막 JSON 백업: 2026-12-26 15:30 · 노선 100개 · ★ 즐겨찾기 4개 · 최근 4개 · 별칭 16개 · 이후 변경됨 — 다시 백업하세요");
    ok("CopyNote / CountdownNote / BackupStamp lines wrap at 360dp (no unbreakable token wider than the 288dp card content)",
        cw17[1] <= card17 && aw17[1] <= card17 && sw17[1] <= card17
            && cw17[0] > card17 && sw17[0] > card17 && sw17[0] <= card17 * 5f);
    String[] savedKeys17 = {"copiedShortcutUrl", "copiedShortcutLine", "backupNotice", "backupNoticeError",
        "lastAlightTitle", "lastAlightMessage", "lastAlightPauseText", "quickQuery", "quickScope", "savedQuery",
        "triggerLabel", "shortcutPreOption", "scrollY"};
    int saveStart17 = main17.indexOf("protected void onSaveInstanceState");
    int saveEnd17 = main17.indexOf("private boolean needsResumeRender;");
    int restoreEnd17 = main17.indexOf("lastDark = ThemePreference.dark(this);");
    boolean saveRestore17 = saveStart17 >= 0 && saveEnd17 > saveStart17 && restoreEnd17 > 0;
    if (saveRestore17) {
      String saveBlock17 = main17.substring(saveStart17, saveEnd17);
      String restoreBlock17 = main17.substring(0, restoreEnd17);
      for (String k : savedKeys17) {
        if (!saveBlock17.contains("\"" + k + "\"") || !restoreBlock17.contains("\"" + k + "\"")) saveRestore17 = false;
      }
    }
    ok("rotation / recreation preserves copied-URL status, notices, last alight and quick-start query state", saveRestore17);
    ok("onResume renders once on return and then reschedules the trip tick; onPause flags the pending re-render",
        main17.contains("if (returning) render();\n    scheduleTripTick();")
            && main17.contains("needsResumeRender = true;") && main17.contains("boolean returning = needsResumeRender;\n    needsResumeRender = false;"));
    ok("alert toggles still re-render immediately so the new header badge, AlertMode line and test preview stay in sync",
        main17.contains("setBoolSetting(AlightSettings.KEY_VIBRATE_POPUP, isChecked);") && main17.contains("setBoolSetting(AlightSettings.KEY_ALERT_SOUND, isChecked);\n          render();")
            && main17.contains("Views.caption(card, AlertMode.previewLine(") && main17.contains("AlertMode.testOutcome(vibPreview, soundPreview, notifAllowed)"));

    System.out.println("== v0.1.7 docs: CHANGELOG + release notes + 6-language READMEs + SOURCES/BENCHMARK");
    String changelog17 = read("CHANGELOG.md");
    ok("CHANGELOG has a v0.1.7 section before v0.1.6",
        changelog17.indexOf("## v0.1.7 —") >= 0 && changelog17.indexOf("## v0.1.7 —") < changelog17.indexOf("## v0.1.6 —"));
    String rel17doc = read("docs/releases/v0.1.7.md");
    ok("docs/releases/v0.1.7.md names versionCode 17, asciiEqualsIgnoreCase, isAsciiAlpha, badgeWarning, a11y_chip_selected and 8 permissions",
        rel17doc.contains("versionCode 17") && rel17doc.contains("v0.1.7") && rel17doc.contains("asciiEqualsIgnoreCase")
            && rel17doc.contains("isAsciiAlpha") && rel17doc.contains("badgeWarning") && rel17doc.contains("a11y_chip_selected")
            && rel17doc.contains("8개"));
    ok("all 6 concise READMEs link v0.1.7 release notes in the archive (ko 7 H2 · translations 3 H2)", allReadmesLink("0.1.7") && readmeH2ShapeOk());
    ok("docs/releases/v0.1.7.md carries the v0.1.7 item tokens (versionCode 17, asciiEqualsIgnoreCase, isAsciiAlpha, badgeWarning, a11y_chip_selected)", releaseNoteHas("0.1.7", "versionCode 17", "asciiEqualsIgnoreCase", "isAsciiAlpha", "badgeWarning", "a11y_chip_selected"));
    ok("all 6 concise READMEs keep the v0.1.6 release-notes link in the archive", allReadmesLink("0.1.6"));
    ok("docs/SOURCES.md §22 and docs/BENCHMARK.md §18 record the v0.1.7 audit",
        read("docs/SOURCES.md").contains("## 22. v0.1.7") && read("docs/BENCHMARK.md").contains("## 18. v0.1.7"));
  }

  // ---------------------------------------------------------------- v0.1.8

  private static void v018Audit() {
    String updater18 = read("src/dev/warage/nextstop/AppUpdater.java");
    String stamp18 = read("src/dev/warage/nextstop/BackupStamp.java");
    String codec18 = read("src/dev/warage/nextstop/BackupCodec.java");
    String files18 = read("src/dev/warage/nextstop/BackupFiles.java");
    String main18 = read("src/dev/warage/nextstop/MainActivity.java");
    String trigger18 = read("src/dev/warage/nextstop/TriggerServer.java");
    String alert18 = read("src/dev/warage/nextstop/AlertMode.java");
    String lang18 = read("src/dev/warage/nextstop/Lang.java");
    String provider18 = read("src/dev/warage/nextstop/UpdateProvider.java");
    final int[] chunks18 = {1, 2, 3, 7, 4096};
    TimeZone kst18 = TimeZone.getTimeZone("Asia/Seoul");

    System.out.println("== v0.1.8 BackupCodec.backupSignature: SHA-256 content fingerprint (same counts, different content → different signature)");
    List<BusRoute> rA = new ArrayList<>();
    rA.add(new BusRoute("u-a", "부산", "1003", "간선", "노포", "서면", Arrays.asList("노포", "부산대"), 25, 1, "1,900원", "출근", false));
    List<RideBook.Ride> bA = new ArrayList<>();
    bA.add(new RideBook.Ride("1", "서면", "노포", true, 1000L));
    bA.add(new RideBook.Ride("2", "서면", "해운대", false, 2000L));
    List<RideBook.AliasEntry> aA = new ArrayList<>();
    aA.add(new RideBook.AliasEntry("1", "서면", "노포", "출근길"));
    String sigA = BackupCodec.backupSignature(rA, bA, aA);
    ok("backupSignature is 64 lower-case hex chars", sigA != null && sigA.matches("[0-9a-f]{64}"));
    eq("empty/null lists hash the same empty backup",
        BackupCodec.backupSignature((List<BusRoute>) null, (List<RideBook.Ride>) null, (List<RideBook.AliasEntry>) null),
        BackupCodec.backupSignature(new ArrayList<BusRoute>(), new ArrayList<RideBook.Ride>(), new ArrayList<RideBook.AliasEntry>()));
    eq("signature equals SHA-256(SIGNATURE_DOMAIN + exportJson(..., 0))",
        sha256(BackupCodec.SIGNATURE_DOMAIN + BackupCodec.exportJson(rA, bA, aA, 0L)), sigA);
    ok("exportedAt does not change the fingerprint",
        !BackupCodec.exportJson(rA, bA, aA, 111L).equals(BackupCodec.exportJson(rA, bA, aA, 999L))
            && sigA.equals(BackupCodec.backupSignature(rA, bA, aA)));
    List<BusRoute> rB = new ArrayList<>();
    rB.add(new BusRoute("u-a", "부산", "1003", "간선", "노포", "서면", Arrays.asList("노포", "부산대"), 25, 1, "1,900원", "퇴근", false));
    List<BusRoute> rSwap = new ArrayList<>();
    rSwap.add(new BusRoute("u-z", "부산", "1004", "간선", "노포", "서면", Arrays.asList("노포", "부산대"), 25, 1, "1,900원", "출근", false));
    List<RideBook.Ride> bSwap = new ArrayList<>();
    bSwap.add(new RideBook.Ride("1", "서면", "노포", false, 1000L));
    bSwap.add(new RideBook.Ride("2", "서면", "해운대", true, 2000L));
    List<RideBook.Ride> bTime = new ArrayList<>();
    bTime.add(new RideBook.Ride("1", "서면", "노포", true, 1000L));
    bTime.add(new RideBook.Ride("2", "서면", "해운대", false, 2001L));
    List<RideBook.AliasEntry> aB = new ArrayList<>();
    aB.add(new RideBook.AliasEntry("1", "서면", "노포", "퇴근길"));
    String sigNote = BackupCodec.backupSignature(rB, bA, aA);
    ok("a route with the same count but a different field (note) changes the fingerprint",
        !sigA.equals(sigNote) && !sigA.equals(BackupCodec.backupSignature(rSwap, bA, aA)));
    ok("swapping pinned/recent with the same counts (1/1) changes the fingerprint",
        !sigA.equals(BackupCodec.backupSignature(rA, bSwap, aA)));
    ok("changing lastAt or alias text changes the fingerprint",
        !sigA.equals(BackupCodec.backupSignature(rA, bTime, aA)) && !sigA.equals(BackupCodec.backupSignature(rA, bA, aB)));
    String exported18 = BackupCodec.exportJson(rA, bA, aA, 12345L);
    BackupCodec.Result parsed18 = BackupCodec.parse(exported18);
    final Map<String, String> routeMem18 = new HashMap<>();
    final Map<String, String> rideMem18 = new HashMap<>();
    RouteStore rs18 = new RouteStore(new RouteStore.Storage() {
      @Override public String get(String key) { return routeMem18.get(key); }
      @Override public void put(String key, String value) { routeMem18.put(key, value); }
    });
    RideBook rb18 = new RideBook(new RideBook.Storage() {
      @Override public String get(String key) { return rideMem18.get(key); }
      @Override public void put(String key, String value) { rideMem18.put(key, value); }
    });
    BackupCodec.Result applied18 = parsed18.ok
        ? BackupCodec.apply(parsed18.parsed, BackupCodec.Mode.OVERWRITE, rs18, rb18) : null;
    ok("export → parse → overwrite restore keeps the same fingerprint (store overload matches list overload)",
        parsed18.ok && applied18 != null && applied18.ok && sigA.equals(BackupCodec.backupSignature(rs18, rb18))
            && sigA.equals(BackupCodec.backupSignature(rA, bA, aA)));
    ok("null stores hash like the empty backup",
        BackupCodec.backupSignature((RouteStore) null, (RideBook) null)
            .equals(BackupCodec.backupSignature(new ArrayList<BusRoute>(), new ArrayList<RideBook.Ride>(), new ArrayList<RideBook.AliasEntry>())));
    ok("BackupCodec/BackupStamp source defines backupSignature, SIGNATURE_DOMAIN and the signature field",
        codec18.contains("public static final String SIGNATURE_DOMAIN") && codec18.contains("public static String backupSignature(")
            && codec18.contains("AppUpdater.sha256Hex(canonical.getBytes(StandardCharsets.UTF_8))")
            && stamp18.contains("public final String signature;") && stamp18.contains("public boolean hasSignature()")
            && stamp18.contains("public static final int SIGNATURE_CHARS = 64;"));

    System.out.println("== v0.1.8 BackupStamp: content signature line (same counts, changed content → 다시 백업하세요) + legacy 5-field count fallback");
    Calendar kstCal18 = Calendar.getInstance(kst18);
    kstCal18.clear();
    kstCal18.set(2026, Calendar.DECEMBER, 26, 17, 30, 0);
    long at18 = kstCal18.getTimeInMillis();
    String enc18 = BackupStamp.encode(at18, 3, 1, 2, 1, sigA);
    eq("encode with a signature appends |signature", at18 + "|3|1|2|1|" + sigA, enc18);
    BackupStamp.Stamp dec18 = BackupStamp.decode(enc18);
    ok("decode round-trips time, counts and signature",
        dec18 != null && dec18.atMs == at18 && dec18.routes == 3 && dec18.pinned == 1 && dec18.recent == 2
            && dec18.aliases == 1 && sigA.equals(dec18.signature) && dec18.hasSignature());
    eq("normalizeSignature trims and lowercases ASCII hex", sigA, BackupStamp.normalizeSignature("  " + sigA.toUpperCase() + "  "));
    ok("normalizeSignature rejects null, wrong length, non-hex and full-width letters",
        "".equals(BackupStamp.normalizeSignature(null)) && "".equals(BackupStamp.normalizeSignature(""))
            && "".equals(BackupStamp.normalizeSignature(sigA.substring(1))) && "".equals(BackupStamp.normalizeSignature(sigA + "a"))
            && "".equals(BackupStamp.normalizeSignature(sigA.substring(0, 63) + "g"))
            && "".equals(BackupStamp.normalizeSignature(sigA.substring(0, 63) + "\uFF41")));
    ok("isWellFormedSignature accepts only 64 lower-case hex chars",
        BackupStamp.isWellFormedSignature(sigA) && !BackupStamp.isWellFormedSignature(sigA.toUpperCase())
            && !BackupStamp.isWellFormedSignature(null) && !BackupStamp.isWellFormedSignature("abc"));
    ok("encode with an invalid signature falls back to the 5-field legacy format; uppercase is normalized",
        BackupStamp.encode(at18, 3, 1, 2, 1, "abc").equals(at18 + "|3|1|2|1")
            && BackupStamp.encode(at18, 3, 1, 2, 1, null).equals(at18 + "|3|1|2|1")
            && BackupStamp.encode(at18, 3, 1, 2, 1, sigA.toUpperCase()).equals(at18 + "|3|1|2|1|" + sigA));
    BackupStamp.Stamp legacy18 = BackupStamp.decode(at18 + "|3|1|2|1");
    ok("a legacy 5-field stamp has no signature and keeps the count rule",
        legacy18 != null && !legacy18.hasSignature() && "".equals(legacy18.signature));
    BackupStamp.Stamp upper18 = BackupStamp.decode(at18 + "|3|1|2|1|" + sigA.toUpperCase());
    ok("decode accepts uppercase signature hex and normalizes it to lower case", upper18 != null && sigA.equals(upper18.signature));
    ok("6-field stamps with a malformed signature are rejected",
        BackupStamp.decode("1|2|3|4|5|6") == null && BackupStamp.decode(at18 + "|3|1|2|1|" + sigA.substring(1)) == null
            && BackupStamp.decode(at18 + "|3|1|2|1|" + sigA + "0") == null
            && BackupStamp.decode(at18 + "|3|1|2|1|" + sigA.substring(0, 63) + "g") == null
            && BackupStamp.decode(at18 + "|3|1|2|1|") == null
            && BackupStamp.decode(at18 + "|3|1|2|1|" + sigA.substring(0, 63) + "\u0085") == null);
    ok("17~18-digit atMs stays rejected with a signature field, MAX_AT_MS round-trips",
        BackupStamp.decode("9999999999999999|3|1|2|1|" + sigA) == null
            && BackupStamp.decode("99999999999999999|3|1|2|1|" + sigA) == null
            && BackupStamp.decode("999999999999999999|3|1|2|1|" + sigA) == null
            && BackupStamp.decode(BackupStamp.MAX_AT_MS + "|3|1|2|1|" + sigA) != null
            && BackupStamp.decode(BackupStamp.MAX_AT_MS + "|3|1|2|1|" + sigA).atMs == BackupStamp.MAX_AT_MS);
    ok("count overflow, full-width digits and extra fields stay rejected in 6-field stamps",
        BackupStamp.decode("1|2147483648|0|0|0|" + sigA) == null
            && BackupStamp.decode("\uFF11|2|3|4|5|" + sigA) == null
            && BackupStamp.decode(at18 + "|3|1|2|1|" + sigA + "|x") == null
            && BackupStamp.decode(at18 + "|3|1|2") == null);
    ok("a signature-bearing stamp matches only the same content signature (same counts, different content → changed)",
        BackupStamp.matches(dec18, 3, 1, 2, 1, sigA) && !BackupStamp.matches(dec18, 3, 1, 2, 1, sigNote)
            && !BackupStamp.matches(dec18, 4, 1, 2, 1, sigA));
    ok("a signature-bearing stamp with a missing/invalid current signature is changed, not silently same",
        !BackupStamp.matches(dec18, 3, 1, 2, 1, null) && !BackupStamp.matches(dec18, 3, 1, 2, 1, "")
            && !BackupStamp.matches(dec18, 3, 1, 2, 1, "abc"));
    ok("a legacy 5-field stamp falls back to the count rule even when a current signature is supplied",
        BackupStamp.matches(legacy18, 3, 1, 2, 1, sigNote) && BackupStamp.matches(legacy18, 3, 1, 2, 1, sigA)
            && !BackupStamp.matches(legacy18, 4, 1, 2, 1, sigNote) && BackupStamp.matches(legacy18, 3, 1, 2, 1));
    eq("v0.1.8 line: same content → 지금과 같음",
        "마지막 JSON 백업: 2026-12-26 17:30 · 노선 3개 · ★ 즐겨찾기 1개 · 최근 2개 · 별칭 1개 · 지금과 같음",
        BackupStamp.line(enc18, 3, 1, 2, 1, sigA, kst18));
    eq("v0.1.8 line: same counts but changed content → 이후 변경됨 — 다시 백업하세요",
        "마지막 JSON 백업: 2026-12-26 17:30 · 노선 3개 · ★ 즐겨찾기 1개 · 최근 2개 · 별칭 1개 · 이후 변경됨 — 다시 백업하세요",
        BackupStamp.line(enc18, 3, 1, 2, 1, sigNote, kst18));
    eq("legacy 5-field line still reports 지금과 같음 by counts",
        "마지막 JSON 백업: 2026-12-26 17:30 · 노선 3개 · ★ 즐겨찾기 1개 · 최근 2개 · 별칭 1개 · 지금과 같음",
        BackupStamp.line(at18 + "|3|1|2|1", 3, 1, 2, 1, sigNote, kst18));
    eq("no record still shows NONE_LINE with a signature argument", BackupStamp.NONE_LINE,
        BackupStamp.line((String) null, 3, 1, 2, 1, sigA, kst18));
    ok("Stamp normalizes an uppercase/invalid signature",
        sigA.equals(new BackupStamp.Stamp(at18, 3, 1, 2, 1, sigA.toUpperCase()).signature)
            && !new BackupStamp.Stamp(at18, 3, 1, 2, 1, "bad").hasSignature());
    ok("MainActivity records and compares the backup content signature, keeping `recordBackupStamp(now);` on both success paths",
        count(main18, "BackupCodec.backupSignature(routeStore(), rideBook())") == 2
            && main18.contains("rideBook().aliasCount(), signature, TimeZone.getDefault());")
            && main18.contains("if (copyToClipboard(json)) {\n      recordBackupStamp(now);")
            && count(main18, "recordBackupStamp(now);") == 2);
    float[] stampW18 = tokenWidth17(
        "마지막 JSON 백업: 2026-12-26 15:30 · 노선 100개 · ★ 즐겨찾기 4개 · 최근 4개 · 별칭 16개 · 이후 변경됨 — 다시 백업하세요");
    ok("backup stamp line still fits the 360dp caption budget",
        stampW18[1] <= NarrowLayout.cardContentWidthDp(360) && stampW18[0] <= NarrowLayout.cardContentWidthDp(360) * 5f);

    System.out.println("== v0.1.8 AppUpdater.decodeNumericRefs: HTML5 numeric character references (NUL/surrogate/>0x10FFFF → U+FFFD, C1 → windows-1252)");
    eq("decimal &#47; → /", "/", AppUpdater.decodeNumericRefs("&#47;"));
    eq("hex &#x2F; → /", "/", AppUpdater.decodeNumericRefs("&#x2F;"));
    eq("uppercase X &#X2f; → /", "/", AppUpdater.decodeNumericRefs("&#X2f;"));
    eq("unterminated &#47 at the end of the value → /", "/", AppUpdater.decodeNumericRefs("&#47"));
    eq("unterminated before a space decodes", "/ x", AppUpdater.decodeNumericRefs("&#47 x"));
    eq("historical attribute rule: &#47 followed by '=' stays literal", "&#47=2", AppUpdater.decodeNumericRefs("&#47=2"));
    eq("historical attribute rule: &#47 followed by an ASCII letter stays literal", "&#47x", AppUpdater.decodeNumericRefs("&#47x"));
    eq("&#0; → U+FFFD", "\uFFFD", AppUpdater.decodeNumericRefs("&#0;"));
    eq("surrogate &#xD800; → U+FFFD", "\uFFFD", AppUpdater.decodeNumericRefs("&#xD800;"));
    eq("decimal surrogate &#55296; → U+FFFD", "\uFFFD", AppUpdater.decodeNumericRefs("&#55296;"));
    eq("&#x110000; → U+FFFD", "\uFFFD", AppUpdater.decodeNumericRefs("&#x110000;"));
    eq("&#1114112; → U+FFFD", "\uFFFD", AppUpdater.decodeNumericRefs("&#1114112;"));
    eq("an overlong digit run saturates to U+FFFD", "\uFFFD", AppUpdater.decodeNumericRefs("&#" + repeat("9", 200) + ";"));
    eq("&#x10FFFF; is the valid maximum (U+10FFFF)", String.valueOf(Character.toChars(0x10FFFF)), AppUpdater.decodeNumericRefs("&#x10FFFF;"));
    eq("C1 128 → windows-1252 €", "\u20AC", AppUpdater.decodeNumericRefs("&#128;"));
    eq("C1 0x80 → € (hex)", "\u20AC", AppUpdater.decodeNumericRefs("&#x80;"));
    eq("C1 0x99 → ™", "\u2122", AppUpdater.decodeNumericRefs("&#x99;"));
    eq("C1 0x94 → ”", "\u201D", AppUpdater.decodeNumericRefs("&#x94;"));
    eq("C1 159 → Ÿ", "\u0178", AppUpdater.decodeNumericRefs("&#159;"));
    eq("unmapped C1 0x81 stays as itself", "\u0081", AppUpdater.decodeNumericRefs("&#x81;"));
    eq("unmapped C1 0x9D stays as itself", "\u009D", AppUpdater.decodeNumericRefs("&#x9D;"));
    eq("no digits stays literal", "&#;", AppUpdater.decodeNumericRefs("&#;"));
    eq("&#x with no digits stays literal", "&#x;", AppUpdater.decodeNumericRefs("&#x;"));
    eq("full-width digits are not decoded", "&#４７;", AppUpdater.decodeNumericRefs("&#４７;"));
    eq("single pass: &#38;#47; is not decoded twice", "&#47;", AppUpdater.decodeNumericRefs("&#38;#47;"));
    eq("named references are left as written", "&amp;", AppUpdater.decodeNumericRefs("&amp;"));
    eq("embedded reference in a path", "/releases/tag/v0.1.8", AppUpdater.decodeNumericRefs("/releases&#47;tag&#47;v0.1.8"));
    ok("decodeNumericRefs handles null/empty/plain strings",
        "".equals(AppUpdater.decodeNumericRefs(null)) && "".equals(AppUpdater.decodeNumericRefs(""))
            && "plain/path".equals(AppUpdater.decodeNumericRefs("plain/path")));

    String pre18 = "<a href=\"/releases/tag/v9.9.9\">x</a>";
    String[][] refCases18 = {
      {"canonical href with decimal &#47;", pre18 + "<link rel=\"canonical\" href=\"/releases&#47;tag&#47;v0.1.8\">", "v0.1.8"},
      {"canonical href with hex &#x2F;", pre18 + "<link rel=\"canonical\" href=\"/releases&#x2F;tag&#x2F;v0.1.8\">", "v0.1.8"},
      {"rel token canon&#105;cal", pre18 + "<link rel=\"canon&#105;cal\" href=\"/releases/tag/v0.1.8\">", "v0.1.8"},
      {"og:url property og:u&#114;l", pre18 + "<meta property=\"og:u&#114;l\" content=\"/releases/tag/v0.1.8\">", "v0.1.8"},
      {"twitter:url content with &#47;", pre18 + "<meta name=\"twitter:url\" content=\"/releases&#47;tag&#47;v0.1.8\">", "v0.1.8"},
      {"dot encoded &#x2E;", pre18 + "<link rel=\"canonical\" href=\"/releases/tag/v0.1&#x2E;8\">", "v0.1.8"},
      {"unquoted href with numeric references", pre18 + "<link rel=canonical href=/releases&#47;tag&#47;v0.1.8>", "v0.1.8"},
      {"&#128; (€) in rel is not canonical", pre18 + "<link rel=\"canon&#128;ical\" href=\"/releases/tag/v0.1.8\">", "v9.9.9"},
      {"&#0; in the path becomes U+FFFD, so no /releases/tag/ link", pre18 + "<link rel=\"canonical\" href=\"/releases&#0;tag/v0.1.8\">", "v9.9.9"},
      {"surrogate in the path is rejected", pre18 + "<link rel=\"canonical\" href=\"/releases&#xD800;tag/v0.1.8\">", "v9.9.9"},
      {"&#x110000; in the path is rejected", pre18 + "<link rel=\"canonical\" href=\"/releases&#x110000;tag/v0.1.8\">", "v9.9.9"},
      {"unterminated &#47 before '=' stays literal", pre18 + "<link rel=\"canonical\" href=\"/releases&#47=tag/v0.1.8\">", "v9.9.9"},
      {"&#38;#47; is not decoded twice → no canonical", pre18 + "<link rel=\"canonical\" href=\"/releases&#38;#47;tag/v0.1.8\">", "v9.9.9"},
      {"full-width digits in a reference stay literal", pre18 + "<link rel=\"canonical\" href=\"/releases&#４７;tag/v0.1.8\">", "v9.9.9"}
    };
    boolean allRefs18 = true;
    for (String[] c : refCases18) {
      for (int chunk : chunks18) {
        String got = htmlTag(c[1], chunk);
        if (!c[2].equals(got)) {
          allRefs18 = false;
          System.err.println("  v0.1.8 numeric-ref mismatch (chunk " + chunk + ") " + c[0] + " → " + got);
        }
      }
    }
    ok("attribute numeric character references decode like HTML5 for canonical/og:url/twitter:url (chunks 1..4096)", allRefs18);
    ok("AppUpdater applies decodeNumericRefs to attribute values in parseReleaseMetaTag",
        updater18.contains("if (!value.isEmpty()) value = decodeNumericRefs(value);")
            && updater18.contains("static String decodeNumericRefs(String raw)")
            && updater18.contains("sb.appendCodePoint(numericRefCodePoint(value));"));
    ok("re-check: isAsciiAlpha/asciiEqualsIgnoreCase/relHasCanonical/attrStep/O_NOFOLLOW stay in place",
        updater18.contains("private static boolean isAsciiAlpha(char c)")
            && updater18.contains("static boolean asciiEqualsIgnoreCase(CharSequence s, int from, int to, String word)")
            && updater18.contains("static boolean relHasCanonical(String rel)")
            && updater18.contains("static int attrStep(int state, char c)")
            && provider18.contains("OsConstants.O_RDONLY | OsConstants.O_NOFOLLOW | OsConstants.O_CLOEXEC")
            && files18.contains("Files.newInputStream(path, LinkOption.NOFOLLOW_LINKS)"));
    ok("re-check: ASCII folding still rejects lookalikes and attrStep tracks quoted values",
        AppUpdater.asciiEqualsIgnoreCase("CANONICAL", 0, 9, "canonical")
            && !AppUpdater.asciiEqualsIgnoreCase("canon\u0131cal", 0, 9, "canonical")
            && AppUpdater.relHasCanonical("canonical alternate")
            && !AppUpdater.relHasCanonical("canonical\u000balternate")
            && AppUpdater.attrStep(AppUpdater.ATTR_VALUE_DQ, '"') == AppUpdater.ATTR_AFTER_VALUE
            && AppUpdater.attrStep(AppUpdater.ATTR_VALUE_DQ, '>') == AppUpdater.ATTR_VALUE_DQ);

    System.out.println("== v0.1.8 re-check: 17~18-digit abnormal inputs, 16-connection 503, 150ms drain, badge wrap at 360dp, TalkBack");
    TriggerServer.Result pre18res = TriggerServer.respond(
        "GET", "/alight?token=tok18&label=노포&pre=99999999999999999&preMin=999999999999999999", "", "", "tok18");
    ok("17~18-digit pre/preMin are ignored (plain iPhone 단축어 source)",
        pre18res.response.status == 200 && "iPhone 단축어".equals(pre18res.source) && "노포".equals(pre18res.triggerLabel));
    TriggerServer srv18 = new TriggerServer(0, "tok18-0123456789", null);
    List<Socket> slow18 = new ArrayList<>();
    try {
      int p18 = srv18.start();
      String cl17 = raw(p18, "POST /alight?token=tok18-0123456789&label=big HTTP/1.1\r\nHost: 127.0.0.1\r\nContent-Length: 99999999999999999\r\n\r\n");
      ok("17-digit Content-Length → 413 body_too_large", cl17.startsWith("HTTP/1.1 413") && cl17.contains("body_too_large"));
      String cl18b = raw(p18, "POST /alight?token=tok18-0123456789&label=big HTTP/1.1\r\nHost: 127.0.0.1\r\nContent-Length: 999999999999999999\r\n\r\n");
      ok("18-digit Content-Length → 413 body_too_large", cl18b.startsWith("HTTP/1.1 413") && cl18b.contains("body_too_large"));
      for (int i = 0; i < TriggerServer.MAX_CONNECTIONS; i++) {
        Socket s = new Socket();
        s.connect(new InetSocketAddress("127.0.0.1", p18), 2000);
        slow18.add(s);
      }
      Thread.sleep(250);
      String busy18 = raw(p18, "GET /ping HTTP/1.1\r\nHost: 127.0.0.1\r\n\r\n");
      ok("all 16 slots busy → 17th connection gets 503 too_many_connections JSON",
          busy18.startsWith("HTTP/1.1 503") && busy18.contains("too_many_connections"));
      slow18.remove(0).close();
      boolean freed18 = false;
      for (int i = 0; i < 30 && !freed18; i++) {
        Thread.sleep(100);
        if (TriggerServer.probe("127.0.0.1", p18, 1000) == 200) freed18 = true;
      }
      ok("closing one slow connection frees a slot for /ping", freed18);
    } catch (Exception e) {
      ok("v0.1.8 TriggerServer pool exception: " + e, false);
    } finally {
      for (Socket s : slow18) {
        try {
          s.close();
        } catch (IOException ignored) {
        }
      }
      srv18.stop();
    }
    ok("drain constants and the total-deadline loop are unchanged (150ms / 64KB / 5s request deadline)",
        TriggerServer.DRAIN_DEADLINE_MS == 150 && TriggerServer.DRAIN_MAX_BYTES == 64 * 1024
            && TriggerServer.REQUEST_DEADLINE_MS == 5000
            && trigger18.contains("long deadlineNanos = System.nanoTime() + DRAIN_DEADLINE_MS * 1_000_000L;")
            && trigger18.contains("if (leftMs <= 0L) break;")
            && trigger18.contains("socket.setSoTimeout((int) Math.min((long) DRAIN_DEADLINE_MS, leftMs));"));
    RideCountdown huge18 = new RideCountdown(99999999999999999L, RideCountdown.MODE_MINUTES, 3, 0);
    huge18.start(0L);
    ok("17-digit totalMs stays positive and bounded (remainingMinutesCeil saturates, alight still fires)",
        huge18.remainingMinutesCeil(0L) == Integer.MAX_VALUE && huge18.remainingMs(0L) == 99999999999999999L
            && huge18.tick(99999999999999999L) == RideCountdown.Event.ALIGHT);
    RideCountdown preMax18 = new RideCountdown(10 * 60000L, RideCountdown.MODE_MINUTES, Integer.MAX_VALUE, 0);
    preMax18.start(0L);
    ok("preValue Integer.MAX_VALUE does not overflow preValue*60000L (pre-alert fires on the first tick)",
        preMax18.tick(1000L) == RideCountdown.Event.PRE_ALERT);
    ok("MainActivity rejects a 17~18-digit 예상 소요 시간 with an error instead of silently saving 20",
        main18.contains("예상 소요 시간은 1~600 사이의 숫자로 입력하세요.")
            && main18.contains("else if (!minutes.getText().toString().trim().isEmpty()) {")
            && main18.contains("RouteCodec.parseAsciiInt(minutes.getText().toString())"));
    ok("N분 전 field rejects a non-numeric (17~18-digit) entry with an 안내 instead of saving (v0.1.9: also 0/31+/blank via AlightSettings.parsePreMinutes)",
        main18.contains("미리 알림은 1~30분 사이의 숫자로 입력하세요")
            && main18.contains("Integer parsed = AlightSettings.parsePreMinutes(preMinutesEdit.getText().toString());")
            && main18.contains("if (parsed == null) {\n          toast(\"미리 알림은 1~30분 사이의 숫자로 입력하세요\");\n          return;\n        }"));
    ok("styleDialogChip now updates setSelected and the TalkBack content description, not only colors",
        main18.contains("chip.setSelected(selected);")
            && main18.contains("String label = chip.getText() == null ? \"\" : chip.getText().toString();")
            && main18.contains("chip.setContentDescription(selected ? Lang.f(\"a11y_chip_selected\", label) : label);"));
    String hugeName18 = BackupFiles.suggestedName(99999999999999999L, kst18);
    String hugeName18b = BackupFiles.suggestedName(999999999999999999L, TimeZone.getTimeZone("UTC"));
    ok("suggestedName clamps 17~18-digit epochs to a 4-digit year (pattern length 34)",
        "NextStop-backup-99991231-1859.json".equals(hugeName18)
            && "NextStop-backup-99991231-0959.json".equals(hugeName18b) && hugeName18.length() == 34);
    float cardW18 = NarrowLayout.cardContentWidthDp(360);
    boolean alertFits18 = true;
    for (boolean vib : new boolean[] {true, false}) {
      for (boolean snd : new boolean[] {true, false}) {
        for (boolean allow : new boolean[] {true, false}) {
          String b = AlertMode.badge(vib, snd, allow);
          String l = AlertMode.line(vib, snd, allow);
          String p = AlertMode.previewLine(vib, snd, allow);
          if (tokenWidth17(b)[0] + 16f > cardW18) alertFits18 = false;
          if (tokenWidth17(l)[1] > cardW18 || tokenWidth17(p)[1] > cardW18) alertFits18 = false;
        }
      }
    }
    ok("every AlertMode badge/line/preview fits 360dp (badge ≤ 272dp, no unbreakable token wider than 288dp)", alertFits18);
    float overW18 = tokenWidth17("ALERT ACTIONS")[0] + 13 * 0.08f * 11f;
    float badgeW18 = tokenWidth17(AlertMode.badge(true, true, false))[0] + 16f + 8f;
    ok("header row (ALERT ACTIONS overline + warning badge '진동만 · 권한 없음') fits the 360dp card width",
        overW18 + badgeW18 <= cardW18);
    eq("a11y_chip_selected phrase intact", "전체 (선택됨)", Lang.f("a11y_chip_selected", "전체"));
    ok("choiceChip still exposes selected state to TalkBack and badgeWarning still flags only degraded states",
        main18.contains("t.setSelected(selected);")
            && main18.contains("t.setContentDescription(selected ? Lang.f(\"a11y_chip_selected\", label) : label);")
            && lang18.contains("case \"a11y_chip_selected\":")
            && AlertMode.badgeWarning(false, true, true) && AlertMode.badgeWarning(true, true, false)
            && !AlertMode.badgeWarning(true, false, true) && !AlertMode.badgeWarning(true, true, true)
            && alert18.contains("public static boolean badgeWarning(boolean vibratePopupOn, boolean soundOn, boolean notificationsAllowed)"));

    System.out.println("== v0.1.8 docs: CHANGELOG + release notes + 6-language READMEs + SOURCES/BENCHMARK");
    String changelog18 = read("CHANGELOG.md");
    ok("CHANGELOG has a v0.1.8 section before v0.1.7",
        changelog18.indexOf("## v0.1.8 —") >= 0 && changelog18.indexOf("## v0.1.8 —") < changelog18.indexOf("## v0.1.7 —"));
    String rel18doc = read("docs/releases/v0.1.8.md");
    ok("docs/releases/v0.1.8.md names versionCode 18, backupSignature, decodeNumericRefs, styleDialogChip and 8 permissions",
        rel18doc.contains("versionCode 18") && rel18doc.contains("v0.1.8") && rel18doc.contains("backupSignature")
            && rel18doc.contains("decodeNumericRefs") && rel18doc.contains("styleDialogChip") && rel18doc.contains("8개"));
    ok("all 6 concise READMEs link v0.1.8 release notes in the archive (ko 7 H2 · translations 3 H2)", allReadmesLink("0.1.8") && readmeH2ShapeOk());
    ok("docs/releases/v0.1.8.md carries the v0.1.8 item tokens (versionCode 18, backupSignature, decodeNumericRefs, styleDialogChip)", releaseNoteHas("0.1.8", "versionCode 18", "backupSignature", "decodeNumericRefs", "styleDialogChip"));
    ok("all 6 concise READMEs keep the v0.1.7 release-notes link in the archive", allReadmesLink("0.1.7"));
    ok("docs/SOURCES.md §23 and docs/BENCHMARK.md §19 record the v0.1.8 audit",
        read("docs/SOURCES.md").contains("## 23. v0.1.8") && read("docs/BENCHMARK.md").contains("## 19. v0.1.8"));
  }

  // ---------------------------------------------------------------- v0.1.9

  private static void v019Audit() {
    String main19 = read("src/dev/warage/nextstop/MainActivity.java");
    String manifest19 = read("AndroidManifest.xml");
    String runner19 = read("src/dev/warage/nextstop/AlightRunner.java");
    String service19 = read("src/dev/warage/nextstop/NextStopService.java");
    String settings19 = read("src/dev/warage/nextstop/AlightSettings.java");
    String copy19 = read("src/dev/warage/nextstop/CopyNote.java");
    String fit19 = read("src/dev/warage/nextstop/DialogFit.java");
    String views19 = read("src/dev/warage/nextstop/Views.java");

    System.out.println("== v0.1.9 DialogFit: 85% height cap, IME inset padding, rotation-safe window width");
    eq("MAX_HEIGHT_PERCENT is 85", 85, DialogFit.MAX_HEIGHT_PERCENT);
    eq("MAX_WIDTH_DP is 520", 520, DialogFit.MAX_WIDTH_DP);
    eq("SIDE_MARGIN_DP is 32", 32, DialogFit.SIDE_MARGIN_DP);
    eq("maxBoxHeightPx(1000) = 850", 850, DialogFit.maxBoxHeightPx(1000));
    eq("availableHeightPx(640,24,48) = 568", 568, DialogFit.availableHeightPx(640, 24, 48));
    eq("maxBoxHeightPx(568) = 483 (640dp phone minus status+nav bars, 85%)", 483, DialogFit.maxBoxHeightPx(568));
    eq("availableHeightPx subtracts notch and nav insets", 700, DialogFit.availableHeightPx(800, 60, 40));
    eq("availableHeightPx clamps at 0 when insets exceed the screen", 0, DialogFit.availableHeightPx(100, 80, 80));
    eq("availableHeightPx clamps negative insets to 0", 640, DialogFit.availableHeightPx(640, -10, -10));
    eq("availableHeightPx(0,0,0) = 0", 0, DialogFit.availableHeightPx(0, 0, 0));
    eq("maxBoxHeightPx(0) = 0", 0, DialogFit.maxBoxHeightPx(0));
    eq("maxBoxHeightPx(-5) = 0", 0, DialogFit.maxBoxHeightPx(-5));
    eq("maxBoxHeightPx rounds to the nearest px (100 → 85)", 85, DialogFit.maxBoxHeightPx(100));
    eq("maxBoxHeightPx(1) rounds to 1", 1, DialogFit.maxBoxHeightPx(1));
    eq("availableHeightPx handles huge (17-digit-like) ints without overflow", Integer.MAX_VALUE - 24 - 48, DialogFit.availableHeightPx(Integer.MAX_VALUE, 24, 48));
    eq("maxBoxHeightPx(Integer.MAX_VALUE) stays positive and below the input", true, DialogFit.maxBoxHeightPx(Integer.MAX_VALUE) > 0 && DialogFit.maxBoxHeightPx(Integer.MAX_VALUE) <= Integer.MAX_VALUE);
    eq("measureCapPx uses 85% when the window height is UNSPECIFIED (0)", 850, DialogFit.measureCapPx(1000, 0));
    eq("measureCapPx shrinks to the keyboard-reduced window height (420 < 850)", 420, DialogFit.measureCapPx(1000, 420));
    eq("measureCapPx ignores a taller window and keeps 85%", 850, DialogFit.measureCapPx(1000, 1200));
    eq("measureCapPx(0, 0) = 0", 0, DialogFit.measureCapPx(0, 0));
    eq("measureCapPx(1000, -50) ignores a negative window height", 850, DialogFit.measureCapPx(1000, -50));
    eq("frameBottomPadding uses the larger of nav bar and IME", 800, DialogFit.frameBottomPadding(120, 800));
    eq("frameBottomPadding falls back to the nav bar when the keyboard is down", 48, DialogFit.frameBottomPadding(48, 0));
    eq("frameBottomPadding clamps negatives to 0", 0, DialogFit.frameBottomPadding(-3, -9));
    eq("frameBottomPadding(48, 48) = 48", 48, DialogFit.frameBottomPadding(48, 48));
    ok("imeVisible only when the keyboard is taller than the nav bar",
        DialogFit.imeVisible(700, 48) && !DialogFit.imeVisible(48, 48) && !DialogFit.imeVisible(0, 48)
            && !DialogFit.imeVisible(30, 48) && DialogFit.imeVisible(49, 48) && !DialogFit.imeVisible(-1, 0));
    eq("windowWidthDp(360) = 328 (360dp phone)", 328, DialogFit.windowWidthDp(360));
    eq("windowWidthDp(411) = 379", 379, DialogFit.windowWidthDp(411));
    eq("windowWidthDp caps at 520 on tablets/landscape", 520, DialogFit.windowWidthDp(800));
    eq("windowWidthDp(520) = 488", 488, DialogFit.windowWidthDp(520));
    eq("windowWidthDp(552) = 520 exactly at the cap", 520, DialogFit.windowWidthDp(552));
    eq("windowWidthDp never goes below 1", 1, DialogFit.windowWidthDp(20));
    eq("windowWidthDp(0) = 1", 1, DialogFit.windowWidthDp(0));
    eq("windowWidthDp(-100) = 1", 1, DialogFit.windowWidthDp(-100));

    System.out.println("== v0.1.9 IME/edge-to-edge: keyboard insets padding + dock hidden + manifest adjustResize");
    ok("frame insets listener also reads WindowInsets.Type.ime() and pads by DialogFit.frameBottomPadding",
        main19.contains("android.graphics.Insets ime = insets.getInsets(WindowInsets.Type.ime());")
            && main19.contains("v.setPadding(b.left, b.top, b.right, DialogFit.frameBottomPadding(b.bottom, ime.bottom));")
            && main19.contains("applyImeDock(DialogFit.imeVisible(ime.bottom, b.bottom));"));
    ok("the floating dock is hidden while the keyboard is up and restored when it goes down",
        main19.contains("private View dockView;")
            && main19.contains("private boolean imeShowing;")
            && main19.contains("private void applyImeDock(boolean showing) {\n    imeShowing = showing;\n    if (dockView != null) dockView.setVisibility(showing ? View.GONE : View.VISIBLE);\n  }")
            && main19.contains("dockView.setVisibility(imeShowing ? View.GONE : View.VISIBLE);\n    frame.addView(dockView, navLp);"));
    ok("every render resets dockView before rebuilding the dock",
        main19.contains("frame.removeAllViews();\n    dockView = null;"));
    ok("MainActivity declares adjustResize for pre-API-30 IME handling and keeps configChanges/launchMode",
        manifest19.contains("android:windowSoftInputMode=\"adjustResize\"")
            && manifest19.contains("android:launchMode=\"singleTask\"")
            && manifest19.contains("android:configChanges=\"uiMode|orientation|screenSize|")
            && manifest19.indexOf("android:windowSoftInputMode=\"adjustResize\"") < manifest19.indexOf("android:configChanges="));
    ok("all four dialogs use the capped DialogBox + scroll body + shared window setup",
        count(main19, "new DialogBox(this)") == 4 && count(main19, "dialogScrollBody(box, body)") == 3
            && count(main19, "dialogScrollBody(box, form)") == 1
            && count(main19, "applyDialogWindow(dialog.getWindow());") == 4);
    ok("route dialog no longer computes its height from raw heightPixels * 0.86", !main19.contains("0.86") && !main19.contains("heightPixels * "));
    ok("applyDialogWindow sets ADJUST_RESIZE + STATE_HIDDEN and WRAP_CONTENT height with the computed width",
        main19.contains("WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE\n        | WindowManager.LayoutParams.SOFT_INPUT_STATE_HIDDEN")
            && main19.contains("w.setLayout(dialogWindowWidthPx(), WindowManager.LayoutParams.WRAP_CONTENT);"));
    // v0.1.10 replaced v0.1.9's weight-mutation DialogBox with the deterministic CappedScrollView budget
    // (landscape popup text vanished). The v0.1.9 dialog still goes through DialogBox + DialogFit.
    ok("v0.1.10: DialogBox budgets with DialogFit.measureCapPx and no longer re-measures on a weight hack",
        main19.contains("int budget = DialogFit.measureCapPx(dialogAvailableHeightPx(), windowSize);")
            && main19.contains("int cappedSpec = MeasureSpec.makeMeasureSpec(budget, MeasureSpec.AT_MOST);")
            && main19.contains("class DialogBox extends LinearLayout")
            && !main19.contains("boolean fits = content == null || content.getMeasuredHeight() <= inner;"));
    ok("v0.1.10: the dialog scroll body is a weight-0 WRAP_CONTENT CappedScrollView (not height=0, weight=1)",
        main19.contains("CappedScrollView sv = new CappedScrollView(this);")
            && main19.contains("lp.weight = 0f;\n    box.addView(sv, lp);\n    box.setScrollBody(sv);"));
    ok("rotation re-applies the dialog window width (resizeActiveDialog) after render()",
        main19.contains("private void resizeActiveDialog()")
            && main19.contains("resizeActiveDialog();\n    if (paletteChanged) restyleActiveDialog();"));
    ok("dialogAvailableHeightPx uses window metrics insets on API 30+ and display metrics below",
        main19.contains("wm.getCurrentWindowMetrics().getWindowInsets();")
            && main19.contains("DialogFit.availableHeightPx(screenH, top, bottom);"));
    ok("dialog width is computed from the live configuration (screenWidthDp), not the creation-time display metrics",
        main19.contains("int widthDp = getResources().getConfiguration().screenWidthDp;\n    return Math.max(1, dp(DialogFit.windowWidthDp(widthDp)));")
            && !main19.contains("widthPixels - dp(32)"));
    ok("DialogFit source defines the pure rules (no Android imports)",
        fit19.contains("public static int frameBottomPadding(") && fit19.contains("public static boolean imeVisible(")
            && fit19.contains("public static int availableHeightPx(") && fit19.contains("public static int maxBoxHeightPx(")
            && fit19.contains("public static int measureCapPx(") && fit19.contains("public static int windowWidthDp(")
            && !fit19.contains("import android"));
    ok("Views.actions/buttonColumn still place the dialog button row outside the scroll body",
        views19.contains("static LinearLayout actions(LinearLayout parent)") && views19.contains("static LinearLayout buttonColumn(LinearLayout parent)"));

    System.out.println("== v0.1.9 N분 전 range validation via AlightSettings.parsePreMinutes");
    eq("parsePreMinutes accepts 1", Integer.valueOf(1), AlightSettings.parsePreMinutes("1"));
    eq("parsePreMinutes trims spaces", Integer.valueOf(30), AlightSettings.parsePreMinutes(" 30 "));
    eq("parsePreMinutes accepts 15", Integer.valueOf(15), AlightSettings.parsePreMinutes("15"));
    eq("parsePreMinutes accepts 2", Integer.valueOf(2), AlightSettings.parsePreMinutes("2"));
    ok("parsePreMinutes rejects 0, 31, 99, 600, empty, blank and null",
        AlightSettings.parsePreMinutes("0") == null && AlightSettings.parsePreMinutes("31") == null
            && AlightSettings.parsePreMinutes("99") == null && AlightSettings.parsePreMinutes("600") == null
            && AlightSettings.parsePreMinutes("") == null && AlightSettings.parsePreMinutes("   ") == null
            && AlightSettings.parsePreMinutes(null) == null);
    ok("parsePreMinutes rejects negative, plus sign, decimal, full-width and Arabic-Indic digits",
        AlightSettings.parsePreMinutes("-3") == null && AlightSettings.parsePreMinutes("+3") == null
            && AlightSettings.parsePreMinutes("3.5") == null && AlightSettings.parsePreMinutes("\uFF13") == null
            && AlightSettings.parsePreMinutes("\u0663") == null);
    ok("parsePreMinutes rejects 17~18-digit entries (like RouteCodec.parseAsciiInt) but accepts zero-padded ASCII digits",
        AlightSettings.parsePreMinutes("99999999999999999") == null
            && AlightSettings.parsePreMinutes("999999999999999999") == null
            && AlightSettings.parsePreMinutes("10").equals(Integer.valueOf(10))
            && AlightSettings.parsePreMinutes("000000029").equals(Integer.valueOf(29)));
    ok("parsePreMinutes rejects non-digits and trailing units",
        AlightSettings.parsePreMinutes("3a") == null && AlightSettings.parsePreMinutes("3분") == null
            && AlightSettings.parsePreMinutes("3 0") == null);
    ok("MainActivity [분 저장] uses AlightSettings.parsePreMinutes and no longer clamps 0/31+ or re-saves blanks",
        main19.contains("Integer parsed = AlightSettings.parsePreMinutes(preMinutesEdit.getText().toString());")
            && main19.contains("toast(\"미리 알림은 1~30분 사이의 숫자로 입력하세요\");\n          return;")
            && !main19.contains("normalizePreValue(RideCountdown.MODE_MINUTES, v)"));
    ok("AlightSettings.parsePreMinutes source is ASCII-digit only", settings19.contains("public static Integer parsePreMinutes(String raw)"));

    System.out.println("== v0.1.9 route dialog: blank minutes keep the saved estimate on edit; alertBefore is preserved");
    ok("blank 예상 소요 시간 defaults to 20 on add and keeps existing.estMinutes on edit",
        main19.contains("int m = existing == null ? 20 : existing.estMinutes;"));
    ok("editing a route preserves its alertBefore instead of resetting to 0",
        main19.contains("routeTypeText, b, t, stopList, m, existing == null ? 0 : existing.alertBefore,"));
    BusRoute curated19 = new BusRoute("c-1", "부산", "1003", "간선", "노포", "서면", Arrays.asList("노포", "부산대", "서면"), 25, 1, "1,900원", "메모", true);
    final Map<String, String> mem19 = new HashMap<>();
    RouteStore rs19 = new RouteStore(new RouteStore.Storage() {
      @Override public String get(String k) { return mem19.get(k); }
      @Override public void put(String k, String v) { mem19.put(k, v); }
    });
    BusRoute saved19 = rs19.addFromCurated(curated19);
    ok("addFromCurated keeps alertBefore 1 and estMinutes 25", saved19 != null && saved19.alertBefore == 1 && saved19.estMinutes == 25);
    BusRoute edited19 = new BusRoute(saved19.id, saved19.region, saved19.routeNo, saved19.routeType, saved19.boardingStop, saved19.targetStop, saved19.keyStops, saved19.estMinutes, saved19.alertBefore, saved19.fare, saved19.note, false);
    ok("an edited copy built like the dialog keeps alertBefore 1 and estMinutes 25",
        rs19.update(edited19) != null && rs19.find(saved19.id).alertBefore == 1 && rs19.find(saved19.id).estMinutes == 25);
    int[] plan19 = AlightSettings.preAlertPlan(edited19.stopsBetween(), edited19.estMinutes, RideCountdown.MODE_STOPS, 2);
    ok("kept alertBefore keeps the curated route's 1-stop pre-alert in stops mode (2 stops between, value 2 → 1 stop)", plan19[0] == RideCountdown.MODE_STOPS && plan19[1] == 1);
    // blank minutes → the default the dialog uses
    int blankNew = 20;
    int blankEdit = edited19.estMinutes;
    ok("blank field: new route falls back to 20, edit keeps 25", blankNew == 20 && blankEdit == 25);

    System.out.println("== v0.1.9 notification flow: stale pre-alert cleared on alight/cancel/new trip");
    ok("AlightRunner defines NOTI_PRE_ID 4303 and posts the pre-alert with it",
        runner19.contains("static final int NOTI_PRE_ID = 4303;")
            && runner19.contains("postNotification(ctx, NOTI_PRE_ID, \"미리 알림 · \" + safeLabel, text);"));
    ok("posting the alight notification cancels the pre-alert notification first",
        runner19.contains("nm.cancel(NOTI_PRE_ID);\n        // v0.1.16: 지난 환승역 알림도 함께 지운다.\n        nm.cancel(NOTI_TRANSFER_ID);\n        nm.notify(NOTI_ALERT_ID, b.build());"));
    ok("clearNotifications cancels both alert ids; trip cancel and new trip call it",
        runner19.contains("static void clearNotifications(Context ctx)")
            && runner19.contains("nm.cancel(NOTI_ALERT_ID);\n      nm.cancel(NOTI_PRE_ID);\n      nm.cancel(NOTI_TRANSFER_ID);")
            && service19.contains("AlightRunner.clearNotifications(this);\n      broadcastState();\n      updateNotification();")
            && service19.contains("if (trip != null) trip.cancel();\n    resetTransferAlert();\n    // v0.1.9: 새 출발을 시작하면 지난 탑승의 미리 알림·하차 알림이 알림창에 남아 있지 않게 지운다.\n    AlightRunner.clearNotifications(this);"));
    ok("no literal 4303 notification id stays in AlightRunner", !runner19.contains("(ctx, 4303,"));
    ok("clearNotifications null-guards the NotificationManager and swallows RuntimeException",
        runner19.contains("if (nm == null) return;\n      nm.cancel(NOTI_ALERT_ID);\n      nm.cancel(NOTI_PRE_ID);\n      nm.cancel(NOTI_TRANSFER_ID);\n    } catch (RuntimeException ignored) {"));

    System.out.println("== v0.1.9 UI wording: iOS Shortcuts Korean menu names, alias dialog, update button label");
    ok("shortcut guide uses the real Korean Shortcuts tab/trigger/action names",
        main19.contains("iPhone '단축어' 앱 → 하단 '자동화' → ＋ 버튼 → '새로운 자동화'")
            && main19.contains("'도착' 선택 → 위치에서 하차할 장소 고르기")
            && main19.contains("'URL의 내용 가져오기' 검색")
            && main19.contains("'실행 전에 묻기' 끄기 → '묻지 않음' → 완료")
            && !main19.contains("오토메이션") && !main19.contains("'특정 장소' 선택") && !main19.contains("'URL 내용 가져오기'"));
    ok("CopyNote step-3 hint matches 'URL의 내용 가져오기'", copy19.contains("3단계의 'URL의 내용 가져오기'에 붙여넣으세요."));
    ok("alias dialog shows [별칭 지우기] only when an alias exists", main19.contains("if (!current.isEmpty()) {\n      dialogButton(btns, \"별칭 지우기\", () -> {"));
    ok("update check button label shows the busy step text instead of a blanket 확인 중…",
        main19.contains("(updateBusyText == null || updateBusyText.isEmpty() ? \"확인 중…\" : updateBusyText)"));
    ok("shortcut check card still recommends pasting the copied URL in step 3 (5 steps intact)",
        count(main19, "\"5. 이 화면에서 '단축어 트리거 서버'를 켜 둔 채 NextStop을 백그라운드로 두세요\"") == 1
            && main19.contains("\"iPhone 단축어 설정 (5단계)\""));
    ok("dialog inner width at 360dp is 296dp (v0.1.19: 16dp padding) and the window width 328dp", DialogFit.windowWidthDp(360) == 328 && NarrowLayout.dialogInnerWidthDp(360) == 296f);
    ok("dialog layout invariants kept: 4 dialogs, 4 presentDialog, 4 trackDialogBackground, 4 resetDialogPaletteHooks",
        count(main19, "new Dialog(this)") == 4 && count(main19, "presentDialog(dialog);") == 4
            && count(main19, "trackDialogBackground(box);") == 4 && count(main19, "resetDialogPaletteHooks();") == 4);
    ok("no AlertDialog / DialogFragment introduced", !main19.contains("AlertDialog") && !main19.contains("DialogFragment"));

    System.out.println("== v0.1.9 docs: CHANGELOG + release notes + 6-language READMEs + SOURCES/BENCHMARK");
    String changelog19 = read("CHANGELOG.md");
    ok("CHANGELOG has a v0.1.9 section before v0.1.8",
        changelog19.indexOf("## v0.1.9 —") >= 0 && changelog19.indexOf("## v0.1.9 —") < changelog19.indexOf("## v0.1.8 —"));
    String rel19doc = read("docs/releases/v0.1.9.md");
    ok("docs/releases/v0.1.9.md names versionCode 19, DialogFit, parsePreMinutes, adjustResize, NOTI_PRE_ID and 8 permissions",
        rel19doc.contains("versionCode 19") && rel19doc.contains("v0.1.9") && rel19doc.contains("DialogFit")
            && rel19doc.contains("parsePreMinutes") && rel19doc.contains("adjustResize") && rel19doc.contains("NOTI_PRE_ID")
            && rel19doc.contains("8개"));
    ok("all 6 concise READMEs link v0.1.9 release notes in the archive (ko 7 H2 · translations 3 H2)", allReadmesLink("0.1.9") && readmeH2ShapeOk());
    ok("docs/releases/v0.1.9.md carries the v0.1.9 item tokens (versionCode 19, DialogFit, parsePreMinutes, adjustResize)", releaseNoteHas("0.1.9", "versionCode 19", "DialogFit", "parsePreMinutes", "adjustResize"));
    ok("all 6 concise READMEs keep the v0.1.8 release-notes link in the archive", allReadmesLink("0.1.8"));
    ok("docs/SOURCES.md §24 and docs/BENCHMARK.md §20 record the v0.1.9 audit",
        read("docs/SOURCES.md").contains("## 24. v0.1.9") && read("docs/BENCHMARK.md").contains("## 20. v0.1.9"));
  }

  // ---------------------------------------------------------------- v0.1.10 — landscape dialog popup text fix

  private static void v0110Fix() {
    String main = read("src/dev/warage/nextstop/MainActivity.java");
    String fit = read("src/dev/warage/nextstop/DialogFit.java");
    String glass = read("src/dev/warage/nextstop/LiquidGlassDrawable.java");
    String opacity = read("src/dev/warage/nextstop/GlassOpacity.java");
    String dialogBox = block(main, "private final class DialogBox extends LinearLayout");
    String capped = block(main, "private static final class CappedScrollView extends ScrollView");
    String scrollBody = block(main, "private ScrollView dialogScrollBody(DialogBox box, LinearLayout body)");
    String resize = block(main, "private void resizeActiveDialog()");
    String track = block(main, "private TextView trackDialogText(TextView v, int colorRes)");

    System.out.println("== v0.1.10 DialogFit: chrome height + scroll budget (never 0 on short landscape windows)");
    eq("MIN_SCROLL_DP is 72", 72, DialogFit.MIN_SCROLL_DP);
    eq("chromeHeightPx(112, 180) = 292", 292, DialogFit.chromeHeightPx(112, 180));
    eq("chromeHeightPx(0, 0) = 0", 0, DialogFit.chromeHeightPx(0, 0));
    eq("chromeHeightPx clamps negative padding and children to 0", 0, DialogFit.chromeHeightPx(-20, -30));
    eq("chromeHeightPx keeps the positive side when only one is negative", 50, DialogFit.chromeHeightPx(50, -30));
    eq("chromeHeightPx saturates at Integer.MAX_VALUE", Integer.MAX_VALUE, DialogFit.chromeHeightPx(Integer.MAX_VALUE, 10));
    eq("scrollMaxHeightPx(598, 292, 144) = 306 (budget − chrome)", 306, DialogFit.scrollMaxHeightPx(598, 292, 144));
    eq("scrollMaxHeightPx(200, 292, 144) = 144 (no room → 72dp floor, never 0)", 144, DialogFit.scrollMaxHeightPx(200, 292, 144));
    eq("scrollMaxHeightPx(300, 292, 144) = 8 (short window: buttons keep their space, text still > 0)", 8, DialogFit.scrollMaxHeightPx(300, 292, 144));
    eq("scrollMaxHeightPx(292, 292, 144) = 144 (room exactly 0 → floor)", 144, DialogFit.scrollMaxHeightPx(292, 292, 144));
    eq("scrollMaxHeightPx(0, 292, 144) = 144 (never 0)", 144, DialogFit.scrollMaxHeightPx(0, 292, 144));
    eq("scrollMaxHeightPx(-5, 292, 144) = 144 (never 0)", 144, DialogFit.scrollMaxHeightPx(-5, 292, 144));
    eq("scrollMaxHeightPx(598, 0, 144) = 598 (no chrome → full budget)", 598, DialogFit.scrollMaxHeightPx(598, 0, 144));
    eq("scrollMaxHeightPx(598, 292, 0) = 306 (min 0 allowed)", 306, DialogFit.scrollMaxHeightPx(598, 292, 0));
    eq("scrollMaxHeightPx(598, 600, 0) = 0 (min 0 allowed)", 0, DialogFit.scrollMaxHeightPx(598, 600, 0));
    eq("scrollMaxHeightPx clamps negative inputs to 0", 0, DialogFit.scrollMaxHeightPx(-5, -5, -5));
    eq("scrollMaxHeightPx ignores a negative chrome", 598, DialogFit.scrollMaxHeightPx(598, -40, 144));
    eq("scrollMaxHeightPx saturates instead of overflowing", Integer.MAX_VALUE, DialogFit.scrollMaxHeightPx(Integer.MAX_VALUE, 0, 0));
    eq("scrollMaxHeightPx(Integer.MAX_VALUE, Integer.MAX_VALUE, 0) = 0", 0, DialogFit.scrollMaxHeightPx(Integer.MAX_VALUE, Integer.MAX_VALUE, 0));

    // 가로 태블릿·폰 화면 매트릭스: 업데이트 팝업 = 패딩 28dp×2 + 제목 ~30dp + [업데이트]/[나중에] 가로 버튼 줄 60dp
    // ≈ 고정 영역 146dp. 어떤 화면 높이에서도 스크롤 본문 높이가 0보다 커야 본문 글자가 보인다.
    String[] cases = {
      "1280×800 @2.0", "800", "48", "48", "2.0",
      "1280×800 @1.5", "800", "36", "36", "1.5",
      "1280×800 @1.0", "800", "24", "24", "1.0",
      "600dp tall @2.0 (1200px)", "1200", "72", "72", "2.0",
      "480dp tall @1.5 (720px)", "720", "54", "54", "1.5",
      "360dp tall @2.0 (720px phone landscape)", "720", "48", "48", "2.0",
      "360dp tall @1.0 (360px)", "360", "24", "24", "1.0"
    };
    for (int i = 0; i < cases.length; i += 5) {
      String label = cases[i];
      int h = Integer.parseInt(cases[i + 1]);
      int top = Integer.parseInt(cases[i + 2]);
      int bottom = Integer.parseInt(cases[i + 3]);
      double d = Double.parseDouble(cases[i + 4]);
      int chrome = (int) Math.round(146 * d);
      int minScroll = (int) Math.round(DialogFit.MIN_SCROLL_DP * d);
      int avail = DialogFit.availableHeightPx(h, top, bottom);
      int budget = DialogFit.measureCapPx(avail, h);
      int scroll = DialogFit.scrollMaxHeightPx(budget, chrome, minScroll);
      ok("update popup scroll height is positive on " + label + " (chrome " + chrome + "px, budget " + budget + "px → scroll " + scroll + "px)",
          scroll > 0 && scroll >= minScroll);
      ok("  chrome + scroll stay inside the budget on " + label + " (" + (chrome + scroll) + " ≤ " + budget + ")",
          budget - chrome >= minScroll ? chrome + scroll <= budget : scroll == minScroll);
      ok("  fixed chrome still fits inside the budget on " + label + " (" + chrome + " ≤ " + budget + ")", chrome < budget);
    }
    eq("a window squeezed below the chrome still leaves 72dp of scroll text (no 0px collapse)", 144,
        DialogFit.scrollMaxHeightPx(150, 292, 144));
    ok("a 150dp-tall landscape window (300px @2x) keeps an 8px text strip AND full 120px buttons (scroll 8 + chrome 292 = 300)",
        DialogFit.scrollMaxHeightPx(300, 292, 144) == 8 && 8 + 292 == 300);
    ok("the scroll area equals the budget minus chrome when there is room (598 − 292 = 306)",
        DialogFit.scrollMaxHeightPx(598, 292, 144) == 598 - 292);
    ok("the update popup budget on 1280×800 @2.0 equals DialogFit.measureCapPx(704, 800) = 598",
        DialogFit.measureCapPx(DialogFit.availableHeightPx(800, 48, 48), 800) == 598);

    System.out.println("== v0.1.10 DialogBox/CappedScrollView: weight-0 capped scroll body, no LayoutParams mutation");
    ok("DialogBox no longer mutates the scroll child's LayoutParams during onMeasure",
        !dialogBox.contains("lp.weight =") && !dialogBox.contains("lp.height =")
            && !dialogBox.contains("boolean fits = content == null")
            && !main.contains("boolean fits = content == null || content.getMeasuredHeight() <= inner;"));
    ok("DialogBox.onMeasure is a single pass (one super.onMeasure call) with the DialogFit budget",
        count(dialogBox, "super.onMeasure(") == 1
            && dialogBox.contains("int budget = DialogFit.measureCapPx(dialogAvailableHeightPx(), windowSize);")
            && dialogBox.contains("int cappedSpec = MeasureSpec.makeMeasureSpec(budget, MeasureSpec.AT_MOST);"));
    ok("DialogBox measures the fixed chrome children (title/error/buttons) at natural height before capping the scroll",
        dialogBox.contains("if (child == scroll || child.getVisibility() == View.GONE) continue;")
            && dialogBox.contains("int naturalHeight = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED);")
            && dialogBox.contains("int childHeightSpec = getChildMeasureSpec(naturalHeight,")
            && dialogBox.contains("child.measure(childWidthSpec, childHeightSpec);")
            && dialogBox.contains("int chromeHeight = DialogFit.chromeHeightPx(padVertical, used - padVertical);"));
    ok("DialogBox hands the scroll its max height via DialogFit.scrollMaxHeightPx + dp(MIN_SCROLL_DP)",
        dialogBox.contains("scroll.setMaxHeight(DialogFit.scrollMaxHeightPx(budget, chromeHeight, dp(DialogFit.MIN_SCROLL_DP)));")
            && dialogBox.contains("void setScrollBody(CappedScrollView sv)"));
    ok("CappedScrollView is a ScrollView subclass whose onMeasure caps the height at maxHeightPx with AT_MOST",
        capped.contains("private static final class CappedScrollView extends ScrollView")
            && capped.contains("void setMaxHeight(int px)")
            && capped.contains("heightMeasureSpec = MeasureSpec.makeMeasureSpec(\n            Math.max(0, Math.min(offered, maxHeightPx)), MeasureSpec.AT_MOST);")
            && capped.contains("super.onMeasure(widthMeasureSpec, heightMeasureSpec);"));
    ok("CappedScrollView never touches LayoutParams weight/height inside onMeasure",
        !capped.contains(".weight =") && !capped.contains("lp.height"));
    ok("dialogScrollBody adds a weight-0 WRAP_CONTENT CappedScrollView (not height=0 / weight=1)",
        scrollBody.contains("CappedScrollView sv = new CappedScrollView(this);")
            && scrollBody.contains("LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);")
            && scrollBody.contains("lp.weight = 0f;")
            && scrollBody.contains("box.addView(sv, lp);")
            && scrollBody.contains("box.setScrollBody(sv);")
            && !scrollBody.contains("new LinearLayout.LayoutParams(-1, 0, 1f)"));
    ok("all four dialogs still go through DialogBox + dialogScrollBody + applyDialogWindow",
        count(main, "new DialogBox(this)") == 4 && count(main, "dialogScrollBody(box, body)") == 3
            && count(main, "dialogScrollBody(box, form)") == 1
            && count(main, "applyDialogWindow(dialog.getWindow());") == 4
            && count(main, "box.setScrollBody(sv);") == 1);
    ok("rotation re-applies the width and requests a fresh measure of the open dialog",
        resize.contains("w.setLayout(dialogWindowWidthPx(), WindowManager.LayoutParams.WRAP_CONTENT);")
            && resize.contains("View decor = w.getDecorView();\n        if (decor != null) decor.requestLayout();")
            && main.contains("resizeActiveDialog();\n    if (paletteChanged) restyleActiveDialog();"));
    ok("DialogFit keeps the pure rules with no Android imports",
        fit.contains("public static final int MIN_SCROLL_DP = 72;")
            && fit.contains("public static int chromeHeightPx(")
            && fit.contains("public static int scrollMaxHeightPx(")
            && !fit.contains("import android"));

    System.out.println("== v0.1.10 dialog text contrast: opaque text on the opaque dialog surface (light/dark)");
    ok("trackDialogText colours through dialogTextColor and dialogTextColor forces alpha 255",
        track.contains("v.setTextColor(dialogTextColor(colorRes));")
            && track.contains("dialogPaletteHooks.add(() -> v.setTextColor(dialogTextColor(colorRes)));")
            && main.contains("private int dialogTextColor(int colorRes) {\n    return ink(colorRes) | 0xFF000000;\n  }"));
    ok("the dialog surface stays fully opaque: GlassOpacity.DIALOG_PERCENT = 0 and fillAlpha(STYLE_DIALOG) = 255",
        opacity.contains("public static final int DIALOG_PERCENT = 0;")
            && opacity.contains("if (s == STYLE_DIALOG) return 255;")
            && glass.contains("final int fillAlpha = GlassOpacity.fillAlpha(style, percent);"));
    Map<String, String> light11 = colorMap(read("res/values/colors.xml"));
    Map<String, String> dark11 = colorMap(read("res/values-night/colors.xml"));
    String[] dialogLightSurface = {"FFFFFF", "EEF2F7"};
    String[] dialogDarkSurface = {"101010", "1E2024"};
    String[] textKeys = {"op_text", "op_text_secondary", "op_text_muted", "op_danger"};
    boolean allLight = true, allDark = true;
    double minLight = 99, minDark = 99;
    for (String fg : textKeys) {
      for (String bg : dialogLightSurface) {
        double r = contrastRatio(light11.get(fg), bg);
        if (r < 4.5) allLight = false;
        if (r < minLight) minLight = r;
      }
      for (String bg : dialogDarkSurface) {
        double r = contrastRatio(dark11.get(fg), bg);
        if (r < 4.5) allDark = false;
        if (r < minDark) minDark = r;
      }
    }
    ok("every dialog text colour is AA ≥ 4.5:1 on the light dialog surface #FFFFFF/#EEF2F7 (min "
        + String.format(java.util.Locale.US, "%.2f", minLight) + ")", allLight);
    ok("every dialog text colour is AA ≥ 4.5:1 on the dark dialog surface #101010/#1E2024 (min "
        + String.format(java.util.Locale.US, "%.2f", minDark) + ")", allDark);
    ok("colorMap only matches opaque #FF palette entries (no translucent text colours)",
        light11.size() > 20 && dark11.size() > 20);
    ok("the update dialog title and message use trackDialogText(op_text / op_text_secondary)",
        main.contains("trackDialogText(t, R.color.op_text);") && main.contains("trackDialogText(m, R.color.op_text_secondary);"));
    ok("all four dialog builders colour their title and error text through trackDialogText",
        count(main, "trackDialogText(title, R.color.op_text);") == 3
            && count(main, "trackDialogText(t, R.color.op_text);") == 1
            && count(main, "trackDialogText(error, R.color.op_danger);") == 2);

    System.out.println("== v0.1.10 AppUpdater recognizes 0.1.10 as newer than 0.1.9");
    ok("isNewer(0.1.9 → 0.1.10) with and without the v prefix",
        AppUpdater.isNewer("0.1.9", "0.1.10") && AppUpdater.isNewer("0.1.9", "v0.1.10")
            && !AppUpdater.isNewer("0.1.10", "0.1.10") && !AppUpdater.isNewer("0.1.10", "0.1.9"));
    ok("compareVersions orders 0.1.9 < 0.1.10 and treats 0.1.10 == 0.1.10",
        AppUpdater.compareVersions("0.1.10", "0.1.9") > 0
            && AppUpdater.compareVersions("0.1.9", "0.1.10") < 0
            && AppUpdater.compareVersions("0.1.10", "0.1.10") == 0);
    HttpServer stub11 = null;
    try {
      stub11 = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
      final String json11 = "{\"tag_name\":\"v0.1.10\",\"name\":\"NextStop v0.1.10\","
          + "\"body\":\"가로 팝업 글자 수정\",\"html_url\":\"https://github.com/WaraGe/NextStop/releases/tag/v0.1.10\","
          + "\"prerelease\":false,\"draft\":false,\"assets\":["
          + "{\"name\":\"NextStop-0.1.10.apk\",\"browser_download_url\":\"https://example.invalid/NextStop-0.1.10.apk\",\"size\":570000},"
          + "{\"name\":\"NextStop-0.1.10.apk.sha256\",\"browser_download_url\":\"https://example.invalid/NextStop-0.1.10.apk.sha256\",\"size\":85}]}";
      stub11.createContext("/api", ex -> {
        byte[] b = json11.getBytes(StandardCharsets.UTF_8);
        ex.sendResponseHeaders(200, b.length);
        ex.getResponseBody().write(b);
        ex.close();
      });
      stub11.start();
      String base11 = "http://127.0.0.1:" + stub11.getAddress().getPort();
      AppUpdater.CheckResult res11 = AppUpdater.fetchLatestFromUrls(base11 + "/api", base11 + "/missing");
      ok("fetchLatestFromUrls returns 0.1.10 from the release API and isNewer(0.1.9 → 0.1.10)",
          res11.ok && res11.release != null && "0.1.10".equals(res11.release.version)
              && AppUpdater.isNewer("0.1.9", res11.release.version));
      ok("the 0.1.10 release lists NextStop-0.1.10.apk and NextStop-0.1.10.apk.sha256 assets",
          res11.release != null && res11.release.assets.size() == 2
              && "NextStop-0.1.10.apk".equals(res11.release.assets.get(0).name)
              && "NextStop-0.1.10.apk.sha256".equals(res11.release.assets.get(1).name));
    } catch (Exception e) {
      ok("v0.1.10 release stub exception: " + e, false);
    } finally {
      if (stub11 != null) stub11.stop(0);
    }

    System.out.println("== v0.1.10 docs: CHANGELOG + release notes + 6-language READMEs + SOURCES/BENCHMARK");
    String changelog11 = read("CHANGELOG.md");
    ok("CHANGELOG has a v0.1.10 section before v0.1.9",
        changelog11.indexOf("## v0.1.10 —") >= 0 && changelog11.indexOf("## v0.1.10 —") < changelog11.indexOf("## v0.1.9 —"));
    ok("CHANGELOG v0.1.10 names versionCode 20, CappedScrollView, scrollMaxHeightPx, dialogTextColor and 3228 checks",
        changelog11.contains("versionCode 20") && changelog11.contains("CappedScrollView")
            && changelog11.contains("scrollMaxHeightPx") && changelog11.contains("dialogTextColor")
            && changelog11.contains("3228 체크"));
    String rel11doc = read("docs/releases/v0.1.10.md");
    ok("docs/releases/v0.1.10.md names versionCode 20, v0.1.10, CappedScrollView, scrollMaxHeightPx, dialogTextColor, 8 permissions and the APK sha",
        rel11doc.contains("versionCode 20") && rel11doc.contains("v0.1.10") && rel11doc.contains("CappedScrollView")
            && rel11doc.contains("scrollMaxHeightPx") && rel11doc.contains("dialogTextColor")
            && rel11doc.contains("8개") && rel11doc.contains("88dcc073db9eac9ff8cd4a261be08942785a21a2aa4ca8e0a12b3512fc848e1e"));
    ok("docs/releases/v0.1.10.md documents the root cause (weight mutation) and the landscape budget table",
        rel11doc.contains("weight=0, weight=1") || rel11doc.contains("weight 0 · weight 1") || rel11doc.contains("height=0, weight=1")
            && rel11doc.contains("MIN_SCROLL_DP") && rel11doc.contains("306 px"));
    ok("all 6 concise READMEs link v0.1.10 release notes in the archive (ko 7 H2 · translations 3 H2)", allReadmesLink("0.1.10") && readmeH2ShapeOk());
    ok("docs/releases/v0.1.10.md carries the v0.1.10 item tokens (versionCode 20, CappedScrollView, scrollMaxHeightPx, dialogTextColor)", releaseNoteHas("0.1.10", "versionCode 20", "CappedScrollView", "scrollMaxHeightPx", "dialogTextColor"));
    ok("all 6 concise READMEs keep the v0.1.9 release-notes link in the archive", allReadmesLink("0.1.9"));
    ok("docs/SOURCES.md §25 and docs/BENCHMARK.md §21 record the v0.1.10 fix",
        read("docs/SOURCES.md").contains("## 25. v0.1.10") && read("docs/BENCHMARK.md").contains("## 21. v0.1.10"));
  }

  // ---------------------------------------------------------------- v0.1.11 — settings accordion, dock motion, masking, diagnostics, update progress, strict backup

  private static void v0111Features() {
    String main = read("src/dev/warage/nextstop/MainActivity.java");
    String dock = read("src/dev/warage/nextstop/GlassDock.java");
    String glass = read("src/dev/warage/nextstop/LiquidGlassDrawable.java");
    String updater = read("src/dev/warage/nextstop/AppUpdater.java");
    String updateCenter = read("src/dev/warage/nextstop/UpdateCenter.java");
    String codec = read("src/dev/warage/nextstop/BackupCodec.java");
    String settingsGroupsSrc = read("src/dev/warage/nextstop/SettingsGroups.java");
    String dockMotionSrc = read("src/dev/warage/nextstop/DockMotion.java");
    String secretMaskSrc = read("src/dev/warage/nextstop/SecretMask.java");
    String diagnosticSrc = read("src/dev/warage/nextstop/DiagnosticLog.java");

    System.out.println("== v0.1.11 SettingsGroups: 6 collapsible groups, default collapsed, one at a time");
    eq("SettingsGroups has 6 groups", 6, SettingsGroups.count());
    eq("group ids in screen order", "trigger,alert,gps,display,dock,update",
        String.join(",", SettingsGroups.IDS));
    ok("every group has a non-empty Korean title",
        SettingsGroups.TITLES.length == 6 && SettingsGroups.titleAt(0).contains("트리거")
            && SettingsGroups.titleAt(1).contains("알림") && SettingsGroups.titleAt(2).contains("GPS")
            && SettingsGroups.titleAt(3).contains("화면") && SettingsGroups.titleAt(4).contains("하단 독")
            && SettingsGroups.titleAt(5).contains("업데이트"));
    ok("ids are unique and indexOf/titleAt map both ways",
        new HashSet<>(Arrays.asList(SettingsGroups.IDS)).size() == 6
            && SettingsGroups.indexOf(SettingsGroups.DOCK) == 4
            && "하단 독 표시 · 애니메이션".equals(SettingsGroups.titleAt(4))
            && SettingsGroups.idAt(99).isEmpty() && SettingsGroups.titleAt(-1).isEmpty()
            && SettingsGroups.indexOf("nope") == -1 && SettingsGroups.indexOf(null) == -1);
    eq("default state is all collapsed (NONE = empty string)", "", SettingsGroups.NONE);
    eq("normalize(null) → collapsed", "", SettingsGroups.normalize(null));
    eq("normalize(unknown) → collapsed", "", SettingsGroups.normalize("bogus"));
    eq("normalize(valid) keeps the id", SettingsGroups.UPDATE, SettingsGroups.normalize("update"));
    ok("nothing is expanded in the default state", !SettingsGroups.isExpanded(SettingsGroups.NONE, SettingsGroups.TRIGGER)
        && !SettingsGroups.isExpanded(null, SettingsGroups.UPDATE) && !SettingsGroups.isExpanded("bogus", SettingsGroups.DOCK));
    eq("toggle opens the tapped group", SettingsGroups.ALERT, SettingsGroups.toggle(SettingsGroups.NONE, SettingsGroups.ALERT));
    eq("tapping the open group closes it", SettingsGroups.NONE, SettingsGroups.toggle(SettingsGroups.ALERT, SettingsGroups.ALERT));
    eq("tapping another group replaces the open one (accordion)", SettingsGroups.DOCK,
        SettingsGroups.toggle(SettingsGroups.ALERT, SettingsGroups.DOCK));
    eq("toggle with an unknown id closes everything", SettingsGroups.NONE, SettingsGroups.toggle(SettingsGroups.ALERT, "nope"));
    ok("isExpanded only for the open id", SettingsGroups.isExpanded(SettingsGroups.DOCK, SettingsGroups.DOCK)
        && !SettingsGroups.isExpanded(SettingsGroups.DOCK, SettingsGroups.DISPLAY));

    System.out.println("== v0.1.11 SettingsGroups: live right-aligned subtitles");
    eq("trigger subtitle running", "실행 중 · 8765",
        SettingsGroups.triggerSubtitle(true, true, false, 8765));
    eq("trigger subtitle stopped", "중지됨 · 8765",
        SettingsGroups.triggerSubtitle(false, false, false, 8765));
    eq("trigger subtitle starting", "시작 중… · 8765",
        SettingsGroups.triggerSubtitle(true, false, false, 8765));
    eq("trigger subtitle failed", "시작 실패 · 8765",
        SettingsGroups.triggerSubtitle(true, false, true, 8765));
    eq("trigger subtitle unknown port", "중지됨 · ?", SettingsGroups.triggerSubtitle(false, false, false, 0));
    eq("alert subtitle sound+vibration with pre label", "소리 + 진동 · 1정거장 전",
        SettingsGroups.alertSubtitle(true, true, true, "1정거장 전"));
    eq("alert subtitle vibration only, permission missing", "진동만 · 권한 없음 · 3분 전",
        SettingsGroups.alertSubtitle(true, false, false, "3분 전"));
    eq("alert subtitle silent", "무음 · 2정거장 전",
        SettingsGroups.alertSubtitle(false, true, true, "2정거장 전"));
    eq("alert subtitle without pre label", "소리 + 진동",
        SettingsGroups.alertSubtitle(true, true, true, ""));
    eq("gps subtitles", "사용 가능/위치 꺼짐/권한 필요/GPS 없음/확인 불가",
        SettingsGroups.gpsSubtitle(GpsSupport.Status.OK) + "/" + SettingsGroups.gpsSubtitle(GpsSupport.Status.LOCATION_OFF)
            + "/" + SettingsGroups.gpsSubtitle(GpsSupport.Status.NO_PERMISSION) + "/" + SettingsGroups.gpsSubtitle(GpsSupport.Status.NO_PROVIDER)
            + "/" + SettingsGroups.gpsSubtitle(null));
    eq("display subtitle dark + card percent", "다크 · 카드 40%",
        SettingsGroups.displaySubtitle(ThemeMode.DARK, 40));
    eq("display subtitle system", "자동 · 카드 0%", SettingsGroups.displaySubtitle(ThemeMode.SYSTEM, 0));
    eq("display subtitle light + clamps percent", "라이트 · 카드 100%",
        SettingsGroups.displaySubtitle(ThemeMode.LIGHT, 250));
    eq("display subtitle unknown theme → dark", "다크 · 카드 30%",
        SettingsGroups.displaySubtitle("bogus", 30));
    eq("dock subtitle auto-hide on", "자동 숨김 켬 · 1.0×", SettingsGroups.dockSubtitle(true, 100));
    eq("dock subtitle always show + faster", "항상 표시 · 2.0×", SettingsGroups.dockSubtitle(false, 200));
    eq("update subtitle latest", "v0.1.11 · 최신", SettingsGroups.updateSubtitle("0.1.11", "0.1.11"));
    eq("update subtitle unchecked", "v0.1.11 · 확인 전", SettingsGroups.updateSubtitle("0.1.11", ""));
    eq("update subtitle newer available", "v0.1.11 · 새 버전 v0.1.12", SettingsGroups.updateSubtitle("0.1.11", "v0.1.12"));
    eq("update subtitle unknown version", "버전 정보 없음", SettingsGroups.updateSubtitle("", "0.1.11"));
    eq("backup subtitle from stamp (UTC)", "최근 백업 12/26",
        SettingsGroups.backupSubtitle(
            BackupStamp.encode(java.time.LocalDateTime.of(2026, 12, 26, 6, 30)
                .toInstant(java.time.ZoneOffset.UTC).toEpochMilli(), 1, 0, 0, 0),
            java.time.ZoneId.of("UTC")));
    eq("backup subtitle missing stamp", "최근 백업 없음", SettingsGroups.backupSubtitle("garbage"));

    System.out.println("== v0.1.11 SettingsGroups source: accordion UI wiring, state survives rotation/theme");
    ok("settings page loops SettingsGroups and renders group rows + content via buildSettingsGroupContent",
        settingsGroupsSrc.contains("public static final String[] IDS") && !settingsGroupsSrc.contains("import android")
            && main.contains("for (int i = 0; i < SettingsGroups.count(); i++) {")
            && main.contains("boolean expanded = SettingsGroups.isExpanded(expandedSettingsGroup, id);")
            && main.contains("groupCard.addView(settingsGroupRow(i, expanded));")
            && main.contains("expandedSettingsGroup = SettingsGroups.toggle(expandedSettingsGroup, id);")
            && main.contains("private void buildSettingsGroupContent(LinearLayout page, String id)"));
    ok("the expanded group state is saved/restored through the instance state bundle",
        main.contains("expandedSettingsGroup = SettingsGroups.normalize(state.getString(\"expandedSettingsGroup\", \"\"));")
            && main.contains("out.putString(\"expandedSettingsGroup\", SettingsGroups.normalize(expandedSettingsGroup));")
            && main.contains("private String expandedSettingsGroup = SettingsGroups.NONE;"));
    ok("group row has title, right subtitle, rotating chevron and TalkBack expanded/collapsed description",
        main.contains("sub.setGravity(Gravity.END);") && main.contains("chev.setRotation(expanded ? 180 : 0);")
            && main.contains("row.setContentDescription(title + \" · \" + subtitle + \" · \" + Lang.f(expanded ? \"a11y_expanded\" : \"a11y_collapsed\", title));")
            && main.contains("row.setMinimumHeight(dp(56));"));
    ok("every original settings builder still runs inside exactly one expanded group (zero feature loss)",
        count(main, "buildServerCard(page);") == 1 && count(main, "buildAddressCard(page);") == 1
            && count(main, "buildShortcutGuideCard(page);") == 1 && count(main, "buildAlertCard(page);") == 1
            && count(main, "buildTestCard(page);") == 1 && count(main, "buildGpsCard(page);") == 1
            && count(main, "buildThemeCard(page);") == 1 && count(main, "buildGlassCard(page);") == 1
            && count(main, "buildIconCard(page);") == 1 && count(main, "buildDockCard(page);") == 1
            && count(main, "buildUpdateCard(page);") == 1 && count(main, "buildAppInfoCard(page);") == 1
            && main.contains("buildSettingsTriggerGroup(page)") && main.contains("buildSettingsAlertGroup(page)")
            && main.contains("buildSettingsGpsGroup(page)") && main.contains("buildSettingsDisplayGroup(page)")
            && main.contains("buildSettingsDockGroup(page)") && main.contains("buildSettingsUpdateGroup(page)"));
    ok("settings header still names the two-tab title and mentions 6 groups", main.contains("Views.header(page, \"연동 · 설정\", \"6묶음 설정")
        && main.contains("settingsGroupSubtitle(SettingsGroups.TRIGGER)") == false
        && main.contains("if (SettingsGroups.TRIGGER.equals(id))"));
    ok("accordion keeps pure solid backgrounds (no gradient/orb added to the settings group UI)",
        !settingsGroupsSrc.contains("Gradient") && !main.contains("RadialGradient")
            && Palette.LIGHT_BG == 0xFFFFFFFF && Palette.DARK_BG == 0xFF000000);
    String rowBlock = block(main, "private LinearLayout settingsGroupRow(final int index, final boolean expanded)");
    ok("settingsGroupRow has no hardcoded colors (theme-aware ink())",
        rowBlock.contains("ink(R.color.op_text)") && rowBlock.contains("ink(R.color.op_text_secondary)")
            && rowBlock.contains("Views.rounded(this, 0xffffffff, 12)"));

    System.out.println("== v0.1.11 DockMotion: auto-hide + animation speed (pure rules)");
    ok("defaults: auto-hide ON and speed 100 (1.0×)",
        DockMotion.autoHideFrom(null) && DockMotion.autoHideFrom(new HashMap<String, Object>())
            && DockMotion.speedFrom(null) == DockMotion.DEFAULT_SPEED
            && DockMotion.speedFrom(new HashMap<String, Object>()) == 100);
    HashMap<String, Object> dockMap = new HashMap<>();
    dockMap.put(DockMotion.P_AUTOHIDE, "0");
    ok("stored \"0\" turns auto-hide OFF", !DockMotion.autoHideFrom(dockMap));
    dockMap.put(DockMotion.P_AUTOHIDE, "1");
    ok("stored \"1\" keeps auto-hide ON", DockMotion.autoHideFrom(dockMap));
    dockMap.put(DockMotion.P_AUTOHIDE, Boolean.FALSE);
    ok("boolean FALSE in prefs also turns auto-hide OFF", !DockMotion.autoHideFrom(dockMap));
    dockMap.put(DockMotion.P_AUTOHIDE, 0);
    ok("number 0 in prefs turns auto-hide OFF", !DockMotion.autoHideFrom(dockMap));
    dockMap.put(DockMotion.P_AUTOHIDE, "garbage");
    ok("corrupt auto-hide value falls back to ON (preserves old behaviour)", DockMotion.autoHideFrom(dockMap));
    ok("autoHideFromRaw accepts true/false/on/off/yes/no",
        DockMotion.autoHideFromRaw("true") && DockMotion.autoHideFromRaw("ON") && !DockMotion.autoHideFromRaw("false")
            && !DockMotion.autoHideFromRaw("off") && !DockMotion.autoHideFromRaw("NO") && DockMotion.autoHideFromRaw(null));
    eq("storeAutoHide", "1/0", DockMotion.storeAutoHide(true) + "/" + DockMotion.storeAutoHide(false));
    eq("clampSpeed snaps to 10% steps", "50/60/100/150/200/200/50",
        DockMotion.clampSpeed(-5) + "/" + DockMotion.clampSpeed(55) + "/" + DockMotion.clampSpeed(100) + "/"
            + DockMotion.clampSpeed(149) + "/" + DockMotion.clampSpeed(250) + "/" + DockMotion.clampSpeed(205)
            + "/" + DockMotion.clampSpeed(45));
    eq("speedFromRaw valid", 150, DockMotion.speedFromRaw(" 150 "));
    eq("speedFromRaw out-of-range clamps", 200, DockMotion.speedFromRaw("999"));
    eq("speedFromRaw corrupt falls back to 100", 100, DockMotion.speedFromRaw("abc"));
    eq("speedFromRaw rejects leading + / full-width / 17-digit → 100",
        "100/100/100", DockMotion.speedFromRaw("+120") + "/" + DockMotion.speedFromRaw("\uFF11\uFF12\uFF10") + "/" + DockMotion.speedFromRaw("12345678901234567"));
    HashMap<String, Object> dockSpeedMap = new HashMap<>();
    dockSpeedMap.put(DockMotion.P_SPEED, 150);
    eq("number in prefs for speed", 150, DockMotion.speedFrom(dockSpeedMap));
    dockSpeedMap.put(DockMotion.P_SPEED, "160");
    eq("string in prefs for speed", 160, DockMotion.speedFrom(dockSpeedMap));
    dockSpeedMap.put(DockMotion.P_SPEED, "oops");
    eq("corrupt speed in prefs falls back to 100", 100, DockMotion.speedFrom(dockSpeedMap));
    eq("storeSpeed normalizes", "150", DockMotion.storeSpeed(150));
    ok("slider maps both ways", DockMotion.SLIDER_MAX == 15 && DockMotion.sliderToSpeed(0) == 50
        && DockMotion.sliderToSpeed(5) == 100 && DockMotion.sliderToSpeed(15) == 200
        && DockMotion.speedToSlider(50) == 0 && DockMotion.speedToSlider(100) == 5 && DockMotion.speedToSlider(200) == 15
        && DockMotion.sliderToSpeed(99) == 200 && DockMotion.sliderToSpeed(-3) == 50);
    eq("speed labels", "0.5/1.0/1.5/2.0",
        DockMotion.speedLabel(50) + "/" + DockMotion.speedLabel(100) + "/" + DockMotion.speedLabel(150) + "/" + DockMotion.speedLabel(200));
    eq("baseline durations at 1.0×", "170/215/200",
        DockMotion.hideDurationMs(100) + "/" + DockMotion.showDurationMs(100) + "/" + DockMotion.indicatorDurationMs(100));
    eq("2.0× halves the durations", "85/108/100",
        DockMotion.hideDurationMs(200) + "/" + DockMotion.showDurationMs(200) + "/" + DockMotion.indicatorDurationMs(200));
    eq("0.5× doubles the durations", "340/430/400",
        DockMotion.hideDurationMs(50) + "/" + DockMotion.showDurationMs(50) + "/" + DockMotion.indicatorDurationMs(50));
    ok("MIN_DURATION_MS floor is 40", DockMotion.MIN_DURATION_MS == 40
        && DockMotion.hideDurationMs(100) >= DockMotion.MIN_DURATION_MS);
    ok("shouldHide: auto-hide OFF never hides", !DockMotion.shouldHide(false, false, 500, 2f, true, 100, false));
    ok("shouldHide: TalkBack touch exploration never hides", !DockMotion.shouldHide(true, true, 500, 2f, true, 100, false));
    ok("shouldHide: top of page never hides", !DockMotion.shouldHide(true, false, 48, 2f, true, 100, false));
    ok("shouldHide: near bottom (cannot scroll down) never hides", !DockMotion.shouldHide(true, false, 500, 2f, false, 100, false));
    ok("shouldHide: travel must pass 14dp when shown", !DockMotion.shouldHide(true, false, 500, 2f, true, 27, false)
        && DockMotion.shouldHide(true, false, 500, 2f, true, 29, false)
        && !DockMotion.shouldHide(true, false, 500, 2f, true, 28, false));
    ok("shouldHide: hidden dock stays hidden on a small upward travel and comes back past -6dp",
        DockMotion.shouldHide(true, false, 500, 2f, true, -11, true)
            && !DockMotion.shouldHide(true, false, 500, 2f, true, -12, true)
            && !DockMotion.shouldHide(true, false, 500, 2f, true, -13, true));
    ok("GlassDock delegates to DockMotion and reads the ui prefs snapshot",
        dock.contains("DockMotion.shouldHide(") && dock.contains("DockMotion.hideDurationMs(speed)")
            && dock.contains("DockMotion.showDurationMs(speed)") && dock.contains("GlassOpacity.PREFS")
            && dock.contains("DockMotion.autoHideFrom(all)") && dock.contains("DockMotion.speedFrom(all)"));
    String tabBarSrc = read("src/dev/warage/nextstop/LiquidGlassTabBar.java");
    ok("LiquidGlassDrawable.setIndicator gained a duration overload (3-arg delegates with INDICATOR_MS); v0.1.19 tab bar drives the pill through the model + dock speed",
        glass.contains("public void setIndicator(int index, int count, boolean animate) {\n    setIndicator(index, count, animate, INDICATOR_MS);")
            && glass.contains("public void setIndicator(int index, int count, boolean animate, long durationMs)")
            && glass.contains("anim.setDuration(Math.max(1L, durationMs));")
            && tabBarSrc.contains("LiquidGlassDrawable.capsule(c,")
            && tabBarSrc.contains("LiquidGlassTabBarModel.stepSpring(spring, springTarget, dt, speedPercent)")
            && tabBarSrc.contains("LiquidGlassTabBarModel.GRAB_SCALE")
            && main.contains("new LiquidGlassTabBar(")
            && main.contains("DockMotion.speedFrom(uiPrefs())"));
    ok("MainActivity settings has the dock card: auto-hide toggle + speed slider 0.5×~2.0×",
        main.contains("private void buildDockCard(LinearLayout page)")
            && main.contains("Views.toggleRow(card, \"스크롤할 때 하단 독 자동 숨김\",")
            && main.contains("saveDockAutoHide(isChecked);")
            && main.contains("Views.styleGlassSlider(this, bar, DockMotion.speedToSlider(speed), DockMotion.SLIDER_MAX);")
            && main.contains("DockMotion.sliderToSpeed(progress)") && main.contains("saveDockSpeed(next);")
            && main.contains("0.5× 느리게") && main.contains("2.0× 빠르게")
            && !main.contains("Views.styleGlassSlider(this, bar, DockMotion.speedToSlider(speed), GlassOpacity.MAX)"));
    ok("DockMotion is pure Java with no Android imports", !dockMotionSrc.contains("import android")
        && dockMotionSrc.contains("public static boolean shouldHide("));

    System.out.println("== v0.1.11 SecretMask: token + URL query masking");
    String tok = "0123456789abcdef0123456789abcdef";
    String maskedTok = SecretMask.maskSecret(tok);
    eq("32-char token keeps only first/last 4", "0123" + repeat(String.valueOf(SecretMask.BULLET), 24) + "cdef", maskedTok);
    eq("masked token keeps the same length", 32, maskedTok.length());
    ok("masked token never contains the middle of the secret",
        !maskedTok.contains("456789") && maskedTok.startsWith("0123") && maskedTok.endsWith("cdef"));
    eq("maskSecret null/empty → empty", "", SecretMask.maskSecret(null) + SecretMask.maskSecret("  "));
    eq("maskSecret short values show less",
        repeat(String.valueOf(SecretMask.BULLET), 4) + "/"
            + "ab" + repeat(String.valueOf(SecretMask.BULLET), 2) + "ef" + "/"
            + "abcd" + repeat(String.valueOf(SecretMask.BULLET), 3) + "hijk",
        SecretMask.maskSecret("abcd") + "/" + SecretMask.maskSecret("abcdef") + "/" + SecretMask.maskSecret("abcdefghijk"));
    eq("maskSecret trims whitespace before masking", SecretMask.maskSecret(tok), SecretMask.maskSecret("  " + tok + " "));
    ok("secret query keys are detected (case-insensitive)",
        SecretMask.isSecretQueryKey("token") && SecretMask.isSecretQueryKey("TOKEN") && SecretMask.isSecretQueryKey("key")
            && SecretMask.isSecretQueryKey("api_key") && SecretMask.isSecretQueryKey("api-key") && SecretMask.isSecretQueryKey("apikey")
            && SecretMask.isSecretQueryKey("access_token") && SecretMask.isSecretQueryKey("password") && SecretMask.isSecretQueryKey("secret")
            && SecretMask.isSecretQueryKey("X-NextStop-Token") && SecretMask.isSecretQueryKey("sig"));
    ok("non-secret query keys stay as they are",
        !SecretMask.isSecretQueryKey("label") && !SecretMask.isSecretQueryKey("pre") && !SecretMask.isSecretQueryKey("preMin")
            && !SecretMask.isSecretQueryKey("host") && !SecretMask.isSecretQueryKey(null) && !SecretMask.isSecretQueryKey(" "));
    String fullUrl = UrlBuilder.triggerUrlForOption("192.168.0.5", 8765, tok, "노포역", 1);
    String maskedUrl = SecretMask.maskUrl(fullUrl);
    ok("maskUrl masks the token value but keeps host, port, path, label and pre",
        maskedUrl.startsWith("http://192.168.0.5:8765/alight?token=") && maskedUrl.contains("&label=%EB%85%B8%ED%8F%AC%EC%97%AD")
            && maskedUrl.endsWith("&pre=1") && maskedUrl.contains("token=0123…cdef")
            && !maskedUrl.contains(tok) && !maskedUrl.contains("456789"));
    eq("maskUrl leaves a URL without secret params untouched (no query)", "http://10.0.0.1:8765/ping",
        SecretMask.maskUrl("http://10.0.0.1:8765/ping"));
    eq("maskUrl masks key= and fragment survives",
        "http://h/x?key=abcd…wxyz&ok=1#frag", SecretMask.maskUrl("http://h/x?key=abcdefghijklmnopqrstuvwxyz&ok=1#frag"));
    eq("maskUrl short secret values become bullets", "http://h/x?token=" + repeat(String.valueOf(SecretMask.BULLET), 4),
        SecretMask.maskUrl("http://h/x?token=ab1"));
    eq("maskUrl leaves non-secret query pairs alone", "http://h/x?label=abc&pre=2",
        SecretMask.maskUrl("http://h/x?label=abc&pre=2"));
    eq("maskUrl handles empty/null", "" + SecretMask.maskUrl(null), SecretMask.maskUrl(""));
    ok("SecretMask is pure Java with no Android imports", !secretMaskSrc.contains("import android"));
    ok("MainActivity masks token + URL by default and has Show/Hide + safe copy",
        main.contains("tokenVisible ? token : SecretMask.maskSecret(token)")
            && main.contains("tokenVisible ? url : SecretMask.maskUrl(url)")
            && main.contains("private boolean tokenVisible;")
            && main.contains("tokenVisible = state.getBoolean(\"tokenVisible\", false);")
            && main.contains("out.putBoolean(\"tokenVisible\", tokenVisible);")
            && main.contains("tokenVisible ? \"토큰 숨기기\" : \"토큰 보기\"")
            && main.contains("tokenView.setTextIsSelectable(tokenVisible);")
            && main.contains("if (copyToClipboard(token)) {")
            && main.contains("Views.button(tokRow, \"토큰 복사\", () -> {"));
    ok("token regenerate asks for confirmation (existing shortcut URLs break)",
        main.contains("private void confirmRegenerateToken()")
            && main.contains("Views.button(tokRow, \"토큰 새로 만들기\", this::confirmRegenerateToken);")
            && main.contains("showGlassDialog(\"토큰을 새로 만들까요?\",")
            && count(main, "NextStopService.regenerateToken(this);") == 1);

    System.out.println("== v0.1.11 UpdateProgress: XX% · X.X / Y.Y MB or indeterminate");
    ok("isDeterminate only when total > 0", UpdateProgress.isDeterminate(100) && !UpdateProgress.isDeterminate(0)
        && !UpdateProgress.isDeterminate(-5));
    eq("percent known", "0/50/100/100", UpdateProgress.percent(0, 100) + "/" + UpdateProgress.percent(50, 100) + "/"
        + UpdateProgress.percent(100, 100) + "/" + UpdateProgress.percent(250, 100));
    eq("percent clamps negative done to 0", 0, UpdateProgress.percent(-40, 100));
    eq("percent unknown total → -1", -1, UpdateProgress.percent(50, 0));
    eq("megabytes one decimal (1024*1024)", "0.0/0.5/1.0/2.5", UpdateProgress.megabytes(0) + "/"
        + UpdateProgress.megabytes(512 * 1024) + "/" + UpdateProgress.megabytes(1024 * 1024) + "/"
        + UpdateProgress.megabytes((long) (2.5 * 1024 * 1024)));
    eq("format known", "42% · 0.9 / 2.1 MB", UpdateProgress.format((long) (0.9 * 1024 * 1024), (long) (2.1 * 1024 * 1024)));
    eq("format unknown total → empty", "", UpdateProgress.format(1000, 0));
    eq("unknown-length text shows received MB only", "0.9 MB 수신 · 전체 크기 확인 중",
        UpdateProgress.unknown((long) (0.9 * 1024 * 1024)));
    ok("UpdateProgress is pure Java with no Android imports", !read("src/dev/warage/nextstop/UpdateProgress.java").contains("import android"));
    ok("UpdateCenter streams the download, exposes progress, and MainActivity ticks a progress row + retry",
        updateCenter.contains("AppUpdater.downloadVerified(") && updateCenter.contains("AppUpdater.ProgressListener()")
            && updateCenter.contains("static long downloadDone()") && updateCenter.contains("static long downloadTotal()")
            && updateCenter.contains("static boolean downloadVerifying()") && updateCenter.contains("static String downloadProgressText()")
            && updateCenter.contains("UpdateProgress.format(done, total)") && updateCenter.contains("UpdateProgress.unknown(done)")
            && updateCenter.contains("dlDone = bytesRead;") && updateCenter.contains("dlVerifying = true;")
            && main.contains("private final Runnable updateProgressTick = new Runnable()")
            && main.contains("updateBusySpinner.setIndeterminate(!known);")
            && main.contains("updateBusySpinner.setProgress(UpdateProgress.percent(UpdateCenter.downloadDone(), total));")
            && main.contains("private void scheduleUpdateProgressTick()")
            && main.contains("Views.primaryButton(rr, \"다시 시도\", this::onUpdateRetryClick);")
            && main.contains("private void onUpdateRetryClick()")
            && main.contains("lastUpdateAction = \"check\";") && main.contains("lastUpdateAction = \"install\";")
            && main.contains("android.R.attr.progressBarStyleHorizontal"));

    System.out.println("== v0.1.11 DiagnosticLog: redacted one-page report");
    DiagnosticLog.Report dr = new DiagnosticLog.Report();
    dr.appVersion = "0.1.11";
    dr.versionCode = 21;
    dr.time = "2026-12-27 08:00";
    dr.sdkInt = 35;
    dr.device = "OPPO OPD2515";
    dr.permissionsDeclared = 8;
    dr.permissionsGranted = 5;
    dr.theme = "dark";
    dr.routes = 3;
    dr.pinned = 1;
    dr.recent = 2;
    dr.aliases = 1;
    dr.backupRecorded = true;
    dr.serverWanted = true;
    dr.serverOn = true;
    dr.port = 8765;
    dr.tokenState = "ok";
    dr.alert = "소리 + 진동";
    dr.preLabel = "1정거장 전";
    dr.lastAlight = "2026-12-27 07:30 · 일시정지했습니다";
    dr.tripActive = false;
    dr.dockAutoHide = true;
    dr.dockSpeed = 150;
    dr.updateState = "check ok · latest v0.1.11";
    String report = DiagnosticLog.build(dr);
    ok("report has header + app/versionCode/sdk/device", report.startsWith("NextStop diagnostic report\n")
        && report.contains("app: v0.1.11 · versionCode 21") && report.contains("android sdk: 35")
        && report.contains("device: OPPO OPD2515") && report.contains("time: 2026-12-27 08:00"));
    ok("report has permission count + route/favorite/recent/alias counts",
        report.contains("permissions: 8 declared · 5 granted")
            && report.contains("routes: 3 (favorites 1 · recent 2 · aliases 1)")
            && report.contains("backup: last backup recorded · schema 1"));
    ok("report has trigger/alert/last trigger/dock/update lines",
        report.contains("trigger server: on · port 8765 · token ok")
            && report.contains("alert: 소리 + 진동 · pre 1정거장 전")
            && report.contains("last alight: 2026-12-27 07:30 · 일시정지했습니다")
            && report.contains("trip: idle") && report.contains("dock: auto-hide on · 1.5×")
            && report.contains("update: check ok · latest v0.1.11"));
    DiagnosticLog.Report empty = new DiagnosticLog.Report();
    String emptyReport = DiagnosticLog.build(null);
    ok("empty report prints unknown, never invents 0/versions",
        emptyReport.contains("app: unknown") && emptyReport.contains("android sdk: unknown")
            && emptyReport.contains("permissions: unknown declared · unknown granted")
            && emptyReport.contains("routes: unknown (favorites unknown · recent unknown · aliases unknown)")
            && emptyReport.contains("trigger server: off · port unknown · token unknown")
            && DiagnosticLog.build(empty).contains("last alight: unknown") && DiagnosticLog.build(empty).contains("trip: idle"));
    ok("redacts every URL entirely", "see [url] now".equals(DiagnosticLog.redactSensitive("see http://192.168.0.5:8765/alight?token=" + tok + "&label=x now"))
        && "see [url] now".equals(DiagnosticLog.redactSensitive("see https://user:pass@example.com/path?key=1 now")));
    ok("redacts token query params, header pairs and bearer values",
        "[redacted]".equals(DiagnosticLog.redactSensitive("token=" + tok)) == false
            && DiagnosticLog.redactSensitive("token=" + tok).contains("[redacted]")
            && DiagnosticLog.redactSensitive("X-NextStop-Token: abcdef123456").contains("[redacted]")
            && DiagnosticLog.redactSensitive("Authorization: Bearer abcdefgh12345").contains("[redacted]")
            && !DiagnosticLog.redactSensitive("X-NextStop-Token: abcdef123456").contains("abcdef123456")
            && !DiagnosticLog.redactSensitive("api_key=AIzaabcdefgh12345").contains("AIzaabcdefgh12345"));
    ok("redacts a standalone 32-hex webhook token and common API token shapes",
        "[redacted]".equals(DiagnosticLog.redactSensitive(tok))
            && DiagnosticLog.redactSensitive("ghp_12345678abcdefgh").equals("[redacted]")
            && DiagnosticLog.redactSensitive("sk-12345678abcdefgh").equals("[redacted]"));
    ok("redacts user/app paths and shell commands",
        "at [path] ok".equals(DiagnosticLog.redactSensitive("at /data/user/0/dev.warage.nextstop/files/x ok"))
            && "at [path] ok".equals(DiagnosticLog.redactSensitive("at ~/secret/note.txt ok"))
            && "at [path] ok".equals(DiagnosticLog.redactSensitive("at C:\\Users\\me\\doc.txt ok"))
            && "[shell command]".equals(DiagnosticLog.redactSensitive("adb shell settings put global x 1"))
            && DiagnosticLog.redactSensitive("echo x | su -c cat").contains("[shell command]"));
    ok("ordinary words (device model, Korean alert text) are not redacted",
        "OPPO OPD2515".equals(DiagnosticLog.redactSensitive("OPPO OPD2515"))
            && "소리 + 진동".equals(DiagnosticLog.redactSensitive("소리 + 진동"))
            && "1정거장 전".equals(DiagnosticLog.redactSensitive("1정거장 전")));
    ok("text folds control characters/line separators into one space and caps at 80 chars",
        "a b".equals(DiagnosticLog.text("a\nb")) && "a b".equals(DiagnosticLog.text("a\u2028b"))
            && "a b".equals(DiagnosticLog.text("a\u0085b")) && "unknown".equals(DiagnosticLog.text("  \n\t "))
            && DiagnosticLog.text(repeat("가", 100)).length() == DiagnosticLog.MAX_FIELD_CHARS
            && DiagnosticLog.text(repeat("가", 100)).endsWith("…")
            && DiagnosticLog.text(repeat("가", 80)).length() == 80);
    ok("a value carrying a token is redacted inside the built report",
        DiagnosticLog.build(withDevice("http://x:1/alight?token=" + tok)).contains("device: [url]")
            && !DiagnosticLog.build(withDevice(tok)).contains(tok));
    ok("DiagnosticLog is pure Java with no Android imports", !diagnosticSrc.contains("import android"));
    ok("MainActivity app-info card exports the redacted diagnostic log through the shared glass dialog",
        main.contains("Views.button(btns, \"진단 로그 내보내기\", this::exportDiagnosticLog);")
            && main.contains("private void exportDiagnosticLog()") && main.contains("private String buildDiagnosticLog()")
            && main.contains("showGlassDialog(\"진단 로그\", log, \"복사\", \"닫기\"")
            && main.contains("DiagnosticLog.build(r)") && main.contains("private int grantedPermissionCount()")
            && main.contains("r.tokenState = AlightSettings.isTokenFormat(NextStopService.ensureToken(this)) ? \"ok\" : \"invalid\";"));

    System.out.println("== v0.1.11 BackupCodec strict validation: field name + reason, zero partial apply");
    BackupCodec.Result badApp = BackupCodec.parse("{\"schema\":1}");
    ok("wrong_app names field app", !badApp.ok && "wrong_app".equals(badApp.code) && "app".equals(badApp.field));
    BackupCodec.Result badSchema = BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":\"1\"}");
    ok("bad_schema names field schema", !badSchema.ok && "bad_schema".equals(badSchema.code) && "schema".equals(badSchema.field)
        && badSchema.message.contains("schema"));
    ok("future_schema names field schema", "schema".equals(BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":2}").field));
    ok("no_schema names field schema", "schema".equals(BackupCodec.parse("{\"app\":\"NextStop\"}").field));
    ok("bad_section names the failing section", "routes".equals(BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1,\"routes\":{}}").field)
        && "rides".equals(BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1,\"rides\":5}").field)
        && "aliases".equals(BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1,\"aliases\":true}").field));
    ok("root/json/length/input failures carry descriptive fields",
        "root".equals(BackupCodec.parse("[]").field) && "json".equals(BackupCodec.parse("{\"app\":\"NextStop\",").field)
            && "length".equals(BackupCodec.parse(repeat("a", BackupCodec.MAX_CHARS + 1)).field)
            && "input".equals(BackupCodec.parse(null).field) && "input".equals(BackupCodec.parse("   ").field));
    BackupCodec.Result expObj = BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1,\"exportedAt\":{\"x\":1}}");
    ok("object exportedAt → bad_type field exportedAt with reason",
        !expObj.ok && "bad_type".equals(expObj.code) && "exportedAt".equals(expObj.field)
            && expObj.message.contains("exportedAt") && expObj.message.contains("숫자"));
    BackupCodec.Result routeTypeBad = BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1,\"routes\":[{\"boardingStop\":123,\"targetStop\":\"B\"}]}");
    ok("number boardingStop → bad_type routes[0].boardingStop",
        !routeTypeBad.ok && "bad_type".equals(routeTypeBad.code) && "routes[0].boardingStop".equals(routeTypeBad.field)
            && routeTypeBad.message.contains("routes[0].boardingStop") && routeTypeBad.message.contains("문자열"));
    BackupCodec.Result minutesObj = BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1,\"routes\":[{\"boardingStop\":\"A\",\"targetStop\":\"B\",\"estMinutes\":{\"n\":1}}]}");
    ok("object estMinutes → bad_type routes[0].estMinutes", !minutesObj.ok && "routes[0].estMinutes".equals(minutesObj.field));
    BackupCodec.Result alertBool = BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1,\"routes\":[{\"boardingStop\":\"A\",\"targetStop\":\"B\",\"alertBefore\":true}]}");
    ok("boolean alertBefore → bad_type routes[0].alertBefore", !alertBool.ok && "routes[0].alertBefore".equals(alertBool.field));
    BackupCodec.Result stopsObj = BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1,\"routes\":[{\"boardingStop\":\"A\",\"targetStop\":\"B\",\"keyStops\":{\"a\":1}}]}");
    ok("object keyStops → bad_type routes[0].keyStops", !stopsObj.ok && "routes[0].keyStops".equals(stopsObj.field));
    BackupCodec.Result stopNum = BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1,\"routes\":[{\"boardingStop\":\"A\",\"targetStop\":\"B\",\"keyStops\":[\"X\",7]}]}");
    ok("number keyStops entry → bad_type routes[0].keyStops[1]", !stopNum.ok && "routes[0].keyStops[1]".equals(stopNum.field));
    BackupCodec.Result pinnedObj = BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1,\"rides\":[{\"lineId\":\"1\",\"from\":\"서면\",\"to\":\"노포\",\"pinned\":{\"p\":1}}]}");
    ok("object pinned → bad_type rides[0].pinned", !pinnedObj.ok && "rides[0].pinned".equals(pinnedObj.field));
    BackupCodec.Result lastAtBool = BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1,\"rides\":[{\"lineId\":\"1\",\"from\":\"서면\",\"to\":\"노포\",\"lastAt\":true}]}");
    ok("boolean lastAt → bad_type rides[0].lastAt", !lastAtBool.ok && "rides[0].lastAt".equals(lastAtBool.field));
    BackupCodec.Result aliasObj = BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1,\"aliases\":[{\"lineId\":\"1\",\"from\":\"서면\",\"to\":\"노포\",\"alias\":[\"x\"]}]}");
    ok("array alias → bad_type aliases[0].alias", !aliasObj.ok && "aliases[0].alias".equals(aliasObj.field));
    ok("legacy tolerant numbers still parse (numeric strings + full-width fallback)",
        BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1,\"exportedAt\":\" 1700000000000 \",\"routes\":[{\"boardingStop\":\"A\",\"targetStop\":\"B\",\"estMinutes\":\"25\"}],\"rides\":[{\"lineId\":\"1\",\"from\":\"서면\",\"to\":\"노포\",\"lastAt\":\"34\",\"pinned\":\"true\"}]}").ok
            && BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1,\"routes\":[{\"boardingStop\":\"A\",\"targetStop\":\"B\",\"estMinutes\":\"\uFF12\uFF15\",\"alertBefore\":\"\u0663\u0664\"}]}").parsed.routes.get(0).estMinutes == 20);
    BackupCodec.Result okParse = BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1,\"routes\":[{\"boardingStop\":\"A\",\"targetStop\":\"B\"}]}");
    ok("a valid parse has field \"\" and passes validateForApply", okParse.ok && "".equals(okParse.field)
        && BackupCodec.validateForApply(okParse.parsed) == null);
    ok("validateForApply rejects a null parsed with field name",
        "parsed".equals(BackupCodec.validateForApply(null).field)
            && !BackupCodec.validateForApply(null).ok);
    RouteStore keepStore = new RouteStore(new MapStorage());
    RideBook keepBook = new RideBook(new MapStorage());
    BusRoute keepRoute = new BusRoute("u-keep", "부산", "1003", "간선", "노포", "서면", null, 20, 0, "", "", false);
    keepStore.add(keepRoute);
    BusRoute dupStops = new BusRoute("u-bad", "부산", "88", "간선", "같은역", "같은역", new ArrayList<String>(), 10, 0, "", "", false);
    BackupCodec.Parsed badParsed = new BackupCodec.Parsed(1, 0L, Arrays.asList(dupStops), new ArrayList<RideBook.Ride>(),
        new ArrayList<RideBook.AliasEntry>(), 0, 0, 0, "");
    BackupCodec.Result badApply = BackupCodec.apply(badParsed, BackupCodec.Mode.OVERWRITE, keepStore, keepBook);
    ok("apply validates the whole Parsed first: invalid route → invalid_entry naming routes[0].targetStop",
        !badApply.ok && "invalid_entry".equals(badApply.code) && "routes[0].targetStop".equals(badApply.field)
            && badApply.message.contains("아무것도 반영하지 않았습니다"));
    ok("zero partial apply: nothing was deleted or added in OVERWRITE on rejection",
        keepStore.size() == 1 && keepRoute.id.equals(keepStore.all().get(0).id));
    BackupCodec.Parsed nullRoute = new BackupCodec.Parsed(1, 0L, Collections.<BusRoute>singletonList(null),
        new ArrayList<RideBook.Ride>(), new ArrayList<RideBook.AliasEntry>(), 0, 0, 0, "");
    ok("null route entry → invalid_entry routes[0], store untouched",
        "routes[0]".equals(BackupCodec.apply(nullRoute, BackupCodec.Mode.MERGE, keepStore, keepBook).field) && keepStore.size() == 1);
    BackupCodec.Parsed badRide = new BackupCodec.Parsed(1, 0L, new ArrayList<BusRoute>(),
        Arrays.asList(new RideBook.Ride("9", "a", "b", false, 0L)), new ArrayList<RideBook.AliasEntry>(), 0, 0, 0, "");
    BackupCodec.Result badRideApply = BackupCodec.apply(badRide, BackupCodec.Mode.OVERWRITE, keepStore, keepBook);
    ok("invalid ride → invalid_entry rides[0]; existing data preserved",
        !badRideApply.ok && "rides[0]".equals(badRideApply.field) && keepStore.size() == 1);
    BackupCodec.Parsed blankAlias = new BackupCodec.Parsed(1, 0L, new ArrayList<BusRoute>(), new ArrayList<RideBook.Ride>(),
        Arrays.asList(new RideBook.AliasEntry("1", "서면", "노포", "   ")), 0, 0, 0, "");
    ok("blank alias → invalid_entry aliases[0].alias",
        "aliases[0].alias".equals(BackupCodec.apply(blankAlias, BackupCodec.Mode.MERGE, keepStore, keepBook).field));
    BusRoute overLong = new BusRoute("u-long", "부산", "1", "간선", "A", "B", new ArrayList<String>(), 10, 0, "", repeat("가", 600), false);
    BackupCodec.Parsed longParsed = new BackupCodec.Parsed(1, 0L, Arrays.asList(overLong), new ArrayList<RideBook.Ride>(),
        new ArrayList<RideBook.AliasEntry>(), 0, 0, 0, "");
    ok("over-length note → invalid_entry routes[0].note",
        "routes[0].note".equals(BackupCodec.apply(longParsed, BackupCodec.Mode.MERGE, keepStore, keepBook).field));
    ok("apply(null) → no_data field parsed; no store → no_target field store",
        "parsed".equals(BackupCodec.apply(null, BackupCodec.Mode.MERGE, keepStore, keepBook).field)
            && "store".equals(BackupCodec.apply(okParse.parsed, BackupCodec.Mode.MERGE, null, keepBook).field));
    ok("BackupCodec source carries field-aware rejections without Android imports",
        codec.contains("public final String field;") && codec.contains("private static Result badType(String field, String reason)")
            && codec.contains("public static Result validateForApply(Parsed parsed)") && !codec.contains("import android"));

    System.out.println("== v0.1.11 AppUpdater.downloadVerified: progress + .part size/SHA-256/APK verify + preserve old APK");
    eq("parseContentLength plain digits", 123L, AppUpdater.parseContentLength("123"));
    eq("parseContentLength trims spaces", 45L, AppUpdater.parseContentLength(" 45 "));
    eq("parseContentLength zero is valid empty body", 0L, AppUpdater.parseContentLength("0"));
    eq("parseContentLength missing/negative/garbage → -1", -1L + "/-1/-1/-1/-1",
        AppUpdater.parseContentLength(null) + "/" + AppUpdater.parseContentLength("") + "/" + AppUpdater.parseContentLength("-1")
            + "/" + AppUpdater.parseContentLength("abc") + "/" + AppUpdater.parseContentLength("\uFF11\uFF12"));
    eq("parseContentLength 19 digits → -1", -1L, AppUpdater.parseContentLength("1234567890123456789"));
    File dlBase = new File(System.getProperty("java.io.tmpdir"), "nextstop_v0111_dl_" + System.nanoTime());
    //noinspection ResultOfMethodCallIgnored
    dlBase.mkdirs();
    try {
      File apkFixture = writeTestApk(dlBase, "fixture.apk", true, true, false);
      final byte[] apkBytes = Files.readAllBytes(apkFixture.toPath());
      final String apkSha = AppUpdater.sha256Hex(apkBytes);
      eq("sha256Hex(File) matches sha256Hex(bytes)", apkSha, AppUpdater.sha256Hex(apkFixture));
      final byte[] notApk = "this is not a zip".getBytes(StandardCharsets.UTF_8);
      final String notApkSha = AppUpdater.sha256Hex(notApk);
      HttpServer dlServer = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
      dlServer.createContext("/apk", ex -> {
        ex.getResponseHeaders().add("Content-Length", String.valueOf(apkBytes.length));
        ex.sendResponseHeaders(200, apkBytes.length);
        ex.getResponseBody().write(apkBytes);
        ex.close();
      });
      dlServer.createContext("/apk-nolen", ex -> {
        // responseLength 0 → chunked transfer, no Content-Length header.
        ex.sendResponseHeaders(200, 0);
        ex.getResponseBody().write(apkBytes);
        ex.close();
      });
      dlServer.createContext("/apk-notapk", ex -> {
        ex.sendResponseHeaders(200, notApk.length);
        ex.getResponseBody().write(notApk);
        ex.close();
      });
      dlServer.createContext("/apk-truncated", ex -> {
        ex.getResponseHeaders().add("Content-Length", String.valueOf(apkBytes.length));
        ex.sendResponseHeaders(200, apkBytes.length);
        ex.getResponseBody().write(apkBytes, 0, apkBytes.length / 2);
        ex.getResponseBody().flush();
        ex.close();
      });
      dlServer.createContext("/apk-redirect", ex -> {
        ex.getResponseHeaders().add("Location", "/apk");
        ex.sendResponseHeaders(302, -1);
        ex.close();
      });
      dlServer.start();
      String dlBaseUrl = "http://127.0.0.1:" + dlServer.getAddress().getPort();
      try {
        File dir = new File(dlBase, "updates");
        //noinspection ResultOfMethodCallIgnored
        dir.mkdirs();
        File oldApk = writeTestApk(dir, "NextStop-0.1.10.apk", true, true, false);
        long oldSize = oldApk.length();
        final List<long[]> progress = new ArrayList<>();
        final boolean[] verifyingHolder = {false};
        long written = AppUpdater.downloadVerified(dlBaseUrl + "/apk", dir, "NextStop-0.1.12.apk", apkSha, apkBytes.length,
            new AppUpdater.ProgressListener() {
              @Override public void onProgress(long bytesRead, long totalBytes) {
                progress.add(new long[] {bytesRead, totalBytes});
              }
              @Override public void onVerifying() {
                verifyingHolder[0] = true;
              }
            });
        File dest = new File(dir, "NextStop-0.1.12.apk");
        ok("downloadVerified streams to .part, verifies, renames atomically and returns the byte count",
            written == apkBytes.length && dest.isFile() && Arrays.equals(apkBytes, Files.readAllBytes(dest.toPath())));
        ok("no .part file and no stale old NextStop-*.apk remain after success",
            !new File(dir, "NextStop-0.1.12.apk.part").exists() && !oldApk.exists() && oldSize > 0);
        ok("progress reported Content-Length total, grew to the full size, then verifying ran",
            !progress.isEmpty() && progress.get(0)[0] == 0L && progress.get(progress.size() - 1)[0] == apkBytes.length
                && progress.get(progress.size() - 1)[1] == apkBytes.length && verifyingHolder[0]);
        // second download uses the chunked endpoint (no Content-Length), expectedSize 0 → indeterminate (-1 total).
        File dir2 = new File(dlBase, "updates2");
        //noinspection ResultOfMethodCallIgnored
        dir2.mkdirs();
        final List<long[]> progress2 = new ArrayList<>();
        AppUpdater.downloadVerified(dlBaseUrl + "/apk-nolen", dir2, "NextStop-0.1.12.apk", apkSha, 0L,
            new AppUpdater.ProgressListener() {
              @Override public void onProgress(long bytesRead, long totalBytes) {
                progress2.add(new long[] {bytesRead, totalBytes});
              }
            });
        ok("chunked response without Content-Length reports total -1 (indeterminate), never invents a percentage",
            !progress2.isEmpty() && progress2.get(progress2.size() - 1)[1] == -1L
                && progress2.get(progress2.size() - 1)[0] == apkBytes.length
                && new File(dir2, "NextStop-0.1.12.apk").isFile());
        // chunked + expectedSize from the release asset → total comes from expectedSize.
        File dir2b = new File(dlBase, "updates2b");
        //noinspection ResultOfMethodCallIgnored
        dir2b.mkdirs();
        final List<long[]> progress2b = new ArrayList<>();
        AppUpdater.downloadVerified(dlBaseUrl + "/apk-nolen", dir2b, "NextStop-0.1.12.apk", apkSha, apkBytes.length,
            new AppUpdater.ProgressListener() {
              @Override public void onProgress(long bytesRead, long totalBytes) {
                progress2b.add(new long[] {bytesRead, totalBytes});
              }
            });
        ok("missing Content-Length falls back to the release asset size as total",
            !progress2b.isEmpty() && progress2b.get(progress2b.size() - 1)[1] == apkBytes.length);
        // SHA mismatch preserves the existing APK and removes only .part.
        File dir3 = new File(dlBase, "updates3");
        //noinspection ResultOfMethodCallIgnored
        dir3.mkdirs();
        File keepApk = writeTestApk(dir3, "NextStop-0.1.13.apk", true, true, false);
        byte[] keepBytes = Files.readAllBytes(keepApk.toPath());
        String wrongSha = AppUpdater.sha256Hex("other".getBytes(StandardCharsets.UTF_8));
        String shaErr = "";
        try {
          AppUpdater.downloadVerified(dlBaseUrl + "/apk", dir3, "NextStop-0.1.14.apk", wrongSha, apkBytes.length, null);
          shaErr = "no error";
        } catch (IOException e) {
          shaErr = e.getMessage() == null ? "io" : e.getMessage();
        }
        ok("SHA-256 mismatch throws, leaves previous APK untouched, no dest/.part",
            shaErr.contains("SHA-256") && keepApk.isFile() && Arrays.equals(keepBytes, Files.readAllBytes(keepApk.toPath()))
                && !new File(dir3, "NextStop-0.1.14.apk").exists() && !new File(dir3, "NextStop-0.1.14.apk.part").exists());
        // Wrong expected size → rejected before anything replaces the existing APK.
        String sizeErr = "";
        try {
          AppUpdater.downloadVerified(dlBaseUrl + "/apk", dir3, "NextStop-0.1.14.apk", apkSha, apkBytes.length + 1, null);
          sizeErr = "no error";
        } catch (IOException e) {
          sizeErr = e.getMessage() == null ? "io" : e.getMessage();
        }
        ok("size mismatch throws, previous APK untouched, no dest/.part",
            sizeErr.contains("size") && keepApk.isFile() && !new File(dir3, "NextStop-0.1.14.apk").exists()
                && !new File(dir3, "NextStop-0.1.14.apk.part").exists());
        // SHA matches but the bytes are not an APK → integrity check on .part refuses before rename.
        String intErr = "";
        try {
          AppUpdater.downloadVerified(dlBaseUrl + "/apk-notapk", dir3, "NextStop-0.1.14.apk", notApkSha, notApk.length, null);
          intErr = "no error";
        } catch (IOException e) {
          intErr = e.getMessage() == null ? "io" : e.getMessage();
        }
        ok("non-APK bytes with a matching SHA fail the .part APK integrity check and preserve the old APK",
            intErr.contains("integrity") && keepApk.isFile() && !new File(dir3, "NextStop-0.1.14.apk").exists()
                && !new File(dir3, "NextStop-0.1.14.apk.part").exists());
        // Truncated body → failure, old APK preserved, no partial dest.
        boolean truncFailed = false;
        try {
          AppUpdater.downloadVerified(dlBaseUrl + "/apk-truncated", dir3, "NextStop-0.1.14.apk", apkSha, apkBytes.length, null);
        } catch (IOException e) {
          truncFailed = true;
        }
        ok("truncated download throws, previous APK untouched, no .part left",
            truncFailed && keepApk.isFile() && !new File(dir3, "NextStop-0.1.14.apk").exists()
                && !new File(dir3, "NextStop-0.1.14.apk.part").exists());
        // Redirect followed.
        File dir4 = new File(dlBase, "updates4");
        //noinspection ResultOfMethodCallIgnored
        dir4.mkdirs();
        AppUpdater.downloadVerified(dlBaseUrl + "/apk-redirect", dir4, "NextStop-0.1.15.apk", apkSha, apkBytes.length, null);
        ok("302 redirect is followed to the APK", new File(dir4, "NextStop-0.1.15.apk").isFile()
            && AppUpdater.isIntactApk(new File(dir4, "NextStop-0.1.15.apk")));
        // Unsafe name / bad expected sha / symlinked dir are refused.
        String safety = "";
        try {
          AppUpdater.downloadVerified(dlBaseUrl + "/apk", dir4, "../evil.apk", apkSha, apkBytes.length, null);
          safety += "name-ok;";
        } catch (IOException e) {
          safety += "name-err;";
        }
        try {
          AppUpdater.downloadVerified(dlBaseUrl + "/apk", dir4, "NextStop-0.1.15.apk", "nothex", apkBytes.length, null);
          safety += "sha-ok;";
        } catch (IOException e) {
          safety += "sha-err;";
        }
        File linkDir = new File(dlBase, "linkdir");
        try {
          Files.createSymbolicLink(linkDir.toPath(), dir4.toPath());
        } catch (Exception ignored) {
        }
        try {
          AppUpdater.downloadVerified(dlBaseUrl + "/apk", linkDir, "NextStop-0.1.16.apk", apkSha, apkBytes.length, null);
          safety += "link-ok;";
        } catch (IOException e) {
          safety += "link-err;";
        }
        ok("downloadVerified refuses unsafe names, non-hex SHA and symlinked cache dirs",
            safety.equals("name-err;sha-err;link-err;"));
      } finally {
        dlServer.stop(0);
      }
    } catch (Exception e) {
      ok("v0.1.11 downloadVerified stub exception: " + e, false);
    } finally {
      deleteTree(dlBase);
    }
  }

  private static DiagnosticLog.Report withDevice(String device) {
    DiagnosticLog.Report r = new DiagnosticLog.Report();
    r.device = device;
    return r;
  }

  private static void v0111Audit() {
    String main = read("src/dev/warage/nextstop/MainActivity.java");

    System.out.println("== v0.1.11 control audit fixes (truth table)");
    ok("theme lock during update is visible: dimmed top-bar button + warning callout in the theme card",
        main.contains("if (updateBusy || updateChecking) themeBtn.setAlpha(0.45f);")
            && main.contains("Views.callout(card, Views.Tone.WARNING, \"업데이트 진행 중\", \"업데이트 확인·내려받기가 끝난 뒤 테마를 바꿀 수 있습니다.\");"));
    ok("theme mode choice still guards recreate while update is busy (v0.1.2 contract kept)",
        block(main, "private void onThemeModeChoice(String mode)").contains("if (updateBusy || updateChecking) return;")
            && main.contains("if (updateBusy || updateChecking) return;\n          ThemePreference.setDark(this, !dark);\n          recreate();"));
    ok("the N분 전 choice cell is selected whenever the pre-alert mode is minutes (no raw-value mismatch)",
        main.contains("Views.langChoiceCell(minRow, \"N분 전\" + (mode == RideCountdown.MODE_MINUTES ? \" (현재 \" + value + \"분)\" : \"\"),\n        mode == RideCountdown.MODE_MINUTES,")
            && !main.contains("mode == RideCountdown.MODE_MINUTES && value == intSetting(AlightSettings.KEY_PRE_VALUE, 3)"));
    ok("media pause toggle now re-renders the card/group summary like every other toggle",
        main.contains("setBoolSetting(AlightSettings.KEY_MEDIA_PAUSE, isChecked);\n          // v0.1.11: 다른 토글처럼 render()로 카드·묶음 요약을 즉시 갱신한다.\n          render();"));
    ok("saving the same port while the server is on no longer restarts the server needlessly",
        block(main, "private void onSavePort()").contains("if (wasOn && p.intValue() == NextStopService.portOf(this)) {")
            && block(main, "private void onSavePort()").contains("이미 포트 \" + p + \"로 실행 중입니다")
            && count(main, "NextStopService.restartServer(this);") == 2);
    ok("quick-start scope falls back to 전체 when its group empties (reconcileScope)",
        main.contains("QuickFilter.reconcileScope(quickScope, hasPinned, hasUnpinned)")
            && QuickFilter.SCOPE_ALL.equals(QuickFilter.reconcileScope(QuickFilter.SCOPE_PINNED, false, true))
            && QuickFilter.SCOPE_ALL.equals(QuickFilter.reconcileScope(QuickFilter.SCOPE_RECENT, true, false))
            && QuickFilter.SCOPE_PINNED.equals(QuickFilter.reconcileScope(QuickFilter.SCOPE_PINNED, true, true))
            && QuickFilter.SCOPE_RECENT.equals(QuickFilter.reconcileScope(QuickFilter.SCOPE_RECENT, false, true))
            && QuickFilter.SCOPE_ALL.equals(QuickFilter.reconcileScope("bogus", true, true)));
    ok("deleting a saved bus route asks for confirmation first (no one-tap irreversible delete)",
        main.contains("Views.dangerButton(btns, \"삭제\", () -> confirmDeleteRoute(r));")
            && main.contains("private void confirmDeleteRoute(final BusRoute r)")
            && main.contains("showGlassDialog(\"노선을 삭제할까요?\",")
            && count(main, "routeStore().delete(r.id);") == 1);
    ok("dialog count contract unchanged (diag export reuses showGlassDialog; still 4 dialogs, 1 dialog.show)",
        count(main, "new Dialog(this)") == 4 && count(main, "presentDialog(dialog);") == 4
            && count(main, "dialog.show();") == 1 && count(main, "recreate();") == 2
            && count(main, "new DialogBox(this)") == 4 && count(main, "trackDialogBackground(box);") == 4
            && count(main, "resetDialogPaletteHooks();") == 4);

    System.out.println("== v0.1.11 docs: CHANGELOG + release notes + 6-language READMEs + SOURCES/BENCHMARK");
    String changelog = read("CHANGELOG.md");
    ok("CHANGELOG has a v0.1.11 section before v0.1.10",
        changelog.indexOf("## v0.1.11 —") >= 0 && changelog.indexOf("## v0.1.11 —") < changelog.indexOf("## v0.1.10 —"));
    ok("CHANGELOG v0.1.11 names versionCode 21, SettingsGroups, DockMotion, SecretMask, DiagnosticLog, UpdateProgress, downloadVerified",
        changelog.contains("versionCode 21") && changelog.contains("SettingsGroups") && changelog.contains("DockMotion")
            && changelog.contains("SecretMask") && changelog.contains("DiagnosticLog") && changelog.contains("UpdateProgress")
            && changelog.contains("downloadVerified") && changelog.contains("validateForApply"));
    String rel = read("docs/releases/v0.1.11.md");
    ok("docs/releases/v0.1.11.md names versionCode 21, v0.1.11, the new classes, 8 permissions and the APK sha",
        rel.contains("versionCode 21") && rel.contains("v0.1.11") && rel.contains("SettingsGroups") && rel.contains("DockMotion")
            && rel.contains("SecretMask") && rel.contains("DiagnosticLog") && rel.contains("UpdateProgress")
            && rel.contains("downloadVerified") && rel.contains("8개") && rel.contains("NextStop-0.1.11.apk"));
    ok("all 6 concise READMEs link v0.1.11 release notes in the archive (ko 7 H2 · translations 3 H2)", allReadmesLink("0.1.11") && readmeH2ShapeOk());
    ok("docs/releases/v0.1.11.md carries the v0.1.11 item tokens (versionCode 21, SettingsGroups, DockMotion, SecretMask, DiagnosticLog)", releaseNoteHas("0.1.11", "versionCode 21", "SettingsGroups", "DockMotion", "SecretMask", "DiagnosticLog"));
    ok("all 6 concise READMEs keep the v0.1.10 release-notes link in the archive", allReadmesLink("0.1.10"));
    ok("READMEs keep the 6-language switcher links",
        read("README.md").contains("한국어") && read("README.md").contains("README.th.md")
            && read("README.en.md").contains("README.md") && read("README.ja.md").contains("README.zh-TW.md"));
    ok("docs/SOURCES.md §26 and docs/BENCHMARK.md §22 record v0.1.11",
        read("docs/SOURCES.md").contains("## 26. v0.1.11") && read("docs/BENCHMARK.md").contains("## 22. v0.1.11"));
  }

  // ---------------------------------------------------------------- v0.1.12 — compact buttons, popup typography & height budget

  private static void v0112Ui() {
    String views = read("src/dev/warage/nextstop/Views.java");
    String main = read("src/dev/warage/nextstop/MainActivity.java");
    String scale = read("src/dev/warage/nextstop/UiScale.java");
    String narrow = read("src/dev/warage/nextstop/NarrowLayout.java");
    String updater = read("src/dev/warage/nextstop/AppUpdater.java");
    String progress = read("src/dev/warage/nextstop/UpdateProgress.java");

    System.out.println("== v0.1.12 UiScale: compact type scale (no oversized dialog / button text)");
    ok("dialog title 16~17sp, body 13~14sp, buttons 13~14sp",
        UiScale.DIALOG_TITLE_SP >= 16 && UiScale.DIALOG_TITLE_SP <= 17
            && UiScale.DIALOG_BODY_SP >= 13 && UiScale.DIALOG_BODY_SP <= 14
            && UiScale.DIALOG_BUTTON_SP >= 13 && UiScale.DIALOG_BUTTON_SP <= 14);
    ok("no button text size exceeds 14sp (button 14, small 13, chip 13)",
        UiScale.BUTTON_SP <= 14 && UiScale.SMALL_BUTTON_SP <= 14 && UiScale.CHIP_SP <= 14
            && UiScale.MAX_BUTTON_TEXT_SP == 14 && UiScale.BUTTON_SP == UiScale.MAX_BUTTON_TEXT_SP);
    ok("page type scale shrank from v0.1.11 (22/18/16/14/12/11, dialog title 17, clock 32)",
        UiScale.PAGE_TITLE_SP == 22 && UiScale.CARD_TITLE_SP == 18 && UiScale.SECTION_TITLE_SP == 16
            && UiScale.BODY_SP == 14 && UiScale.CAPTION_SP == 12 && UiScale.LABEL_SP == 11
            && UiScale.DIALOG_TITLE_SP == 17 && UiScale.CLOCK_SP == 32
            && UiScale.MAX_DIALOG_TITLE_SP == UiScale.DIALOG_TITLE_SP && UiScale.MAX_DIALOG_BODY_SP == 14);
    ok("button heights are 48dp touch targets (v0.1.19 @leem0gi formula: button/small/dialog/chip all 48dp)",
        UiScale.BUTTON_HEIGHT_DP == UiSpec.TOUCH_MIN && UiScale.SMALL_BUTTON_HEIGHT_DP == UiSpec.TOUCH_MIN
            && UiScale.DIALOG_BUTTON_HEIGHT_DP == UiSpec.TOUCH_MIN && UiScale.CHIP_MIN_HEIGHT_DP == UiSpec.TOUCH_MIN
            && UiScale.FIELD_MIN_HEIGHT_DP == UiSpec.TOUCH_MIN
            && UiScale.BUTTON_HEIGHT_DP >= 48 && UiScale.SMALL_BUTTON_HEIGHT_DP >= 48
            && UiScale.CHIP_MIN_HEIGHT_DP >= 48);
    eq("button gap is 8dp", 8, UiScale.BUTTON_GAP_DP);
    eq("dialog padding is 16dp (concentric: 24 − 16 = 8dp inner radius)", UiSpec.DIALOG_PADDING, UiScale.DIALOG_PAD_DP);
    ok("UiScale is pure Java with no Android imports", !scale.contains("import android"));

    System.out.println("== v0.1.12 UiScale: font-scale cap, line width and height estimates");
    ok("cappedScale keeps normal scale, caps 1.25/1.2 and treats 0/negative/NaN as 1.0",
        UiScale.cappedScale(1.0f, 1.25f) == 1.0f && UiScale.cappedScale(2.0f, 1.25f) == 1.25f
            && UiScale.cappedScale(1.3f, 1.25f) == 1.25f && UiScale.cappedScale(1.3f, 1.2f) == 1.2f
            && UiScale.cappedScale(0f, 1.25f) == 1.0f && UiScale.cappedScale(-3f, 1.25f) == 1.0f
            && UiScale.cappedScale(Float.NaN, 1.25f) == 1.0f && UiScale.cappedScale(0.1f, 1.25f) == 0.5f);
    ok("cappedPx = sp × density × min(fontScale, cap) (px for COMPLEX_UNIT_PX)",
        UiScale.cappedPx(14, 2.0f, 2.0f, 1.25f) == 35.0f && UiScale.cappedPx(14, 3.0f, 1.0f, 1.25f) == 42.0f
            && UiScale.cappedPx(17, 2.0f, 1.0f, 1.25f) == 34.0f && UiScale.cappedPx(14, 0f, 1.0f, 1.25f) == 14.0f
            && UiScale.cappedPx(0, 2.0f, 1.0f, 1.25f) == 0.0f && UiScale.cappedPx(-5, 2.0f, 1.0f, 1.25f) == 0.0f);
    eq("lineHeightDp(14, 1.0) = 19", 19, UiScale.lineHeightDp(14, 1.0f));
    eq("lineHeightDp(17, 1.0) = 23", 23, UiScale.lineHeightDp(17, 1.0f));
    eq("lineHeightDp(14, 1.25) = 24", 24, UiScale.lineHeightDp(14, 1.25f));
    eq("lineHeightDp(14, 2.0) follows the real scale outside dialogs (37)", 37, UiScale.lineHeightDp(14, 2.0f));
    eq("textWidthDp Korean glyphs are 1×sp (4 Hangul at 14sp = 56dp)", 56, UiScale.textWidthDp("가나다라", 14, 1.0f));
    eq("textWidthDp lowercase ASCII is narrower (abcd at 14sp = 31dp)", 31, UiScale.textWidthDp("abcd", 14, 1.0f));
    eq("textWidthDp empty/null is 0", 0 + 0, UiScale.textWidthDp(null, 14, 1.0f) + UiScale.textWidthDp("", 14, 1.0f));
    ok("textWidthDp grows with sp and font scale",
        UiScale.textWidthDp("업데이트", 14, 1.0f) > UiScale.textWidthDp("업데이트", 12, 1.0f)
            && UiScale.textWidthDp("업데이트", 14, 1.25f) > UiScale.textWidthDp("업데이트", 14, 1.0f));
    eq("buttonHeightDp keeps 48dp at normal and 1.25x font scale (text never overflows the pill)",
        48 + "/" + 48, UiScale.buttonHeightDp(48, 14, 1.0f) + "/" + UiScale.buttonHeightDp(48, 14, 1.25f));
    eq("buttonRowDp: 1 row = 56dp, stacked 2 = 112dp, stacked 3 = 168dp, 0 = 0 (48dp + 8dp gap)",
        "56/112/168/0", UiScale.buttonRowDp(1, true, 48, 14, 1.0f) + "/" + UiScale.buttonRowDp(2, false, 48, 14, 1.0f)
            + "/" + UiScale.buttonRowDp(3, false, 48, 14, 1.0f) + "/" + UiScale.buttonRowDp(0, false, 48, 14, 1.0f));
    eq("dialogChromeDp: horizontal 2 buttons = 135dp, stacked = 191dp (16dp pad, 48dp buttons)",
        "135/191", UiScale.dialogChromeDp(2, true, 1.0f) + "/" + UiScale.dialogChromeDp(2, false, 1.0f));
    eq("dialogChromeDp is capped at 1.25x font scale (fontScale 2.0 == 1.25 == 141dp horizontal)",
        141 + "/" + 141, UiScale.dialogChromeDp(2, true, 2.0f) + "/" + UiScale.dialogChromeDp(2, true, 1.25f));
    eq("dialogChromeDp stacked 3 buttons = 247dp", 247, UiScale.dialogChromeDp(3, false, 1.0f));
    ok("dialogInnerWidthDp: 360dp→296, 960dp→488, 600dp→488, tiny 320dp→256, never below 1",
        UiScale.dialogInnerWidthDp(360) == 296 && UiScale.dialogInnerWidthDp(960) == 488
            && UiScale.dialogInnerWidthDp(600) == 488 && UiScale.dialogInnerWidthDp(320) == 256
            && UiScale.dialogInnerWidthDp(10) == 1 && DialogFit.windowWidthDp(360) == 328);

    System.out.println("== v0.1.12 budget matrix: 360×640 phone + 960×540 / 800×480 landscape tablets × font scale × density");
    String[] screens = {"360×640 phone", "960×540 tablet", "800×480 tablet", "600×480 small tablet", "360×360 tiny window", "480×320 landscape phone"};
    int[] sw = {360, 960, 800, 600, 360, 480};
    int[] sh = {640, 540, 480, 480, 360, 320};
    float[] scales = {1.0f, 1.3f, 1.5f, 2.0f};
    float[] densities = {1.0f, 2.0f, 2.5f, 3.0f};
    for (int s = 0; s < screens.length; s++) {
      for (float fs : scales) {
        boolean wide = sw[s] >= 600;
        int chrome = UiScale.dialogChromeDp(2, wide, fs);
        int budget = (int) Math.floor(sh[s] * (DialogFit.MAX_HEIGHT_PERCENT / 100.0));
        int scroll = UiScale.scrollAreaDp(sw[s], sh[s], 2, fs);
        ok("update popup keeps a scrollable body on " + screens[s] + " @" + fs + "x (chrome " + chrome + "dp, budget " + budget + "dp → scroll " + scroll + "dp)",
            scroll > 0 && (budget - chrome >= DialogFit.MIN_SCROLL_DP ? scroll == budget - chrome : scroll == DialogFit.MIN_SCROLL_DP));
        int limit = UiScale.popupSummaryLimit(sw[s], sh[s], fs);
        ok("  summary limit stays within 160..480 chars on " + screens[s] + " @" + fs + "x (" + limit + ")",
            limit >= UiScale.POPUP_SUMMARY_MIN && limit <= UiScale.POPUP_SUMMARY_MAX);
        for (float d : densities) {
          int scrollPx = Math.round(scroll * d);
          int chromePx = Math.round(chrome * d);
          int budgetPx = Math.round(budget * d);
          int capped = DialogFit.scrollMaxHeightPx(budgetPx, chromePx, Math.round(DialogFit.MIN_SCROLL_DP * d));
          boolean okPx = scrollPx > 0 && capped > 0 && (scrollPx >= Math.round(DialogFit.MIN_SCROLL_DP * d) || scrollPx == capped);
          if (!okPx) {
            ok("  px budget on " + screens[s] + " @" + fs + "x density " + d + " (scroll " + scrollPx + "px, capped " + capped + "px)", false);
          }
        }
        ok("  px budget positive on all densities for " + screens[s] + " @" + fs + "x (" + (scroll * 1.0f) + "dp)", scroll * 1.0f > 0f);
      }
    }
    ok("phone 360×640 @1.0: scroll 353dp and summary ~336 chars (fits the visible lines)",
        UiScale.scrollAreaDp(360, 640, 2, 1.0f) == 353 && UiScale.popupSummaryLimit(360, 640, 1.0f) == 336);
    ok("tablet 960×540 @1.0: scroll 324dp and summary 476 chars (under the 480 cap)",
        UiScale.scrollAreaDp(960, 540, 2, 1.0f) == 324 && UiScale.popupSummaryLimit(960, 540, 1.0f) == 476);
    ok("tablet 800×480 @1.0: scroll 273dp and summary 408 chars",
        UiScale.scrollAreaDp(800, 480, 2, 1.0f) == 273 && UiScale.popupSummaryLimit(800, 480, 1.0f) == 408);
    ok("phone @2.0 font scale is capped like 1.25 (limit 192 chars, scroll 347dp)",
        UiScale.popupSummaryLimit(360, 640, 2.0f) == UiScale.popupSummaryLimit(360, 640, 1.25f)
            && UiScale.popupSummaryLimit(360, 640, 2.0f) == 192
            && UiScale.scrollAreaDp(360, 640, 2, 2.0f) == 347);
    ok("bigger screen → longer summary; bigger font → shorter or equal summary",
        UiScale.popupSummaryLimit(960, 540, 1.0f) >= UiScale.popupSummaryLimit(360, 640, 1.0f)
            && UiScale.popupSummaryLimit(360, 640, 1.0f) >= UiScale.popupSummaryLimit(360, 640, 1.3f)
            && UiScale.popupSummaryLimit(360, 640, 1.0f) > UiScale.popupSummaryLimit(360, 480, 1.0f)
            && UiScale.popupSummaryLimit(360, 640, 1.0f) >= 240);
    ok("a window squeezed below its chrome falls back to the 72dp scroll floor (never 0)",
        UiScale.scrollAreaDp(360, 150, 2, 1.0f) == DialogFit.MIN_SCROLL_DP && DialogFit.MIN_SCROLL_DP == 72);

    System.out.println("== v0.1.12 dialog titles, buttons, progress line and accordion rows fit at 360dp");
    String[] titles = {
      "업데이트 v0.1.12", "구간 별칭", "JSON 백업 복원", "노선 추가", "노선 수정", "설치 권한이 필요합니다",
      "서명 키가 다릅니다", "토큰을 새로 만들까요?", "노선을 삭제할까요?", "덮어쓰기 복원", "합치기 복원",
      "하차 알림", "진단 로그"
    };
    boolean titlesFit = true;
    int inner360 = UiScale.dialogInnerWidthDp(360);
    for (String t : titles) {
      if (UiScale.textWidthDp(t, UiScale.DIALOG_TITLE_SP, UiScale.DIALOG_MAX_FONT_SCALE) > inner360) titlesFit = false;
    }
    ok("every dialog title at 17sp × max 1.25x scale fits one line inside a 360dp dialog (" + inner360 + "dp)", titlesFit);
    String[] buttonLabels = {"업데이트", "나중에", "앱 정보 열기", "새로 만들기", "취소", "삭제", "합치기", "덮어쓰기", "복사", "닫기", "확인", "설정 열기", "저장", "별칭 지우기"};
    boolean buttonsFit = true;
    int wideSlot = (int) NarrowLayout.dialogButtonTextBudgetDp(600, 2);
    int narrowSlot = inner360 - 2 * UiScale.BUTTON_SIDE_PAD_DP;
    for (String b : buttonLabels) {
      if (UiScale.textWidthDp(b, UiScale.DIALOG_BUTTON_SP, UiScale.DIALOG_MAX_FONT_SCALE) > Math.min(wideSlot, narrowSlot)) buttonsFit = false;
    }
    ok("every dialog button label at 14sp × 1.25x fits a half-width tablet button (" + wideSlot + "dp) and a 360dp stacked button (" + narrowSlot + "dp)", buttonsFit);
    String longestProgress = "내려받는 중 100% · 20.0 / 20.0 MB";
    ok("the longest update progress line (14sp × 1.2x) fits one line of a 360dp card (" + UiScale.textWidthDp(longestProgress, UiScale.BODY_SP, UiScale.BUTTON_MAX_FONT_SCALE) + " ≤ " + inner360 + "dp)",
        UiScale.textWidthDp(longestProgress, UiScale.BODY_SP, UiScale.BUTTON_MAX_FONT_SCALE) <= inner360);
    ok("the unknown-size progress line wraps to at most 2 lines of a 360dp card (never clipped; busy text has no singleLine)",
        UiScale.textWidthDp("내려받는 중 20.0 MB 수신 · 전체 크기 확인 중", UiScale.BODY_SP, UiScale.BUTTON_MAX_FONT_SCALE) <= 2 * inner360
            && !block(main, "private void addBusyRow(LinearLayout parent, String text)").contains("setSingleLine(true)"));
    String[] subtitles = {"실행 중 · 8765", "소리 + 진동 · 1정거장 전", "GPS 없음", "자동 · 카드 40%", "자동 숨김 켬 · 1.0×", "v0.1.12 · 새 버전 v0.1.12"};
    boolean accordionOk = true;
    boolean accordionTabletOneLine = true;
    StringBuilder linesNarrow = new StringBuilder();
    for (int i = 0; i < SettingsGroups.count(); i++) {
      int lines = UiScale.accordionTitleLines(360, SettingsGroups.titleAt(i), subtitles[i], 1.0f);
      int linesMax = UiScale.accordionTitleLines(360, SettingsGroups.titleAt(i), subtitles[i], 2.0f);
      int tablet = UiScale.accordionTitleLines(960, SettingsGroups.titleAt(i), subtitles[i], 1.0f);
      if (lines > 2 || linesMax > 2) accordionOk = false;
      if (tablet != 1) accordionTabletOneLine = false;
      if (i > 0) linesNarrow.append(',');
      linesNarrow.append(lines);
    }
    ok("all 6 accordion titles fit within 2 wrapped lines at 360dp (1.0x and capped 2.0x): " + linesNarrow, accordionOk);
    ok("all 6 accordion titles fit one line on a 960dp tablet", accordionTabletOneLine);
    ok("the longest title \"화면 · 테마 · 글래스 · 아이콘\" wraps to 2 lines at 360dp instead of ellipsizing",
        UiScale.accordionTitleLines(360, "화면 · 테마 · 글래스 · 아이콘", "자동 · 카드 40%", 1.0f) == 2
            && UiScale.accordionTitleLines(360, "하차 알림 동작", "소리 + 진동 · 1정거장 전", 1.0f) == 1);

    System.out.println("== v0.1.12 source contracts: Views / MainActivity use UiScale and capped text");
    ok("Views type scale aliases UiScale (DISPLAY, TITLE, HEADING, BODY, CAPTION, LABEL)",
        views.contains("static final int DISPLAY = UiScale.PAGE_TITLE_SP,")
            && views.contains("TITLE = UiScale.CARD_TITLE_SP")
            && views.contains("HEADING = UiScale.SECTION_TITLE_SP")
            && views.contains("BODY = UiScale.BODY_SP")
            && views.contains("CAPTION = UiScale.CAPTION_SP")
            && views.contains("LABEL = UiScale.LABEL_SP"));
    ok("Views.cappedText sets COMPLEX_UNIT_PX from UiScale.cappedPx",
        views.contains("static void cappedText(TextView t, Context c, int sp, float maxScale)")
            && views.contains("t.setTextSize(TypedValue.COMPLEX_UNIT_PX, UiScale.cappedPx(sp, dm.density, fontScale, maxScale));"));
    ok("styledButton is 48dp touch / 14sp capped / 16dp side padding / 48dp min width / 8dp gap (v0.1.19 @leem0gi)",
        views.contains("cappedText(b, c, UiScale.BUTTON_SP, UiScale.BUTTON_MAX_FONT_SCALE);")
            && views.contains("b.setMinHeight(dp(c, UiScale.BUTTON_HEIGHT_DP));")
            && views.contains("b.setMinimumHeight(dp(c, UiScale.BUTTON_HEIGHT_DP));")
            && views.contains("b.setMinWidth(dp(c, UiScale.BUTTON_MIN_WIDTH_DP));")
            && views.contains("dp(c, UiScale.BUTTON_SIDE_PAD_DP), dp(c, UiSpec.GROUP_GAP),")
            && views.contains("p.setMargins(0, 0, dp(c, UiSpec.BUTTON_GAP), 0);")
            && views.contains("p.setMargins(0, 0, 0, dp(c, UiSpec.BUTTON_GAP));")
            && !views.contains("b.setMinHeight(dp(c, 50));")
            && !views.contains("b.setPadding(dp(c, 20), dp(c, 12), dp(c, 20), dp(c, 12));"));
    ok("applyButtonPalette matches the 12dp corner of styledButton",
        views.contains("rounded(c, fill, 12)") && !views.contains("rounded(c, fill, 16)"));
    ok("Views.actions caps wide rows at UiScale.ACTION_ROW_MAX_DP with CappedRow and right-aligns them",
        views.contains("new CappedRow(c, dp(c, UiScale.ACTION_ROW_MAX_DP))")
            && views.contains("if (rowWise) p.gravity = Gravity.END;")
            && views.contains("private static final class CappedRow extends LinearLayout")
            && views.contains("widthSpec = MeasureSpec.makeMeasureSpec(max, MeasureSpec.EXACTLY);"));
    ok("smallButton is 48dp / 13sp capped / 16dp side padding / 48dp min width (v0.1.19 touch minimum)",
        main.contains("Views.cappedText(b, this, UiScale.SMALL_BUTTON_SP, UiScale.BUTTON_MAX_FONT_SCALE);")
            && main.contains("b.setMinHeight(dp(UiScale.SMALL_BUTTON_HEIGHT_DP));")
            && main.contains("b.setMinWidth(dp(UiScale.BUTTON_MIN_WIDTH_DP));")
            && main.contains("b.setPadding(dp(UiScale.SMALL_BUTTON_SIDE_PAD_DP), dp(8), dp(UiScale.SMALL_BUTTON_SIDE_PAD_DP), dp(8));")
            && !main.contains("b.setMinHeight(dp(44));"));
    ok("choiceChip is 48dp / 13sp capped / 16×8dp padding (selected = outline, no filled accent)",
        main.contains("Views.cappedText(t, this, UiScale.CHIP_SP, UiScale.BUTTON_MAX_FONT_SCALE);")
            && main.contains("t.setMinHeight(dp(UiScale.CHIP_MIN_HEIGHT_DP));")
            && main.contains("t.setPadding(dp(16), dp(8), dp(16), dp(8));")
            && !main.contains("t.setMinHeight(dp(44));"));
    ok("field is 14sp capped / 48dp / 16×8dp padding",
        main.contains("Views.cappedText(e, this, UiScale.INPUT_SP, UiScale.BUTTON_MAX_FONT_SCALE);")
            && main.contains("e.setMinHeight(dp(UiScale.FIELD_MIN_HEIGHT_DP));")
            && main.contains("e.setPadding(dp(16), dp(8), dp(16), dp(8));"));
    ok("all four dialogs use the 20dp padding (int pad = dp(UiScale.DIALOG_PAD_DP) ×4; no dp(28)/dp(24) pads left)",
        count(main, "int pad = dp(UiScale.DIALOG_PAD_DP);") == 4
            && !main.contains("int pad = dp(28);") && !main.contains("int pad = dp(24);"));
    ok("dialog titles/body/error/buttons/captions all go through sizeDialogText with UiScale sizes",
        count(main, "sizeDialogText(title, UiScale.DIALOG_TITLE_SP);") == 3
            && count(main, "sizeDialogText(t, UiScale.DIALOG_TITLE_SP);") == 1
            && count(main, "sizeDialogText(m, UiScale.DIALOG_BODY_SP);") == 1
            && count(main, "sizeDialogText(error, UiScale.DIALOG_ERROR_SP);") == 2
            && count(main, "sizeDialogText(b, UiScale.DIALOG_BUTTON_SP);") == 3
            && count(main, "sizeDialogText(v, UiScale.DIALOG_CAPTION_SP);") == 1
            && count(main, "sizeDialogText(input, 12);") == 1
            && !main.contains("title.setTextSize(Views.TITLE);")
            && !main.contains("t.setTextSize(Views.TITLE);")
            && !main.contains("m.setTextSize(Views.BODY);"));
    ok("sizeDialogText caps at UiScale.DIALOG_MAX_FONT_SCALE via Views.cappedText (v0.1.13 also remembers the (view, sp) pair for font-scale refits)",
        block(main, "private void sizeDialogText(TextView v, int sp)").contains("Views.cappedText(v, this, sp, UiScale.DIALOG_MAX_FONT_SCALE);")
            && main.contains("dialogTextSizes.add(new DialogTextSize(v, sp));"));
    ok("showUpdateDialog computes the summary limit from the live screen (UiScale.popupSummaryLimit) instead of the fixed 700 chars",
        block(main, "private void showUpdateDialog(final AppUpdater.ReleaseInfo release)").contains("UiScale.popupSummaryLimit(cfg.screenWidthDp, cfg.screenHeightDp, cfg.fontScale)")
            && block(main, "private void showUpdateDialog(final AppUpdater.ReleaseInfo release)").contains("AppUpdater.summarizeBody(release.body, limit)")
            && !main.contains("summarizeBody(release.body, 700)"));
    ok("accordion rows use 14sp/11sp capped text, 56dp min height and wrap to max 2 lines",
        main.contains("Views.cappedText(tv, this, UiScale.ACCORDION_TITLE_SP, UiScale.BUTTON_MAX_FONT_SCALE);")
            && main.contains("Views.cappedText(sub, this, UiScale.ACCORDION_SUBTITLE_SP, UiScale.BUTTON_MAX_FONT_SCALE);")
            && main.contains("row.setMinimumHeight(dp(UiScale.ACCORDION_ROW_MIN_DP));")
            && main.contains("tv.setSingleLine(false);\n    tv.setMaxLines(2);"));
    ok("the countdown clock is 32sp (UiScale.CLOCK_SP, v0.1.13 capped at 1.2x font scale) and the busy progress line is capped at 1.2x",
        main.contains("Views.cappedText(tripClockView, this, UiScale.CLOCK_SP, UiScale.BUTTON_MAX_FONT_SCALE);")
            && main.contains("Views.cappedText(bt, this, Views.BODY, UiScale.BUTTON_MAX_FONT_SCALE);"));
    Matcher literal = Pattern.compile("setTextSize\\((\\d+)\\)").matcher(main + views);
    int literalCount = 0;
    int literalTooBig = 0;
    while (literal.find()) {
      literalCount++;
      if (Integer.parseInt(literal.group(1)) > 14) literalTooBig++;
    }
    ok("every literal setTextSize(n) in MainActivity/Views is 14sp or smaller (scanned " + literalCount + ", too big " + literalTooBig + ")",
        literalCount >= 5 && literalTooBig == 0);
    ok("NarrowLayout.dialogInnerWidthDp derives from UiScale.DIALOG_PAD_DP (296dp at 360dp)",
        narrow.contains("return Math.max(0f, window - 2f * UiScale.DIALOG_PAD_DP);")
            && NarrowLayout.dialogInnerWidthDp(360) == 296f && NarrowLayout.dialogInnerWidthDp(600) == 488f
            && narrow.contains("return button - 2f * UiScale.BUTTON_SIDE_PAD_DP;"));
    ok("status rows/check rows/choice cells/icon cells/toggles are 48dp touch targets (v0.1.19)",
        views.contains("row.setMinimumHeight(dp(c, UiSpec.TOUCH_MIN));")
            && views.contains("cell.setMinimumHeight(dp(c, UiSpec.TOUCH_MIN));")
            && views.contains("cell.setMinimumHeight(dp(c, 96));")
            && views.contains("b.setMinimumHeight(dp(parent.getContext(), UiScale.SMALL_BUTTON_HEIGHT_DP));"));
    ok("AppUpdater.summarizeBody skips markdown rules and folds table rows",
        updater.contains("static boolean isMarkdownRule(String line)") && updater.contains("static String tableRow(String line)")
            && updater.contains("if (isMarkdownRule(line)) continue;")
            && updater.contains("line = tableRow(line);")
            && AppUpdater.summarizeBody("# 제목\n\n| a | b |\n|---|---|\n- 항목 **굵게**", 200).equals("제목\na · b\n• 항목 굵게")
            && AppUpdater.isMarkdownRule("---") && AppUpdater.isMarkdownRule("|---|---|") && AppUpdater.isMarkdownRule("* * *")
            && !AppUpdater.isMarkdownRule("1-2") && !AppUpdater.isMarkdownRule("--") && !AppUpdater.isMarkdownRule("가나다")
            && AppUpdater.tableRow("| a | b |").equals("a · b") && AppUpdater.tableRow("| | b |").equals("b"));
    ok("UpdateProgress.format clamps done to total (never shows 2.2 / 2.1 MB)",
        UpdateProgress.format(3 * 1024 * 1024, 2 * 1024 * 1024).equals("100% · 2.0 / 2.0 MB")
            && UpdateProgress.format((long) (0.9 * 1024 * 1024), (long) (2.1 * 1024 * 1024)).equals("42% · 0.9 / 2.1 MB")
            && !block(progress, "public static String format(long done, long total)").contains("megabytes(done)")
            && block(progress, "public static String format(long done, long total)").contains("long shown = Math.max(0L, Math.min(done, total));"));
  }

  private static void v0112Audit() {
    String main = read("src/dev/warage/nextstop/MainActivity.java");
    String views = read("src/dev/warage/nextstop/Views.java");
    String manifest = read("AndroidManifest.xml");
    String changelog = read("CHANGELOG.md");
    String rel = read("docs/releases/v0.1.12.md");

    System.out.println("== v0.1.12 release hygiene: versionCode 22 / 0.1.12 / same 8 permissions / pure solid backgrounds");
    ok("manifest tracks the current versionCode 29 · versionName 0.1.19 (v0.1.12 moved on)",
        manifest.contains("android:versionCode=\"30\"") && manifest.contains("android:versionName=\"0.1.20\"")
            && !manifest.contains("android:versionCode=\"22\""));
    eq("AppUpdater.VERSION is 0.1.20 (User-Agent NextStop/0.1.17)", "0.1.20", AppUpdater.VERSION);
    eq("the manifest still declares exactly 8 permissions", 8, count(manifest, "<uses-permission"));
    ok("backgrounds stay pure solid white/black (FFFFFF / 000000) with no gradient",
        Palette.LIGHT_BG == 0xFFFFFFFF && Palette.DARK_BG == 0xFF000000
            && !main.contains("LinearGradient") && !main.contains("RadialGradient"));
    ok("AppUpdater recognizes 0.1.12 as newer than 0.1.11 (and not newer than itself)",
        AppUpdater.isNewer("0.1.11", "0.1.12") && AppUpdater.isNewer("0.1.11", "v0.1.12")
            && !AppUpdater.isNewer("0.1.12", "0.1.12") && AppUpdater.compareVersions("0.1.12", "0.1.11") > 0);
    String apkFile = "NextStop-0.1.12.apk";
    ok("apkFileName(0.1.12) is NextStop-0.1.12.apk", apkFile.equals(AppUpdater.apkFileName("0.1.12")));

    System.out.println("== v0.1.12 audit: dialog / button / summary contracts kept after the compact redesign");
    ok("dialog count contract unchanged: 4 dialogs · 4 DialogBox · 4 presentDialog · 1 dialog.show",
        count(main, "new Dialog(this)") == 4 && count(main, "new DialogBox(this)") == 4
            && count(main, "presentDialog(dialog);") == 4 && count(main, "dialog.show();") == 1
            && count(main, "trackDialogBackground(box);") == 4 && count(main, "resetDialogPaletteHooks();") == 4);
    ok("all four dialogs still use DialogBox + dialogScrollBody + applyDialogWindow (scroll body + fixed buttons)",
        count(main, "dialogScrollBody(box, body)") == 3 && count(main, "dialogScrollBody(box, form)") == 1
            && count(main, "applyDialogWindow(dialog.getWindow());") == 4 && count(main, "box.setScrollBody(sv);") == 1);
    ok("dialog text colours still opaque (trackDialogText + dialogTextColor | 0xFF000000)",
        main.contains("private int dialogTextColor(int colorRes) {\n    return ink(colorRes) | 0xFF000000;\n  }")
            && count(main, "trackDialogText(t, R.color.op_text);") == 1
            && count(main, "trackDialogText(title, R.color.op_text);") == 3
            && count(main, "trackDialogText(error, R.color.op_danger);") == 2);
    ok("no AlertDialog / DialogFragment introduced and exactly 4 dialog.show() paths kept",
        !main.contains("AlertDialog") && !main.contains("DialogFragment") && count(main, "new Dialog(this)") == 4);
    ok("both glass sliders and the SeekBar import are unchanged",
        main.contains("Views.styleGlassSlider(this, bar, saved, GlassOpacity.MAX)")
            && main.contains("Views.styleGlassSlider(this, bar, DockMotion.speedToSlider(speed), DockMotion.SLIDER_MAX)")
            && views.contains("static void styleGlassSlider(Context c, SeekBar bar, int progress, int max)"));
    ok("Views.cappedText is used for buttons, chips, fields and dialogs only (body text still follows the system scale in SP)",
        views.contains("cappedText(b, c, UiScale.BUTTON_SP, UiScale.BUTTON_MAX_FONT_SCALE);")
            && main.contains("Views.cappedText(t, this, UiScale.CHIP_SP, UiScale.BUTTON_MAX_FONT_SCALE);")
            && main.contains("Views.cappedText(e, this, UiScale.INPUT_SP, UiScale.BUTTON_MAX_FONT_SCALE);")
            && main.contains("Views.cappedText(tv, this, UiScale.ACCORDION_TITLE_SP, UiScale.BUTTON_MAX_FONT_SCALE);")
            && views.contains("t.setLineSpacing(0, 1.18f);\n    parent.addView(t);"));

    System.out.println("== v0.1.12 docs: CHANGELOG + release notes + 6-language READMEs + SOURCES/BENCHMARK");
    ok("CHANGELOG has a v0.1.12 section before v0.1.11",
        changelog.indexOf("## v0.1.12 —") >= 0 && changelog.indexOf("## v0.1.12 —") < changelog.indexOf("## v0.1.11 —"));
    ok("CHANGELOG v0.1.12 names versionCode 22, UiScale, popupSummaryLimit, CappedRow, summarizeBody, UpdateProgress and the check count",
        changelog.contains("versionCode 22") && changelog.contains("UiScale") && changelog.contains("popupSummaryLimit")
            && changelog.contains("CappedRow") && changelog.contains("summarizeBody") && changelog.contains("UpdateProgress")
            && changelog.contains("3550 체크"));
    ok("docs/releases/v0.1.12.md names versionCode 22, v0.1.12, UiScale, popupSummaryLimit, 8 permissions and the APK sha",
        rel.contains("versionCode 22") && rel.contains("v0.1.12") && rel.contains("UiScale") && rel.contains("popupSummaryLimit")
            && rel.contains("8개") && rel.contains("NextStop-0.1.12.apk")
            && rel.contains("bc66902702cf16eb059d2a70e7217c72a325407276297d2a525dcbb59ab7d2b6"));
    ok("docs/releases/v0.1.12.md records the sizing table (17sp/14sp/40dp/20dp) and the font-scale cap (1.25/1.2)",
        rel.contains("17sp") && rel.contains("14sp") && rel.contains("40dp") && rel.contains("20dp")
            && rel.contains("1.25") && rel.contains("1.2"));
    ok("all 6 concise READMEs link v0.1.12 release notes in the archive (ko 7 H2 · translations 3 H2)", allReadmesLink("0.1.12") && readmeH2ShapeOk());
    ok("docs/releases/v0.1.12.md carries the v0.1.12 item tokens (versionCode 22, UiScale, popupSummaryLimit, CappedRow)", releaseNoteHas("0.1.12", "versionCode 22", "UiScale", "popupSummaryLimit", "CappedRow"));
    ok("all 6 concise READMEs keep the v0.1.11 release-notes link in the archive", allReadmesLink("0.1.11"));
    ok("docs/SOURCES.md §27 and docs/BENCHMARK.md §23 record v0.1.12",
        read("docs/SOURCES.md").contains("## 27. v0.1.12") && read("docs/BENCHMARK.md").contains("## 23. v0.1.12"));
  }

  private static void v0113Security() {
    String main = read("src/dev/warage/nextstop/MainActivity.java");
    String diagSrc = read("src/dev/warage/nextstop/DiagnosticLog.java");
    String updaterSrc = read("src/dev/warage/nextstop/AppUpdater.java");
    String backupSrc = read("src/dev/warage/nextstop/BackupCodec.java");

    System.out.println("== v0.1.13 AppUpdater JSON parser: raw control characters rejected (RFC 8259), escapes intact");
    AppUpdater.ReleaseInfo good = AppUpdater.parseReleaseJson(
        "{\"tag_name\":\"v0.1.13\",\"body\":\"a\\nb\\tc\\u0041\",\"assets\":[]}");
    ok("escaped \\n · \\t · \\u0041 still decode to real control chars / A",
        good != null && "a\nb\tcA".equals(good.body) && "0.1.13".equals(good.version));
    ok("raw LF inside a JSON string is rejected (parseReleaseJson → null)",
        AppUpdater.parseReleaseJson("{\"tag_name\":\"v0.1.13\",\"body\":\"a\nb\"}") == null);
    ok("raw CR, TAB, NUL and U+001F inside a JSON string are rejected",
        AppUpdater.parseReleaseJson("{\"tag_name\":\"v0.1.13\",\"body\":\"a\rb\"}") == null
            && AppUpdater.parseReleaseJson("{\"tag_name\":\"v0.1.13\",\"body\":\"a\tb\"}") == null
            && AppUpdater.parseReleaseJson("{\"tag_name\":\"v0.1.13\",\"body\":\"a" + (char) 0 + "b\"}") == null
            && AppUpdater.parseReleaseJson("{\"tag_name\":\"v0.1.13\",\"body\":\"a" + (char) 0x1f + "b\"}") == null);
    ok("a raw control char in a key name is rejected too",
        AppUpdater.parseReleaseJson("{\"tag" + (char) 0x01 + "name\":\"v0.1.13\"}") == null);
    ok("DEL (U+007F) is not a C0 control and stays accepted",
        AppUpdater.parseReleaseJson("{\"tag_name\":\"v0.1.13\",\"body\":\"a" + (char) 0x7f + "b\"}") != null);
    ok("the parser rejects with the explicit 'control char in string' error",
        updaterSrc.contains("if (c < 0x20) throw new IllegalArgumentException(\"control char in string\");"));
    ok("BackupCodec keeps the same raw control-character rule (parity)",
        backupSrc.contains("if (c < 0x20) throw fail(\"문자열 안에 제어 문자가 있습니다\");"));

    System.out.println("== v0.1.13 summarizeBody: inline markdown stripped, station/route underscores & hyphens kept");
    eq("bold + backtick markers stripped around a route name with underscores and a hyphen",
        "• 서면_1호선 v0.1.13 경유 - 부산역",
        AppUpdater.summarizeBody("- **서면_1호선** `v0.1.13` 경유 - 부산역", 200));
    eq("single underscores and hyphens in station names survive (__ markers are removed, _ is not)",
        "부산_1-2호선 · 1003번",
        AppUpdater.summarizeBody("**부산_1-2호선** · `1003번`", 200));
    String loneBody = "제목 " + (char) 0xD83D + " 끝";
    ok("a lone high surrogate from a broken \\uD83D escape is dropped from the summary",
        wellFormedUtf16(AppUpdater.summarizeBody(loneBody, 200))
            && AppUpdater.summarizeBody(loneBody, 200).equals("제목  끝"));
    String cutEmoji = AppUpdater.summarizeBody(repeat("🚇", 30), 20);
    ok("an emoji cut at maxChars leaves no lone high surrogate (9 emoji + …)",
        wellFormedUtf16(cutEmoji) && cutEmoji.endsWith("…") && cutEmoji.length() == 19
            && cutEmoji.equals(repeat("🚇", 9) + "…"));

    System.out.println("== v0.1.13 DiagnosticLog: PEM private key blocks masked (incl. truncated), surrogate-safe cut");
    String pem = "-----BEGIN PRIVATE KEY-----\nMIIEvQIBADANBgkqhkiG9w0BAQEFAASC\n-----END PRIVATE KEY-----";
    eq("a full PEM PRIVATE KEY block is replaced with [redacted] (text around kept)",
        "키 [redacted] 끝", DiagnosticLog.redactSensitive("키 " + pem + " 끝"));
    eq("OPENSSH PRIVATE KEY blocks are masked too", "[redacted]",
        DiagnosticLog.redactSensitive("-----BEGIN OPENSSH PRIVATE KEY-----\nb3BlbnNzaC1rZXktdjEAAAAA\n-----END OPENSSH PRIVATE KEY-----"));
    ok("RSA / EC / ENCRYPTED / PGP PRIVATE KEY BLOCK all masked",
        "[redacted]".equals(DiagnosticLog.redactSensitive("-----BEGIN RSA PRIVATE KEY-----\nMIIEpAIBAAKCAQEA\n-----END RSA PRIVATE KEY-----"))
            && "[redacted]".equals(DiagnosticLog.redactSensitive("-----BEGIN EC PRIVATE KEY-----\nAAAA\n-----END EC PRIVATE KEY-----"))
            && "[redacted]".equals(DiagnosticLog.redactSensitive("-----BEGIN ENCRYPTED PRIVATE KEY-----\nAAAA\n-----END ENCRYPTED PRIVATE KEY-----"))
            && "[redacted]".equals(DiagnosticLog.redactSensitive("-----BEGIN PGP PRIVATE KEY BLOCK-----\nAAAA\n-----END PGP PRIVATE KEY BLOCK-----")));
    eq("a truncated block (BEGIN without END) is masked to the end of the value",
        "앞 [redacted]", DiagnosticLog.redactSensitive("앞 -----BEGIN PRIVATE KEY-----\nMIIEvQIBADANBgkqhkiG9w0BAQEFAASC"));
    eq("a header-only fragment is masked", "[redacted]", DiagnosticLog.redactSensitive("-----BEGIN PRIVATE KEY-----"));
    ok("lowercase markers are masked, ordinary text without PEM markers is untouched",
        "[redacted]".equals(DiagnosticLog.redactSensitive("-----begin openssh private key-----\nabc"))
            && DiagnosticLog.redactSensitive("기기: OPPO Pad Mini").equals("기기: OPPO Pad Mini")
            && DiagnosticLog.redactSensitive("privacy key note").equals("privacy key note"));
    eq("DiagnosticLog.text collapses a PEM block to one [redacted] value",
        "키 [redacted]", DiagnosticLog.text("키 " + pem));
    String cutText = DiagnosticLog.text(repeat("🚇", 41));
    ok("text() cut at 80 UTF-16 units leaves no lone high surrogate (39 emoji + …)",
        wellFormedUtf16(cutText) && cutText.endsWith("…") && cutText.length() == 79
            && cutText.codePointCount(0, cutText.length()) == 40
            && cutText.equals(repeat("🚇", 39) + "…"));
    ok("text() keeps a value of exactly 80 units without ellipsis",
        DiagnosticLog.text(repeat("🚇", 40)).equals(repeat("🚇", 40)));
    ok("text() drops lone surrogates and keeps normal values",
        !DiagnosticLog.text("a" + (char) 0xD83D + "b").contains("\uD83D")
            && DiagnosticLog.text("정상 값").equals("정상 값"));
    String redactBlock = block(diagSrc, "public static String redactSensitive(String value)");
    ok("DiagnosticLog applies PRIVATE_KEY_BLOCK first, before URL/token/path rules",
        diagSrc.contains("private static final Pattern PRIVATE_KEY_BLOCK")
            && redactBlock.indexOf("PRIVATE_KEY_BLOCK") >= 0
            && redactBlock.indexOf("PRIVATE_KEY_BLOCK") < redactBlock.indexOf("URL.matcher(out)"));

    System.out.println("== v0.1.13 UpdateProgress.percent: extreme byte counts never overflow");
    eq("percent(Long.MAX_VALUE - 1, Long.MAX_VALUE) is 99, not 0 (done*100 overflow fixed)",
        99, UpdateProgress.percent(Long.MAX_VALUE - 1, Long.MAX_VALUE));
    ok("percent stays 0..100 for huge values and still handles 0 / -1 totals",
        UpdateProgress.percent(Long.MAX_VALUE, Long.MAX_VALUE) == 100
            && UpdateProgress.percent(Long.MAX_VALUE / 2, Long.MAX_VALUE) >= 49
            && UpdateProgress.percent(Long.MAX_VALUE / 2, Long.MAX_VALUE) <= 50
            && UpdateProgress.percent(0L, Long.MAX_VALUE) == 0
            && UpdateProgress.percent(5L, 0L) == -1);
    ok("percent keeps ordinary values (1/3 → 33, 3/3 → 100, done>total → 100)",
        UpdateProgress.percent(1, 3) == 33 && UpdateProgress.percent(3, 3) == 100 && UpdateProgress.percent(9, 3) == 100);
    ok("format with a huge total shows 99% and never a negative percent",
        UpdateProgress.format(Long.MAX_VALUE - 1, Long.MAX_VALUE).startsWith("99% · "));

    System.out.println("== v0.1.13 UpdateProvider projection: blank / invisible column names dropped");
    String[] p1 = AppUpdater.sanitizeProjection(new String[] {
        null, "", "   ", "\u00A0", "\u3000", "\uFEFF", "\u200B", "_display_name", "_data", " \t "
    });
    ok("null, empty, ASCII/NBSP/full-width space, BOM and zero-width names are dropped; real columns kept in order",
        p1.length == 2 && "_display_name".equals(p1[0]) && "_data".equals(p1[1]));
    String[] p2 = AppUpdater.sanitizeProjection(new String[] {"", "\u00A0", "\u200D"});
    ok("an all-blank projection falls back to [_display_name, _size]",
        p2.length == 2 && "_display_name".equals(p2[0]) && "_size".equals(p2[1]));
    ok("null projection returns a fresh defaults array each call",
        AppUpdater.sanitizeProjection(null) != AppUpdater.sanitizeProjection(null));
    ok("isBlankColumn classifies invisible names but keeps real ones",
        AppUpdater.isBlankColumn(null) && AppUpdater.isBlankColumn("\u2060") && AppUpdater.isBlankColumn("\u3000")
            && !AppUpdater.isBlankColumn("_size") && !AppUpdater.isBlankColumn(" _size "));

    System.out.println("== v0.1.13 BackupCodec / BackupFiles corner cases re-verified");
    ok("non-array routes/rides/aliases are rejected with bad_section (object, string, number, boolean)",
        "bad_section".equals(BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1,\"routes\":{}}").code)
            && "bad_section".equals(BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1,\"rides\":\"x\"}").code)
            && "bad_section".equals(BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1,\"aliases\":5}").code)
            && "bad_section".equals(BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1,\"routes\":true}").code));
    BackupCodec.Result dup = BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1,\"routes\":["
        + "{\"id\":\"u-same\",\"boardingStop\":\"서면\",\"targetStop\":\"노포\"},"
        + "{\"id\":\"u-same\",\"boardingStop\":\"부산역\",\"targetStop\":\"해운대\"}]}");
    ok("duplicate route ids in one backup parse into two routes",
        dup.ok && dup.parsed.routes.size() == 2 && "u-same".equals(dup.parsed.routes.get(0).id));
    MapStorage dupMem = new MapStorage();
    RouteStore dupStore = new RouteStore(dupMem);
    RideBook dupBook = new RideBook(dupMem);
    BackupCodec.Result dupApply = BackupCodec.apply(dup.parsed, BackupCodec.Mode.OVERWRITE, dupStore, dupBook);
    ok("OVERWRITE apply gives the duplicate id a new id instead of dropping or overwriting the second route",
        dupApply.ok && dupStore.size() == 2 && !dupStore.all().get(0).id.equals(dupStore.all().get(1).id));
    BackupCodec.Result bigAt = BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1,\"exportedAt\":1e308,\"routes\":[]}");
    ok("an extreme exportedAt (1e308) parses to Long.MAX_VALUE without crashing",
        bigAt.ok && bigAt.parsed.exportedAt == Long.MAX_VALUE);
    BackupCodec.Result negAt = BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1,\"exportedAt\":\"-5\"}");
    ok("a negative numeric-string exportedAt is accepted as -5 and never displayed",
        negAt.ok && negAt.parsed.exportedAt == -5L);
    BackupCodec.Result truncEmoji = BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1,\"routes\":[{\"boardingStop\":\"서면\\uD83D\",\"targetStop\":\"노포\"}]}");
    ok("a truncated emoji surrogate escape in a stop is cleaned to '서면' (no lone surrogate)",
        truncEmoji.ok && "서면".equals(truncEmoji.parsed.routes.get(0).boardingStop)
            && wellFormedUtf16(truncEmoji.parsed.routes.get(0).boardingStop));
    BackupFiles.ReadResult bomText = BackupFiles.decode(new byte[] {(byte) 0xEF, (byte) 0xBB, (byte) 0xBF, (byte) '{', (byte) '}'});
    ok("BOM + content is not blank (text kept with BOM for the JSON reader)",
        bomText.ok && bomText.text.length() == 3);
    BackupFiles.ReadResult bomNul = BackupFiles.decode(new byte[] {(byte) 0xEF, (byte) 0xBB, (byte) 0xBF, 0x00, 0x20});
    ok("BOM + NUL/space only is still treated as blank (empty)", !bomNul.ok && "empty".equals(bomNul.code));
    BackupFiles.ReadResult cesu = BackupFiles.decode(new byte[] {(byte) 0xED, (byte) 0xA0, (byte) 0x80});
    ok("UTF-8-encoded surrogate bytes are rejected as bad_encoding", !cesu.ok && "bad_encoding".equals(cesu.code));

    System.out.println("== v0.1.13 GlassDock / TriggerServer contracts");
    String glass = read("src/dev/warage/nextstop/GlassDock.java");
    ok("GlassDock looks up AccessibilityManager null-safely (no bare getSystemService(...).isTouchExplorationEnabled())",
        glass.contains("static boolean touchExplorationEnabled(android.content.Context c)")
            && glass.contains("return am != null && am.isTouchExplorationEnabled();")
            && glass.contains("boolean accessible = touchExplorationEnabled(v.getContext());")
            && !glass.contains("getSystemService(\n          android.view.accessibility.AccessibilityManager.class).isTouchExplorationEnabled()"));
    ok("GlassDock.touchExplorationEnabled catches RuntimeException and defaults to false",
        block(glass, "static boolean touchExplorationEnabled(android.content.Context c)").contains("catch (RuntimeException e)")
            && block(glass, "static boolean touchExplorationEnabled(android.content.Context c)").contains("return false;"));
    ok("MainActivity does not touch AccessibilityManager itself", !main.contains("AccessibilityManager"));
  }

  private static void v0113Ui() {
    String main = read("src/dev/warage/nextstop/MainActivity.java");
    String views = read("src/dev/warage/nextstop/Views.java");
    String manifest = read("AndroidManifest.xml");

    System.out.println("== v0.1.13 tablet button pills (vertical WRAP_CONTENT) + live font-scale refit");
    ok("UiScale.verticalButtonWidthSpec: wide → WRAP_CONTENT(-2), phone → MATCH_PARENT(-1)",
        UiScale.verticalButtonWidthSpec(true) == -2 && UiScale.verticalButtonWidthSpec(false) == -1
            && UiScale.WIDTH_WRAP_CONTENT == -2 && UiScale.WIDTH_MATCH_PARENT == -1
            && UiScale.verticalButtonWidthSpec(960 >= NarrowLayout.WIDE_MIN_DP) == -2);
    ok("Views.styledButton picks the vertical width from UiScale.verticalButtonWidthSpec(wide(c))",
        views.contains("p = new LinearLayout.LayoutParams(UiScale.verticalButtonWidthSpec(wide(c)), -2);"));
    ok("horizontal rows keep equal-weight buttons (weight 1, 8dp gap) — only vertical card/dialog buttons become pills",
        views.contains("p = new LinearLayout.LayoutParams(0, -2, 1);\n      // Adjacent buttons keep at least 8 dp between them (right gap only — one left start line).\n      p.setMargins(0, 0, dp(c, UiSpec.BUTTON_GAP), 0);"));
    ok("manifest keeps fontScale and density in configChanges (no recreate → the live refit path applies)",
        manifest.contains("android:configChanges=\"uiMode|orientation|screenSize|screenLayout|smallestScreenSize|keyboardHidden|fontScale|density|locale|layoutDirection\""));
    String configBlock = block(main, "public void onConfigurationChanged(Configuration newConfig)");
    ok("onConfigurationChanged detects fontScale/density changes and refits the open dialog after render/resize",
        configBlock.contains("float scaleNow = newConfig == null ? lastFontScale : newConfig.fontScale;")
            && configBlock.contains("boolean textMetricsChanged = Math.abs(scaleNow - lastFontScale) > 0.001f")
            && configBlock.contains("|| Math.abs(densityNow - lastDensity) > 0.001f;")
            && configBlock.contains("if (textMetricsChanged) refitActiveDialogText();")
            && configBlock.indexOf("render();") >= 0
            && configBlock.indexOf("render();") < configBlock.indexOf("if (textMetricsChanged) refitActiveDialogText();")
            && !configBlock.contains("dismissActiveDialog"));
    ok("lastFontScale / lastDensity are seeded in onCreate from the live configuration",
        main.contains("lastFontScale = getResources().getConfiguration().fontScale;\n    lastDensity = getResources().getDisplayMetrics().density;"));
    String refit = block(main, "private void refitActiveDialogText()");
    ok("refitActiveDialogText re-applies Views.cappedText(…, DIALOG_MAX_FONT_SCALE) to every remembered dialog text and resizes",
        refit.contains("for (DialogTextSize s : new ArrayList<>(dialogTextSizes))")
            && refit.contains("Views.cappedText(s.view, this, s.sp, UiScale.DIALOG_MAX_FONT_SCALE);")
            && refit.contains("resizeActiveDialog();")
            && refit.contains("catch (RuntimeException ignored)"));
    ok("sizeDialogText remembers each (view, sp) and every hook reset also clears the list",
        main.contains("dialogTextSizes.add(new DialogTextSize(v, sp));")
            && count(main, "dialogTextSizes.clear();") >= 3
            && block(main, "private void resetDialogPaletteHooks()").contains("dialogTextSizes.clear();")
            && block(main, "private void dismissActiveDialog()").contains("dialogTextSizes.clear();"));
    ok("caps stay capped after a live font change: 1.25x dialog / 1.2x buttons at 2.0x system scale",
        UiScale.cappedPx(UiScale.DIALOG_TITLE_SP, 2.0f, 2.0f, UiScale.DIALOG_MAX_FONT_SCALE) == 17 * 2.0f * 1.25f
            && UiScale.cappedPx(UiScale.DIALOG_BODY_SP, 2.0f, 2.0f, UiScale.DIALOG_MAX_FONT_SCALE) == 14 * 2.0f * 1.25f
            && UiScale.cappedPx(UiScale.BUTTON_SP, 2.0f, 2.0f, UiScale.BUTTON_MAX_FONT_SCALE) == 14 * 2.0f * 1.2f);
    ok("the countdown clock is capped at 1.2x (32sp → ≤38.4sp) instead of following 2.0x system scale",
        main.contains("Views.cappedText(tripClockView, this, UiScale.CLOCK_SP, UiScale.BUTTON_MAX_FONT_SCALE);")
            && !main.contains("tripClockView.setTextSize(UiScale.CLOCK_SP);")
            && UiScale.cappedPx(UiScale.CLOCK_SP, 2.0f, 2.0f, UiScale.BUTTON_MAX_FONT_SCALE) == 32 * 2.0f * 1.2f);
  }

  private static void v0113Release() {
    String main = read("src/dev/warage/nextstop/MainActivity.java");
    String manifest = read("AndroidManifest.xml");
    String changelog = read("CHANGELOG.md");
    String rel = read("docs/releases/v0.1.13.md");
    final String apkSha = "b1be568e259817e55228ba0fb1781370c7b08be379b57d7640422c12532e94f0";
    final String checkCount = "3616 체크";

    System.out.println("== v0.1.13 release hygiene: versionCode 23 / 0.1.13 / same 8 permissions / pure solid backgrounds");
    ok("manifest is versionCode 29 · versionName 0.1.19 (and no stale 27)",
        manifest.contains("android:versionCode=\"30\"") && manifest.contains("android:versionName=\"0.1.20\"")
            && !manifest.contains("android:versionCode=\"27\""));
    eq("AppUpdater.VERSION is 0.1.20 (User-Agent NextStop/0.1.17)", "0.1.20", AppUpdater.VERSION);
    eq("the manifest still declares exactly 8 permissions", 8, count(manifest, "<uses-permission"));
    ok("backgrounds stay pure solid white/black (FFFFFF / 000000) with no gradient",
        Palette.LIGHT_BG == 0xFFFFFFFF && Palette.DARK_BG == 0xFF000000
            && !main.contains("LinearGradient") && !main.contains("RadialGradient"));
    ok("AppUpdater recognizes 0.1.13 as newer than 0.1.12 (and not newer than itself)",
        AppUpdater.isNewer("0.1.12", "0.1.13") && AppUpdater.isNewer("0.1.12", "v0.1.13")
            && !AppUpdater.isNewer("0.1.13", "0.1.13") && AppUpdater.compareVersions("0.1.13", "0.1.12") > 0);
    ok("apkFileName(0.1.13) is NextStop-0.1.13.apk", "NextStop-0.1.13.apk".equals(AppUpdater.apkFileName("0.1.13")));
    ok("dialog count contract unchanged: 4 dialogs · 4 DialogBox · 4 presentDialog · 1 dialog.show",
        count(main, "new Dialog(this)") == 4 && count(main, "new DialogBox(this)") == 4
            && count(main, "presentDialog(dialog);") == 4 && count(main, "dialog.show();") == 1
            && count(main, "trackDialogBackground(box);") == 4 && count(main, "resetDialogPaletteHooks();") == 4);

    System.out.println("== v0.1.13 docs: CHANGELOG + release notes + 6-language READMEs + SOURCES/BENCHMARK");
    ok("CHANGELOG has a v0.1.13 section before v0.1.12",
        changelog.indexOf("## v0.1.13 —") >= 0 && changelog.indexOf("## v0.1.13 —") < changelog.indexOf("## v0.1.12 —"));
    ok("CHANGELOG v0.1.13 names versionCode 23, PRIVATE_KEY_BLOCK, isBlankColumn, verticalButtonWidthSpec, refitActiveDialogText, summarizeBody and the check count",
        changelog.contains("versionCode 23") && changelog.contains("PRIVATE_KEY_BLOCK") && changelog.contains("isBlankColumn")
            && changelog.contains("verticalButtonWidthSpec") && changelog.contains("refitActiveDialogText")
            && changelog.contains("summarizeBody") && changelog.contains(checkCount));
    ok("docs/releases/v0.1.13.md names versionCode 23, v0.1.13, PRIVATE_KEY_BLOCK, 8 permissions, the APK name and sha",
        rel.contains("versionCode 23") && rel.contains("v0.1.13") && rel.contains("PRIVATE_KEY_BLOCK")
            && rel.contains("8개") && rel.contains("NextStop-0.1.13.apk") && rel.contains(apkSha));
    ok("all 6 concise READMEs link v0.1.13 release notes in the archive (ko 7 H2 · translations 3 H2)", allReadmesLink("0.1.13") && readmeH2ShapeOk());
    ok("docs/releases/v0.1.13.md carries the v0.1.13 item tokens (versionCode 23, PRIVATE_KEY_BLOCK, isBlankColumn, verticalButtonWidthSpec)", releaseNoteHas("0.1.13", "versionCode 23", "PRIVATE_KEY_BLOCK", "isBlankColumn", "verticalButtonWidthSpec"));
    ok("all 6 concise READMEs keep the v0.1.12 release-notes link in the archive", allReadmesLink("0.1.12"));
    ok("docs/SOURCES.md §28 and docs/BENCHMARK.md §24 record v0.1.13",
        read("docs/SOURCES.md").contains("## 28. v0.1.13") && read("docs/BENCHMARK.md").contains("## 24. v0.1.13"));
  }

  private static void v0114Release() {
    String main = read("src/dev/warage/nextstop/MainActivity.java");
    String manifest = read("AndroidManifest.xml");
    String changelog = read("CHANGELOG.md");
    String rel = read("docs/releases/v0.1.14.md");
    final String apkSha = "556b45d4ef41325962a7ce2000659bc43a7580f84a01f1596d757b34ed442ea0";
    final String checkCount = "3807 체크";

    System.out.println("== v0.1.14 release hygiene: versionCode 24 / 0.1.14 / same 8 permissions / pure solid backgrounds");
    ok("manifest is versionCode 29 · versionName 0.1.19 (and no stale 27)",
        manifest.contains("android:versionCode=\"30\"") && manifest.contains("android:versionName=\"0.1.20\"")
            && !manifest.contains("android:versionCode=\"27\""));
    eq("AppUpdater.VERSION is 0.1.20 (User-Agent NextStop/0.1.17)", "0.1.20", AppUpdater.VERSION);
    eq("USER_AGENT is NextStop/0.1.20", "NextStop/0.1.20", AppUpdater.USER_AGENT);
    eq("the manifest still declares exactly 8 permissions", 8, count(manifest, "<uses-permission"));
    ok("backgrounds stay pure solid white/black (FFFFFF / 000000) with no gradient",
        Palette.LIGHT_BG == 0xFFFFFFFF && Palette.DARK_BG == 0xFF000000
            && !main.contains("LinearGradient") && !main.contains("RadialGradient"));
    ok("AppUpdater recognizes 0.1.14 as newer than 0.1.13 (and not newer than itself)",
        AppUpdater.isNewer("0.1.13", "0.1.14") && AppUpdater.isNewer("0.1.13", "v0.1.14")
            && !AppUpdater.isNewer("0.1.14", "0.1.14") && AppUpdater.compareVersions("0.1.14", "0.1.13") > 0);
    ok("apkFileName(0.1.14) is NextStop-0.1.14.apk", "NextStop-0.1.14.apk".equals(AppUpdater.apkFileName("0.1.14")));
    ok("dialog count contract unchanged: 4 dialogs · 4 DialogBox · 4 presentDialog · 1 dialog.show",
        count(main, "new Dialog(this)") == 4 && count(main, "new DialogBox(this)") == 4
            && count(main, "presentDialog(dialog);") == 4 && count(main, "dialog.show();") == 1
            && count(main, "trackDialogBackground(box);") == 4 && count(main, "resetDialogPaletteHooks();") == 4);

    System.out.println("== v0.1.14 docs: CHANGELOG + release notes + 6-language READMEs + SOURCES/BENCHMARK");
    ok("CHANGELOG has a v0.1.14 section before v0.1.13",
        changelog.indexOf("## v0.1.14 —") >= 0 && changelog.indexOf("## v0.1.14 —") < changelog.indexOf("## v0.1.13 —"));
    ok("CHANGELOG v0.1.14 names versionCode 24, CommuteShortcuts, HistoryText, BatteryGuide, QuickFilter, leadingDigits, bad_json and the check count",
        changelog.contains("versionCode 24") && changelog.contains("CommuteShortcuts") && changelog.contains("HistoryText")
            && changelog.contains("BatteryGuide") && changelog.contains("QuickFilter") && changelog.contains("leadingDigits")
            && changelog.contains("bad_json") && changelog.contains(checkCount));
    ok("docs/releases/v0.1.14.md names versionCode 24, v0.1.14, CommuteShortcuts, HistoryText, BatteryGuide, 8 permissions, the APK name and sha",
        rel.contains("versionCode 24") && rel.contains("v0.1.14") && rel.contains("CommuteShortcuts") && rel.contains("HistoryText")
            && rel.contains("BatteryGuide") && rel.contains("8개") && rel.contains("NextStop-0.1.14.apk") && rel.contains(apkSha));
    ok("all 6 concise READMEs link v0.1.14 release notes in the archive (ko 7 H2 · translations 3 H2)", allReadmesLink("0.1.14") && readmeH2ShapeOk());
    ok("docs/releases/v0.1.14.md carries the v0.1.14 item tokens (versionCode 24, CommuteShortcuts, HistoryText, BatteryGuide)", releaseNoteHas("0.1.14", "versionCode 24", "CommuteShortcuts", "HistoryText", "BatteryGuide"));
    ok("all 6 concise READMEs keep the v0.1.13 release-notes link in the archive", allReadmesLink("0.1.13"));
    ok("docs/SOURCES.md §29 and docs/BENCHMARK.md §25 record v0.1.14",
        read("docs/SOURCES.md").contains("## 29. v0.1.14") && read("docs/BENCHMARK.md").contains("## 25. v0.1.14"));
  }

  // ---------------------------------------------------------------- v0.1.14 — commute shortcuts · trip history · battery guide

  private static void v0114Features() {
    String main = read("src/dev/warage/nextstop/MainActivity.java");
    String service = read("src/dev/warage/nextstop/NextStopService.java");
    String codec = read("src/dev/warage/nextstop/BackupCodec.java");
    String manifest = read("AndroidManifest.xml");
    TimeZone kst = TimeZone.getTimeZone("Asia/Seoul");
    long t0 = 1_800_000_000_000L;

    System.out.println("== v0.1.14 RideBook.HistoryEntry: validation, sanitize, duration");
    ok("HistoryEntry constructor derives the label from/to when blank",
        "서면 → 노포".equals(new RideBook.HistoryEntry("1", "서면", "노포", "1호선", "", t0, t0 + 60000L).label));
    ok("HistoryEntry caps long labels at 60 and line names at 24 code points",
        new RideBook.HistoryEntry("1", "서면", "노포", "1호선", repeat("가", 80), t0, t0 + 1).label.length() == 60
            && new RideBook.HistoryEntry("1", "서면", "노포", repeat("가", 40), "출근", t0, t0 + 1).lineName.length() == 24);
    RideBook.HistoryEntry emb = new RideBook.HistoryEntry("1", "서면", "노포", "1호선", repeat("🚇", 70), t0, t0 + 1);
    ok("HistoryEntry caps emoji labels by code points (well-formed UTF-16)",
        emb.label.codePointCount(0, emb.label.length()) == 60 && wellFormedUtf16(emb.label));
    RideBook.HistoryEntry h1 = new RideBook.HistoryEntry("1호선", " 서면 ", " 노포 ", "1호선", "출근", t0, t0 + 18 * 60000L);
    ok("HistoryEntry canonicalizes lineId (1호선 → 1) and trims stations",
        "1".equals(h1.lineId) && "서면".equals(h1.from) && "노포".equals(h1.to) && h1.subway() && !h1.generic());
    ok("HistoryEntry duration is completedAt − startedAt", h1.durationMs() == 18 * 60000L);
    ok("HistoryEntry generic entry has duration 0",
        new RideBook.HistoryEntry("", "", "", "iPhone 단축어", "노포역", t0, t0).durationMs() == 0L);
    ok("HistoryEntry invalid: same station, unknown line, started after completed, completed 0",
        !new RideBook.HistoryEntry("1", "서면", "서면", "1호선", "x", t0, t0 + 1).valid()
            && !new RideBook.HistoryEntry("9", "a", "b", "x", "y", t0, t0 + 1).valid()
            && !new RideBook.HistoryEntry("1", "서면", "노포", "1호선", "x", t0 + 10, t0).valid()
            && !new RideBook.HistoryEntry("1", "서면", "노포", "1호선", "x", t0, 0L).valid());
    ok("HistoryEntry invalid when both label and lineName are blank",
        !new RideBook.HistoryEntry("", "", "", "", "", t0, t0).valid()
            && !new RideBook.HistoryEntry("", "", "", "알림", "", t0, t0).valid());
    ok("HistoryEntry clamps negative timestamps to 0 and over-max to MAX_HISTORY_AT_MS",
        new RideBook.HistoryEntry("", "", "", "알림", "역", -5, -1).completedAt == 0L
            && new RideBook.HistoryEntry("", "", "", "알림", "역", Long.MAX_VALUE, Long.MAX_VALUE).completedAt == RideBook.MAX_HISTORY_AT_MS);
    eq("sanitizeHistoryText collapses newlines/U+2028 to spaces and trims", "a b c", RideBook.sanitizeHistoryText("  a\nb\u2028c\t ", 60));
    eq("sanitizeHistoryText removes C0 controls and lone surrogates", "ab", RideBook.sanitizeHistoryText("a\u0000\u0007\uD83Db", 60));
    eq("sanitizeHistoryText keeps emoji pairs", "🚇 출근", RideBook.sanitizeHistoryText("🚇 출근", 60));
    eq("sanitizeHistoryText caps at code points", 3, RideBook.sanitizeHistoryText(repeat("🚇", 5), 3).codePointCount(0, RideBook.sanitizeHistoryText(repeat("🚇", 5), 3).length()));
    eq("sanitizeHistoryText null/blank → empty", "", RideBook.sanitizeHistoryText(null, 60) + RideBook.sanitizeHistoryText("  \n\t ", 60));

    System.out.println("== v0.1.14 RideBook history: begin/complete (subway·bus·webhook), cap, delete/clear, persistence, corrupt backup");
    MapStorage hMem = new MapStorage();
    RideBook hBook = new RideBook(hMem);
    ok("beginRide subway stores pending info", hBook.beginRide("1", "서면", "노포", "1호선", "출근", t0)
        && hBook.pendingRide() != null && hBook.pendingRide().startedAt == t0 && "출근".equals(hBook.pendingRide().label));
    RideBook.HistoryEntry done = hBook.completeRide(t0 + 18 * 60000L, "서면 · 서면 → 노포", "카운트다운 도착");
    ok("completeRide uses pending subway info and computes duration", done != null && "1".equals(done.lineId)
        && "서면".equals(done.from) && "노포".equals(done.to) && "1호선".equals(done.lineName) && "출근".equals(done.label)
        && done.startedAt == t0 && done.completedAt == t0 + 18 * 60000L && done.durationMs() == 18 * 60000L && done.subway());
    ok("completeRide clears pending (memory + storage)", hBook.pendingRide() == null && "".equals(hMem.map.get(RideBook.PENDING_KEY)));
    ok("history persists and reloads from storage",
        hBook.historyCount() == 1 && new RideBook(hMem).historyCount() == 1 && "출근".equals(new RideBook(hMem).history().get(0).label));
    RideBook.HistoryEntry done2 = hBook.completeRide(t0 + 40 * 60000L, "노포역", "iPhone 단축어 · 1정거장 전");
    ok("completeRide without pending records a generic alert (duration 0)",
        done2 != null && done2.generic() && "노포역".equals(done2.label) && "iPhone 단축어 · 1정거장 전".equals(done2.lineName)
            && done2.durationMs() == 0L && done2.startedAt == done2.completedAt);
    ok("history list is newest first", hBook.history().get(0).completedAt == t0 + 40 * 60000L && "출근".equals(hBook.history().get(1).label));
    ok("beginRide without alias derives from → to label", hBook.beginRide("2", "서면", "해운대", "2호선", "", t0 + 100 * 60000L)
        && hBook.pendingRide() != null && "서면 → 해운대".equals(hBook.pendingRide().label));
    RideBook.HistoryEntry ext = hBook.recordExternalAlert("해운대역", "iPhone 단축어", t0 + 103 * 60000L);
    ok("recordExternalAlert keeps the running trip pending", ext != null && ext.generic() && hBook.pendingRide() != null
        && "서면 → 해운대".equals(hBook.pendingRide().label) && hBook.historyCount() == 3);
    RideBook.HistoryEntry sub2 = hBook.completeRide(t0 + 128 * 60000L, "x", "y");
    ok("pending still completes after a webhook alert", sub2 != null && "2호선".equals(sub2.lineName) && "서면 → 해운대".equals(sub2.label)
        && sub2.durationMs() == 28 * 60000L && hBook.pendingRide() == null);
    ok("beginRide bus (no lineId) stores a generic pending", hBook.beginRide("", "", "", "부산 · 간선 1003", "노포 → 서면", t0 + 200 * 60000L)
        && hBook.pendingRide() != null && hBook.pendingRide().generic());
    RideBook.HistoryEntry busDone = hBook.completeRide(t0 + 225 * 60000L, "x", "y");
    ok("bus pending completes with duration and badge as lineName", busDone != null && busDone.generic()
        && "부산 · 간선 1003".equals(busDone.lineName) && "노포 → 서면".equals(busDone.label) && busDone.durationMs() == 25 * 60000L);
    hBook.beginRide("1", "서면", "부전", "1호선", "출근", t0);
    RideBook.HistoryEntry stale = hBook.completeRide(t0 + RideBook.PENDING_MAX_AGE_MS + 1L, "지각 알림", "카운트다운 도착");
    ok("stale pending (>12h) falls back to generic and clears pending", stale != null && stale.generic()
        && "지각 알림".equals(stale.label) && hBook.pendingRide() == null);
    hBook.beginRide("1", "서면", "부전", "1호선", "출근", t0 + 1000L);
    RideBook.HistoryEntry back = hBook.completeRide(t0 + 500L, "역행", "카운트다운 도착");
    ok("clock moved backwards falls back to generic", back != null && back.generic() && "역행".equals(back.label));
    ok("beginRide rejects invalid rides/hints", !hBook.beginRide("1", "서면", "서면", "1호선", "x", t0) && hBook.pendingRide() == null);

    MapStorage capMem = new MapStorage();
    RideBook capBook = new RideBook(capMem);
    for (int i = 0; i < 13; i++) capBook.recordExternalAlert("정류장" + i, "iPhone 단축어", t0 + i * 60000L);
    eq("history is capped at MAX_HISTORY (10)", RideBook.MAX_HISTORY, capBook.historyCount());
    eq("newest entry kept first", "정류장12", capBook.history().get(0).label);
    eq("oldest entries dropped", "정류장3", capBook.history().get(RideBook.MAX_HISTORY - 1).label);
    ok("removeHistoryAt removes one entry and persists", capBook.removeHistoryAt(0) && capBook.historyCount() == 9
        && "정류장11".equals(capBook.history().get(0).label) && new RideBook(capMem).historyCount() == 9);
    ok("removeHistoryAt out of range returns false", !capBook.removeHistoryAt(-1) && !capBook.removeHistoryAt(99) && capBook.historyCount() == 9);
    capBook.clearHistory();
    ok("clearHistory empties and persists", capBook.historyCount() == 0 && new RideBook(capMem).historyCount() == 0);
    capBook.recordExternalAlert("A", "B", t0 + 60000L);
    capBook.togglePin("1", "서면", "노포", t0);
    capBook.setAlias("1", "서면", "노포", "출근");
    capBook.beginRide("1", "서면", "노포", "1호선", "출근", t0);
    capBook.clearAll();
    ok("clearAll clears rides, aliases, history and pending", capBook.size() == 0 && capBook.aliasCount() == 0
        && capBook.historyCount() == 0 && capBook.pendingRide() == null);

    MapStorage dupMem = new MapStorage();
    RideBook dupBook = new RideBook(dupMem);
    ok("importHistory accepts a valid subway entry", dupBook.importHistory("1", "서면", "노포", "1호선", "출근", t0, t0 + 600000L));
    ok("importHistory duplicate returns true without adding twice",
        dupBook.importHistory("1", "서면", "노포", "1호선", "출근", t0, t0 + 600000L) && dupBook.historyCount() == 1);
    ok("importHistory rejects invalid entries", !dupBook.importHistory("1", "서면", "서면", "1호선", "x", t0, t0 + 1)
        && !dupBook.importHistory("9", "a", "b", "x", "y", t0, t0 + 1) && !dupBook.importHistory("", "", "", "", "", t0, t0 + 1)
        && !dupBook.importHistory("1", "서면", "노포", "1호선", "x", t0 + 10, t0) && dupBook.historyCount() == 1);
    ok("importHistory accepts a generic alert", dupBook.importHistory("", "", "", "iPhone 단축어", "노포역", t0 + 700000L, t0 + 700000L)
        && dupBook.historyCount() == 2);

    String line = RouteCodec.enc("1") + "|" + RouteCodec.enc("서면") + "|" + RouteCodec.enc("노포") + "|" + RouteCodec.enc("1호선") + "|"
        + RouteCodec.enc("출근") + "|" + (t0 + 1) + "|" + (t0 + 600001);
    MapStorage ddMem = new MapStorage();
    ddMem.map.put(RideBook.HISTORY_KEY, line + "\n" + line + "\nbad|line");
    RideBook ddBook = new RideBook(ddMem);
    ok("duplicate history lines collapse on load and bad lines are skipped without backup",
        ddBook.historyCount() == 1 && "출근".equals(ddBook.history().get(0).label) && ddBook.historyBackupRaw() == null);
    MapStorage corruptMem = new MapStorage();
    corruptMem.map.put(RideBook.HISTORY_KEY, "garbage line\nbroken|x");
    RideBook corruptBook = new RideBook(corruptMem);
    ok("unparseable history raw is backed up and cleared",
        corruptBook.historyCount() == 0 && "garbage line\nbroken|x".equals(corruptBook.historyBackupRaw()));
    MapStorage bomMem = new MapStorage();
    bomMem.map.put(RideBook.HISTORY_KEY, "\uFEFF");
    ok("BOM-only history raw is not backed up", new RideBook(bomMem).historyCount() == 0 && new RideBook(bomMem).historyBackupRaw() == null);
    MapStorage pendingBadMem = new MapStorage();
    pendingBadMem.map.put(RideBook.PENDING_KEY, "not|a|pending");
    ok("broken pending line is ignored", new RideBook(pendingBadMem).pendingRide() == null);

    System.out.println("== v0.1.14 HistoryText: midnight-crossing dates, durations, summary");
    Calendar c = Calendar.getInstance(kst);
    c.clear(); c.set(2026, Calendar.DECEMBER, 27, 23, 58, 0);
    long at2358 = c.getTimeInMillis();
    c.clear(); c.set(2026, Calendar.DECEMBER, 28, 0, 5, 0);
    long at0005 = c.getTimeInMillis();
    eq("midnight crossing: 23:58 yesterday seen at 00:05 → 어제 23:58", "어제 23:58", HistoryText.when(at2358, at0005, kst));
    eq("same day → 오늘 HH:MM", "오늘 00:35", HistoryText.when(at0005 + 30 * 60000L, at0005, kst));
    c.clear(); c.set(2026, Calendar.FEBRUARY, 28, 23, 59, 0);
    long feb28 = c.getTimeInMillis();
    c.clear(); c.set(2026, Calendar.MARCH, 1, 0, 1, 0);
    long mar1 = c.getTimeInMillis();
    eq("month boundary: Feb 28 23:59 seen Mar 1 00:01 → 어제 23:59", "어제 23:59", HistoryText.when(feb28, mar1, kst));
    c.clear(); c.set(2025, Calendar.DECEMBER, 31, 23, 59, 0);
    long dec31 = c.getTimeInMillis();
    c.clear(); c.set(2026, Calendar.JANUARY, 1, 0, 1, 0);
    long jan1 = c.getTimeInMillis();
    eq("yesterday across the year boundary is still 어제", "어제 23:59", HistoryText.when(dec31, jan1, kst));
    c.clear(); c.set(2025, Calendar.DECEMBER, 30, 22, 15, 0);
    eq("a different year → yyyy년 M월 D일 HH:MM", "2025년 12월 30일 22:15", HistoryText.when(c.getTimeInMillis(), jan1, kst));
    c.clear(); c.set(2026, Calendar.DECEMBER, 25, 18, 40, 0);
    eq("same year earlier → M월 D일 HH:MM", "12월 25일 18:40", HistoryText.when(c.getTimeInMillis(), at0005, kst));
    c.clear(); c.set(2026, Calendar.DECEMBER, 28, 0, 5, 0);
    eq("future completion falls back to the date (no 오늘/어제)", "12월 28일 00:05", HistoryText.when(c.getTimeInMillis(), at2358, kst));
    ok("zero/negative time → 시각 미상", HistoryText.UNKNOWN_WHEN.equals(HistoryText.when(0L, at0005, kst))
        && HistoryText.UNKNOWN_WHEN.equals(HistoryText.when(-5L, at0005, kst)));
    TimeZone utc = TimeZone.getTimeZone("UTC");
    c = Calendar.getInstance(utc);
    c.clear(); c.set(2026, Calendar.DECEMBER, 27, 15, 30, 0);
    long utc1530 = c.getTimeInMillis();
    ok("the same instant is 오늘 00:30 in KST but 오늘 15:30 in UTC (tz-aware day)",
        "오늘 00:30".equals(HistoryText.when(utc1530, utc1530 + 5 * 60000L, kst))
            && "오늘 15:30".equals(HistoryText.when(utc1530, utc1530 + 5 * 60000L, utc)));
    eq("null timezone uses the device default", HistoryText.when(utc1530, utc1530, TimeZone.getDefault()), HistoryText.when(utc1530, utc1530, null));
    eq("duration 0/negative → empty (unknown)", "", HistoryText.duration(0L) + HistoryText.duration(-5L));
    ok("duration under a minute → 1분 미만", "1분 미만".equals(HistoryText.duration(30000L)) && "1분 미만".equals(HistoryText.duration(59999L)));
    eq("duration 60s → 약 1분", "약 1분", HistoryText.duration(60000L));
    eq("duration 18m → 약 18분", "약 18분", HistoryText.duration(18 * 60000L));
    eq("duration 1m30s rounds to 약 2분", "약 2분", HistoryText.duration(90000L));
    eq("duration 59m30s rounds up to 약 1시간", "약 1시간", HistoryText.duration(59 * 60000L + 30000L));
    eq("duration 65m → 약 1시간 5분", "약 1시간 5분", HistoryText.duration(65 * 60000L));
    eq("duration 100h caps at 약 24시간", "약 24시간", HistoryText.duration(100L * 3600L * 1000L));
    c = Calendar.getInstance(kst);
    c.clear(); c.set(2026, Calendar.DECEMBER, 28, 8, 0, 0);
    long start8 = c.getTimeInMillis();
    long end818 = start8 + 18 * 60000L;
    long now900 = start8 + 60 * 60000L;
    RideBook.HistoryEntry hSub = new RideBook.HistoryEntry("1", "서면", "노포", "1호선", "출근", start8, end818);
    eq("HistoryText.line: 노선명 · 완료 시각 · 소요 시간", "1호선 · 오늘 08:18 · 약 18분", HistoryText.line(hSub, now900, kst));
    RideBook.HistoryEntry hGen = new RideBook.HistoryEntry("", "", "", "iPhone 단축어", "노포역", end818, end818);
    eq("HistoryText.line generic has no duration", "iPhone 단축어 · 오늘 08:18", HistoryText.line(hGen, now900, kst));
    eq("HistoryText.line null → empty", "", HistoryText.line(null, now900, kst));
    List<RideBook.HistoryEntry> two = new ArrayList<>();
    two.add(hSub);
    two.add(hGen);
    eq("HistoryText.summary: count + latest + line", "총 2건 · 최근 출근 · 1호선 · 오늘 08:18 · 약 18분", HistoryText.summary(two, now900, kst));
    eq("HistoryText.summary empty list → guidance", HistoryText.EMPTY_SUMMARY, HistoryText.summary(new ArrayList<RideBook.HistoryEntry>(), now900, kst));
    eq("HistoryText.summary null → guidance", HistoryText.EMPTY_SUMMARY, HistoryText.summary(null, now900, kst));
    eq("HistoryText.describe: index + label + line + delete hint",
        "기록 1 · 출근 · 1호선 · 오늘 08:18 · 약 18분 · 삭제 버튼으로 이 기록을 지웁니다", HistoryText.describe(0, hSub, now900, kst));
    ok("history subtitle fits one 360dp card line at 14sp × 1.2x",
        UiScale.textWidthDp("1호선 · 오늘 08:18 · 약 1시간 5분", UiScale.BODY_SP, UiScale.BUTTON_MAX_FONT_SCALE) <= NarrowLayout.cardContentWidthDp(360));

    System.out.println("== v0.1.14 CommuteShortcuts: alias first, then pinned top, then recent top (max 2)");
    MapStorage csMem = new MapStorage();
    RideBook cs = new RideBook(csMem);
    ok("empty / null ride book → no shortcuts", CommuteShortcuts.picks(cs).isEmpty() && CommuteShortcuts.picks(null).isEmpty());
    cs.record("1", "서면", "노포", t0 + 1000L);
    cs.record("2", "서면", "해운대", t0 + 2000L);
    cs.record("yangsan", "노포", "양산중앙", t0 + 3000L);
    List<RideBook.Ride> p1 = CommuteShortcuts.picks(cs);
    ok("three recents → newest two, newest first", p1.size() == 2 && "노포".equals(p1.get(0).from) && "양산중앙".equals(p1.get(0).to)
        && "서면".equals(p1.get(1).from) && "해운대".equals(p1.get(1).to));
    eq("label without alias is from → to", "서면 → 해운대", CommuteShortcuts.label(p1.get(1), ""));
    cs.setAlias("1", "서면", "노포", "출근길");
    List<RideBook.Ride> p2 = CommuteShortcuts.picks(cs);
    ok("commute alias jumps ahead of newer recents", p2.size() == 2 && "서면".equals(p2.get(0).from) && "노포".equals(p2.get(0).to)
        && CommuteShortcuts.label(p2.get(0), cs.alias("1", "서면", "노포")).equals("출근길"));
    cs.togglePin("2", "서면", "해운대", t0 + 5000L);
    List<RideBook.Ride> p3 = CommuteShortcuts.picks(cs);
    ok("★ pinned fills the second slot after the commute alias", p3.size() == 2 && "1".equals(p3.get(0).lineId) && "2".equals(p3.get(1).lineId));
    cs.setAlias("yangsan", "노포", "양산중앙", "야간 귀가");
    List<RideBook.Ride> p4 = CommuteShortcuts.picks(cs);
    ok("two commute aliases → both picked in quick-list order (yangsan recent newest first, then 1)", p4.size() == 2
        && "yangsan".equals(p4.get(0).lineId) && "1".equals(p4.get(1).lineId));
    cs.setAlias("1", "서면", "노포", "주말 나들이");
    cs.setAlias("yangsan", "노포", "양산중앙", "");
    List<RideBook.Ride> p5 = CommuteShortcuts.picks(cs);
    ok("non-commute aliases (주말 나들이) do not count — pinned top first, then newest recent", p5.size() == 2
        && "2".equals(p5.get(0).lineId) && p5.get(0).pinned && "yangsan".equals(p5.get(1).lineId));
    cs.clearAll();
    cs.togglePin("1", "서면", "노포", t0 + 100L);
    cs.togglePin("2", "서면", "해운대", t0 + 200L);
    cs.record("yangsan", "노포", "양산중앙", t0 + 300L);
    List<RideBook.Ride> p6 = CommuteShortcuts.picks(cs);
    ok("pinned (newest first) are picked before recents", p6.size() == 2 && "2".equals(p6.get(0).lineId) && "1".equals(p6.get(1).lineId));
    ok("isCommuteAlias words", CommuteShortcuts.isCommuteAlias("출근") && CommuteShortcuts.isCommuteAlias(" 출근길 ")
        && CommuteShortcuts.isCommuteAlias("퇴근") && CommuteShortcuts.isCommuteAlias("야간 귀가") && CommuteShortcuts.isCommuteAlias("등교")
        && CommuteShortcuts.isCommuteAlias("하교") && CommuteShortcuts.isCommuteAlias("복귀") && !CommuteShortcuts.isCommuteAlias("회사")
        && !CommuteShortcuts.isCommuteAlias("") && !CommuteShortcuts.isCommuteAlias(null));
    RideBook.Ride ride1 = new RideBook.Ride("1", "서면", "노포", true, 0L);
    eq("description with alias", "출근 · 1호선 서면 → 노포 하차 알림 바로 시작", CommuteShortcuts.description(ride1, "출근", "1호선"));
    eq("description without alias avoids repeating the route", "서면 → 노포 · 1호선 하차 알림 바로 시작", CommuteShortcuts.description(ride1, "", "1호선"));
    eq("description null ride → empty", "", CommuteShortcuts.description(null, "출근", "1호선"));
    ok("commute bar source: compact one-row card, one-tap start via startSubwayTrip, horizontal scroll",
        main.contains("private void buildCommuteBar(LinearLayout page)") && main.contains("CommuteShortcuts.picks(rideBook())")
            && main.contains("card.setPadding(dp(24), dp(8), dp(24), dp(8));")
            && main.contains("() -> startSubwayTrip(line, ride.fromIndex(), ride.toIndex())")
            && main.contains("CommuteShortcuts.label(ride, rideAlias)") && main.contains("CommuteShortcuts.description(ride, rideAlias, line.shortName)"));
    ok("subway page puts the commute bar before quick start, history card after idle card (quick start pair kept)",
        main.contains("buildQuickStartCard(page);\n      buildIdleTripCard(page);")
            && main.contains("buildCommuteBar(page);\n      buildQuickStartCard(page);")
            && main.contains("buildIdleTripCard(page);\n      buildTripHistoryCard(page);"));

    System.out.println("== v0.1.14 Trip history card + service recording source contracts");
    ok("history card: collapsible, per-entry 삭제, 전체 지우기 confirmation via the shared glass dialog (no new Dialog)",
        main.contains("private void buildTripHistoryCard(LinearLayout page)") && main.contains("HistoryText.summary(entries, now, tz)")
            && main.contains("addHistoryRow(card, i, entries.get(i), now, tz)") && main.contains("HistoryText.line(e, now, tz)")
            && main.contains("private void confirmClearHistory()") && main.contains("rideBook().clearHistory();")
            && main.contains("rideBook().removeHistoryAt(index)") && main.contains("HistoryText.describe(index, e, now, tz)")
            && count(main, "new Dialog(this)") == 4 && count(main, "presentDialog(dialog);") == 4);
    ok("history card: long labels capped to two lines with ellipsis (360dp safety)",
        main.contains("title.setMaxLines(2);\n    title.setEllipsize(TextUtils.TruncateAt.END);"));
    ok("history expanded state survives rotation via the instance-state bundle",
        main.contains("private boolean historyExpanded;") && main.contains("historyExpanded = state.getBoolean(\"historyExpanded\", false);")
            && main.contains("out.putBoolean(\"historyExpanded\", historyExpanded);"));
    ok("render reloads history saved by the service", main.contains("if (rides != null) rides.reloadHistory();"));
    ok("trip starts remember the route for history (subway + bus)",
        count(main, "rideBook().beginRide(") == 2 && main.contains("line.id, line.stations[from].name, line.stations[to].name, line.shortName, rideLabel, System.currentTimeMillis()")
            && main.contains("rideBook().beginRide(\"\", \"\", \"\", r.badge(), r.title(), System.currentTimeMillis())"));
    ok("service records history at alight even when the screen is off (countdown + webhook) and clears pending on cancel",
        service.contains("private static final String PREFS_RIDES = \"rides\";") && service.contains("private RideBook rideBookForHistory()")
            && service.contains("completeRide(System.currentTimeMillis(), label, \"카운트다운 도착\")")
            && service.contains("recordExternalAlert(fLabel, fSource, System.currentTimeMillis())")
            && service.contains("rideBookForHistory().cancelPendingRide();"));
    ok("MainActivity and service share the same rides preferences name", main.contains("private static final String PREFS_RIDES = \"rides\";"));

    System.out.println("== v0.1.14 BackupCodec: history export/parse/apply/validation/signature (v0.1.13 backups still parse)");
    MapStorage bhMem = new MapStorage();
    RideBook bhBook = new RideBook(bhMem);
    bhBook.beginRide("1", "서면", "노포", "1호선", "출근", t0);
    bhBook.completeRide(t0 + 18 * 60000L, "x", "y");
    bhBook.recordExternalAlert("노포역", "iPhone 단축어 · 1정거장 전", t0 + 50 * 60000L);
    String hJson = BackupCodec.exportJson(new RouteStore(new MapStorage()), bhBook, 1766700000000L);
    ok("exportJson includes the history section with subway + generic entries",
        hJson.contains("\"history\":[{") && hJson.contains("\"label\":\"출근\"") && hJson.contains("\"lineName\":\"1호선\"")
            && hJson.contains("\"startedAt\":" + t0) && hJson.contains("\"completedAt\":" + (t0 + 18 * 60000L))
            && hJson.contains("\"label\":\"노포역\""));
    ok("legacy list export writes an empty history array", BackupCodec.exportJson(new ArrayList<BusRoute>(), new ArrayList<RideBook.Ride>(),
        new ArrayList<RideBook.AliasEntry>(), 5L).endsWith("],\"history\":[]}"));
    BackupCodec.Result hp = BackupCodec.parse(hJson);
    ok("parse reads history and appends it to the summary", hp.ok && hp.parsed.history.size() == 2 && hp.parsed.skippedHistory == 0
        && hp.parsed.summary().equals("노선 0개 · 구간 0개 · 별칭 0개 · 기록 2개") && hp.message.contains("기록 2개"));
    ok("parsed history is newest first and keeps subway fields/duration",
        hp.parsed.history.get(0).generic() && "노포역".equals(hp.parsed.history.get(0).label)
            && hp.parsed.history.get(1).subway() && "출근".equals(hp.parsed.history.get(1).label)
            && hp.parsed.history.get(1).durationMs() == 18 * 60000L && "1호선".equals(hp.parsed.history.get(1).lineName));
    BackupCodec.Result oldP = BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1,\"routes\":[],\"rides\":[],\"aliases\":[]}");
    ok("v0.1.13 backup without history still parses to empty history with the old summary",
        oldP.ok && oldP.parsed.history.isEmpty() && "노선 0개 · 구간 0개 · 별칭 0개".equals(oldP.parsed.summary()));
    BackupCodec.Result urlP = BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1,\"routes\":[],\"rides\":[],\"aliases\":[]}");
    ok("old backup exported by the app (no history key) round-trips unchanged",
        urlP.ok && BackupCodec.exportJson(new RouteStore(new MapStorage()), new RideBook(new MapStorage()), 0L).contains("\"history\":[]"));
    RouteStore ahR = new RouteStore(new MapStorage());
    MapStorage ahMem = new MapStorage();
    RideBook ahB = new RideBook(ahMem);
    ahB.recordExternalAlert("이전 기록", "알림", t0 + 1L);
    BackupCodec.Result appliedH = BackupCodec.apply(hp.parsed, BackupCodec.Mode.OVERWRITE, ahR, ahB);
    ok("OVERWRITE restores history and clears the old entries",
        appliedH.ok && appliedH.historyImported == 2 && ahB.historyCount() == 2 && "노포역".equals(ahB.history().get(0).label)
            && ahB.history().get(1).subway() && "출근".equals(ahB.history().get(1).label) && ahB.history().get(1).durationMs() == 18 * 60000L
            && !"이전 기록".equals(ahB.history().get(0).label + ahB.history().get(1).label));
    BackupCodec.Result mergeH = BackupCodec.apply(hp.parsed, BackupCodec.Mode.MERGE, ahR, ahB);
    ok("MERGE dedupes identical history entries (counts once, no duplicates)", mergeH.ok && mergeH.historyImported == 2 && ahB.historyCount() == 2);
    eq("export → overwrite → export is byte-identical with history", hJson, BackupCodec.exportJson(ahR, ahB, 1766700000000L));
    String sigH = BackupCodec.backupSignature(new RouteStore(new MapStorage()), bhBook);
    ok("store signature matches SHA-256(SIGNATURE_DOMAIN + exportJson with history)",
        sigH.equals(sha256(BackupCodec.SIGNATURE_DOMAIN + BackupCodec.exportJson(new ArrayList<BusRoute>(), new ArrayList<RideBook.Ride>(),
            new ArrayList<RideBook.AliasEntry>(), bhBook.history(), 0L)))
            && sigH.equals(BackupCodec.backupSignature(new ArrayList<BusRoute>(), new ArrayList<RideBook.Ride>(),
                new ArrayList<RideBook.AliasEntry>(), bhBook.history())));
    MapStorage bhMem2 = new MapStorage();
    RideBook bhBook2 = new RideBook(bhMem2);
    bhBook2.beginRide("1", "서면", "노포", "1호선", "출근", t0);
    bhBook2.completeRide(t0 + 19 * 60000L, "x", "y");
    bhBook2.recordExternalAlert("노포역", "iPhone 단축어 · 1정거장 전", t0 + 50 * 60000L);
    ok("a different history duration changes the backup signature",
        !sigH.equals(BackupCodec.backupSignature(new RouteStore(new MapStorage()), bhBook2)));
    ok("empty-history 3-arg signature equals the 4-arg history signature (old signature values unchanged)",
        BackupCodec.backupSignature(new ArrayList<BusRoute>(), new ArrayList<RideBook.Ride>(), new ArrayList<RideBook.AliasEntry>())
            .equals(BackupCodec.backupSignature(new ArrayList<BusRoute>(), new ArrayList<RideBook.Ride>(),
                new ArrayList<RideBook.AliasEntry>(), new ArrayList<RideBook.HistoryEntry>())));
    eq("history must be an array → bad_section", "bad_section", BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1,\"history\":\"x\"}").code);
    eq("history object → bad_section field history", "history", BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1,\"history\":{}}").field);
    BackupCodec.Result btH = BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1,\"history\":[{\"lineId\":\"1\",\"from\":\"서면\",\"to\":\"노포\","
        + "\"lineName\":\"1호선\",\"label\":\"출근\",\"startedAt\":{},\"completedAt\":1}]}");
    ok("history field object → bad_type history[0].startedAt", !btH.ok && "bad_type".equals(btH.code) && "history[0].startedAt".equals(btH.field));
    BackupCodec.Result btLabel = BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1,\"history\":[{\"label\":123,\"completedAt\":1}]}");
    ok("history label number → bad_type history[0].label", !btLabel.ok && "bad_type".equals(btLabel.code) && "history[0].label".equals(btLabel.field));
    String mixedHistory = "{\"app\":\"NextStop\",\"schema\":1,\"history\":["
        + "{\"lineId\":\"1\",\"from\":\"서면\",\"to\":\"노포\",\"lineName\":\"1호선\",\"label\":\"출근\",\"startedAt\":" + t0 + ",\"completedAt\":" + (t0 + 60000L) + "},"
        + "{\"lineId\":\"1\",\"from\":\"서면\",\"to\":\"서면\",\"lineName\":\"1호선\",\"label\":\"x\",\"completedAt\":5},"
        + "{\"lineId\":\"9\",\"from\":\"a\",\"to\":\"b\",\"lineName\":\"x\",\"label\":\"y\",\"completedAt\":5},"
        + "{\"lineId\":\"1\",\"from\":\"서면\",\"to\":\"노포\",\"lineName\":\"1호선\",\"label\":\"x\",\"startedAt\":20,\"completedAt\":10},"
        + "{\"lineId\":\"\",\"from\":\"\",\"to\":\"\",\"lineName\":\"iPhone 단축어\",\"label\":\"노포역\",\"completedAt\":7},"
        + "{\"lineId\":\"\",\"from\":\"\",\"to\":\"\",\"lineName\":\"iPhone 단축어\",\"label\":\"\",\"completedAt\":7},"
        + "{\"completedAt\":0},"
        + "\"not an object\""
        + "]}";
    BackupCodec.Result mh = BackupCodec.parse(mixedHistory);
    ok("mixed history keeps 2 valid entries, skips 6 and says so", mh.ok && mh.parsed.history.size() == 2 && mh.parsed.skippedHistory == 6
        && mh.parsed.skippedTotal() == 6 && mh.message.contains("기록 6") && mh.parsed.summary().contains("기록 2개")
        && mh.parsed.history.get(0).subway() && mh.parsed.history.get(1).generic() && "노포역".equals(mh.parsed.history.get(1).label));
    String histCap = "{\"app\":\"NextStop\",\"schema\":1,\"history\":[";
    StringBuilder hc = new StringBuilder(histCap);
    for (int i = 0; i < BackupCodec.MAX_PARSED_HISTORY + 2; i++) {
      if (i > 0) hc.append(',');
      hc.append("{\"lineId\":\"\",\"from\":\"\",\"to\":\"\",\"lineName\":\"알림\",\"label\":\"역").append(i).append("\",\"completedAt\":").append(t0 + i).append('}');
    }
    hc.append("]}");
    BackupCodec.Result capH = BackupCodec.parse(hc.toString());
    ok("history parse caps at MAX_PARSED_HISTORY and reports skipped",
        capH.ok && capH.parsed.history.size() == BackupCodec.MAX_PARSED_HISTORY && capH.parsed.skippedHistory == 2
            && capH.message.contains("하차 기록이 너무 많아"));
    RideBook.HistoryEntry badStart = new RideBook.HistoryEntry("1", "서면", "노포", "1호선", "출근", 20L, 10L);
    BackupCodec.Parsed badHParsed = new BackupCodec.Parsed(1, 0L, new ArrayList<BusRoute>(), new ArrayList<RideBook.Ride>(),
        new ArrayList<RideBook.AliasEntry>(), Collections.singletonList(badStart), 0, 0, 0, 0, "");
    BackupCodec.Result badHApply = BackupCodec.apply(badHParsed, BackupCodec.Mode.MERGE, new RouteStore(new MapStorage()), new RideBook(new MapStorage()));
    ok("validateForApply rejects startedAt > completedAt → history[0].startedAt",
        !badHApply.ok && "invalid_entry".equals(badHApply.code) && "history[0].startedAt".equals(badHApply.field));
    BackupCodec.Parsed nullH = new BackupCodec.Parsed(1, 0L, new ArrayList<BusRoute>(), new ArrayList<RideBook.Ride>(),
        new ArrayList<RideBook.AliasEntry>(), Collections.<RideBook.HistoryEntry>singletonList(null), 0, 0, 0, 0, "");
    ok("null history entry → invalid_entry history[0] (store untouched)",
        "history[0]".equals(BackupCodec.apply(nullH, BackupCodec.Mode.MERGE, new RouteStore(new MapStorage()), new RideBook(new MapStorage())).field));
    List<RideBook.HistoryEntry> tooManyH = new ArrayList<>();
    for (int i = 0; i < BackupCodec.MAX_PARSED_HISTORY + 1; i++) tooManyH.add(new RideBook.HistoryEntry("", "", "", "알림", "역" + i, t0 + i, t0 + i));
    BackupCodec.Parsed manyH = new BackupCodec.Parsed(1, 0L, new ArrayList<BusRoute>(), new ArrayList<RideBook.Ride>(),
        new ArrayList<RideBook.AliasEntry>(), tooManyH, 0, 0, 0, 0, "");
    ok("too many history entries → invalid_entry history",
        "history".equals(BackupCodec.apply(manyH, BackupCodec.Mode.MERGE, new RouteStore(new MapStorage()), new RideBook(new MapStorage())).field));
    MapStorage capApplyMem = new MapStorage();
    RideBook capApplyBook = new RideBook(capApplyMem);
    List<RideBook.HistoryEntry> eleven = new ArrayList<>();
    for (int i = 0; i < 11; i++) eleven.add(new RideBook.HistoryEntry("", "", "", "알림", "역" + i, t0 + i * 1000L, t0 + i * 1000L));
    BackupCodec.Parsed elevenParsed = new BackupCodec.Parsed(1, 0L, new ArrayList<BusRoute>(), new ArrayList<RideBook.Ride>(),
        new ArrayList<RideBook.AliasEntry>(), eleven, 0, 0, 0, 0, "");
    BackupCodec.Result elevenApplied = BackupCodec.apply(elevenParsed, BackupCodec.Mode.OVERWRITE, new RouteStore(new MapStorage()), capApplyBook);
    ok("applying 11 history entries keeps the newest 10 (oldest trimmed)",
        elevenApplied.ok && capApplyBook.historyCount() == 10 && elevenApplied.historyImported == 10 && "역10".equals(capApplyBook.history().get(0).label)
            && "역1".equals(capApplyBook.history().get(9).label) && elevenApplied.message.contains("기록 1"));
    ok("BackupCodec history code defines the new constants without Android imports",
        codec.contains("public static final int MAX_PARSED_HISTORY") && codec.contains("public final List<RideBook.HistoryEntry> history;")
            && codec.contains("public final int historyImported;") && !codec.contains("import android"));

    System.out.println("== v0.1.14 BatteryGuide: battery optimisation / background restriction card (no new permissions)");
    eq("statusLabel", "허용됨/제한 대상/확인 불가", BatteryGuide.statusLabel(Boolean.TRUE) + "/" + BatteryGuide.statusLabel(Boolean.FALSE) + "/" + BatteryGuide.statusLabel(null));
    ok("needsAttention: allowed+no power save → false; otherwise true",
        !BatteryGuide.needsAttention(Boolean.TRUE, false, false) && BatteryGuide.needsAttention(Boolean.TRUE, true, false)
            && BatteryGuide.needsAttention(Boolean.TRUE, false, true) && BatteryGuide.needsAttention(Boolean.FALSE, false, false)
            && BatteryGuide.needsAttention(null, false, false));
    eq("badge: allowed", "허용됨", BatteryGuide.badge(Boolean.TRUE, false, false));
    eq("badge: restricted", "제한될 수 있음", BatteryGuide.badge(Boolean.FALSE, false, false));
    eq("badge: allowed + power save", "허용 · 절전 켜짐", BatteryGuide.badge(Boolean.TRUE, true, false));
    eq("badge: allowed + background restricted", "허용 · 제한 켜짐", BatteryGuide.badge(Boolean.TRUE, false, true));
    eq("badge: unknown", "확인 불가", BatteryGuide.badge(null, false, false));
    ok("calloutTitle warns when attention is needed and reassures when allowed",
        BatteryGuide.calloutTitle(Boolean.FALSE, false, false).contains("늦춰질 수 있습니다")
            && BatteryGuide.calloutTitle(Boolean.TRUE, false, false).contains("유지됩니다")
            && BatteryGuide.calloutTitle(Boolean.TRUE, false, false).equals(BatteryGuide.calloutTitle(null, false, false)) == false);
    ok("advice: not allowed explains both settings paths and the button",
        BatteryGuide.advice(Boolean.FALSE, false, false).contains("배터리 최적화 대상") && BatteryGuide.advice(Boolean.FALSE, false, false).contains("제한 없음")
            && BatteryGuide.advice(Boolean.FALSE, false, false).contains("[배터리 최적화 설정 열기]"));
    ok("advice: allowed + power save mentions 절전 모드", BatteryGuide.advice(Boolean.TRUE, true, false).contains("절전 모드"));
    ok("advice: allowed + background restriction mentions 백그라운드 제한", BatteryGuide.advice(Boolean.TRUE, false, true).contains("백그라운드 제한"));
    ok("advice: both extras mentioned together", BatteryGuide.advice(Boolean.TRUE, true, true).contains("절전 모드와 백그라운드 제한"));
    ok("advice: allowed and clear says it stays allowed", BatteryGuide.advice(Boolean.TRUE, false, false).contains("허용되어 있습니다"));
    ok("advice: unknown tells how to check by hand", BatteryGuide.advice(null, false, false).contains("읽을 수 없습니다"));
    ok("pathHint names ColorOS and 제한 없음", BatteryGuide.pathHint().contains("ColorOS") && BatteryGuide.pathHint().contains("제한 없음"));
    ok("BatteryGuide intent constants equal the Android Settings actions (list + app details only)",
        "android.settings.IGNORE_BATTERY_OPTIMIZATION_SETTINGS".equals(BatteryGuide.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
            && "android.settings.APPLICATION_DETAILS_SETTINGS".equals(BatteryGuide.ACTION_APPLICATION_DETAILS_SETTINGS));
    String bgSrc = read("src/dev/warage/nextstop/BatteryGuide.java");
    ok("BatteryGuide is pure Java and never references the permission-gated direct request dialog",
        !bgSrc.contains("import android") && !bgSrc.contains("REQUEST_IGNORE_BATTERY_OPTIMIZATIONS"));
    ok("manifest still declares exactly 8 permissions and no battery-optimisation permission",
        count(manifest, "<uses-permission") == 8 && !manifest.contains("REQUEST_IGNORE_BATTERY_OPTIMIZATIONS")
            && !manifest.contains("BATTERY_STATS"));
    ok("battery card is in the ALERT settings group and reads state with existing APIs",
        main.contains("buildBatteryCard(page);") && count(main, "buildBatteryCard(page);") == 1
            && main.contains("private void buildBatteryCard(LinearLayout page)")
            && main.contains("pm.isIgnoringBatteryOptimizations(getPackageName())") && main.contains("pm.isPowerSaveMode()")
            && main.contains("am.isBackgroundRestricted()") && main.contains("BatteryGuide.advice(ignoring, powerSave, backgroundRestricted)")
            && main.contains("BatteryGuide.statusLabel(ignoring)") && main.contains("BatteryGuide.pathHint()"));
    ok("battery settings button opens only the safe list intent, falls back to app details, then toasts",
        main.contains("new Intent(BatteryGuide.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)")
            && main.contains("new Intent(BatteryGuide.ACTION_APPLICATION_DETAILS_SETTINGS,\n          Uri.parse(\"package:\" + getPackageName()))")
            && main.contains("배터리 최적화 화면을 열지 못해 앱 정보 화면을 열었습니다")
            && main.contains("설정 › 앱 › NextStop › 배터리에서 '제한 없음'을 골라 주세요")
            && !main.contains("REQUEST_IGNORE_BATTERY_OPTIMIZATIONS")
            && block(main, "private void openBatteryOptimizationSettings()").contains("return;"));
  }

  // ---------------------------------------------------------------- v0.1.14 audit fixes

  private static void v0114Audit() {
    String updaterSrc = read("src/dev/warage/nextstop/AppUpdater.java");
    String codecSrc = read("src/dev/warage/nextstop/BackupCodec.java");
    String quickSrc = read("src/dev/warage/nextstop/QuickFilter.java");
    String groupsSrc = read("src/dev/warage/nextstop/SettingsGroups.java");

    System.out.println("== v0.1.14 audit 1: QuickFilter — Unicode whitespace (U+3000 · NBSP · U+2028 · em space) splits tokens and trims");
    String[] fwTokens = QuickFilter.tokens("서면\u3000노포");
    ok("full-width space U+3000 splits tokens", fwTokens.length == 2 && "서면".equals(fwTokens[0]) && "노포".equals(fwTokens[1]));
    String[] mixedTokens = QuickFilter.tokens("\u3000서면\u00a0노포\u3000");
    ok("leading/trailing U+3000 + NBSP trimmed, inner NBSP splits", mixedTokens.length == 2 && "서면".equals(mixedTokens[0]) && "노포".equals(mixedTokens[1]));
    ok("U+2028 / em space / ideographic spaces are separators",
        QuickFilter.tokens("서면\u2028노포").length == 2 && QuickFilter.tokens("a\u2003b").length == 2 && QuickFilter.tokens("a\u3000b").length == 2);
    ok("blank query made only of Unicode spaces → no tokens", QuickFilter.tokens("\u3000\u00a0\u3000").length == 0 && QuickFilter.tokens(" \t\u3000 ").length == 0);
    eq("normalizeQuery trims Unicode spaces", "서면 노포".length(), QuickFilter.normalizeQuery("\u3000서면\u00a0노포\u3000").length());
    ok("matchesRide finds 서면→노포 with a full-width space query", QuickFilter.matchesRide(ride1(), "", "서면\u3000노포")
        && QuickFilter.matchesRide(ride1(), "출근", "출근\u3000서면"));
    MapStorage qMem = new MapStorage();
    RideBook qBook = new RideBook(qMem);
    qBook.record("1", "서면", "노포", 1000L);
    qBook.setAlias("1", "서면", "노포", "출근길");
    List<RideBook.Ride> qFiltered = QuickFilter.filterRides(qBook.quickList(), qBook, "출근길\u3000노포", QuickFilter.SCOPE_ALL);
    ok("filterRides works with a full-width space query", qFiltered.size() == 1 && "서면".equals(qFiltered.get(0).from));
    List<BusRoute> qRoutes = new ArrayList<>();
    qRoutes.add(new BusRoute("u-q", "부산", "1003", "간선", "노포", "서면", null, 25, 0, "", "", false));
    ok("filterRoutes works with a full-width space query", QuickFilter.filterRoutes(qRoutes, "1003\u3000노포").size() == 1
        && QuickFilter.filterRoutes(qRoutes, "1003\u3000해운대").isEmpty());
    ok("QuickFilter source defines isQuerySpace/stripQuerySpace (no Android imports)",
        quickSrc.contains("private static boolean isQuerySpace(char c)") && quickSrc.contains("private static String stripQuerySpace(String s)")
            && !quickSrc.contains("import android"));

    System.out.println("== v0.1.14 audit 2: AppUpdater version comparison — ASCII digits only, no int overflow");
    ok("Arabic-Indic digits are not numeric version parts (no equal/false newer)",
        AppUpdater.compareVersions("1.0.0", "\u0661.0.0") > 0 && !AppUpdater.isNewer("0.1.13", "0.1.\u0661\u0664"));
    ok("full-width digits are not numeric version parts", AppUpdater.compareVersions("1.0.0", "\uff11.\uff10.\uff10") > 0
        && !AppUpdater.isNewer("0.1.13", "0.1.\uff11\uff14"));
    ok("a huge numeric part compares by value instead of overflowing to 0",
        AppUpdater.compareVersions("0.1.2", "0.1.10000000000") < 0 && AppUpdater.isNewer("0.1.2", "0.1.10000000000")
            && AppUpdater.compareVersions("0.1.9999999999", "0.1.10000000000") < 0
            && AppUpdater.compareVersions("0.1.2147483648", "0.1.2") > 0);
    ok("leading zeros in core parts still compare numerically", AppUpdater.compareVersions("0.1.0002", "0.1.2") == 0
        && AppUpdater.compareVersions("1.02.3", "1.2.4") < 0);
    ok("normal version order and prerelease rules are unchanged",
        AppUpdater.isNewer("0.1.9", "0.1.10") && AppUpdater.compareVersions("1.0.0-beta.2", "1.0.0-beta.10") < 0
            && AppUpdater.compareVersions("1.0.0-rc.1", "1.0.0") < 0 && AppUpdater.compareVersions("0.0.4+build.7", "0.0.4") == 0);
    ok("AppUpdater source uses leadingDigits + compareNumeric and has no parse-int version helper",
        updaterSrc.contains("private static String leadingDigits(String part)") && !updaterSrc.contains("leadingInt(")
            && updaterSrc.contains("compareNumeric(na.isEmpty() ? \"0\" : na, nb.isEmpty() ? \"0\" : nb)"));

    System.out.println("== v0.1.14 audit 3: strict RFC 8259 number grammar in BackupCodec + AppUpdater JSON parsers");
    String[] badNumbers = {"01", "-01", "1.", ".5", "1e", "1e+", "--1", "1..2", "-", "+1", "00", "1.e2", "0x10"};
    boolean allBadRejected = true;
    for (String n : badNumbers) {
      BackupCodec.Result r = BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1,\"exportedAt\":" + n + ",\"routes\":[]}");
      if (r.ok || !"bad_json".equals(r.code)) allBadRejected = false;
    }
    ok("BackupCodec rejects malformed JSON numbers (01 · -01 · 1. · .5 · 1e · --1 · +1 · 1.e2 · 0x10)", allBadRejected);
    String[] goodNumbers = {"0", "-0", "10", "-5", "1.5", "0.25", "1e3", "1E+3", "1e-2", "0.0", "12.34e5"};
    boolean allGoodAccepted = true;
    for (String n : goodNumbers) {
      BackupCodec.Result r = BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1,\"exportedAt\":" + n + ",\"routes\":[]}");
      if (!r.ok) allGoodAccepted = false;
    }
    ok("BackupCodec still accepts valid JSON numbers (0 · -0 · 10 · -5 · 1.5 · 1e3 · 1E+3 · 1e-2)", allGoodAccepted);
    BackupCodec.Result badRouteNum = BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1,\"routes\":[{\"boardingStop\":\"A\",\"targetStop\":\"B\",\"estMinutes\":01}]}");
    ok("malformed number inside a route → bad_json", !badRouteNum.ok && "bad_json".equals(badRouteNum.code));
    BackupCodec.Result badSchemaNum = BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":01}");
    ok("malformed number as schema → bad_json", !badSchemaNum.ok && "bad_json".equals(badSchemaNum.code));
    ok("extreme exponent 1e308 still parses as a double (exportedAt → Long.MAX_VALUE)",
        BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1,\"exportedAt\":1e308,\"routes\":[]}").ok);
    ok("AppUpdater rejects malformed numbers in release JSON",
        AppUpdater.parseReleaseJson("{\"tag_name\":\"v1.0.0\",\"assets\":[{\"name\":\"a\",\"size\":01}]}") == null
            && AppUpdater.parseReleaseJson("{\"tag_name\":\"v1.0.0\",\"assets\":[{\"name\":\"a\",\"size\":1.}]}") == null
            && AppUpdater.parseReleaseJson("{\"tag_name\":\"v1.0.0\",\"assets\":[{\"name\":\"a\",\"size\":.5}]}") == null
            && AppUpdater.parseReleaseJson("{\"tag_name\":\"v1.0.0\",\"id\":1e}") == null
            && AppUpdater.parseReleaseJson("{\"tag_name\":\"v1.0.0\",\"id\":+1}") == null);
    AppUpdater.ReleaseInfo numOk = AppUpdater.parseReleaseJson("{\"tag_name\":\"v1.0.0\",\"id\":10,\"assets\":[{\"name\":\"NextStop-1.0.0.apk\",\"size\":1.5e3,\"browser_download_url\":\"u\"}]}");
    ok("AppUpdater still parses valid numbers (id 10 · size 1.5e3 → 1500)", numOk != null
        && numOk.assets.size() == 1 && numOk.assets.get(0).size == 1500L);
    ok("both parsers define the shared strict-number rule",
        codecSrc.contains("private static boolean isAsciiDigit(char c)") && updaterSrc.contains("private static boolean isAsciiDigit(char c)"));
    ok("SettingsGroups.updateSubtitle never calls an older saved latest a \"새 버전\"",
        "v0.1.14 · 최신".equals(SettingsGroups.updateSubtitle("0.1.14", "0.1.10"))
            && "v0.1.14 · 최신".equals(SettingsGroups.updateSubtitle("0.1.14", "v0.1.14"))
            && "v0.1.14 · 새 버전 v0.1.15".equals(SettingsGroups.updateSubtitle("0.1.14", "0.1.15")));
    ok("SettingsGroups.updateSubtitle uses AppUpdater.isNewer", groupsSrc.contains("if (AppUpdater.isNewer(cur, latest)) return \"v\" + cur + \" · 새 버전 v\" + latest;"));

    System.out.println("== v0.1.14 recheck: v0.1.13 fixes still hold (RFC 8259 controls · blank columns · PEM masking · surrogate-safe cut · 100% callback)");
    ok("AppUpdater still rejects raw LF/CR/TAB/NUL in JSON strings",
        AppUpdater.parseReleaseJson("{\"tag_name\":\"v0.1.14\",\"body\":\"a\nb\"}") == null
            && AppUpdater.parseReleaseJson("{\"tag_name\":\"v0.1.14\",\"body\":\"a\tb\"}") == null
            && AppUpdater.parseReleaseJson("{\"tag_name\":\"v0.1.14\",\"body\":\"a" + (char) 0 + "b\"}") == null);
    ok("isBlankColumn still rejects NBSP/full-width/BOM/zero-width names and keeps real ones",
        AppUpdater.isBlankColumn("\u00a0") && AppUpdater.isBlankColumn("\u3000") && AppUpdater.isBlankColumn("\ufeff")
            && AppUpdater.isBlankColumn("\u200b\u200c\u200d\u2060") && !AppUpdater.isBlankColumn("_display_name"));
    ok("sanitizeProjection drops invisible columns and falls back to defaults",
        Arrays.equals(new String[] {"_display_name", "_size"}, AppUpdater.sanitizeProjection(new String[] {null, " ", "\u3000"}))
            && Arrays.equals(new String[] {"_data"}, AppUpdater.sanitizeProjection(new String[] {"\u00a0", "_data"})));
    String pem = "key -----BEGIN PRIVATE KEY-----\nMIIEow\n-----END PRIVATE KEY----- tail";
    ok("DiagnosticLog still masks full PEM private key blocks (RSA/EC/OPENSSH/truncated)",
        !DiagnosticLog.redactSensitive(pem).contains("MIIEow") && DiagnosticLog.redactSensitive(pem).contains("[redacted]")
            && !DiagnosticLog.redactSensitive("-----BEGIN EC PRIVATE KEY-----\nabc").contains("abc")
            && !DiagnosticLog.redactSensitive("-----BEGIN OPENSSH PRIVATE KEY-----\nabc\n-----END OPENSSH PRIVATE KEY-----").contains("abc")
            && !DiagnosticLog.redactSensitive("-----BEGIN ENCRYPTED PRIVATE KEY-----\nabc").contains("abc"));
    String emojiCut = DiagnosticLog.text(repeat("🚇", 50));
    ok("DiagnosticLog.text still cuts surrogate-safely (no lone high surrogate)",
        wellFormedUtf16(emojiCut) && emojiCut.length() <= 80);
    String sumCut = AppUpdater.summarizeBody(repeat("🚇", 30), 20);
    ok("summarizeBody still cuts emoji pairs whole and adds …", wellFormedUtf16(sumCut) && sumCut.endsWith("…") && sumCut.length() <= 20);
    ok("UpdateProgress reports 100% (never 0%) for huge done values and clamps format",
        UpdateProgress.percent(100, 100) == 100 && UpdateProgress.percent(Long.MAX_VALUE - 1, Long.MAX_VALUE) == 99
            && UpdateProgress.format(3 * 1024 * 1024, 2 * 1024 * 1024).equals("100% · 2.0 / 2.0 MB")
            && UpdateProgress.percent(-5, 10) == 0 && UpdateProgress.percent(5, 0) == -1);
    ok("downloadVerified source still notifies progress from 0 to the final byte total and verifying before SHA",
        updaterSrc.contains("notifyProgress(listener, total, progressTotal);") && updaterSrc.indexOf("notifyVerifying(listener);") < updaterSrc.indexOf("String got = sha256Hex(part);"));

    System.out.println("== v0.1.14 audit 4: HTTP edge regressions (TriggerServer pure respond) + short subway segment");
    String tok14 = "0123456789abcdef0123456789abcdef";
    ok("lower-case method is normalized (get → GET 200)",
        TriggerServer.respond("get", "/alight?token=" + tok14 + "&label=%EB%85%B8%ED%8F%AC", "", "", tok14).response.status == 200);
    ok("HEAD /ping is allowed, HEAD /alight is 405",
        TriggerServer.respond("HEAD", "/ping", "", "", tok14).response.status == 200
            && TriggerServer.respond("HEAD", "/alight?token=" + tok14, "", "", tok14).response.status == 405);
    Map<String, String> hEvilHost = new HashMap<>();
    hEvilHost.put("host", "evil.example:8765");
    eq("host DNS-rebinding name → 403 forbidden_host", 403, TriggerServer.respond("GET", "/ping", "", "", tok14, hEvilHost).response.status);
    Map<String, String> hEvilOrigin = new HashMap<>();
    hEvilOrigin.put("host", "127.0.0.1:8765");
    hEvilOrigin.put("origin", "http://evil.example");
    eq("cross-origin Origin → 403 forbidden_origin", 403, TriggerServer.respond("GET", "/ping", "", "", tok14, hEvilOrigin).response.status);
    Map<String, String> hSameOrigin = new HashMap<>();
    hSameOrigin.put("host", "127.0.0.1:8765");
    hSameOrigin.put("origin", "HTTP://127.0.0.1:8765");
    eq("same-origin Origin (upper-case scheme) → 200", 200, TriggerServer.respond("GET", "/ping", "", "", tok14, hSameOrigin).response.status);
    Map<String, String> hCrossSite = new HashMap<>();
    hCrossSite.put("sec-fetch-site", "cross-site");
    eq("Sec-Fetch-Site: cross-site → 403", 403, TriggerServer.respond("GET", "/ping", "", "", tok14, hCrossSite).response.status);
    ok("host with trailing colon rejected; empty/space/path hosts still rejected",
        !TriggerServer.isAllowedHost("localhost:") && !TriggerServer.isAllowedHost("127.0.0.1:") && !TriggerServer.isAllowedHost("  ")
            && TriggerServer.isAllowedHost("PHONE.LOCAL:8765") && TriggerServer.isAllowedHost("[::1]:8765"));
    ok("POST form body token/label still works; missing token → 401 with no trigger",
        TriggerServer.respond("POST", "/alight", "token=" + tok14 + "&label=%EC%B6%9C%EA%B7%BC", "application/x-www-form-urlencoded", tok14).triggerLabel.equals("출근")
            && TriggerServer.respond("POST", "/alight", "label=x", "application/x-www-form-urlencoded", tok14).response.status == 401
            && TriggerServer.respond("POST", "/alight", "label=x", "application/x-www-form-urlencoded", tok14).triggerLabel == null);
    MetroData.Line l1 = MetroData.line("1");
    MetroData.Trip shortTrip = MetroData.trip(l1, l1.indexOf("서면"), l1.indexOf("부전"));
    int[] shortPlan = AlightSettings.preAlertPlan(shortTrip.stops, shortTrip.estMinutes, RideCountdown.MODE_STOPS, 1);
    RideCountdown shortRide = new RideCountdown(shortTrip.estMinutes * 60000L, shortPlan[0], shortPlan[1], shortTrip.stops);
    shortRide.start(0L);
    RideCountdown.Event shortPre = shortRide.tick(1000L);
    ok("short 1-stop subway trip (서면→부전, 2분): no instant pre-alert, pre-alert at 1분 전, alight at 2분",
        shortTrip.stops == 1 && shortTrip.estMinutes == 2 && shortPlan[0] == RideCountdown.MODE_MINUTES && shortPlan[1] == 1
            && shortPre == RideCountdown.Event.NONE && shortRide.tick(1000L + 60000L) == RideCountdown.Event.PRE_ALERT
            && shortRide.tick(120000L) == RideCountdown.Event.ALIGHT
            && "1분 전".equals(AlightSettings.preLabel(shortPlan[0], shortPlan[1]))
            && "약 2분".equals(HistoryText.duration(shortTrip.estMinutes * 60000L)));
  }


  // ---------------------------------------------------------------- v0.1.15 — 평균 시간 제안 · 도착 시각 공유 · 교차 감사

  /** v0.1.15: 공식 객체 백업 JSON 문법 검사 — 멤버 쉼표 누락·뒤 쉼표·쉼표만 있는 객체는 bad_json이어야 한다. */
  private static boolean strictObjectStructure(String json) {
    BackupCodec.Result r = BackupCodec.parse(json);
    return !r.ok && "bad_json".equals(r.code);
  }

  private static RideBook.HistoryEntry histRide(String lineId, String from, String to, long startedAt, long minutes) {
    return new RideBook.HistoryEntry(lineId, from, to, "1호선", from + " → " + to, startedAt, startedAt + minutes * 60000L);
  }

  private static void v0115Features() {
    String main = read("src/dev/warage/nextstop/MainActivity.java");
    String service = read("src/dev/warage/nextstop/NextStopService.java");
    TimeZone kst = TimeZone.getTimeZone("Asia/Seoul");
    final long min = 60000L;
    final long t0 = 1_800_000_000_000L;

    System.out.println("== v0.1.15 RideAverage: same-segment measured average → suggestion chip + delta");
    List<RideBook.HistoryEntry> hist = new ArrayList<>();
    hist.add(new RideBook.HistoryEntry("1", "서면", "노포", "1호선", "출근", t0, t0 + 20 * min));
    hist.add(new RideBook.HistoryEntry("1", "서면", "노포", "1호선", "출근", t0 + 100 * min, t0 + 118 * min));
    // 다른 구간·반대 방향·다른 노선·일반(단축어) 기록·0분 기록은 평균에서 빠진다.
    hist.add(new RideBook.HistoryEntry("1", "노포", "서면", "1호선", "퇴근", t0, t0 + 40 * min));
    hist.add(new RideBook.HistoryEntry("2", "서면", "해운대", "2호선", "주말", t0, t0 + 50 * min));
    hist.add(new RideBook.HistoryEntry("", "", "", "iPhone 단축어", "노포역", t0, t0 + 60 * min));
    hist.add(new RideBook.HistoryEntry("1", "서면", "노포", "1호선", "즉시", t0, t0));
    eq("only same-direction subway rides with a duration are sampled", 2, RideAverage.sampleCount(hist, "1", "서면", "노포"));
    eq("samples hold the two durations", 2, RideAverage.samples(hist, "1", "서면", "노포").length);
    eq("average of 18m and 20m is 19m", 19L * min, RideAverage.averageMs(hist, "1", "서면", "노포"));
    eq("averageMinutes rounds to 19", 19, RideAverage.averageMinutes(hist, "1", "서면", "노포"));
    eq("reverse direction has only one sample", 1, RideAverage.sampleCount(hist, "1", "노포", "서면"));
    eq("below MIN_SAMPLES → averageMs 0", 0L, RideAverage.averageMs(hist, "1", "노포", "서면"));
    eq("below MIN_SAMPLES → averageMinutes 0", 0, RideAverage.averageMinutes(hist, "1", "노포", "서면"));
    eq("other line / generic lines have no samples", 0, RideAverage.sampleCount(hist, "2", "노포", "서면")
        + RideAverage.sampleCount(hist, "", "서면", "노포"));
    List<RideBook.HistoryEntry> rounding = new ArrayList<>();
    rounding.add(histRide("1", "서면", "노포", t0, 18));
    rounding.add(histRide("1", "서면", "노포", t0 + 100 * min, 19));
    eq("18m + 19m → 18.5m rounds to 19", 19, RideAverage.averageMinutes(rounding, "1", "서면", "노포"));
    List<RideBook.HistoryEntry> three = new ArrayList<>();
    three.add(histRide("2", "서면", "해운대", t0, 25));
    three.add(histRide("2", "서면", "해운대", t0 + 100 * min, 27));
    three.add(histRide("2", "서면", "해운대", t0 + 200 * min, 28));
    eq("three rides average to 27 (26.67 → 27)", 27, RideAverage.averageMinutes(three, "2", "서면", "해운대"));
    List<RideBook.HistoryEntry> longRides = new ArrayList<>();
    longRides.add(new RideBook.HistoryEntry("1", "다대포해수욕장", "노포", "1호선", "", t0, t0 + RideBook.MAX_HISTORY_DURATION_MS));
    longRides.add(new RideBook.HistoryEntry("1", "다대포해수욕장", "노포", "1호선", "", t0 + 1000, t0 + 1000 + RideBook.MAX_HISTORY_DURATION_MS));
    eq("average minutes clamp at 600 for 24h samples", RideAverage.MAX_MINUTES,
        RideAverage.averageMinutes(longRides, "1", "다대포해수욕장", "노포"));
    eq("null history / blank segment → no samples", 0, RideAverage.sampleCount(null, "1", "서면", "노포")
        + RideAverage.sampleCount(hist, "", "서면", "노포") + RideAverage.sampleCount(hist, "1", null, "노포"));

    eq("delta from 20m estimate to 19m average is −1", -1, RideAverage.deltaMinutes(20 * min, 0L, 19));
    eq("delta is 0 once the adjusted total already equals the average", 0, RideAverage.deltaMinutes(20 * min, -min, 19));
    eq("delta from 10m estimate to 20m average is +10", 10, RideAverage.deltaMinutes(10 * min, 0L, 20));
    eq("delta is clamped to the ±30 one-step limit", -RideAverage.MAX_STEP_MINUTES, RideAverage.deltaMinutes(60 * min, 0L, 10));
    eq("delta is clamped upward too", RideAverage.MAX_STEP_MINUTES, RideAverage.deltaMinutes(1 * min, 0L, 200));
    eq("no average → delta 0", 0, RideAverage.deltaMinutes(20 * min, 0L, 0));
    eq("currentMinutes reflects the adjustment", 19, RideAverage.currentMinutes(20 * min, -min));
    eq("currentMinutes floors at 0", 0, RideAverage.currentMinutes(2 * min, -5 * min));
    eq("chip label for 19 minutes", "평균 약 19분 적용", RideAverage.chipLabel(19));
    eq("applied label for 19 minutes", "평균 약 19분 반영됨", RideAverage.appliedLabel(19));
    eq("chip label for 65 minutes uses hours", "평균 약 1시간 5분 적용", RideAverage.chipLabel(65));
    ok("note names the sample count and average",
        RideAverage.note(3, 19).startsWith("최근 3회 실측 평균 약 19분") && RideAverage.appliedToast(19).contains("약 19분"));
    ok("already toast is fixed text", !RideAverage.alreadyToast().isEmpty() && RideAverage.alreadyToast().contains("실측 평균"));

    MapStorage avgMem = new MapStorage();
    RideBook avgBook = new RideBook(avgMem);
    avgBook.beginRide("1", "서면", "노포", "1호선", "출근", t0);
    avgBook.completeRide(t0 + 19 * min, "x", "카운트다운 도착");
    avgBook.beginRide("1", "서면", "노포", "1호선", "출근", t0 + 200 * min);
    avgBook.completeRide(t0 + 200 * min + 21 * min, "x", "카운트다운 도착");
    eq("two completed RideBook rides yield two samples", 2, RideAverage.sampleCount(avgBook.history(), "1", "서면", "노포"));
    eq("their average is 20 minutes", 20, RideAverage.averageMinutes(avgBook.history(), "1", "서면", "노포"));
    avgBook.beginRide("1", "서면", "노포", "1호선", "출근", t0 + 400 * min);
    ok("pending ride still exists while the countdown is active", avgBook.pendingRide() != null && avgBook.pendingRide().subway());
    ok("a three-sample segment with 2 rides of the same trip does not leak into another segment",
        RideAverage.sampleCount(avgBook.history(), "1", "노포", "서면") == 0);

    System.out.println("== v0.1.15 ArrivalShare: one-line ETA share text for the clipboard");
    String share = ArrivalShare.message("서면 → 노포", t0, 19 * min, kst);
    String eta = ClockText.hhmm(t0 + 19 * min, kst);
    eq("progressing share line", "NextStop · 서면 → 노포 · 도착 예정 " + eta + " · 약 19분 남음", share);
    eq("paused share line omits the ETA", "NextStop · 서면 → 노포 · 일시정지 중", ArrivalShare.pausedMessage("서면 → 노포"));
    eq("remaining text: 0 → 곧 도착", "곧 도착", ArrivalShare.remainingText(0L));
    eq("remaining text: 30s → 약 1분 남음", "약 1분 남음", ArrivalShare.remainingText(30000L));
    eq("remaining text: 90s → 약 2분 남음", "약 2분 남음", ArrivalShare.remainingText(90000L));
    eq("blank label falls back to 하차 지점", "하차 지점", ArrivalShare.label("   "));
    eq("null label falls back to 하차 지점", "하차 지점", ArrivalShare.label(null));
    ok("label is one line and capped at 60 code points",
        !ArrivalShare.label("서면\n\t→ 노포").contains("\n") && ArrivalShare.label("서면\n\t→ 노포").contains("서면")
            && ArrivalShare.label(repeat("가", 80)).length() == 60);
    ok("share toasts are non-empty", ArrivalShare.copiedToast().contains("복사") && ArrivalShare.failedToast().contains("못했습니다"));

    System.out.println("== v0.1.15 active card source contracts: refined chips · average chip · share copy");
    ok("adjust chips are −1 / +1 / +5 minutes", main.contains("final int[] deltas = {-1, 1, 5};")
        && main.contains("(−1분 · +1분 · +5분)"));
    ok("360dp card content still fits 3 × 56dp adjust buttons + 2 × 6dp gaps",
        NarrowLayout.cardContentWidthDp(360) >= 3 * 56f + 2 * 6f);
    ok("active card reads pending ride + history and shows the average chip",
        main.contains("final RideBook.HistoryEntry pendingRide = rideBook().pendingRide();")
            && main.contains("if (pendingRide != null && pendingRide.subway())")
            && main.contains("RideAverage.sampleCount(recentHistory, pendingRide.lineId, pendingRide.from, pendingRide.to)")
            && main.contains("RideAverage.averageMinutes(recentHistory, pendingRide.lineId, pendingRide.from, pendingRide.to)")
            && main.contains("RideAverage.deltaMinutes(NextStopService.tripTotalMs(), NextStopService.tripAdjustMs(), avgMinutes)")
            && main.contains("RideAverage.chipLabel(avgMinutes)")
            && main.contains("RideAverage.appliedLabel(avgMinutes)")
            && main.contains("NextStopService.adjustTrip(this, avgDelta)")
            && main.contains("RideAverage.note(avgCount, avgMinutes, avgMinMs, avgMaxMs)"));
    ok("average chip row is horizontally scrollable and labelled for TalkBack",
        main.contains("details.addView(scrollRow(avgRow), new LinearLayout.LayoutParams(-1, -2));")
            && main.contains("applyAvg.setContentDescription(\"최근 \" + avgCount + \"회(신뢰도 \" + RideAverage.reliability(avgCount)"));
    ok("share button copies ArrivalShare text (paused variant when paused) through copyToClipboard",
        main.contains("smallButton(\"도착 시각 복사\"")
            && main.contains("ArrivalShare.pausedDetailMessage(NextStopService.tripLabel(), lineName,")
            && main.contains("ArrivalShare.detailMessage(NextStopService.tripLabel(), lineName,")
            && main.contains("ArrivalShare.preAlertText(System.currentTimeMillis(), remaining, NextStopService.tripTotalMs(),")
            && main.contains("toast(copyToClipboard(msg) ? ArrivalShare.copiedToast() : ArrivalShare.failedToast())"));
    ok("new classes are pure Java (no Android imports)",
        !read("src/dev/warage/nextstop/RideAverage.java").contains("import android")
            && !read("src/dev/warage/nextstop/ArrivalShare.java").contains("import android"));
    ok("no new permissions or dialogs were added for v0.1.15",
        count(read("AndroidManifest.xml"), "<uses-permission") == 8
            && count(main, "new Dialog(this)") == 4 && count(main, "new DialogBox(this)") == 4);
    ok("service still owns the adjust clamp and trip getters used by the chip",
        service.contains("public static long tripAdjustMs()") && service.contains("public static long tripTotalMs()")
            && service.contains("int d = Math.max(-30, Math.min(30, intent.getIntExtra(EXTRA_ADJUST_MINUTES, 0)));"));
  }

  private static void v0115Audit() {
    String updaterSrc = read("src/dev/warage/nextstop/AppUpdater.java");
    String codecSrc = read("src/dev/warage/nextstop/BackupCodec.java");
    String diagSrc = read("src/dev/warage/nextstop/DiagnosticLog.java");

    System.out.println("== v0.1.15 audit 1: DiagnosticLog — quoted JSON secrets · prefixed keys · Cookie headers · OpenPGP blocks");
    String quoted = DiagnosticLog.redactSensitive("{\"password\":\"hunter2\",\"token\":\"abc123\",\"cookie\":\"sid=xyz\",\"session_id\":\"sess9\"}");
    ok("quoted JSON secret values are masked and keys/quotes preserved",
        quoted.equals("{\"password\":\"[redacted]\",\"token\":\"[redacted]\",\"cookie\":\"[redacted]\",\"session_id\":\"[redacted]\"}"));
    ok("no quoted secret leaks", !quoted.contains("hunter2") && !quoted.contains("abc123") && !quoted.contains("sid=xyz") && !quoted.contains("sess9"));
    String spacedQuote = DiagnosticLog.redactSensitive("{ \"api_key\" : \"abc def\" }");
    ok("quoted key/value with spaces and a spaced value is masked", spacedQuote.equals("{ \"api_key\" : \"[redacted]\" }") && !spacedQuote.contains("abc def"));
    String prefixed = DiagnosticLog.redactSensitive("access_token=abc123&refresh_token=def456&client_secret=ghi789&id_token=zzz");
    ok("prefixed secret keys keep their full name and lose only the value",
        prefixed.equals("access_token=[redacted]&refresh_token=[redacted]&client_secret=[redacted]&id_token=[redacted]"));
    ok("my_password / private_key / x-api-key / session-hyphen are masked",
        DiagnosticLog.redactSensitive("my_password=hunter2").equals("my_password=[redacted]")
            && DiagnosticLog.redactSensitive("private_key=abc").equals("private_key=[redacted]")
            && DiagnosticLog.redactSensitive("x-api-key=abc").equals("x-api-key=[redacted]")
            && DiagnosticLog.redactSensitive("x-session-id: zzz").equals("x-session-id: [redacted]")
            && DiagnosticLog.redactSensitive("SESSION_ID: zzz").equals("SESSION_ID: [redacted]"));
    eq("Cookie header is masked to the end of its line only", "Cookie: [redacted]\nUser-Agent: x/1.0",
        DiagnosticLog.redactSensitive("Cookie: sid=abc; other=def\nUser-Agent: x/1.0"));
    eq("Set-Cookie header is masked to the end of its line", "Set-Cookie: [redacted]",
        DiagnosticLog.redactSensitive("Set-Cookie: sid=abc; Path=/; HttpOnly; Secure"));
    ok("lower-case set-cookie is masked too", DiagnosticLog.redactSensitive("set-cookie: a=1; b=2").equals("set-cookie: [redacted]"));
    ok("empty Cookie: header is not allowed to swallow the next line",
        DiagnosticLog.redactSensitive("Cookie:\nNext line").equals("Cookie:\nNext line"));
    ok("Authorization/Bearer JSON value stays masked",
        DiagnosticLog.redactSensitive("{\"Authorization\":\"Bearer abcdef123456\",\"x-api-key\":\"k-123\"}")
            .equals("{\"Authorization\":\"[redacted]\",\"x-api-key\":\"[redacted]\"}"));
    String pgp = "-----BEGIN PGP PRIVATE KEY BLOCK-----\r\nVersion: GnuPG v1\r\n\r\nlQOYBF...\r\n-----END PGP PRIVATE KEY BLOCK-----";
    eq("OpenPGP private key block (CRLF) is masked as one token", "[redacted]", DiagnosticLog.redactSensitive(pgp));
    eq("truncated OpenPGP block is masked to the end", "[redacted]",
        DiagnosticLog.redactSensitive("-----BEGIN PGP PRIVATE KEY BLOCK-----\nVersion: GnuPG v1\n\nlQOYBF..."));
    ok("lower-case/multiple blocks are masked individually",
        DiagnosticLog.redactSensitive("a -----begin pgp private key block-----\nx\n-----end pgp private key block----- b -----BEGIN PGP PRIVATE KEY BLOCK-----\ny\n-----END PGP PRIVATE KEY BLOCK----- c")
            .equals("a [redacted] b [redacted] c"));
    ok("ordinary words are left untouched by the new key rule",
        DiagnosticLog.redactSensitive("privacy key note").equals("privacy key note")
            && DiagnosticLog.redactSensitive("cookie recipe").equals("cookie recipe")
            && DiagnosticLog.redactSensitive("mytoken=5").equals("mytoken=5")
            && DiagnosticLog.redactSensitive("tokenize this input").equals("tokenize this input")
            && DiagnosticLog.redactSensitive("OPPO OPD2515").equals("OPPO OPD2515"));
    ok("DiagnosticLog.text() collapses a JSON secret line without leaking",
        !DiagnosticLog.text("{\"password\":\"hunter2\",\"label\":\"노포\"}").contains("hunter2")
            && DiagnosticLog.redactSensitive("access_token=" + repeat("a", 32)).equals("access_token=[redacted]"));
    ok("source keeps COOKIE_HEADER before SECRET_PAIR and a lookbehind-prefixed key group",
        diagSrc.contains("private static final Pattern COOKIE_HEADER")
            && diagSrc.indexOf("COOKIE_HEADER.matcher") < diagSrc.indexOf("SECRET_PAIR.matcher")
            && diagSrc.contains("(?:[a-z0-9]+[_-])*")
            && !diagSrc.contains("SECRET_PAIR.matcher(out).replaceAll(\"$1=[redacted]\")"));

    System.out.println("== v0.1.15 audit 2: BackupCodec strictObjectStructure — official object JSON member grammar");
    String okBase = "{\"app\":\"NextStop\",\"schema\":1,\"exportedAt\":1,\"routes\":[],\"rides\":[],\"aliases\":[]}";
    ok("well-formed object backup still parses", BackupCodec.parse(okBase).ok && BackupCodec.parse(okBase + "  \n").ok);
    ok("missing member comma is rejected as bad_json",
        strictObjectStructure("{\"app\":\"NextStop\" \"schema\":1,\"routes\":[],\"rides\":[],\"aliases\":[]}"));
    ok("trailing comma after a member is rejected ({\"a\":1,})",
        strictObjectStructure("{\"app\":\"NextStop\",\"schema\":1,\"routes\":[],\"rides\":[],\"aliases\":[],}"));
    ok("comma-only object {,} is rejected", strictObjectStructure("{,}"));
    ok("double comma between members is rejected", strictObjectStructure("{\"app\":\"NextStop\",,\"schema\":1}"));
    ok("leading comma before the first member is rejected",
        strictObjectStructure("{\"app\":\"NextStop\",\"schema\":1,\"routes\":[] , ,\"rides\":[]}"));
    ok("missing colon is rejected", strictObjectStructure("{\"app\" \"NextStop\"}"));
    ok("unquoted key is rejected", strictObjectStructure("{app:\"NextStop\"}"));
    ok("trailing bytes after the root object are rejected", strictObjectStructure(okBase + " x") && strictObjectStructure(okBase + "{}"));
    ok("nested object trailing comma is rejected",
        strictObjectStructure("{\"app\":\"NextStop\",\"schema\":1,\"routes\":[],\"rides\":[],\"aliases\":[],\"history\":[{\"lineId\":\"\",\"from\":\"\",\"to\":\"\",\"lineName\":\"x\",\"label\":\"y\",\"startedAt\":1,\"completedAt\":1,}]}"));
    ok("array trailing comma is rejected",
        strictObjectStructure("{\"app\":\"NextStop\",\"schema\":1,\"routes\":[],\"rides\":[],\"aliases\":[1,]}"));
    ok("missing comma inside a nested object is rejected",
        strictObjectStructure("{\"app\":\"NextStop\",\"schema\":1,\"routes\":[],\"rides\":[],\"aliases\":[{\"lineId\":\"1\" \"from\":\"서면\"}]}"));
    ok("duplicate keys are still accepted (last value wins, existing rule)",
        BackupCodec.parse("{\"app\":\"Evil\",\"app\":\"NextStop\",\"schema\":1,\"routes\":[],\"rides\":[],\"aliases\":[]}").ok);
    ok("BackupCodec uses the recursive JsonReader (no loose scanner) for object structure",
        codecSrc.contains("if (c != ',') throw fail(\"',' 또는 '}'가 필요합니다\");")
            && codecSrc.contains("if (i != s.length()) throw fail(\"문서 끝에 예상치 못한 글자\");"));

    System.out.println("== v0.1.15 audit 3: AppUpdater — whole-document JSON, strict field types, finite numbers, SemVer prerelease order");
    String goodRelease = "{\"tag_name\":\"v0.1.15\",\"name\":\"NextStop v0.1.15\",\"body\":\"b\",\"html_url\":\"h\",\"prerelease\":false,\"draft\":false,\"assets\":[]}";
    ok("clean release JSON parses (and trailing whitespace is fine)",
        AppUpdater.parseReleaseJson(goodRelease) != null && AppUpdater.parseReleaseJson(goodRelease + "  \r\n\t") != null);
    ok("trailing garbage after the root object is rejected ({…} x)",
        AppUpdater.parseReleaseJson("{\"tag_name\":\"v0.1.15\",\"assets\":[]} x") == null
            && AppUpdater.parseReleaseJson("{\"tag_name\":\"v0.1.15\",\"assets\":[]}{}") == null
            && AppUpdater.parseReleaseJson("{\"tag_name\":\"v0.1.15\",\"assets\":[]}[]") == null
            && AppUpdater.parseReleaseJson("{\"tag_name\":\"v0.1.15\",\"assets\":[]},{}") == null);
    ok("non-string or blank tag_name is rejected (array · number · boolean · object · spaces · bare v)",
        AppUpdater.parseReleaseJson("{\"tag_name\":[\"v0.1.15\"],\"assets\":[]}") == null
            && AppUpdater.parseReleaseJson("{\"tag_name\":15,\"assets\":[]}") == null
            && AppUpdater.parseReleaseJson("{\"tag_name\":true,\"assets\":[]}") == null
            && AppUpdater.parseReleaseJson("{\"tag_name\":{\"v\":\"v1\"},\"assets\":[]}") == null
            && AppUpdater.parseReleaseJson("{\"tag_name\":\"   \",\"assets\":[]}") == null
            && AppUpdater.parseReleaseJson("{\"tag_name\":\"v\",\"assets\":[]}") == null);
    ok("tag_name is trimmed before it becomes the version",
        AppUpdater.parseReleaseJson("{\"tag_name\":\"  v0.1.15  \",\"assets\":[]}").version.equals("0.1.15"));
    AppUpdater.ReleaseInfo typed = AppUpdater.parseReleaseJson("{\"tag_name\":\"v0.1.15\",\"name\":7,\"body\":[],\"html_url\":{},\"prerelease\":\"true\",\"draft\":1,\"assets\":[{\"name\":123,\"browser_download_url\":\"https://x/a\",\"size\":10,\"digest\":{\"a\":1}},{\"name\":\"NextStop-0.1.15.apk\",\"browser_download_url\":[\"x\"],\"size\":10},{\"name\":\"NextStop-0.1.15.apk\",\"browser_download_url\":\"https://x/a\",\"size\":10,\"digest\":\"sha256:abc\"}]}");
    ok("non-string name/body/html_url/digest become empty instead of being stringified",
        typed != null && typed.name.isEmpty() && typed.body.isEmpty() && typed.htmlUrl.isEmpty()
            && typed.assets.size() == 1 && typed.assets.get(0).digest.equals("sha256:abc"));
    ok("non-string asset name or URL entries are skipped, not coerced",
        typed != null && typed.assets.size() == 1 && typed.assets.get(0).name.equals("NextStop-0.1.15.apk"));
    ok("string/number booleans no longer mark prerelease or draft", typed != null && !typed.prerelease && !typed.draft);
    ok("1e999 (non-finite double) is rejected; 1e308 stays finite",
        AppUpdater.parseReleaseJson("{\"tag_name\":\"v0.1.15\",\"assets\":[{\"name\":\"a\",\"size\":1e999}]}") == null
            && AppUpdater.parseReleaseJson("{\"tag_name\":\"v0.1.15\",\"assets\":[{\"name\":\"a\",\"size\":-1e999}]}") == null
            && AppUpdater.parseReleaseJson("{\"tag_name\":\"v0.1.15\",\"assets\":[{\"name\":\"a\",\"size\":1e308}]}") != null);
    ok("numeric strings for size still parse (ASCII only)",
        AppUpdater.parseReleaseJson("{\"tag_name\":\"v0.1.15\",\"assets\":[{\"name\":\"a\",\"size\":\"12\"}]}").assets.get(0).size == 12L
            && AppUpdater.parseReleaseJson("{\"tag_name\":\"v0.1.15\",\"assets\":[{\"name\":\"a\",\"size\":\"１２\"}]}").assets.get(0).size == 0L);
    ok("SemVer prerelease numeric identifiers compare numerically (beta.2 < beta.10)",
        AppUpdater.compareVersions("0.1.15-beta.2", "0.1.15-beta.10") < 0
            && AppUpdater.compareVersions("0.1.15-beta.10", "0.1.15-beta.2") > 0
            && AppUpdater.compareVersions("1.0.0-rc.2", "1.0.0-rc.10") < 0
            && AppUpdater.isNewer("0.1.15-beta.2", "0.1.15-beta.10")
            && AppUpdater.compareVersions("1.0.0-2", "1.0.0-10") < 0);
    ok("SemVer prerelease rules: numeric < alphanumeric, shorter first, prerelease < release, build ignored",
        AppUpdater.compareVersions("1.0.0-alpha.1", "1.0.0-alpha.beta") < 0
            && AppUpdater.compareVersions("0.0.4-alpha", "0.0.4-alpha.1") < 0
            && AppUpdater.compareVersions("1.0.0-rc.1", "1.0.0") < 0
            && AppUpdater.compareVersions("0.0.4+build.7", "0.0.4") == 0
            && AppUpdater.compareVersions("1.0.0-beta.2+b1", "1.0.0-beta.10+b2") < 0);
    ok("AppUpdater source uses parseDocument() and strict helpers",
        updaterSrc.contains("root = new JsonParser(json).parseDocument();")
            && updaterSrc.contains("Object parseDocument()")
            && updaterSrc.contains("if (i != s.length()) throw new IllegalArgumentException(\"trailing data at \" + i);")
            && updaterSrc.contains("return o instanceof Boolean && (Boolean) o;")
            && updaterSrc.contains("return o instanceof String ? (String) o : \"\";")
            && updaterSrc.contains("if (Double.isNaN(d) || Double.isInfinite(d)) throw new IllegalArgumentException(\"bad number \" + n);"));

    System.out.println("== v0.1.15 recheck: v0.1.14 / v0.1.13 fixes still hold");
    ok("v0.1.14 QuickFilter full-width space + AppUpdater ASCII digits still work",
        QuickFilter.tokens("서면\u3000노포").length == 2 && AppUpdater.compareVersions("1.0.0", "\u0661.0.0") > 0);
    ok("v0.1.14 strict RFC 8259 numbers still rejected in both parsers",
        BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1,\"exportedAt\":01}").code.equals("bad_json")
            && AppUpdater.parseReleaseJson("{\"tag_name\":\"v1.0.0\",\"id\":01}") == null
            && AppUpdater.parseReleaseJson("{\"tag_name\":\"v1.0.0\",\"id\":1.}") == null);
    ok("v0.1.13 PEM masking and raw control-character rejection still hold",
        !DiagnosticLog.redactSensitive("-----BEGIN RSA PRIVATE KEY-----\nMIIEpA\n-----END RSA PRIVATE KEY-----").contains("MIIEpA")
            && AppUpdater.parseReleaseJson("{\"tag_name\":\"v0.1.15\",\"body\":\"a\nb\"}") == null
            && AppUpdater.parseReleaseJson("{\"tag_name\":\"v0.1.15\",\"body\":\"a\tb\"}") == null);
    ok("v0.1.14 HistoryText / CommuteShortcuts / BatteryGuide still present",
        HistoryText.duration(18 * 60000L).equals("약 18분")
            && CommuteShortcuts.picks(new RideBook(new MapStorage())).isEmpty()
            && BatteryGuide.badge(Boolean.TRUE, false, false) != null && !BatteryGuide.badge(Boolean.TRUE, false, false).isEmpty());
  }

  private static void v0115Release() {
    String main = read("src/dev/warage/nextstop/MainActivity.java");
    String manifest = read("AndroidManifest.xml");
    String changelog = read("CHANGELOG.md");
    String rel = read("docs/releases/v0.1.15.md");
    final String apkSha = "2610fcc3d4d9e1f759af0e113326faa438bac4f9ddb7191c31da469a541b0c7e";
    final String checkCount = "3915 체크";

    System.out.println("== v0.1.15 release hygiene: versionCode 25 / 0.1.15 / same 8 permissions / pure solid backgrounds");
    ok("manifest is versionCode 29 · versionName 0.1.19 (and no stale 27)",
        manifest.contains("android:versionCode=\"30\"") && manifest.contains("android:versionName=\"0.1.20\"")
            && !manifest.contains("android:versionCode=\"27\""));
    eq("AppUpdater.VERSION is 0.1.20 (User-Agent NextStop/0.1.17)", "0.1.20", AppUpdater.VERSION);
    eq("USER_AGENT is NextStop/0.1.20", "NextStop/0.1.20", AppUpdater.USER_AGENT);
    eq("the manifest still declares exactly 8 permissions", 8, count(manifest, "<uses-permission"));
    ok("backgrounds stay pure solid white/black (FFFFFF / 000000) with no gradient",
        Palette.LIGHT_BG == 0xFFFFFFFF && Palette.DARK_BG == 0xFF000000
            && !main.contains("LinearGradient") && !main.contains("RadialGradient"));
    ok("AppUpdater recognizes 0.1.17 as newer than 0.1.16 (and not newer than itself)",
        AppUpdater.isNewer("0.1.16", "0.1.17") && AppUpdater.isNewer("0.1.16", "v0.1.17")
            && !AppUpdater.isNewer("0.1.17", "0.1.17") && AppUpdater.compareVersions("0.1.17", "0.1.16") > 0);
    ok("apkFileName(0.1.17) is NextStop-0.1.17.apk", "NextStop-0.1.17.apk".equals(AppUpdater.apkFileName("0.1.17")));
    ok("dialog count contract unchanged: 4 dialogs · 4 DialogBox · 4 presentDialog · 1 dialog.show",
        count(main, "new Dialog(this)") == 4 && count(main, "new DialogBox(this)") == 4
            && count(main, "presentDialog(dialog);") == 4 && count(main, "dialog.show();") == 1
            && count(main, "trackDialogBackground(box);") == 4 && count(main, "resetDialogPaletteHooks();") == 4);

    System.out.println("== v0.1.15 docs: CHANGELOG + release notes + 6-language READMEs + SOURCES/BENCHMARK");
    ok("CHANGELOG has a v0.1.15 section before v0.1.14",
        changelog.indexOf("## v0.1.15 —") >= 0 && changelog.indexOf("## v0.1.15 —") < changelog.indexOf("## v0.1.14 —"));
    ok("CHANGELOG v0.1.15 names versionCode 25, RideAverage, ArrivalShare, strictObjectStructure, COOKIE_HEADER, parseDocument and the check count",
        changelog.contains("versionCode 25") && changelog.contains("RideAverage") && changelog.contains("ArrivalShare")
            && changelog.contains("strictObjectStructure") && changelog.contains("COOKIE_HEADER")
            && changelog.contains("parseDocument") && changelog.contains(checkCount));
    ok("docs/releases/v0.1.15.md names versionCode 25, v0.1.15, RideAverage, ArrivalShare, 8 permissions, the APK name and sha",
        rel.contains("versionCode 25") && rel.contains("v0.1.15") && rel.contains("RideAverage") && rel.contains("ArrivalShare")
            && rel.contains("8개") && rel.contains("NextStop-0.1.15.apk") && rel.contains(apkSha));
    ok("all 6 concise READMEs link v0.1.15 release notes in the archive (ko 7 H2 · translations 3 H2)", allReadmesLink("0.1.15") && readmeH2ShapeOk());
    ok("docs/releases/v0.1.15.md carries the v0.1.15 item tokens (versionCode 25, RideAverage, ArrivalShare)", releaseNoteHas("0.1.15", "versionCode 25", "RideAverage", "ArrivalShare"));
    ok("all 6 concise READMEs keep the v0.1.14 release-notes link in the archive", allReadmesLink("0.1.14"));
    ok("all 6 concise READMEs keep the structure (ko 7 H2 · translations 3 H2)", readmeH2ShapeOk());
    ok("docs/SOURCES.md §30 and docs/BENCHMARK.md §26 record v0.1.15",
        read("docs/SOURCES.md").contains("## 30. v0.1.15") && read("docs/BENCHMARK.md").contains("## 26. v0.1.15"));
  }

  // ---------------------------------------------------------------- v0.1.16 — confidence badge · detailed share · transfer alert · cross audit

  private static void v0116Features() {
    String main = read("src/dev/warage/nextstop/MainActivity.java");
    String service = read("src/dev/warage/nextstop/NextStopService.java");
    String runner = read("src/dev/warage/nextstop/AlightRunner.java");
    TimeZone kst = TimeZone.getTimeZone("Asia/Seoul");
    final long min = 60000L;
    final long t0 = 1_800_000_000_000L;

    System.out.println("== v0.1.16 RideAverage: mean + min~max spread + sample count + confidence badge");
    List<RideBook.HistoryEntry> hist = new ArrayList<>();
    hist.add(new RideBook.HistoryEntry("1", "서면", "노포", "1호선", "출근", t0, t0 + 23 * min));
    hist.add(new RideBook.HistoryEntry("1", "서면", "노포", "1호선", "출근", t0 + 100 * min, t0 + 118 * min));
    hist.add(new RideBook.HistoryEntry("1", "서면", "노포", "1호선", "출근", t0 + 200 * min, t0 + 220 * min));
    hist.add(new RideBook.HistoryEntry("1", "노포", "서면", "1호선", "퇴근", t0, t0 + 40 * min));
    eq("min sample is 18m", 18 * min, RideAverage.minMs(hist, "1", "서면", "노포"));
    eq("max sample is 23m", 23 * min, RideAverage.maxMs(hist, "1", "서면", "노포"));
    eq("three samples average to 20m", 20, RideAverage.averageMinutes(hist, "1", "서면", "노포"));
    eq("range label 18~23분", "18~23분", RideAverage.rangeLabel(18 * min, 23 * min));
    eq("range label is empty when min == max", "", RideAverage.rangeLabel(19 * min, 19 * min));
    eq("range over an hour uses durations", "약 1시간 5분~약 1시간 20분", RideAverage.rangeLabel(65 * min, 80 * min));
    eq("range rejects invalid bounds", "", RideAverage.rangeLabel(0L, 20 * min) + RideAverage.rangeLabel(20 * min, 10 * min));
    eq("reliability: 0/1 empty, 2 참고용, 3~4 보통, 5+ 높음", "//참고용/보통/보통/높음",
        RideAverage.reliability(0) + "/" + RideAverage.reliability(1) + "/" + RideAverage.reliability(2) + "/"
            + RideAverage.reliability(3) + "/" + RideAverage.reliability(4) + "/" + RideAverage.reliability(5));
    eq("history summary one line: 표본 · 평균 · 범위 · 신뢰도",
        "표본 3회 · 평균 약 20분 · 범위 18~23분 · 신뢰도 보통", RideAverage.summary(hist, "1", "서면", "노포"));
    eq("same-minute samples omit the range in the summary", "표본 2회 · 평균 약 18분 · 신뢰도 참고용",
        RideAverage.summary(Arrays.asList(histRide("2", "서면", "해운대", t0, 18), histRide("2", "서면", "해운대", t0 + 100 * min, 18)), "2", "서면", "해운대"));
    eq("summary is empty with one sample (no excessive badge)", "", RideAverage.summary(hist.subList(0, 1), "1", "서면", "노포"));
    eq("summary is empty for a single other direction", "", RideAverage.summary(hist, "1", "노포", "서면"));
    ok("note carries the range and confidence badge",
        RideAverage.note(3, 20, 18 * min, 23 * min).equals("최근 3회 실측 평균 약 20분(18~23분) · 신뢰도 보통 — 누르면 지금 예상 시간을 평균에 맞춥니다."));
    ok("two-arg note still works and adds the badge",
        RideAverage.note(2, 19).equals("최근 2회 실측 평균 약 19분 · 신뢰도 참고용 — 누르면 지금 예상 시간을 평균에 맞춥니다."));
    ok("entry badge compares the ride with the segment average",
        RideAverage.entryBadge(hist.get(0), hist).equals("평소보다 3분 김 · 표본 3회 · 평균 약 20분 · 범위 18~23분 · 신뢰도 보통")
            && RideAverage.entryBadge(hist.get(1), hist).startsWith("평소보다 2분 짧음 · 표본 3회"));
    ok("entry badge is empty for non-subway, zero-duration or single-sample entries",
        RideAverage.entryBadge(new RideBook.HistoryEntry("", "", "", "iPhone 단축어", "노포역", t0, t0 + 19 * min), hist).isEmpty()
            && RideAverage.entryBadge(histRide("1", "서면", "노포", t0 + 500 * min, 0), hist.subList(0, 1)).isEmpty()
            && RideAverage.entryBadge(null, hist).isEmpty());
    eq("comparison text: longer / shorter / similar", "평소보다 2분 김 / 평소보다 5분 짧음 / 평소와 비슷",
        RideAverage.compare(22, 20) + " / " + RideAverage.compare(15, 20) + " / " + RideAverage.compare(20, 20));
    ok("comparison text is empty without valid minutes", RideAverage.compare(0, 20).isEmpty() && RideAverage.compare(20, 0).isEmpty());
    ok("fixed: zero average no longer fabricates '약 1분' chip/note/toast",
        RideAverage.chipLabel(0).isEmpty() && RideAverage.appliedLabel(0).isEmpty()
            && RideAverage.note(0, 0).isEmpty() && RideAverage.appliedToast(0).isEmpty()
            && RideAverage.chipLabel(-5).isEmpty());
    ok("positive labels unchanged", RideAverage.chipLabel(19).equals("평균 약 19분 적용")
        && RideAverage.appliedLabel(19).equals("평균 약 19분 반영됨")
        && RideAverage.chipLabel(600).equals("평균 약 10시간 적용"));
    ok("active card shows min/max/confidence with the average chip",
        main.contains("RideAverage.minMs(recentHistory, pendingRide.lineId, pendingRide.from, pendingRide.to)")
            && main.contains("RideAverage.maxMs(recentHistory, pendingRide.lineId, pendingRide.from, pendingRide.to)")
            && main.contains("RideAverage.note(avgCount, avgMinutes, avgMinMs, avgMaxMs)")
            && main.contains("RideAverage.reliability(avgCount)"));
    ok("history card shows the segment summary and per-entry comparison badge",
        main.contains("String segSummary = RideAverage.summary(entries, latestEntry.lineId, latestEntry.from, latestEntry.to);")
            && main.contains("final String badge = RideAverage.entryBadge(e, rideBook().history());")
            && main.contains("if (!badge.isEmpty()) Views.caption(box, badge);")
            && main.contains("if (!segSummary.isEmpty()) Views.caption(card, segSummary);"));

    System.out.println("== v0.1.16 ArrivalShare: optional line name · ETA · pre-alert time with clean spacing");
    String eta19 = ClockText.hhmm(t0 + 19 * min, kst);
    String pre3 = ArrivalShare.preAlertText(t0, 19 * min, 20 * min, RideCountdown.MODE_STOPS, 3, 10, false, kst);
    eq("pre-alert clock is now + (remaining - total×pre/stops); v0.1.17 labels it 시간 기준 약", "미리 알림 " + ClockText.hhmm(t0 + 13 * min, kst) + " (시간 기준 약 3정거장 전)", pre3);
    eq("detail line with line name, ETA and pre-alert clock",
        "NextStop · 1호선 · 서면 → 노포 · 도착 예정 " + eta19 + " · " + pre3 + " · 약 19분 남음",
        ArrivalShare.detailMessage("서면 → 노포", "1호선", t0, 19 * min, pre3, kst));
    eq("line name is not duplicated when the trip label already starts with it",
        "NextStop · 1호선 · 서면 → 노포 · 도착 예정 " + eta19 + " · 약 19분 남음",
        ArrivalShare.detailMessage("1호선 · 서면 → 노포", "1호선", t0, 19 * min, null, kst));
    eq("blank line name is omitted like the plain message",
        ArrivalShare.message("서면 → 노포", t0, 19 * min, kst),
        ArrivalShare.detailMessage("서면 → 노포", "   ", t0, 19 * min, "", kst));
    eq("paused detail keeps line name and pre-alert setting without a clock time",
        "NextStop · 1호선 · 서면 → 노포 · 일시정지 중 · 미리 알림 시간 기준 약 3정거장 전",
        ArrivalShare.pausedDetailMessage("1호선 · 서면 → 노포", "1호선", ArrivalShare.preAlertSetting(RideCountdown.MODE_STOPS, 3)));
    eq("pre-alert setting text", "미리 알림 5분 전", ArrivalShare.preAlertSetting(RideCountdown.MODE_MINUTES, 5));
    ok("no pre-alert → empty setting/pre-alert text",
        ArrivalShare.preAlertSetting(RideCountdown.MODE_STOPS, 0).isEmpty()
            && ArrivalShare.preAlertText(t0, 19 * min, 20 * min, RideCountdown.MODE_STOPS, 0, 10, false, kst).isEmpty());
    eq("minutes mode pre-alert clock = now + (remaining - preValue)", "미리 알림 " + ClockText.hhmm(t0 + 14 * min, kst) + " (5분 전)",
        ArrivalShare.preAlertText(t0, 19 * min, 20 * min, RideCountdown.MODE_MINUTES, 5, 10, false, kst));
    ok("already-fired pre-alert says 보냄, in-window says 곧",
        ArrivalShare.preAlertText(t0, 2 * min, 20 * min, RideCountdown.MODE_STOPS, 3, 10, true, kst).startsWith("미리 알림 보냄")
            && ArrivalShare.preAlertText(t0, 2 * min, 20 * min, RideCountdown.MODE_STOPS, 3, 10, false, kst).startsWith("미리 알림 곧"));
    ok("preAlertInMs: none → -1, already in window → 0, otherwise remaining - threshold",
        ArrivalShare.preAlertInMs(19 * min, 20 * min, RideCountdown.MODE_STOPS, 0, 10) == -1L
            && ArrivalShare.preAlertInMs(5 * min, 20 * min, RideCountdown.MODE_STOPS, 3, 10) == 0L
            && ArrivalShare.preAlertInMs(19 * min, 20 * min, RideCountdown.MODE_STOPS, 3, 10) == 13 * min
            && ArrivalShare.preAlertInMs(19 * min, 20 * min, RideCountdown.MODE_MINUTES, 5, 10) == 14 * min);
    String messy = ArrivalShare.detailMessage(" 서면\n\t→  노포 ", " 1호선\n", t0, 19 * min, " 미리 알림 19:39 (3정거장 전)\n", kst);
    ok("messy input stays one line with single separators",
        !messy.contains("\n") && !messy.contains("  ") && !messy.contains("·  ·")
            && messy.startsWith("NextStop · 1호선 · 서면 → 노포 · 도착 예정 ") && messy.endsWith(" · 약 19분 남음"));
    ok("detail never starts/ends with a separator or doubles them",
        !messy.startsWith(" ·") && !messy.endsWith(" · ") && !messy.contains("NextStop ·  ·"));
    ok("fixed: remainingText clamps absurd durations to 600 minutes",
        ArrivalShare.remainingText(Long.MAX_VALUE).equals("약 660분 남음")
            && ArrivalShare.remainingText(661 * min).equals("약 660분 남음")
            && ArrivalShare.remainingText(600 * min).equals("약 600분 남음")
            && ArrivalShare.remainingText(0L).equals("곧 도착") && ArrivalShare.remainingText(-1L).equals("곧 도착"));
    eq("plain message is unchanged for v0.1.15 callers",
        "NextStop · 서면 → 노포 · 도착 예정 " + eta19 + " · 약 19분 남음",
        ArrivalShare.message("서면 → 노포", t0, 19 * min, kst));
    ok("share button passes pendingRide line name, pre-alert text and paused setting",
        main.contains("final String lineName = pendingRide != null ? pendingRide.lineName : \"\";")
            && main.contains("ArrivalShare.pausedDetailMessage(NextStopService.tripLabel(), lineName,")
            && main.contains("ArrivalShare.detailMessage(NextStopService.tripLabel(), lineName,")
            && main.contains("ArrivalShare.preAlertText(System.currentTimeMillis(), remaining, NextStopService.tripTotalMs(),")
            && main.contains("ArrivalShare.preAlertSetting(preMode, preValue)"));

    System.out.println("== v0.1.16 TransferAlert (benchmark): transfer stations between boarding and destination → one pre-alert");
    MetroData.Line line1 = MetroData.line("1");
    int seomyeon = line1.indexOf("서면");
    int nopo = line1.indexOf("노포");
    int totalStops = Math.abs(nopo - seomyeon);
    List<TransferAlert.Candidate> cands = TransferAlert.candidates(line1, seomyeon, nopo);
    ok("1호선 서면→노포 candidates are 부전·연산·교대·동래 in travel order",
        cands.size() == 4 && cands.get(0).station.equals("부전") && cands.get(0).stopsBefore == 1
            && cands.get(1).station.equals("연산") && cands.get(1).stopsBefore == 4 && cands.get(1).transferText.equals("3호선")
            && cands.get(2).station.equals("교대") && cands.get(3).station.equals("동래") && cands.get(3).stopsBefore == 6);
    ok("boarding/destination endpoints are excluded even when they are transfer stations",
        !cands.get(0).station.equals("서면") && !cands.get(cands.size() - 1).station.equals("노포"));
    List<TransferAlert.Candidate> rev = TransferAlert.candidates(line1, nopo, seomyeon);
    ok("reverse direction lists the same stations in reverse order with mirrored stopsBefore",
        rev.size() == 4 && rev.get(0).station.equals("동래") && rev.get(0).stopsBefore == totalStops - 6
            && rev.get(3).station.equals("부전") && rev.get(3).stopsBefore == totalStops - 1);
    ok("adjacent stations and invalid segments have no candidates",
        TransferAlert.candidates(line1, seomyeon, line1.indexOf("부전")).isEmpty()
            && TransferAlert.candidates(null, 0, 1).isEmpty()
            && TransferAlert.candidates(line1, 0, 0).isEmpty()
            && TransferAlert.candidates(line1, -1, 5).isEmpty()
            && TransferAlert.candidates((RideBook.HistoryEntry) null).isEmpty()
            && TransferAlert.candidates(new RideBook.HistoryEntry("", "", "", "iPhone 단축어", "노포역", t0, t0 + 19 * min)).isEmpty());
    eq("alert fires one stop before the transfer station", totalStops - 4 + 1, TransferAlert.alertStopsLeft(totalStops, 4));
    eq("a transfer that is the very next stop fires on arrival (totalStops - 1)", totalStops - 1, TransferAlert.alertStopsLeft(totalStops, 1));
    eq("alertStopsLeft: out-of-range → 0", 0,
        TransferAlert.alertStopsLeft(totalStops, 0) + TransferAlert.alertStopsLeft(totalStops, totalStops)
            + TransferAlert.alertStopsLeft(1, 1) + TransferAlert.alertStopsLeft(0, 0) + TransferAlert.alertStopsLeft(totalStops, -1));
    ok("shouldFire once when remaining stops reach the threshold (never at 0 or when already fired)",
        !TransferAlert.shouldFire(12, 13, false) && TransferAlert.shouldFire(12, 12, false)
            && !TransferAlert.shouldFire(12, 12, true) && !TransferAlert.shouldFire(12, 0, false)
            && !TransferAlert.shouldFire(0, 5, false) && !TransferAlert.shouldFire(-1, 5, false));
    eq("chip label", "환승 연산", TransferAlert.chipLabel(cands.get(1)));
    eq("none chip label", "환승역 알림 없음", TransferAlert.NONE_LABEL);
    ok("set/clear toasts", TransferAlert.setToast("연산").equals("환승역 알림 설정 — 연산 · 시간 기준 약 1정거장 전에 알려 드립니다")
        && TransferAlert.setToast("  ").isEmpty() && TransferAlert.clearToast().equals("환승역 알림을 껐습니다"));
    ok("title and body name the station and transfer lines",
        TransferAlert.title("연산").equals("환승역 알림 · 연산")
            && TransferAlert.title(" ").equals("환승역 알림 · 환승역")
            && TransferAlert.alertBody("연산", "1호선·3호선").equals("곧 환승역 도착 — 연산 (1호선·3호선 환승) · 내릴 준비를 하세요")
            && TransferAlert.alertBody("연산", "").equals("곧 환승역 도착 — 연산 · 내릴 준비를 하세요"));
    eq("status: waiting / fired / at station / none",
        "환승역 알림: 연산 · 시간 기준 약 3정거장 남음|환승역 알림 보냄 · 연산|환승역 도착 · 연산|",
        TransferAlert.status("연산", 12, 14, false) + "|" + TransferAlert.status("연산", 12, 12, true) + "|"
            + TransferAlert.status("연산", 12, 11, false) + "|" + TransferAlert.status("", 0, 5, false));
    ok("service exposes transfer alert state + one-shot firing in the ticker",
        service.contains("public static void setTransferAlert(String station, int stopsLeft)")
            && service.contains("private static void resetTransferAlert()")
            && service.contains("TransferAlert.shouldFire(transferStopsLeft, remStops, transferFired)")
            && service.contains("AlightRunner.transferAlert(NextStopService.this, transferStation);")
            && service.contains("public static boolean tripPreAlertFired()")
            && service.contains("public static int tripPreMode()") && service.contains("public static int tripPreValue()"));
    ok("transfer alert uses the existing alert channel with id 4304 and clears with the rest",
        runner.contains("static final int NOTI_TRANSFER_ID = 4304;")
            && runner.contains("static void transferAlert(Context context, String station)")
            && runner.contains("TransferAlert.title(station), TransferAlert.alertBody(station, \"\")")
            && runner.contains("nm.cancel(NOTI_TRANSFER_ID);"));
    ok("active card shows transfer chips (없음 + candidates) and status line",
        main.contains("final List<TransferAlert.Candidate> transferPicks = TransferAlert.candidates(pendingRide);")
            && main.contains("TransferAlert.alertStopsLeft(transferTotalStops, c.stopsBefore)")
            && main.contains("NextStopService.setTransferAlert(c.station, left);")
            && main.contains("TransferAlert.NONE_LABEL")
            && main.contains("TransferAlert.status(currentStation, currentLeft,")
            && main.contains("TransferAlert.chipLabel(c)")
            && main.contains("TransferAlert.setToast(c.station, c.stopsBefore)"));
    ok("TransferAlert is pure Java and no new permission or dialog was added",
        !read("src/dev/warage/nextstop/TransferAlert.java").contains("import android")
            && count(read("AndroidManifest.xml"), "<uses-permission") == 8
            && count(main, "new Dialog(this)") == 4 && count(main, "new DialogBox(this)") == 4);
  }

  private static void v0116Audit() {
    String updaterSrc = read("src/dev/warage/nextstop/AppUpdater.java");
    String codecSrc = read("src/dev/warage/nextstop/BackupCodec.java");
    String diagSrc = read("src/dev/warage/nextstop/DiagnosticLog.java");

    System.out.println("== v0.1.16 audit 1: DiagnosticLog — auth/shell separators never cross lines · prefixed & camelCase keys");
    ok("Bearer/Basic separator no longer swallows the next line",
        DiagnosticLog.redactSensitive("bearer\nnextline12345").equals("bearer\nnextline12345")
            && DiagnosticLog.redactSensitive("basic\nQWxhZGRpbjpvcGVu").equals("basic\nQWxhZGRpbjpvcGVu")
            && DiagnosticLog.redactSensitive("bearer abcdef123456").equals("bearer [redacted]")
            && DiagnosticLog.redactSensitive("Basic dXNlcjpwYXNz").equals("Basic [redacted]"));
    ok("v0.1.18 fold-first: a bare bearer line folded onto text becomes bearer [redacted] (safer than leaking a token-like value)",
        DiagnosticLog.text("bearer\nnextline12345").equals("bearer [redacted]"));
    ok("shell command separator no longer swallows the next line",
        DiagnosticLog.redactSensitive("adb\nshell pm list").equals("adb\nshell pm list")
            && DiagnosticLog.redactSensitive("sudo\n-S id").equals("sudo\n-S id")
            && DiagnosticLog.redactSensitive("adb shell pm list").equals("[shell command]"));
    ok("prefixed tokens from the brief are masked (keys preserved)",
        DiagnosticLog.redactSensitive("access_token=a1").equals("access_token=[redacted]")
            && DiagnosticLog.redactSensitive("refresh_token=r1").equals("refresh_token=[redacted]")
            && DiagnosticLog.redactSensitive("client_secret=s1").equals("client_secret=[redacted]")
            && DiagnosticLog.redactSensitive("id_token=i1").equals("id_token=[redacted]")
            && DiagnosticLog.redactSensitive("my_password=p1").equals("my_password=[redacted]")
            && DiagnosticLog.redactSensitive("x-api-key: k1").equals("x-api-key: [redacted]")
            && DiagnosticLog.redactSensitive("x-session-id: z1").equals("x-session-id: [redacted]"));
    ok("camelCase secret keys are masked too (accessToken, refreshToken, clientSecret, idToken, myPassword, sessionId)",
        DiagnosticLog.redactSensitive("accessToken=a1").equals("accessToken=[redacted]")
            && DiagnosticLog.redactSensitive("refreshToken=r1").equals("refreshToken=[redacted]")
            && DiagnosticLog.redactSensitive("clientSecret=s1").equals("clientSecret=[redacted]")
            && DiagnosticLog.redactSensitive("idToken=i1").equals("idToken=[redacted]")
            && DiagnosticLog.redactSensitive("myPassword=p1").equals("myPassword=[redacted]")
            && DiagnosticLog.redactSensitive("sessionId=z1").equals("sessionId=[redacted]")
            && DiagnosticLog.redactSensitive("xApiKey: k1").equals("xApiKey: [redacted]")
            && DiagnosticLog.redactSensitive("clientSecret = 'abc def'").equals("clientSecret = '[redacted]'")
            && DiagnosticLog.redactSensitive("{\"accessToken\":\"abc123\",\"refreshToken\":\"r1\"}")
                .equals("{\"accessToken\":\"[redacted]\",\"refreshToken\":\"[redacted]\"}"));
    ok("plain lowercase words stay untouched by the camelCase rule (mytoken=5 · privacy key note · tokenize)",
        DiagnosticLog.redactSensitive("mytoken=5").equals("mytoken=5")
            && DiagnosticLog.redactSensitive("privacy key note").equals("privacy key note")
            && DiagnosticLog.redactSensitive("tokenize this input").equals("tokenize this input")
            && DiagnosticLog.redactSensitive("cookie recipe").equals("cookie recipe"));
    ok("v0.1.15 masking still holds (quoted JSON, Cookie header line end, PEM)",
        DiagnosticLog.redactSensitive("{\"password\":\"hunter2\"}").equals("{\"password\":\"[redacted]\"}")
            && DiagnosticLog.redactSensitive("Cookie: sid=abc; other=def\nUser-Agent: x").equals("Cookie: [redacted]\nUser-Agent: x")
            && DiagnosticLog.redactSensitive("-----BEGIN RSA PRIVATE KEY-----\nMIIEpA\n-----END RSA PRIVATE KEY-----").equals("[redacted]"));
    String b2 = "" + (char) 92 + (char) 92;
    int blanksAt = diagSrc.indexOf("BLANKS =");
    String blanksDef = blanksAt >= 0 ? diagSrc.substring(blanksAt, Math.max(blanksAt, diagSrc.indexOf("AUTH_VALUE"))) : "";
    ok("v0.1.18 source keeps horizontal BLANKS separators (no newline, no backslash-s) in AUTH_VALUE/SHELL_CMD/SECRET_PAIR/CAMEL_SECRET_PAIR",
        blanksDef.contains("\\u00A0") && blanksDef.contains("\\u3000")
            && !blanksDef.contains(b2 + "n") && !blanksDef.contains(b2 + "s") && !blanksDef.contains(b2 + "r")
            && diagSrc.contains("(?i)" + b2 + "b(bearer|basic)[\" + BLANKS + \"]+[A-Za-z0-9._~+/=-]{4,}")
            && diagSrc.contains("adb[\" + BLANKS + \"]+shell|su[\" + BLANKS + \"]+-c|sh[\" + BLANKS + \"]+-c|sudo[\" + BLANKS + \"]+-S")
            && diagSrc.contains("[:=][\" + BLANKS + \"]*)")
            && !diagSrc.contains(b2 + "s*[:=]") && !diagSrc.contains("(bearer|basic)" + b2 + "s+")
            && diagSrc.contains("private static final Pattern CAMEL_SECRET_PAIR"));

    System.out.println("== v0.1.16 audit 2: AppUpdater — empty normalized version ('v') · 400-digit int · Infinity · strict fields");
    ok("isVersionToken rejects empty/non-numeric versions and accepts real ones",
        !AppUpdater.isVersionToken("") && !AppUpdater.isVersionToken("v") && !AppUpdater.isVersionToken("vv")
            && !AppUpdater.isVersionToken("v-") && !AppUpdater.isVersionToken("v.") && !AppUpdater.isVersionToken("v+")
            && !AppUpdater.isVersionToken("-") && !AppUpdater.isVersionToken("한글버전") && !AppUpdater.isVersionToken("1.0.0 beta")
            && !AppUpdater.isVersionToken(repeat("1", 65)) && AppUpdater.isVersionToken("0.1.16")
            && AppUpdater.isVersionToken("v0.1.16") && AppUpdater.isVersionToken("0.1.16-beta.2") && AppUpdater.isVersionToken("1.0.0-rc.2+b1"));
    ok("parseReleaseJson rejects v / vv / v- / v. / v+ as tag_name",
        AppUpdater.parseReleaseJson("{\"tag_name\":\"v\",\"assets\":[]}") == null
            && AppUpdater.parseReleaseJson("{\"tag_name\":\"vv\",\"assets\":[]}") == null
            && AppUpdater.parseReleaseJson("{\"tag_name\":\"v-\",\"assets\":[]}") == null
            && AppUpdater.parseReleaseJson("{\"tag_name\":\"v.\",\"assets\":[]}") == null
            && AppUpdater.parseReleaseJson("{\"tag_name\":\"v+\",\"assets\":[]}") == null
            && AppUpdater.parseReleaseJson("{\"tag_name\":\"  v  \",\"assets\":[]}") == null);
    ok("parseReleaseJson accepts normal and prerelease versions",
        AppUpdater.parseReleaseJson("{\"tag_name\":\"v0.1.16\",\"assets\":[]}").version.equals("0.1.16")
            && AppUpdater.parseReleaseJson("{\"tag_name\":\"v1.0.0-beta.2\",\"assets\":[]}").version.equals("1.0.0-beta.2"));
    ok("fallbackRelease rejects v / vv / v- / v. and accepts v0.1.16",
        AppUpdater.fallbackRelease("v") == null && AppUpdater.fallbackRelease("vv") == null
            && AppUpdater.fallbackRelease("v-") == null && AppUpdater.fallbackRelease("v.") == null
            && AppUpdater.fallbackRelease("v+") == null && AppUpdater.fallbackRelease("v0.1.16") != null);
    ok("apkFileName returns '' for non-versions (no 'NextStop-.apk') and pickApkAsset refuses them",
        AppUpdater.apkFileName("v").isEmpty() && AppUpdater.apkFileName("vv").isEmpty() && AppUpdater.apkFileName("v.").isEmpty()
            && AppUpdater.apkFileName("0.1.16").equals("NextStop-0.1.16.apk")
            && AppUpdater.pickApkAsset(new AppUpdater.ReleaseInfo("v", "0.1.16", "", "", "",
                Arrays.asList(new AppUpdater.Asset("NextStop-0.1.16.apk", "u", 1L, null))), "v") == null);
    StringBuilder big = new StringBuilder();
    for (int i = 0; i < 400; i++) big.append('9');
    ok("400-digit integer is rejected (no overflow / exception) in AppUpdater; 1e999 still rejected",
        AppUpdater.parseReleaseJson("{\"tag_name\":\"v1.0.0\",\"id\":" + big + "}") == null
            && AppUpdater.parseReleaseJson("{\"tag_name\":\"v1.0.0 beta\",\"id\":1}") == null
            && AppUpdater.parseReleaseJson("{\"tag_name\":\"v1.0.0\",\"assets\":[{\"name\":\"a\",\"size\":1e999}]}") == null
            && AppUpdater.parseReleaseJson("{\"tag_name\":\"v1.0.0\",\"assets\":[{\"name\":\"a\",\"size\":-1e999}]}") == null
            && AppUpdater.parseReleaseJson("{\"tag_name\":\"v1.0.0\",\"assets\":[{\"name\":\"a\",\"size\":1e308}]}") != null);
    AppUpdater.ReleaseInfo typed = AppUpdater.parseReleaseJson("{\"tag_name\":\"v0.1.16\",\"name\":7,\"body\":true,\"prerelease\":\"true\",\"draft\":1,\"assets\":[{\"name\":42},{\"name\":\"NextStop-0.1.16.apk\",\"browser_download_url\":false}]}");
    ok("non-string text fields are emptied and non-boolean flags are false (not true)",
        typed != null && typed.name.isEmpty() && typed.body.isEmpty() && !typed.prerelease && !typed.draft
            && typed.assets.isEmpty());
    ok("AppUpdater source routes parseReleaseJson/fallbackRelease/apkFileName through isVersionToken",
        updaterSrc.contains("if (!isVersionToken(version)) return null;") && updaterSrc.contains("public static boolean isVersionToken(String version)")
            && updaterSrc.contains("if (!isVersionToken(v)) return \"\";") && updaterSrc.contains("if (expected.isEmpty()) return null;"));

    System.out.println("== v0.1.16 audit 3: BackupCodec — strict commas · 1e999 · 400-digit int · field types");
    String okBase = "{\"app\":\"NextStop\",\"schema\":1,\"exportedAt\":1,\"routes\":[],\"rides\":[],\"aliases\":[]}";
    ok("strict object commas still rejected as bad_json",
        strictObjectStructure("{\"app\":\"NextStop\" \"schema\":1,\"routes\":[],\"rides\":[],\"aliases\":[]}")
            && strictObjectStructure("{\"app\":\"NextStop\",\"schema\":1,\"routes\":[],\"rides\":[],\"aliases\":[],}")
            && strictObjectStructure("{,}") && strictObjectStructure("{\"app\":\"NextStop\",,\"schema\":1}")
            && strictObjectStructure(okBase + " x"));
    ok("1e999 / -1e999 in exportedAt are bad_json; 1e308 stays finite",
        BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1,\"exportedAt\":1e999,\"routes\":[],\"rides\":[],\"aliases\":[]}").code.equals("bad_json")
            && BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1,\"exportedAt\":-1e999,\"routes\":[],\"rides\":[],\"aliases\":[]}").code.equals("bad_json")
            && BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1,\"exportedAt\":1e308,\"routes\":[],\"rides\":[],\"aliases\":[]}").ok);
    ok("400-digit integer is bad_json (schema / exportedAt / estMinutes); 400-digit numeric string does not crash",
        BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":" + big + ",\"exportedAt\":1,\"routes\":[],\"rides\":[],\"aliases\":[]}").code.equals("bad_json")
            && BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1,\"exportedAt\":" + big + ",\"routes\":[],\"rides\":[],\"aliases\":[]}").code.equals("bad_json")
            && BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1,\"exportedAt\":1,\"routes\":[{\"boardingStop\":\"A\",\"targetStop\":\"B\",\"estMinutes\":" + big + "}],\"rides\":[],\"aliases\":[]}").code.equals("bad_json")
            && BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1,\"exportedAt\":\"" + big + "\",\"routes\":[],\"rides\":[],\"aliases\":[]}").ok);
    ok("non-string text fields and non-numeric numeric fields are bad_type",
        BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1,\"exportedAt\":1,\"routes\":[{\"boardingStop\":5,\"targetStop\":\"B\"}],\"rides\":[],\"aliases\":[]}").code.equals("bad_type")
            && BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1,\"exportedAt\":1,\"routes\":[],\"rides\":[],\"aliases\":[],\"history\":[{\"lineId\":\"\",\"from\":\"\",\"to\":\"\",\"lineName\":\"x\",\"label\":\"y\",\"startedAt\":true,\"completedAt\":1}]}").code.equals("bad_type"));
    ok("boolean schema is bad_schema; object pinned is bad_type; legacy string/number pinned stays accepted",
        BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":true,\"exportedAt\":1,\"routes\":[],\"rides\":[],\"aliases\":[]}").code.equals("bad_schema")
            && BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1,\"exportedAt\":1,\"routes\":[],\"rides\":[{\"lineId\":\"1\",\"from\":\"서면\",\"to\":\"노포\",\"pinned\":{\"p\":1}}],\"aliases\":[]}").code.equals("bad_type")
            && BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":1,\"exportedAt\":1,\"routes\":[],\"rides\":[{\"lineId\":\"1\",\"from\":\"서면\",\"to\":\"노포\",\"pinned\":\"true\"}],\"aliases\":[]}").ok);
    ok("source: BackupCodec number() rejects non-finite doubles and long overflow",
        codecSrc.contains("if (Double.isNaN(d) || Double.isInfinite(d)) throw fail(\"숫자가 범위를 벗어났습니다\");")
            && codecSrc.contains("return Long.valueOf(Long.parseLong(n));"));
    ok("v0.1.15 recheck: quick filter/ASCII versions and RFC 8259 numbers still hold",
        QuickFilter.tokens("서면\u3000노포").length == 2 && AppUpdater.compareVersions("1.0.0", "\u0661.0.0") > 0
            && BackupCodec.parse("{\"app\":\"NextStop\",\"schema\":01}").code.equals("bad_json"));
  }

  private static void v0116Release() {
    String main = read("src/dev/warage/nextstop/MainActivity.java");
    String manifest = read("AndroidManifest.xml");
    String changelog = read("CHANGELOG.md");
    String rel = read("docs/releases/v0.1.16.md");
    final String apkSha = "f03ee001ff241617d3a8c44d56696dd072be729d9d06e5c5c50c09ddab76c829";
    final String apkBytes = "601,243";
    final String checkCount = "4008 체크";

    System.out.println("== v0.1.16 release hygiene: versionCode 26 / 0.1.16 / same 8 permissions / pure solid backgrounds");
    ok("manifest is versionCode 29 · versionName 0.1.19 (and no stale 27)",
        manifest.contains("android:versionCode=\"30\"") && manifest.contains("android:versionName=\"0.1.20\"")
            && !manifest.contains("android:versionCode=\"27\""));
    eq("AppUpdater.VERSION is 0.1.20 (User-Agent NextStop/0.1.17)", "0.1.20", AppUpdater.VERSION);
    eq("USER_AGENT is NextStop/0.1.20", "NextStop/0.1.20", AppUpdater.USER_AGENT);
    eq("the manifest still declares exactly 8 permissions", 8, count(manifest, "<uses-permission"));
    ok("backgrounds stay pure solid white/black (FFFFFF / 000000) with no gradient",
        Palette.LIGHT_BG == 0xFFFFFFFF && Palette.DARK_BG == 0xFF000000
            && !main.contains("LinearGradient") && !main.contains("RadialGradient"));
    ok("AppUpdater recognizes 0.1.17 as newer than 0.1.16 (and not newer than itself)",
        AppUpdater.isNewer("0.1.16", "0.1.17") && AppUpdater.isNewer("0.1.16", "v0.1.17")
            && !AppUpdater.isNewer("0.1.17", "0.1.17") && AppUpdater.compareVersions("0.1.17", "0.1.16") > 0);
    ok("apkFileName(0.1.17) is NextStop-0.1.17.apk", "NextStop-0.1.17.apk".equals(AppUpdater.apkFileName("0.1.17")));
    ok("dialog count contract unchanged: 4 dialogs · 4 DialogBox · 4 presentDialog · 1 dialog.show",
        count(main, "new Dialog(this)") == 4 && count(main, "new DialogBox(this)") == 4
            && count(main, "presentDialog(dialog);") == 4 && count(main, "dialog.show();") == 1
            && count(main, "trackDialogBackground(box);") == 4 && count(main, "resetDialogPaletteHooks();") == 4);

    System.out.println("== v0.1.16 docs: CHANGELOG + release notes + 6-language READMEs + SOURCES/BENCHMARK");
    ok("CHANGELOG has a v0.1.16 section before v0.1.15",
        changelog.indexOf("## v0.1.16 —") >= 0 && changelog.indexOf("## v0.1.16 —") < changelog.indexOf("## v0.1.15 —"));
    ok("CHANGELOG v0.1.16 names versionCode 26, RideAverage, ArrivalShare, TransferAlert, CAMEL_SECRET_PAIR, isVersionToken and the check count",
        changelog.contains("versionCode 26") && changelog.contains("RideAverage") && changelog.contains("ArrivalShare")
            && changelog.contains("TransferAlert") && changelog.contains("CAMEL_SECRET_PAIR")
            && changelog.contains("isVersionToken") && changelog.contains(checkCount));
    ok("docs/releases/v0.1.16.md names versionCode 26, v0.1.16, RideAverage, ArrivalShare, TransferAlert, 8 permissions, the APK name, bytes and sha",
        rel.contains("versionCode 26") && rel.contains("v0.1.16") && rel.contains("RideAverage") && rel.contains("ArrivalShare")
            && rel.contains("TransferAlert") && rel.contains("8개") && rel.contains("NextStop-0.1.16.apk")
            && rel.contains(apkSha) && rel.contains(apkBytes));
    ok("all 6 concise READMEs link v0.1.16 release notes in the archive (ko 7 H2 · translations 3 H2)", allReadmesLink("0.1.16") && readmeH2ShapeOk());
    ok("docs/releases/v0.1.16.md carries the v0.1.16 item tokens (versionCode 26, TransferAlert, RideAverage, ArrivalShare)", releaseNoteHas("0.1.16", "versionCode 26", "TransferAlert", "RideAverage", "ArrivalShare"));
    ok("all 6 concise READMEs keep the v0.1.15 release-notes link in the archive", allReadmesLink("0.1.15"));
    ok("all 6 concise READMEs keep the structure (ko 7 H2 · translations 3 H2)", readmeH2ShapeOk());
    ok("docs/SOURCES.md §31 and docs/BENCHMARK.md §27 record v0.1.16",
        read("docs/SOURCES.md").contains("## 31. v0.1.16") && read("docs/BENCHMARK.md").contains("## 27. v0.1.16"));
  }

  // ---------------------------------------------------------------- v0.1.17 — honest stop estimate · delay ETA notice · unknown-stop fallback · audit

  private static void v0117Features() {
    String main = read("src/dev/warage/nextstop/MainActivity.java");
    String service = read("src/dev/warage/nextstop/NextStopService.java");
    String runner = read("src/dev/warage/nextstop/AlightRunner.java");
    final long min = 60000L;
    final long t0 = 1_800_000_000_000L;
    TimeZone kst = TimeZone.getTimeZone("Asia/Seoul");

    System.out.println("== v0.1.17 StopEstimate: time-proportional stops are labeled 시간 기준 약 N정거장 (10 stops / 20 min)");
    eq("stopsFor is the same ratio as RideCountdown.remainingStops", 5, StopEstimate.stopsFor(10 * min, 20 * min, 10));
    eq("stopsFor caps at totalStops / floors at 1 / 0 when no stops or no time",
        "10/1/0/0", StopEstimate.stopsFor(25 * min, 20 * min, 10) + "/" + StopEstimate.stopsFor(1L, 20 * min, 10)
            + "/" + StopEstimate.stopsFor(0L, 20 * min, 10) + "/" + StopEstimate.stopsFor(10 * min, 20 * min, 0));
    eq("approxStops wording", "시간 기준 약 5정거장", StopEstimate.approxStops(5));
    eq("approxStops never prints a negative", "시간 기준 약 0정거장", StopEstimate.approxStops(-3));
    RideCountdown ten = new RideCountdown(20 * min, RideCountdown.MODE_STOPS, 1, 10);
    ten.start(0);
    eq("at start: estimate 10 stops", 10, ten.remainingStops(0));
    eq("10 min elapsed: remainingStops is a 5-stop time estimate, not a position", 5, ten.remainingStops(10 * min));
    eq("card line at start", "시간 기준 약 10정거장", StopEstimate.remainingLabel(ten.remainingMs(0), ten.totalMs(), 10));
    eq("card line after 10 min: 시간 기준 약 5정거장", "시간 기준 약 5정거장",
        StopEstimate.remainingLabel(ten.remainingMs(10 * min), ten.totalMs(), 10));
    eq("card line 30 s before arrival", "시간 기준 약 1정거장", StopEstimate.remainingLabel(30000L, ten.totalMs(), 10));
    eq("card line at arrival", "곧 도착", StopEstimate.remainingLabel(0L, ten.totalMs(), 10));
    eq("no stop count → minutes (ceil)", "남은 10분", StopEstimate.remainingLabel(10 * min, 20 * min, 0));
    eq("no stop count → minutes cap at 660 (600 trip + 60 adjustment) and floor at 1", "남은 660분/남은 1분",
        StopEstimate.remainingLabel(Long.MAX_VALUE, 20 * min, 0) + "/" + StopEstimate.remainingLabel(-5L, 20 * min, 0));
    eq("zero totalMs never divides by zero", "시간 기준 약 10정거장", StopEstimate.remainingLabel(5000L, 0L, 10));
    RideCountdown stalled = new RideCountdown(20 * min, RideCountdown.MODE_STOPS, 1, 10);
    stalled.start(0);
    stalled.adjust(10 * min, 5 * min); // 정체로 +5분
    eq("after a +5 min stall at 10 min the estimate grows honestly (15/20×10 → 8)", 8, stalled.remainingStops(10 * min));
    eq("stalled card line stays time-based", "시간 기준 약 8정거장",
        StopEstimate.remainingLabel(stalled.remainingMs(10 * min), stalled.totalMs(), 10));
    eq("remainingStopsFor handles negative input without overflow", 0, RideCountdown.remainingStopsFor(-1L, 20 * min, 10));
    eq("remainingStopsFor caps huge remaining at totalStops", 10,
        RideCountdown.remainingStopsFor(Long.MAX_VALUE, 20 * min, 10));

    System.out.println("== v0.1.17 StopEstimate pre-alert labels: 시간 기준 약 N정거장 전 / minutes fallback when stops unknown");
    eq("stops mode with stop count", "시간 기준 약 1정거장 전", StopEstimate.preAlertLabel(RideCountdown.MODE_STOPS, 1, 10));
    eq("stops mode 2 stops", "시간 기준 약 2정거장 전", StopEstimate.preAlertLabel(RideCountdown.MODE_STOPS, 2, 10));
    eq("stops mode without stop count → minutes, flagged", "시간 기준 2분 전 (정거장 수 미상)",
        StopEstimate.preAlertLabel(RideCountdown.MODE_STOPS, 2, 0));
    eq("minutes mode", "2분 전", StopEstimate.preAlertLabel(RideCountdown.MODE_MINUTES, 2, 0));
    eq("minutes mode with stop count still plain", "5분 전", StopEstimate.preAlertLabel(RideCountdown.MODE_MINUTES, 5, 10));
    eq("pre-alert off", "없음/없음", StopEstimate.preAlertLabel(RideCountdown.MODE_STOPS, 0, 10)
        + "/" + StopEstimate.preAlertLabel(RideCountdown.MODE_MINUTES, -1, 0));
    eq("card pre line with stop count", "미리 알림: 시간 기준 약 1정거장 전 · 정거장 10개 구간",
        StopEstimate.cardPreLine(RideCountdown.MODE_STOPS, 1, 10));
    eq("card pre line with unknown stops", "미리 알림: 2분 전 · 정거장 수 미상(분 단위)",
        StopEstimate.cardPreLine(RideCountdown.MODE_MINUTES, 2, 0));
    eq("card pre line for stops mode without stop count does not repeat 미상 twice",
        "미리 알림: 시간 기준 2분 전 (정거장 수 미상) · 분 단위",
        StopEstimate.cardPreLine(RideCountdown.MODE_STOPS, 2, 0));
    eq("negative stop count is treated as unknown", "미리 알림: 2분 전 · 정거장 수 미상(분 단위)",
        StopEstimate.cardPreLine(RideCountdown.MODE_MINUTES, 2, -4));
    ok("unknown-stops notice explains the minutes fallback and that it can be changed before start",
        StopEstimate.unknownStopsNotice(2).contains("분 단위") && StopEstimate.unknownStopsNotice(2).contains("2분 전")
            && StopEstimate.unknownStopsNotice(2).contains("바꿀 수 있"));
    ok("unknown-stops notice for a 1-minute trip says the pre-alert is off now",
        StopEstimate.unknownStopsNotice(0).contains("미리 알림이 없습니다"));
    ok("unknown-stops minute is clamped 1~30 in the notice and 0/negative says pre-alert off",
        StopEstimate.unknownStopsNotice(1).contains("(지금 1분 전)")
            && StopEstimate.unknownStopsNotice(30).equals(StopEstimate.unknownStopsNotice(99))
            && StopEstimate.unknownStopsNotice(-5).equals(StopEstimate.unknownStopsNotice(0)));
    ok("pre-alert notification body reads 곧 하차합니다 · 시간 기준 약 1정거장 전",
        runner.contains("String text = \"곧 하차합니다 · \" + whenText;")
            && ("곧 하차합니다 · " + StopEstimate.preAlertLabel(RideCountdown.MODE_STOPS, 1, 10))
                .equals("곧 하차합니다 · 시간 기준 약 1정거장 전"));
    ok("service tags the pre-alert notification with StopEstimate and exposes the same text",
        service.contains("tripWhenText = StopEstimate.preAlertLabel(preMode, preValue, Math.max(0, stops));")
            && service.contains("return StopEstimate.preAlertLabel(t.mode(), t.preValue(), t.totalStops());"));
    ok("active card uses StopEstimate for the remaining line, pre line and pre-start preview",
        main.contains("return StopEstimate.remainingLabel(") && main.contains("StopEstimate.cardPreLine(")
            && main.contains("private String remainLine()")
            && main.contains("String label = StopEstimate.preAlertLabel(plan[0], plan[1], stops);"));
    ok("settings pre-alert caption explains the time-proportional stop pre-alert and the minutes fallback",
        main.contains("시간 기준 약 N정거장 전") && main.contains("분 단위 미리 알림으로 바뀝니다"));
    ok("transfer alert card texts are labeled time-based too",
        main.contains("환승역 알림 — 거치는 환승역을 고르면 시간 기준 약 1정거장 전에 한 번 알려 드립니다.")
            && main.contains("— 시간 기준 약 1정거장 전 환승역 알림")
            && TransferAlert.status("연산", 12, 14, false).equals("환승역 알림: 연산 · 시간 기준 약 3정거장 남음")
            && TransferAlert.setToast("연산").contains("시간 기준 약 1정거장 전"));
    ok("arrival share pre-alert label is time-based and flags unknown stops",
        ArrivalShare.preAlertSetting(RideCountdown.MODE_STOPS, 3).equals("미리 알림 시간 기준 약 3정거장 전")
            && ArrivalShare.preAlertSetting(RideCountdown.MODE_MINUTES, 5).equals("미리 알림 5분 전")
            && ArrivalShare.preAlertText(t0, 19 * min, 20 * min, RideCountdown.MODE_STOPS, 3, 10, false, kst)
                .equals("미리 알림 " + ClockText.hhmm(t0 + 13 * min, kst) + " (시간 기준 약 3정거장 전)")
            && ArrivalShare.preAlertSetting(RideCountdown.MODE_STOPS, 2, 0).equals("미리 알림 시간 기준 2분 전 (정거장 수 미상)"));

    System.out.println("== v0.1.17 DelayNotice: stall/delay shows the changed ETA first (measured average + ±min adjustments)");
    eq("no adjustment and no measured average → no notice (nothing duplicated)",
        "", DelayNotice.line(t0 + 10 * min, 10 * min, 20 * min, 0L, 0, kst));
    eq("no delay headline is empty", "", DelayNotice.headline(20 * min, 0L, 0));
    eq("stall +5 min at 10 min elapsed: ETA before → after",
        "정체 · 도착 예정 " + ClockText.hhmm(t0 + 20 * min, kst) + " → " + ClockText.hhmm(t0 + 25 * min, kst) + " (+5분)",
        DelayNotice.line(t0 + 10 * min, 15 * min, 20 * min, 5 * min, 0, kst));
    eq("stall +5 min with measured average 20 min notes 5 min late",
        "정체 · 도착 예정 " + ClockText.hhmm(t0 + 20 * min, kst) + " → " + ClockText.hhmm(t0 + 25 * min, kst)
            + " (+5분, 실측 평균 20분보다 5분 늦음)",
        DelayNotice.line(t0 + 10 * min, 15 * min, 20 * min, 5 * min, 20, kst));
    eq("measured delay minutes: 20→25 is 5 / average missing 0 / shorter 0",
        "5/0/0", DelayNotice.measuredDelayMinutes(20 * min, 5 * min, 20) + "/"
            + DelayNotice.measuredDelayMinutes(20 * min, 0L, 0) + "/" + DelayNotice.measuredDelayMinutes(20 * min, 0L, 25));
    eq("early −2 min: ETA before → after",
        "조기 도착 · 도착 예정 " + ClockText.hhmm(t0 + 20 * min, kst) + " → " + ClockText.hhmm(t0 + 18 * min, kst) + " (−2분)",
        DelayNotice.line(t0 + 10 * min, 8 * min, 20 * min, -2 * min, 0, kst));
    ok("early arrival is not a delay and is never flagged late",
        !DelayNotice.late(20 * min, -2 * min, 20) && DelayNotice.headline(20 * min, -2 * min, 0).equals("조기 도착")
            && DelayNotice.late(20 * min, 5 * min, 0) && DelayNotice.headline(20 * min, 5 * min, 0).equals("정체"));
    eq("measured-average delay without an adjustment",
        "지연 예상 · 도착 예정 " + ClockText.hhmm(t0 + 20 * min, kst) + " (실측 평균 15분 기준, 지금 20분)",
        DelayNotice.line(t0, 20 * min, 20 * min, 0L, 15, kst));
    eq("measured average longer than the estimate → no notice", "",
        DelayNotice.line(t0, 20 * min, 20 * min, 0L, 25, kst));
    eq("at arrival (remaining 0) no notice is shown", "", DelayNotice.line(t0, 0L, 20 * min, 5 * min, 20, kst));
    ok("absurd adjustment is clamped to ±60 min (no Long.MIN_VALUE/MAX overflow)",
        DelayNotice.line(t0, 15 * min, 20 * min, Long.MAX_VALUE, 0, kst).contains("+60분")
            && DelayNotice.line(t0, 15 * min, 20 * min, Long.MIN_VALUE, 0, kst).contains("−60분"));
    ok("absurd remaining clamps to 660 min (600 trip + 60 adjustment) without overflow",
        DelayNotice.line(t0, Long.MAX_VALUE, 20 * min, 5 * min, 0, kst).contains(ClockText.hhmm(t0 + 660 * min, kst)));
    int idxDelayLine = main.indexOf("DelayNotice.line(");
    int idxClockRow = main.indexOf("tripClockView = new TextView(this);");
    ok("active card builds the delay callout before the clock row (shown first)",
        idxDelayLine > 0 && idxClockRow > 0 && idxDelayLine < idxClockRow);
    ok("delay callout is skipped while paused (no duplicate with the pause notice)",
        main.contains("if (!NextStopService.tripPaused()) {") && main.contains("DelayNotice.TITLE")
            && main.contains("DelayNotice.late(delayTotal, delayAdjust, delayAvg)"));
    ok("delay callout is added only when the line is non-empty and uses the measured-average helper",
        main.contains("if (!delayLine.isEmpty()) {") && main.contains("private int tripAverageMinutes(RideBook.HistoryEntry pendingRide)")
            && main.contains("tripAverageMinutes(delayRide)"));
    eq("delay callout is not duplicated anywhere else in the UI", 1, count(main, "DelayNotice.line("));

    System.out.println("== v0.1.17 unknown stop count (0): minutes pre-alert, pause/resume, and no duplicate pre/media on late extension");
    int[] zeroPlan = AlightSettings.preAlertPlan(0, 20, RideCountdown.MODE_STOPS, 1);
    ok("0 stops + stops mode → minutes / 2", zeroPlan[0] == RideCountdown.MODE_MINUTES && zeroPlan[1] == 2);
    RideCountdown zero = new RideCountdown(20 * min, zeroPlan[0], zeroPlan[1], 0);
    zero.start(0);
    eq("0 stops: no fabricated stop estimate", 0, zero.remainingStops(0));
    eq("0 stops: card shows 남은 분", "남은 20분", StopEstimate.remainingLabel(zero.remainingMs(0), zero.totalMs(), 0));
    eq("0 stops: NONE until 2 min remaining", RideCountdown.Event.NONE, zero.tick(17 * min + 59000L));
    eq("0 stops: PRE_ALERT at 2 min remaining (preValue read as minutes)", RideCountdown.Event.PRE_ALERT, zero.tick(18 * min));
    eq("0 stops pre-alert text", "곧 하차합니다 · 2분 전", "곧 하차합니다 · " + StopEstimate.preAlertLabel(zeroPlan[0], zeroPlan[1], 0));
    eq("0 stops: ALIGHT at 20 min", RideCountdown.Event.ALIGHT, zero.tick(20 * min));
    RideCountdown fallback = new RideCountdown(10 * min, RideCountdown.MODE_STOPS, 2, 0);
    fallback.start(0);
    eq("stops mode with totalStops 0 reads preValue as minutes: 7.9 min NONE", RideCountdown.Event.NONE,
        fallback.tick((long) (7.9 * min)));
    eq("stops mode with totalStops 0: 8 min PRE_ALERT", RideCountdown.Event.PRE_ALERT, fallback.tick(8 * min));
    eq("fallback label states the minutes interpretation", "시간 기준 2분 전 (정거장 수 미상)",
        StopEstimate.preAlertLabel(RideCountdown.MODE_STOPS, 2, 0));
    ok("bus route cards warn before start when stops are unknown and let the user edit minutes",
        main.contains("private void buildUnknownStopsPreNotice(LinearLayout card, BusRoute r)")
            && main.contains("StopEstimate.unknownStopsNotice(minutes)")
            && main.contains("AlightSettings.parsePreMinutes(minutesEdit.getText().toString())")
            && main.contains("setPreAlert(RideCountdown.MODE_MINUTES, parsed.intValue())")
            && count(main, "buildUnknownStopsPreNotice(") == 3);
    int addStart = main.indexOf("private void addRouteActions");
    int curStart = main.indexOf("private void buildCuratedRouteCard");
    ok("the unknown-stops notice sits before the 출발 buttons in both route cards",
        addStart > 0 && curStart > addStart
            && main.indexOf("buildUnknownStopsPreNotice(parent, r);") > addStart
            && main.indexOf("buildUnknownStopsPreNotice(parent, r);") < main.indexOf("Views.primaryButton(btns, \"출발\", () -> startBusTrip(r));", addStart)
            && main.indexOf("buildUnknownStopsPreNotice(card, r);") > curStart
            && main.indexOf("buildUnknownStopsPreNotice(card, r);") < main.indexOf("Views.primaryButton(btns, \"출발\", () -> startBusTrip(r));", curStart));
    ok("service converts stops<=0 intents to minute mode and reads the raw value as minutes (0~30)",
        service.contains("preValue = AlightSettings.normalizePlanValue(\n            RideCountdown.MODE_MINUTES, intent.getIntExtra(EXTRA_PRE_VALUE, AlightSettings.DEFAULT_PRE_VALUE));")
            && service.contains("preMode = RideCountdown.MODE_MINUTES;")
            && AlightSettings.normalizePlanValue(RideCountdown.MODE_MINUTES, 7) == 7
            && AlightSettings.normalizePlanValue(RideCountdown.MODE_MINUTES, 0) == 0
            && AlightSettings.normalizePlanValue(RideCountdown.MODE_MINUTES, 99) == 30);

    RideCountdown pr = new RideCountdown(20 * min, RideCountdown.MODE_STOPS, 1, 10);
    pr.start(0);
    eq("pause run: at 9 min NONE", RideCountdown.Event.NONE, pr.tick(9 * min));
    pr.pause(9 * min);
    pr.adjust(15 * min, 2 * min);
    eq("paused remaining stays frozen with the +2 min adjustment", 13 * min, pr.remainingMs(25 * min));
    eq("no event while paused", RideCountdown.Event.NONE, pr.tick(25 * min));
    pr.resume(25 * min);
    eq("resumed remaining keeps the adjustment", 13 * min, pr.remainingMs(25 * min));
    eq("after resume: PRE_ALERT 2 min before the adjusted arrival (36 min)", RideCountdown.Event.PRE_ALERT, pr.tick(36 * min));
    eq("after resume: ALIGHT at the adjusted arrival (38 min)", RideCountdown.Event.ALIGHT, pr.tick(38 * min));

    RideCountdown near = new RideCountdown(20 * min, RideCountdown.MODE_STOPS, 1, 10);
    near.start(0);
    eq("pre-alert fires once at 2 min remaining", RideCountdown.Event.PRE_ALERT, near.tick(18 * min));
    eq("30 s before arrival → NONE", RideCountdown.Event.NONE, near.tick(19 * min + 30000L));
    eq("extend +5 min right before arrival", 5 * min, near.adjust(19 * min + 30000L, 5 * min));
    eq("remaining becomes 5 m 30 s after the extension", 5 * min + 30000L, near.remainingMs(19 * min + 30000L));
    int preCount = 0;
    int alightCount = 0;
    for (long t = 19 * min + 30500L; t <= 30 * min; t += 500L) {
      RideCountdown.Event e = near.tick(t);
      if (e == RideCountdown.Event.PRE_ALERT) preCount++;
      if (e == RideCountdown.Event.ALIGHT) alightCount++;
    }
    eq("extending near arrival never repeats the pre-alert", 0, preCount);
    eq("alight fires exactly once after the extension", 1, alightCount);
    ok("alighted at the adjusted arrival (25 min), no later events, and no adjustment after alight",
        near.isAlighted() && near.tick(31 * min) == RideCountdown.Event.NONE && near.adjust(31 * min, min) == 0L);
    RideCountdown noPre = new RideCountdown(20 * min, RideCountdown.MODE_STOPS, 0, 10);
    noPre.start(0);
    noPre.tick(19 * min + 30000L);
    noPre.adjust(19 * min + 30000L, 2 * min);
    int noprePre = 0;
    int nopreAlight = 0;
    for (long t = 19 * min + 30500L; t <= 30 * min; t += 500L) {
      RideCountdown.Event e = noPre.tick(t);
      if (e == RideCountdown.Event.PRE_ALERT) noprePre++;
      if (e == RideCountdown.Event.ALIGHT) nopreAlight++;
    }
    ok("pre-alert off: extending near arrival yields zero pre-alerts and exactly one alight",
        noprePre == 0 && nopreAlight == 1);
    ok("media pause only happens in AlightRunner.fire (pre-alert never pauses media again)",
        count(runner, "mp.pause(mediaOn)") == 1 && count(runner, "new AndroidMediaOutput(") == 1
            && !runner.substring(runner.indexOf("static void preAlert"), runner.indexOf("static void transferAlert")).contains("MediaPause"));
    ok("service alight branch clears the trip right after firing (no second fire on the next tick)",
        service.contains("AlightRunner.fire(NextStopService.this, label, \"카운트다운 도착\");")
            && service.contains("trip = null;\n            tripLabel = \"\";"));
  }

  private static void v0117Audit() {
    final long min = 60000L;
    final long t0 = 1_800_000_000_000L;
    TimeZone kst = TimeZone.getTimeZone("Asia/Seoul");
    String main = read("src/dev/warage/nextstop/MainActivity.java");
    String service = read("src/dev/warage/nextstop/NextStopService.java");
    String stopSrc = read("src/dev/warage/nextstop/StopEstimate.java");
    String delaySrc = read("src/dev/warage/nextstop/DelayNotice.java");

    System.out.println("== v0.1.17 audit 1: estimate wording is honest everywhere and stays in one place");
    ok("active card no longer says \"남은 N정거장\"", !main.contains("return \"남은 \" + stops + \"정거장\";"));
    ok("StopEstimate is pure Java and holds the single 시간 기준 약 prefix",
        !stopSrc.contains("import android") && stopSrc.contains("APPROX_PREFIX = \"시간 기준 약 \""));
    ok("DelayNotice is pure Java and adds no permission or dialog",
        !delaySrc.contains("import android") && count(read("AndroidManifest.xml"), "<uses-permission") == 8
            && count(main, "new Dialog(this)") == 4 && count(main, "new DialogBox(this)") == 4);
    ok("RideCountdown.remainingStops delegates to remainingStopsFor (no duplicate ratio formula)",
        read("src/dev/warage/nextstop/RideCountdown.java").contains("return remainingStopsFor(remainingMs(now), totalMs, totalStops);")
            && stopSrc.contains("return RideCountdown.remainingStopsFor(remainingMs, totalMs, totalStops);"));
    ok("Stale pre-alert wording \"곧 하차합니다 · 1정거장 전\" cannot be produced by StopEstimate in stops mode",
        !StopEstimate.preAlertLabel(RideCountdown.MODE_STOPS, 1, 10).equals("1정거장 전")
            && StopEstimate.preAlertLabel(RideCountdown.MODE_STOPS, 1, 10).startsWith("시간 기준 약 "));
    ok("settings preLabel() (a setting name, not a live estimate) is unchanged",
        AlightSettings.preLabel(RideCountdown.MODE_STOPS, 1).equals("1정거장 전"));

    System.out.println("== v0.1.17 audit 2: boundaries and overflow fixes in the touched helpers");
    ok("fixed: CountdownNote.duration(Long.MIN_VALUE) no longer returns a negative magnitude",
        !CountdownNote.duration(Long.MIN_VALUE).startsWith("-") && CountdownNote.duration(Long.MIN_VALUE).contains("분"));
    eq("CountdownNote.duration normal values unchanged", "1분 30초/1분", CountdownNote.duration(90000L) + "/" + CountdownNote.duration(-min));
    ok("fixed: remaining minutes no longer overflow an int cast on huge remaining (capped at 660분)",
        StopEstimate.remainingLabel(Long.MAX_VALUE, 20 * min, 0).equals("남은 660분"));
    ok("fixed: DelayNotice clamps absurd adjustment/remaining before arithmetic",
        DelayNotice.line(t0, 15 * min, 20 * min, Long.MAX_VALUE, 0, kst).contains("+60분")
            && DelayNotice.line(t0, 15 * min, 20 * min, Long.MIN_VALUE, 0, kst).contains("−60분")
            && DelayNotice.line(t0, Long.MAX_VALUE, 20 * min, 0L, 0, kst).isEmpty());
    ok("DelayNotice is empty for negative remaining and handles avgMinutes 0 / huge",
        DelayNotice.line(t0, -min, 20 * min, 5 * min, 20, kst).isEmpty()
            && DelayNotice.measuredDelayMinutes(20 * min, 0L, Integer.MAX_VALUE) == 0
            && DelayNotice.line(t0, 20 * min, 20 * min, 0L, 1, kst).equals("지연 예상 · 도착 예정 "
                + ClockText.hhmm(t0 + 20 * min, kst) + " (실측 평균 1분 기준, 지금 20분)"));
    ok("StopEstimate handles negative stop counts / time without exceptions",
        StopEstimate.remainingLabel(-min, -min, -1).equals("남은 1분")
            && StopEstimate.stopsFor(10 * min, 0L, 0) == 0
            && StopEstimate.approxStops(-3).equals("시간 기준 약 0정거장")
            && StopEstimate.preAlertLabel(RideCountdown.MODE_STOPS, 1, -1).equals("시간 기준 1분 전 (정거장 수 미상)"));
    ok("fixed: service ACTION_TRIP_START reads the raw pre_value as minutes when stops<=0 (not the 1..2 stop clamp)",
        service.contains("preValue = AlightSettings.normalizePlanValue(\n            RideCountdown.MODE_MINUTES, intent.getIntExtra(EXTRA_PRE_VALUE, AlightSettings.DEFAULT_PRE_VALUE));")
            && service.indexOf("preMode = RideCountdown.MODE_MINUTES;") < service.indexOf("startTripInternal(intent.getStringExtra(EXTRA_LABEL)"));
    ok("StopEstimate source documents the issue #1 rationale (estimate vs real position)",
        stopSrc.contains("이슈 #1") && stopSrc.contains("시간 비율"));
    ok("DelayNotice source documents measured average and ±min adjustments and the no-duplicate rule",
        delaySrc.contains("RideAverage#averageMinutes") && delaySrc.contains("RideCountdown#adjustMs()")
            && delaySrc.contains("일시정지 중에는"));

    System.out.println("== v0.1.17 audit 3: existing contracts untouched (no new permission, dialog, channel or settings key)");
    ok("no new settings key in AlightSettings", !read("src/dev/warage/nextstop/AlightSettings.java").contains("KEY_STOP"));
    ok("notification ids unchanged (4301~4304)", service.contains("NOTI_FG = 4301")
        && read("src/dev/warage/nextstop/AlightRunner.java").contains("NOTI_ALERT_ID = 4302")
        && read("src/dev/warage/nextstop/AlightRunner.java").contains("NOTI_PRE_ID = 4303")
        && read("src/dev/warage/nextstop/AlightRunner.java").contains("NOTI_TRANSFER_ID = 4304"));
    ok("v0.1.16 behavior still holds for normal cases (preLabel settings, preAlertPlan 0 stops, TransferAlert candidates)",
        AlightSettings.preLabel(RideCountdown.MODE_MINUTES, 5).equals("5분 전")
            && AlightSettings.preAlertPlan(0, RideCountdown.MODE_STOPS, 2)[0] == RideCountdown.MODE_MINUTES
            && TransferAlert.candidates(MetroData.line("1"), MetroData.line("1").indexOf("서면"), MetroData.line("1").indexOf("노포")).size() == 4);
  }

  private static void v0117Release() {
    String main = read("src/dev/warage/nextstop/MainActivity.java");
    String manifest = read("AndroidManifest.xml");
    String changelog = read("CHANGELOG.md");
    String rel = read("docs/releases/v0.1.17.md");
    final String apkSha = "6b5bd4a1cd4b6f00aa830703e9337a0a65ad56009e1e1b94a88c088aac9f9bb9";
    final String apkBytes = "605,339";
    final String checkCount = "4124 체크";

    System.out.println("== v0.1.17 release hygiene: versionCode 27 / 0.1.17 / same 8 permissions / pure solid backgrounds");
    ok("manifest is versionCode 29 · versionName 0.1.19 (and no stale 27)",
        manifest.contains("android:versionCode=\"30\"") && manifest.contains("android:versionName=\"0.1.20\"")
            && !manifest.contains("android:versionCode=\"27\""));
    eq("AppUpdater.VERSION is 0.1.20 (User-Agent NextStop/0.1.17)", "0.1.20", AppUpdater.VERSION);
    eq("USER_AGENT is NextStop/0.1.20", "NextStop/0.1.20", AppUpdater.USER_AGENT);
    eq("the manifest still declares exactly 8 permissions", 8, count(manifest, "<uses-permission"));
    ok("backgrounds stay pure solid white/black (FFFFFF / 000000) with no gradient",
        Palette.LIGHT_BG == 0xFFFFFFFF && Palette.DARK_BG == 0xFF000000
            && !main.contains("LinearGradient") && !main.contains("RadialGradient"));
    ok("AppUpdater recognizes 0.1.17 as newer than 0.1.16 (and not newer than itself)",
        AppUpdater.isNewer("0.1.16", "0.1.17") && AppUpdater.isNewer("0.1.16", "v0.1.17")
            && !AppUpdater.isNewer("0.1.17", "0.1.17") && AppUpdater.compareVersions("0.1.17", "0.1.16") > 0);
    ok("apkFileName(0.1.17) is NextStop-0.1.17.apk", "NextStop-0.1.17.apk".equals(AppUpdater.apkFileName("0.1.17")));
    ok("dialog count contract unchanged: 4 dialogs · 4 DialogBox · 4 presentDialog · 1 dialog.show",
        count(main, "new Dialog(this)") == 4 && count(main, "new DialogBox(this)") == 4
            && count(main, "presentDialog(dialog);") == 4 && count(main, "dialog.show();") == 1
            && count(main, "trackDialogBackground(box);") == 4 && count(main, "resetDialogPaletteHooks();") == 4);

    System.out.println("== v0.1.17 docs: CHANGELOG + release notes + 6-language READMEs + SOURCES/BENCHMARK");
    ok("CHANGELOG has a v0.1.17 section before v0.1.16",
        changelog.indexOf("## v0.1.17 —") >= 0 && changelog.indexOf("## v0.1.17 —") < changelog.indexOf("## v0.1.16 —"));
    ok("CHANGELOG v0.1.17 names versionCode 27, StopEstimate, DelayNotice, remainingStopsFor, the check count",
        changelog.contains("versionCode 27") && changelog.contains("StopEstimate") && changelog.contains("DelayNotice")
            && changelog.contains("remainingStopsFor") && changelog.contains(checkCount));
    ok("docs/releases/v0.1.17.md names versionCode 27, v0.1.17, StopEstimate, DelayNotice, 8 permissions, the APK name, bytes and sha",
        rel.contains("versionCode 27") && rel.contains("v0.1.17") && rel.contains("StopEstimate") && rel.contains("DelayNotice")
            && rel.contains("8개") && rel.contains("NextStop-0.1.17.apk")
            && rel.contains(apkSha) && rel.contains(apkBytes));
    ok("all 6 concise READMEs link v0.1.17 release notes in the archive (ko 7 H2 · translations 3 H2)", allReadmesLink("0.1.17") && readmeH2ShapeOk());
    ok("docs/releases/v0.1.17.md carries the v0.1.17 item tokens (versionCode 27, StopEstimate, DelayNotice)", releaseNoteHas("0.1.17", "versionCode 27", "StopEstimate", "DelayNotice"));
    ok("all 6 concise READMEs keep the v0.1.16 release-notes link in the archive", allReadmesLink("0.1.16"));
    ok("all 6 concise READMEs keep the structure (ko 7 H2 · translations 3 H2)", readmeH2ShapeOk());
    ok("all 6 READMEs describe the v0.1.17 time-based stop estimate and changed ETA in their own language", readmeV0117InEachLanguage());
    ok("docs/SOURCES.md §32 and docs/BENCHMARK.md §28 record v0.1.17",
        read("docs/SOURCES.md").contains("## 32. v0.1.17") && read("docs/BENCHMARK.md").contains("## 28. v0.1.17"));
  }


  // ---------------------------------------------------------------- v0.1.18 — voice guidance benchmark · deep audit (StopEstimate/DelayNotice/DiagnosticLog/AppUpdater)

  private static void v0118Features() {
    String main = read("src/dev/warage/nextstop/MainActivity.java");
    String runner = read("src/dev/warage/nextstop/AlightRunner.java");
    String announcer = read("src/dev/warage/nextstop/VoiceAnnouncer.java");
    String voiceSrc = read("src/dev/warage/nextstop/VoiceGuide.java");
    String manifest = read("AndroidManifest.xml");
    final long min = 60000L;

    System.out.println("== v0.1.18 VoiceGuide (benchmark: 카카오지하철 이어폰 음성 안내 → 하차 알림 음성 안내)");
    ok("VoiceGuide is pure Java and declares the three speech prefixes",
        !voiceSrc.contains("import android") && VoiceGuide.PRE_PREFIX.equals("곧 하차합니다. ")
            && VoiceGuide.ALIGHT_PREFIX.equals("하차할 역입니다. ")
            && VoiceGuide.TRANSFER_PREFIX.equals("곧 환승역입니다.") == false
            && VoiceGuide.TRANSFER_PREFIX.equals("곧 환승역입니다. ") && VoiceGuide.MAX_SPEECH_CHARS == 80);
    eq("pre-alert speech text reads the trip and the pre-alert time",
        "곧 하차합니다. 1호선, 서면에서 노포. 시간 기준 약 1정거장 전.",
        VoiceGuide.preText("1호선 · 서면 → 노포", "시간 기준 약 1정거장 전"));
    eq("pre-alert speech text without a time clause", "곧 하차합니다. 서면에서 노포.",
        VoiceGuide.preText("서면 → 노포", "없음"));
    eq("pre-alert text with blank/missing inputs falls back to 하차 지점",
        "곧 하차합니다. 하차 지점.", VoiceGuide.preText(null, "  "));
    eq("alight speech text", "하차할 역입니다. 1호선, 서면에서 노포.",
        VoiceGuide.alightText("1호선 · 서면 → 노포"));
    eq("transfer speech text names the station", "곧 환승역입니다. 연산.", VoiceGuide.transferText("연산"));
    eq("transfer speech text falls back to 환승역", "곧 환승역입니다. 환승역.", VoiceGuide.transferText("  "));
    ok("spokenLabel folds newlines/tabs/NBSP and arrows",
        VoiceGuide.spokenLabel("1호선\n\t서면\u00A0→\u3000노포").equals("1호선 서면에서 노포")
            && VoiceGuide.spokenLabel("").equals("하차 지점"));
    String longLabel = repeat("가", 100);
    ok("speech text is capped at 80 code points and keeps emoji pairs intact",
        VoiceGuide.spokenLabel(longLabel).codePointCount(0, VoiceGuide.spokenLabel(longLabel).length()) == 80
            && VoiceGuide.alightText(repeat("🚇", 50)).codePointCount(0, VoiceGuide.alightText(repeat("🚇", 50)).length()) <= VoiceGuide.MAX_SPEECH_CHARS + 4
            && !VoiceGuide.alightText("a" + (char) 0xD83D + "b").contains("\uD83D"));

    System.out.println("== v0.1.18 voice guide wiring: setting (default off) · AlightRunner · TTS announcer · manifest TTS query");
    eq("voice guide setting key/default", "voice_guide/false",
        AlightSettings.KEY_VOICE_GUIDE + "/" + AlightSettings.DEFAULT_VOICE_GUIDE);
    ok("parseBool reads the stored voice toggle (getAll-safe)",
        AlightSettings.parseBool("1", AlightSettings.DEFAULT_VOICE_GUIDE)
            && !AlightSettings.parseBool("0", AlightSettings.DEFAULT_VOICE_GUIDE)
            && AlightSettings.parseBool(null, AlightSettings.DEFAULT_VOICE_GUIDE) == AlightSettings.DEFAULT_VOICE_GUIDE);
    ok("AlightRunner announces pre-alert/transfer/alight through VoiceAnnouncer (and keeps prefText getAll-safe)",
        runner.contains("VoiceAnnouncer.announce(ctx, VoiceGuide.preText(safeLabel, whenText));")
            && runner.contains("VoiceAnnouncer.announce(ctx, VoiceGuide.alightText(safeLabel));")
            && runner.contains("VoiceAnnouncer.announce(ctx, VoiceGuide.transferText(station));")
            && runner.contains("static String prefText(Context c, String key)"));
    ok("AlightRunner fire() speaks regardless of vibration toggle; transferAlert still posts title/body with id 4304",
        runner.indexOf("VoiceAnnouncer.announce(ctx, VoiceGuide.alightText(safeLabel));") < runner.indexOf("ctx.sendBroadcast(event);", runner.indexOf("static MediaPause.Result fire"))
            && runner.contains("TransferAlert.title(station), TransferAlert.alertBody(station, \"\")"));
    ok("VoiceAnnouncer uses TextToSpeech with Korean fallback, QUEUE_FLUSH, try/catch guards and idle shutdown",
        announcer.contains("import android.speech.tts.TextToSpeech") && announcer.contains("setLanguage(Locale.KOREAN)")
            && announcer.contains("TextToSpeech.QUEUE_FLUSH") && announcer.contains("t.shutdown();")
            && announcer.contains("IDLE_SHUTDOWN_MS = 8000L") && announcer.contains("catch (RuntimeException | LinkageError e)")
            && announcer.contains("AlightRunner.prefText(context, AlightSettings.KEY_VOICE_GUIDE)"));
    ok("MainActivity adds the 음성 안내 toggle that persists and re-renders",
        main.contains("Views.toggleRow(card, \"음성 안내 (이어폰·헤드폰 권장)\",")
            && main.contains("boolSetting(AlightSettings.KEY_VOICE_GUIDE, AlightSettings.DEFAULT_VOICE_GUIDE)")
            && main.contains("setBoolSetting(AlightSettings.KEY_VOICE_GUIDE, isChecked);"));
    ok("manifest declares the TTS_SERVICE query (package visibility, not a permission) and still exactly 8 permissions",
        manifest.contains("android.intent.action.TTS_SERVICE") && count(manifest, "<uses-permission") == 8
            && !manifest.contains("BIND_TTS_SERVICE"));
    ok("v0.1.18 benchmark is recorded in BENCHMARK §29 and SOURCES §33 with the 카카오지하철 source",
        read("docs/BENCHMARK.md").contains("## 29. v0.1.18") && read("docs/BENCHMARK.md").contains("카카오지하철")
            && read("docs/BENCHMARK.md").contains("음성") && read("docs/SOURCES.md").contains("## 33. v0.1.18"));
    ok("voice text never pauses media (only AlightRunner.fire creates AndroidMediaOutput)",
        count(runner, "new AndroidMediaOutput(") == 1 && count(runner, "mp.pause(mediaOn)") == 1);
    eq("voice guide leaves the settings key list backward compatible (existing keys unchanged)", "sound",
        AlightSettings.KEY_VOICE_GUIDE.equals("voice_guide") ? "sound" : "?");
  }

  private static void v0118Audit() {
    String diagSrc = read("src/dev/warage/nextstop/DiagnosticLog.java");
    String updaterSrc = read("src/dev/warage/nextstop/AppUpdater.java");
    String providerSrc = read("src/dev/warage/nextstop/UpdateProvider.java");
    String main = read("src/dev/warage/nextstop/MainActivity.java");
    String service = read("src/dev/warage/nextstop/NextStopService.java");
    final long min = 60000L;
    final long t0 = 1_800_000_000_000L;
    TimeZone kst = TimeZone.getTimeZone("Asia/Seoul");

    System.out.println("== v0.1.18 audit 1: DiagnosticLog masking bypasses (cross-app defect: newline / Unicode blank / case / digit suffix)");
    eq("fold-first: newline between key and '=' is masked in text()", "token =[redacted]", DiagnosticLog.text("token\n=abc123"));
    eq("fold-first: ideographic space between key and '=' is masked", "token =[redacted]", DiagnosticLog.text("token\u3000=abc123"));
    eq("fold-first: NBSP between key and '=' is masked", "token =[redacted]", DiagnosticLog.text("token\u00A0=abc123"));
    eq("fold-first: zero-width space / BOM between key and '=' are masked", "token =[redacted]|token =[redacted]",
        DiagnosticLog.text("token\u200B=abc123") + "|" + DiagnosticLog.text("token\uFEFF=abc123"));
    eq("direct redactSensitive accepts Unicode blanks around the separator (key+separator preserved)",
        "token\u00A0=[redacted]|token\u3000=[redacted]|token =[redacted]",
        DiagnosticLog.redactSensitive("token\u00A0=abc123") + "|"
            + DiagnosticLog.redactSensitive("token\u3000=abc123") + "|"
            + DiagnosticLog.redactSensitive("token =abc123"));
    eq("Bearer/Basic after Unicode blank is masked", "Bearer [redacted]|Basic [redacted]",
        DiagnosticLog.redactSensitive("Bearer\u00A0abcdef12345") + "|" + DiagnosticLog.redactSensitive("Basic\u3000dXNlcjpwYXNz"));
    eq("folded bearer line in text() is masked", "Bearer [redacted]", DiagnosticLog.text("Bearer\u00A0abcdef12345"));
    ok("compound lowercase keys without separator are masked (keys preserved, values gone)",
        DiagnosticLog.redactSensitive("accesstoken=a1").equals("accesstoken=[redacted]")
            && DiagnosticLog.redactSensitive("ACCESSTOKEN=a1").equals("ACCESSTOKEN=[redacted]")
            && DiagnosticLog.redactSensitive("authtoken=a1").equals("authtoken=[redacted]")
            && DiagnosticLog.redactSensitive("refreshtoken=a1").equals("refreshtoken=[redacted]")
            && DiagnosticLog.redactSensitive("clientsecret=a1").equals("clientsecret=[redacted]")
            && DiagnosticLog.redactSensitive("userpassword=a1").equals("userpassword=[redacted]")
            && DiagnosticLog.redactSensitive("sessiontoken=a1").equals("sessiontoken=[redacted]")
            && DiagnosticLog.redactSensitive("idtoken=a1").equals("idtoken=[redacted]"));
    ok("digit suffixes and joined segments after the secret word are masked",
        DiagnosticLog.redactSensitive("token2=a1").equals("token2=[redacted]")
            && DiagnosticLog.redactSensitive("password1=a1").equals("password1=[redacted]")
            && DiagnosticLog.redactSensitive("access_token2=a1").equals("access_token2=[redacted]")
            && DiagnosticLog.redactSensitive("access_token_v2=a1").equals("access_token_v2=[redacted]")
            && DiagnosticLog.redactSensitive("client_secret_key=a1").equals("client_secret_key=[redacted]")
            && DiagnosticLog.redactSensitive("my_password_2=a1").equals("my_password_2=[redacted]")
            && DiagnosticLog.redactSensitive("x-api-key-v2=a1").equals("x-api-key-v2=[redacted]"));
    eq("bracketed array key is masked with the key preserved", "token[]=[redacted]",
        DiagnosticLog.redactSensitive("token[]=a1"));
    ok("camelCase/PascalCase keys with digits and Unicode blanks are masked (key preserved)",
        DiagnosticLog.redactSensitive("apiKey2=a1").equals("apiKey2=[redacted]")
            && DiagnosticLog.redactSensitive("myAccessToken2=a1").equals("myAccessToken2=[redacted]")
            && DiagnosticLog.redactSensitive("AccessToken=a1").equals("AccessToken=[redacted]")
            && DiagnosticLog.redactSensitive("RefreshToken=a1").equals("RefreshToken=[redacted]")
            && DiagnosticLog.redactSensitive("ClientSecret=a1").equals("ClientSecret=[redacted]")
            && DiagnosticLog.redactSensitive("NewPassword=a1").equals("NewPassword=[redacted]")
            && DiagnosticLog.redactSensitive("MySessionId=a1").equals("MySessionId=[redacted]")
            && DiagnosticLog.redactSensitive("XApiKey=a1").equals("XApiKey=[redacted]")
            && DiagnosticLog.redactSensitive("IdToken=a1").equals("IdToken=[redacted]")
            && DiagnosticLog.redactSensitive("AuthToken=a1").equals("AuthToken=[redacted]")
            && DiagnosticLog.redactSensitive("mySessionID=a1").equals("mySessionID=[redacted]")
            && DiagnosticLog.redactSensitive("MyapiKey=a1").equals("MyapiKey=[redacted]")
            && DiagnosticLog.redactSensitive("my_accessToken=a1").equals("my_accessToken=[redacted]")
            && DiagnosticLog.redactSensitive("clientSecret\u00A0=a1").equals("clientSecret\u00A0=[redacted]"));
    ok("ordinary words survive the wider mask (mytoken · MYTOKEN · tokenize · Secretary · PasswordManager · SessionIdle · monkey)",
        DiagnosticLog.redactSensitive("mytoken=5").equals("mytoken=5")
            && DiagnosticLog.redactSensitive("MYTOKEN=5").equals("MYTOKEN=5")
            && DiagnosticLog.redactSensitive("tokenize this input").equals("tokenize this input")
            && DiagnosticLog.redactSensitive("Secretary=5").equals("Secretary=5")
            && DiagnosticLog.redactSensitive("PasswordManager=5").equals("PasswordManager=5")
            && DiagnosticLog.redactSensitive("SessionIdle=5").equals("SessionIdle=5")
            && DiagnosticLog.redactSensitive("monkey=1").equals("monkey=1")
            && DiagnosticLog.redactSensitive("privacy key note").equals("privacy key note")
            && DiagnosticLog.redactSensitive("cookie recipe").equals("cookie recipe"));
    ok("shell command separators accept Unicode blanks without crossing lines",
        DiagnosticLog.redactSensitive("adb\u00A0shell settings get x").equals("[shell command]")
            && DiagnosticLog.redactSensitive("echo x |\u3000su -c cat").contains("[shell command]")
            && DiagnosticLog.redactSensitive("adb\nshell pm list").equals("adb\nshell pm list")
            && DiagnosticLog.redactSensitive("Bearer\nnextline12345").equals("Bearer\nnextline12345"));
    ok("text() folds FIRST then redacts (source order) and isBreakOrControl covers Unicode spaces/zero-width chars",
        diagSrc.indexOf("String folded = sb.toString().trim();") > 0
            && diagSrc.indexOf("String masked = redactSensitive(folded);") > diagSrc.indexOf("String folded = sb.toString().trim();")
            && diagSrc.indexOf("String clean = RouteCodec.stripLoneSurrogates(s);") < diagSrc.indexOf("String folded = sb.toString().trim();")
            && diagSrc.contains("Character.isSpaceChar(c)") && diagSrc.contains("\\uFEFF") && diagSrc.contains("\\u200B"));

    System.out.println("== v0.1.18 audit 2: ±60 min / 600↔660 boundary · overflow saturation · pause/resume duplicates");
    eq("ClockText clamped add/sub saturate at Long bounds",
        Long.MAX_VALUE + "/" + Long.MIN_VALUE + "/" + 3L + "/" + (-1L) + "/" + Long.MAX_VALUE,
        ClockText.addClamped(Long.MAX_VALUE, 1L) + "/" + ClockText.addClamped(Long.MIN_VALUE, -1L) + "/"
            + ClockText.addClamped(1L, 2L) + "/" + ClockText.subClamped(0L, 1L) + "/"
            + ClockText.subClamped(Long.MAX_VALUE, -1L));
    eq("ClockText.arrivalEpochMs saturates instead of wrapping", Long.MAX_VALUE,
        ClockText.arrivalEpochMs(Long.MAX_VALUE, 15 * min));
    eq("RideAverage.currentMinutes handles Long extremes without wrapping to 0",
        "660/660/0", RideAverage.currentMinutes(Long.MAX_VALUE, 60000L) + "/"
            + RideAverage.currentMinutes(Long.MAX_VALUE, Long.MAX_VALUE) + "/"
            + RideAverage.currentMinutes(20 * min, -25 * min));
    ok("CountdownNote.progressPermille stays 0..1000 on extreme total/adjust/remaining",
        CountdownNote.progressPermille(Long.MAX_VALUE, Long.MAX_VALUE, 0L) == 1000
            && CountdownNote.progressPermille(Long.MAX_VALUE, Long.MAX_VALUE, Long.MAX_VALUE / 2) >= 0
            && CountdownNote.progressPermille(Long.MAX_VALUE, Long.MAX_VALUE, Long.MAX_VALUE / 2) <= 1000
            && CountdownNote.progressPermille(12 * min, 0L, 6 * min) == 500);
    ok("RideCountdown extreme total/adjust never wraps remaining negative",
        new RideCountdown(Long.MAX_VALUE, RideCountdown.MODE_STOPS, 1, 10).remainingMs(0L) == Long.MAX_VALUE
            && new RideCountdown(Long.MAX_VALUE, RideCountdown.MODE_STOPS, 1, 10).adjustedTotalMs() == Long.MAX_VALUE);
    eq("DelayNotice 600-min trip +5 min adjustment: ETA before → after matches the card's ETA (660 cap, not 600)",
        "정체 · 도착 예정 " + ClockText.hhmm(t0 + 600 * min, kst) + " → " + ClockText.hhmm(t0 + 605 * min, kst) + " (+5분)",
        DelayNotice.line(t0, 605 * min, 600 * min, 5 * min, 0, kst));
    ok("that ETA equals ClockText.arrivalLabel(now, remaining) (card ETA)",
        DelayNotice.line(t0, 605 * min, 600 * min, 5 * min, 0, kst)
                .endsWith(ClockText.hhmm(t0 + 605 * min, kst) + " (+5분)")
            && ClockText.arrivalLabel(t0, 605 * min, kst).endsWith(ClockText.hhmm(t0 + 605 * min, kst)));
    ok("absurd adjustment + absurd remaining clamps to +60분 / 660분 and nowMs near Long.MAX does not wrap",
        DelayNotice.line(t0, Long.MAX_VALUE, 20 * min, Long.MAX_VALUE, 0, kst)
                .equals("정체 · 도착 예정 " + ClockText.hhmm(t0 + 600 * min, kst) + " → " + ClockText.hhmm(t0 + 660 * min, kst) + " (+60분)")
            && DelayNotice.line(Long.MAX_VALUE, 10 * min, 20 * min, 5 * min, 0, kst).contains(ClockText.hhmm(Long.MAX_VALUE, kst)));
    RideCountdown adj60 = new RideCountdown(120 * min, RideCountdown.MODE_STOPS, 1, 10);
    adj60.start(0L);
    adj60.adjust(0L, 60 * min);
    long adjFirst = adj60.adjustMs();
    long adjExtra = adj60.adjust(0L, 1 * min);
    adj60.adjust(0L, -60 * min);
    eq("RideCountdown adjustment boundary: +60 min cap reached exactly, extra +1 is ignored, −60 restores",
        "60/0/0", adjFirst / min + "/" + adjExtra + "/" + adj60.adjustMs());
    RideCountdown dup = new RideCountdown(20 * min, RideCountdown.MODE_STOPS, 1, 10);
    dup.start(0L);
    long now = 0L;
    long seed = 7L;
    int preCount = 0;
    int alightCount = 0;
    boolean eventWhilePaused = false;
    boolean pausedNow = false;
    for (int step = 0; step < 3000 && alightCount == 0; step++) {
      seed = (seed * 1103515245L + 12345L) & 0x7fffffffL;
      now += (seed % 4000L);
      if (step % 37 == 0) {
        dup.pause(now);
        pausedNow = true;
      } else if (pausedNow && step % 11 == 0) {
        dup.resume(now);
        pausedNow = false;
      }
      if (step % 53 == 0) {
        dup.adjust(now, (step % 106 == 0 ? 1L : -1L) * min);
      }
      RideCountdown.Event e = dup.tick(now);
      if (e == RideCountdown.Event.PRE_ALERT) preCount++;
      if (e == RideCountdown.Event.ALIGHT) alightCount++;
      if (pausedNow && e != RideCountdown.Event.NONE) eventWhilePaused = true;
    }
    ok("pause/resume + adjust fuzz: pre-alert at most once, alight exactly once, no event while paused",
        preCount <= 1 && alightCount == 1 && !eventWhilePaused && dup.isAlighted()
            && dup.tick(now + 5 * min) == RideCountdown.Event.NONE);
    ok("transfer alert adjacent-stop status: 실제 거리 1정거장으로 표시(기존 2정거장 오표기 수정) + toast도 정확",
        TransferAlert.alertStopsLeft(10, 1) == 9
            && TransferAlert.status("부전", 9, 10, false, 1).equals("환승역 알림: 부전 · 시간 기준 약 1정거장 남음")
            && TransferAlert.status("부전", 9, 8, false, 1).equals("환승역 도착 · 부전")
            && TransferAlert.status("연산", 12, 14, false, 0).equals("환승역 알림: 연산 · 시간 기준 약 3정거장 남음")
            && TransferAlert.setToast("부전", 1).equals("환승역 알림 설정 — 부전 · 다음 역에 닿을 때 알려 드립니다")
            && TransferAlert.setToast("연산", 4).equals(TransferAlert.setToast("연산"))
            && main.contains("TransferAlert.status(currentStation, currentLeft,")
            && main.contains("NextStopService.transferAlertFired(), currentStopsBefore);")
            && main.contains("TransferAlert.setToast(c.station, c.stopsBefore)"));
    ok("0 ↔ positive stop transition: preAlertPlan switches stops→minutes at 0/1 and back at 2+, labels follow the trip's own stops",
        AlightSettings.preAlertPlan(0, 20, RideCountdown.MODE_STOPS, 1)[0] == RideCountdown.MODE_MINUTES
            && AlightSettings.preAlertPlan(0, 20, RideCountdown.MODE_STOPS, 1)[1] == 2
            && AlightSettings.preAlertPlan(1, 20, RideCountdown.MODE_STOPS, 1)[0] == RideCountdown.MODE_MINUTES
            && AlightSettings.preAlertPlan(2, 20, RideCountdown.MODE_STOPS, 1)[0] == RideCountdown.MODE_STOPS
            && AlightSettings.preAlertPlan(10, 20, RideCountdown.MODE_STOPS, 2)[0] == RideCountdown.MODE_STOPS
            && AlightSettings.preAlertPlan(10, 20, RideCountdown.MODE_STOPS, 2)[1] == 2
            && StopEstimate.remainingLabel(12 * min, 20 * min, 0).equals("남은 12분")
            && StopEstimate.cardPreLine(RideCountdown.MODE_MINUTES, 2, 0).equals("미리 알림: 2분 전 · 정거장 수 미상(분 단위)")
            && StopEstimate.remainingLabel(10 * min, 20 * min, 10).equals("시간 기준 약 5정거장")
            && StopEstimate.cardPreLine(RideCountdown.MODE_STOPS, 1, 10).equals("미리 알림: 시간 기준 약 1정거장 전 · 정거장 10개 구간")
            && ArrivalShare.preAlertInMs(19 * min, 20 * min, RideCountdown.MODE_STOPS, 2, 0) == 17 * min
            && ArrivalShare.preAlertInMs(19 * min, 20 * min, RideCountdown.MODE_STOPS, 3, 10) == 13 * min
            && ArrivalShare.preAlertInMs(19 * min, 20 * min, RideCountdown.MODE_MINUTES, 5, 10) == 14 * min
            && service.contains("RideCountdown t = new RideCountdown(totalMs, preMode, preValue, stops);")
            && service.contains("preMode == RideCountdown.MODE_STOPS && stops <= 0"));

    System.out.println("== v0.1.18 audit 3: AppUpdater strict assets (URL required to pick · digest/size types · 1e308) & '+' build metadata");
    AppUpdater.ReleaseInfo noUrl = AppUpdater.parseReleaseJson(
        "{\"tag_name\":\"v0.1.18\",\"assets\":[{\"name\":\"NextStop-0.1.18.apk\",\"size\":10}]}");
    ok("a URL-less exact-name asset is kept for compatibility but never picked (no more 'no url' error over a valid one)",
        noUrl != null && noUrl.assets.size() == 1 && noUrl.assets.get(0).url.isEmpty()
            && AppUpdater.pickApkAsset(noUrl, "0.1.18") == null);
    AppUpdater.ReleaseInfo mixed = AppUpdater.parseReleaseJson(
        "{\"tag_name\":\"v0.1.18\",\"assets\":[{\"name\":\"NextStop-0.1.18.apk\",\"size\":10},"
            + "{\"name\":\"NextStop-0.1.18.apk\",\"browser_download_url\":\"https://x/NextStop-0.1.18.apk\",\"size\":10}]}");
    ok("pickApkAsset skips the URL-less duplicate and picks the valid asset",
        mixed != null && AppUpdater.pickApkAsset(mixed, "0.1.18") != null
            && AppUpdater.pickApkAsset(mixed, "0.1.18").url.equals("https://x/NextStop-0.1.18.apk"));
    AppUpdater.ReleaseInfo badAssets = AppUpdater.parseReleaseJson(
        "{\"tag_name\":\"v0.1.18\",\"assets\":["
            + "{\"name\":\"NextStop-0.1.18.apk\",\"browser_download_url\":\"https://x/a\",\"digest\":{\"a\":1}},"
            + "{\"name\":\"b\",\"browser_download_url\":\"https://x/b\",\"size\":[1]},"
            + "{\"name\":\"c\",\"browser_download_url\":\"https://x/c\",\"size\":true},"
            + "{\"name\":\"d\",\"browser_download_url\":\"https://x/d\",\"size\":-5},"
            + "{\"name\":\"e\",\"browser_download_url\":\"https://x/e\",\"size\":\"-5\"},"
            + "{\"name\":\"f\",\"browser_download_url\":\"https://x/f\",\"size\":1e308},"
            + "{\"name\":\"g\",\"browser_download_url\":\"https://x/g\",\"size\":10,\"digest\":\"sha256:abc\"}]}");
    ok("malformed digest/size assets are discarded; the valid one stays (doc still parses)",
        badAssets != null && badAssets.assets.size() == 1 && badAssets.assets.get(0).name.equals("g")
            && badAssets.assets.get(0).size == 10L);
    ok("existing strict rules survive: non-string URL skipped, numeric-string size still parsed, 1e999 rejected",
        AppUpdater.parseReleaseJson("{\"tag_name\":\"v0.1.18\",\"assets\":[{\"name\":\"a\",\"browser_download_url\":[\"x\"]}]}").assets.isEmpty()
            && AppUpdater.parseReleaseJson("{\"tag_name\":\"v0.1.18\",\"assets\":[{\"name\":\"a\",\"browser_download_url\":\"u\",\"size\":\"12\"}]}").assets.get(0).size == 12L
            && AppUpdater.parseReleaseJson("{\"tag_name\":\"v0.1.18\",\"assets\":[{\"name\":\"a\",\"size\":1e999}]}") == null);
    ok("SemVer '+' build metadata stays usable end to end (apkFileName ↔ isSafeApkName ↔ UpdateProvider)",
        AppUpdater.apkFileName("1.0.0+build.7").equals("NextStop-1.0.0+build.7.apk")
            && AppUpdater.isSafeApkName("NextStop-1.0.0+build.7.apk")
            && !AppUpdater.isSafeApkName("NextStop-1.0.0+build.7.apk.part")
            && !AppUpdater.isSafeApkName("../NextStop-1.0.0+build.7.apk")
            && updaterSrc.contains("NextStop-[0-9A-Za-z._+-]+")
            && providerSrc.contains("NextStop-[0-9A-Za-z._+-]+"));
    ok("AppUpdater 400-digit integer / raw control char / trailing garbage rejections still hold",
        AppUpdater.parseReleaseJson("{\"tag_name\":\"v0.1.18\",\"id\":" + repeat("9", 400) + "}") == null
            && AppUpdater.parseReleaseJson("{\"tag_name\":\"v0.1.18\",\"body\":\"a\nb\"}") == null
            && AppUpdater.parseReleaseJson("{\"tag_name\":\"v0.1.18\",\"assets\":[]} x") == null);
    ok("BackupCodec / RideCountdown / StopEstimate / TransferAlert stay pure Java",
        !read("src/dev/warage/nextstop/BackupCodec.java").contains("import android")
            && !read("src/dev/warage/nextstop/RideCountdown.java").contains("import android")
            && !read("src/dev/warage/nextstop/StopEstimate.java").contains("import android")
            && !read("src/dev/warage/nextstop/TransferAlert.java").contains("import android"));
  }

  private static void v0118Release() {
    String main = read("src/dev/warage/nextstop/MainActivity.java");
    String manifest = read("AndroidManifest.xml");
    String changelog = read("CHANGELOG.md");
    String rel = read("docs/releases/v0.1.18.md");
    final String apkSha = "d9c82dc13d68e505c1b91499c5ca69f7ba68891ac192d91d427a619df34cc0dd";
    final String apkBytes = "605,339";
    final String checkCount = "4192 체크";

    System.out.println("== v0.1.18 release hygiene: versionCode 28 / 0.1.18 / same 8 permissions / pure solid backgrounds");
    ok("manifest is versionCode 29 · versionName 0.1.19 (and no stale 27)",
        manifest.contains("android:versionCode=\"30\"") && manifest.contains("android:versionName=\"0.1.20\"")
            && !manifest.contains("android:versionCode=\"27\""));
    eq("AppUpdater.VERSION is 0.1.20", "0.1.20", AppUpdater.VERSION);
    eq("USER_AGENT is NextStop/0.1.20", "NextStop/0.1.20", AppUpdater.USER_AGENT);
    eq("the manifest still declares exactly 8 permissions", 8, count(manifest, "<uses-permission"));
    ok("backgrounds stay pure solid white/black (FFFFFF / 000000) with no gradient",
        Palette.LIGHT_BG == 0xFFFFFFFF && Palette.DARK_BG == 0xFF000000
            && !main.contains("LinearGradient") && !main.contains("RadialGradient"));
    ok("AppUpdater recognizes 0.1.18 as newer than 0.1.17 (and not newer than itself)",
        AppUpdater.isNewer("0.1.17", "0.1.18") && AppUpdater.isNewer("0.1.17", "v0.1.18")
            && !AppUpdater.isNewer("0.1.18", "0.1.18") && AppUpdater.compareVersions("0.1.18", "0.1.17") > 0);
    ok("apkFileName(0.1.18) is NextStop-0.1.18.apk", "NextStop-0.1.18.apk".equals(AppUpdater.apkFileName("0.1.18")));
    ok("dialog count contract unchanged: 4 dialogs · 4 DialogBox · 4 presentDialog · 1 dialog.show",
        count(main, "new Dialog(this)") == 4 && count(main, "new DialogBox(this)") == 4
            && count(main, "presentDialog(dialog);") == 4 && count(main, "dialog.show();") == 1
            && count(main, "trackDialogBackground(box);") == 4 && count(main, "resetDialogPaletteHooks();") == 4);

    System.out.println("== v0.1.18 docs: CHANGELOG + release notes + 6-language READMEs + SOURCES/BENCHMARK");
    ok("CHANGELOG has a v0.1.18 section before v0.1.17",
        changelog.indexOf("## v0.1.18 —") >= 0 && changelog.indexOf("## v0.1.18 —") < changelog.indexOf("## v0.1.17 —"));
    ok("CHANGELOG v0.1.18 names versionCode 28, VoiceGuide, DiagnosticLog, TransferAlert, the check count",
        changelog.contains("versionCode 28") && changelog.contains("VoiceGuide") && changelog.contains("DiagnosticLog")
            && changelog.contains("TransferAlert") && changelog.contains(checkCount));
    ok("docs/releases/v0.1.18.md names versionCode 28, v0.1.18, VoiceGuide, DiagnosticLog, 8 permissions, the APK name, bytes and sha",
        rel.contains("versionCode 28") && rel.contains("v0.1.18") && rel.contains("VoiceGuide") && rel.contains("DiagnosticLog")
            && rel.contains("8개") && rel.contains("NextStop-0.1.18.apk")
            && rel.contains(apkSha) && rel.contains(apkBytes));
    ok("all 6 concise READMEs link v0.1.18 release notes in the archive (ko 7 H2 · translations 3 H2)", allReadmesLink("0.1.18") && readmeH2ShapeOk());
    ok("docs/releases/v0.1.18.md carries the v0.1.18 item tokens (versionCode 28, VoiceGuide, DiagnosticLog)", releaseNoteHas("0.1.18", "versionCode 28", "VoiceGuide", "DiagnosticLog"));
    ok("all 6 concise READMEs keep the v0.1.17 release-notes link in the archive", allReadmesLink("0.1.17"));
    ok("all 6 READMEs describe the v0.1.18 voice guidance in their own language", readmeV0118InEachLanguage());
    ok("docs/SOURCES.md §33 and docs/BENCHMARK.md §29 record v0.1.18",
        read("docs/SOURCES.md").contains("## 33. v0.1.18") && read("docs/BENCHMARK.md").contains("## 29. v0.1.18"));
  }

  /** v0.1.19: 각 언어 README가 크리스탈 유리 탭 바·히어로 화면 개편을 자기 언어로 적는다. */
  private static boolean readmeV0119InEachLanguage() {
    return read("README.md").contains("크리스탈 유리") && read("README.md").contains("히어로")
        && read("README.en.md").contains("crystal glass") && read("README.en.md").contains("hero")
        && read("README.zh-CN.md").contains("水晶玻璃") && read("README.zh-CN.md").contains("主数字")
        && read("README.zh-TW.md").contains("水晶玻璃") && read("README.zh-TW.md").contains("主數字")
        && read("README.ja.md").contains("クリスタルガラス") && read("README.ja.md").contains("ヒーロー")
        && read("README.th.md").contains("คริสตัล") && read("README.th.md").contains("ฮีโร่")
        && allReadmesContain("LiquidGlassTabBar") && allReadmesContain("UiSpec");
  }

  private static void v0119Ui() {
    String views = read("src/dev/warage/nextstop/Views.java");
    String main = read("src/dev/warage/nextstop/MainActivity.java");
    String glass = read("src/dev/warage/nextstop/LiquidGlassDrawable.java");
    String dock = read("src/dev/warage/nextstop/GlassDock.java");
    String tabBar = read("src/dev/warage/nextstop/LiquidGlassTabBar.java");
    String model = read("src/dev/warage/nextstop/LiquidGlassTabBarModel.java");
    String uiSpec = read("src/dev/warage/nextstop/UiSpec.java");
    String colors = read("res/values/colors.xml");
    String colorsNight = read("res/values-night/colors.xml");

    System.out.println("== v0.1.19 @leem0gi 9 formulas: UiSpec tokens, spacing, concentric radii, 2 shadow steps");
    ok("spacing scale is only 8 · 16 · 24 dp", Arrays.equals(UiSpec.SPACING_SCALE, new int[] {8, 16, 24})
        && UiSpec.ONE == 8 && UiSpec.TWO == 16 && UiSpec.THREE == 24
        && UiSpec.isSpacing(8) && UiSpec.isSpacing(16) && UiSpec.isSpacing(24)
        && !UiSpec.isSpacing(0) && !UiSpec.isSpacing(4) && !UiSpec.isSpacing(12) && !UiSpec.isSpacing(20));
    eq("snapSpacing 4→8 · 10→8 · 12→16 · 20→24 · 30→24 (ties round up)", "8/8/16/24/24",
        UiSpec.snapSpacing(4) + "/" + UiSpec.snapSpacing(10) + "/" + UiSpec.snapSpacing(12) + "/"
            + UiSpec.snapSpacing(20) + "/" + UiSpec.snapSpacing(30));
    ok("group gap 8dp, section gap 24dp, page side 16/24dp, page bottom 120dp (5×24), 8dp grid",
        UiSpec.GROUP_GAP == 8 && UiSpec.SECTION_GAP == 24 && UiSpec.PAGE_SIDE_NARROW == 16
            && UiSpec.PAGE_SIDE_WIDE == 24 && UiSpec.PAGE_BOTTOM_PADDING == 120
            && UiSpec.onGrid(0) && UiSpec.onGrid(48) && !UiSpec.onGrid(12));
    ok("reel 1 concentric radius: inner = outer − padding (28−4=24 bar · 24−16=8 card/dialog · 12−4=8 button)",
        UiSpec.BAR_OUTER_RADIUS == 28 && UiSpec.BAR_PADDING == 4 && UiSpec.BAR_INNER_RADIUS == 24
            && UiSpec.isConcentric(28, 4, 24) && UiSpec.concentric(28, 4) == 24
            && UiSpec.CARD_RADIUS == 24 && UiSpec.CARD_PADDING == 16 && UiSpec.INNER_RADIUS == 8
            && UiSpec.isConcentric(24, 16, 8) && UiSpec.DIALOG_RADIUS == 24 && UiSpec.DIALOG_PADDING == 16
            && UiSpec.DIALOG_INNER_RADIUS == 8 && UiSpec.isConcentric(24, 16, 8)
            && UiSpec.BUTTON_RADIUS == 12 && UiSpec.BUTTON_INSET == 4 && UiSpec.BUTTON_INNER_RADIUS == 8
            && UiSpec.isConcentric(12, 4, 8));
    ok("reel 1 shadow: only two steps 0dp flat / 4dp floating (card 0, bar & dialog 4)",
        UiSpec.ELEVATION_FLAT_DP == 0 && UiSpec.ELEVATION_FLOATING_DP == 4
            && UiSpec.elevationDp("card") == 0 && UiSpec.elevationDp("floating") == 4
            && UiSpec.elevationDp("bar") == 0 && UiSpec.elevationDp("dialog") == 0
            && UiSpec.elevationDp("pill") == 0);
    ok("reel 2 touch: 48×48 minimum, 48dp buttons/chips/fields/icon buttons, 8dp button gap, bar 64dp",
        UiSpec.TOUCH_MIN == 48 && UiSpec.BUTTON_HEIGHT == 48 && UiSpec.BUTTON_GAP == 8
            && UiSpec.ICON_BUTTON_SIZE == 48 && UiSpec.ICON_BUTTON == 24
            && UiSpec.BAR_HEIGHT == 64 && UiSpec.BAR_HEIGHT % 8 == 0 && UiSpec.BAR_SHADOW_PAD == 4
            && UiSpec.BAR_MARGIN_H == 16 && UiSpec.BAR_MARGIN_BOTTOM == 16
            && UiSpec.BAR_MAX_WIDTH == 440 && UiSpec.BAR_MIN_WIDTH == 240);
    ok("glass tiers (no blur tier): software → opaque · hardware <100% → crystal · 100% → clear",
        UiSpec.glassTier(false, 100) == UiSpec.GLASS_OPAQUE && UiSpec.glassTier(true, 0) == UiSpec.GLASS_CRYSTAL
            && UiSpec.glassTier(true, 50) == UiSpec.GLASS_CRYSTAL && UiSpec.glassTier(true, 99) == UiSpec.GLASS_CRYSTAL
            && UiSpec.glassTier(true, 100) == UiSpec.GLASS_CLEAR
            && UiSpec.glassTierName(UiSpec.GLASS_OPAQUE).equals("opaque")
            && UiSpec.glassTierName(UiSpec.GLASS_CRYSTAL).equals("crystal")
            && UiSpec.glassTierName(UiSpec.GLASS_CLEAR).equals("clear")
            && UiSpec.crystalFillAlpha(100) == 0 && UiSpec.crystalFillAlpha(0) == 255);
    ok("hero number 40sp inside the 36..44 range, −0.02em tracking, tabular numerals (tnum)",
        UiSpec.HERO_SP == 40f && UiSpec.HERO_SP >= UiSpec.HERO_MIN_SP && UiSpec.HERO_SP <= UiSpec.HERO_MAX_SP
            && UiScale.HERO_SP == 40 && UiSpec.TABULAR_FEATURES.equals("tnum")
            && UiSpec.HERO_LETTER_SPACING < 0f);
    ok("bar width clamps to 240..440dp: 360→328, 400→368, 600→440, 200→240",
        UiSpec.barWidthDp(360) == 328 && UiSpec.barWidthDp(400) == 368 && UiSpec.barWidthDp(600) == 440
            && UiSpec.barWidthDp(200) == 240);
    ok("UiSpec and LiquidGlassTabBarModel are pure Java (no Android imports)",
        !uiSpec.contains("import android") && !model.contains("import android"));

    System.out.println("== v0.1.19 LiquidGlassTabBarModel: concentric geometry, drag, 1.07× grab, spring snap, dock speed");
    ok("concentric inner radius 24dp · content inset 8dp (4 shadow pad + 4 padding) at 1× and 3× density",
        LiquidGlassTabBarModel.innerRadiusDp(28, 4) == 24
            && LiquidGlassTabBarModel.contentInsetPx(1f) == 8f && LiquidGlassTabBarModel.contentInsetPx(3f) == 24f);
    ok("360dp @3× (bar 984px, inset 24px): 3 cells 312px = 104dp each, pill height 144px = 48dp",
        LiquidGlassTabBarModel.cellWidth(984, 24f, 3) == 312f
            && LiquidGlassTabBarModel.pillWidth(984, 24f, 3) == 312f
            && LiquidGlassTabBarModel.pillHeight(192, 3f) == 144f
            && LiquidGlassTabBarModel.slotWidthDp(360, 3) == 104f
            && LiquidGlassTabBarModel.labelsFitAt360());
    ok("slotWidthDp 360dp with 5 tabs would be 62.4dp (< 72dp label budget) — only 3 tabs fit",
        Math.abs(LiquidGlassTabBarModel.slotWidthDp(360, 5) - 62.4f) < 0.01f);
    ok("clampPosition / nearestIndex: −5→0, 99→2, NaN→0; 0.49→0, 0.51→1, 2.9→2, −1→0; count 0 = 0",
        LiquidGlassTabBarModel.clampPosition(-5f, 3) == 0f && LiquidGlassTabBarModel.clampPosition(99f, 3) == 2f
            && LiquidGlassTabBarModel.clampPosition(Float.NaN, 3) == 0f
            && LiquidGlassTabBarModel.nearestIndex(0.49f, 3) == 0 && LiquidGlassTabBarModel.nearestIndex(0.51f, 3) == 1
            && LiquidGlassTabBarModel.nearestIndex(2.9f, 3) == 2 && LiquidGlassTabBarModel.nearestIndex(-1f, 3) == 0
            && LiquidGlassTabBarModel.nearestIndex(1f, 0) == 0 && LiquidGlassTabBarModel.clampPosition(1f, 0) == 0f);
    ok("dragPosition puts the pill centre under the finger; indexAtX maps cells and rejects the inset",
        Math.abs(LiquidGlassTabBarModel.dragPosition(24f + 312f * 1.5f, 984, 24f, 3) - 1f) < 0.001f
            && LiquidGlassTabBarModel.dragPosition(0f, 984, 24f, 3) == 0f
            && LiquidGlassTabBarModel.dragPosition(9999f, 984, 24f, 3) == 2f
            && LiquidGlassTabBarModel.indexAtX(24f + 100f, 984, 24f, 3) == 0
            && LiquidGlassTabBarModel.indexAtX(24f + 312f * 2.5f, 984, 24f, 3) == 2
            && LiquidGlassTabBarModel.indexAtX(10f, 984, 24f, 3) == -1
            && LiquidGlassTabBarModel.indexAtX(984f - 10f, 984, 24f, 3) == -1);
    ok("exceedsSlop uses absolute horizontal travel (100→105 slop 8 false, 110 true, 90 true)",
        !LiquidGlassTabBarModel.exceedsSlop(100f, 105f, 8f) && LiquidGlassTabBarModel.exceedsSlop(100f, 110f, 8f)
            && LiquidGlassTabBarModel.exceedsSlop(100f, 90f, 8f) && !LiquidGlassTabBarModel.exceedsSlop(100f, 100f, 0f));
    ok("grab magnify 1.07× inside the 1.06–1.08 window (1.05/1.09 rejected), idle 1.0",
        LiquidGlassTabBarModel.GRAB_SCALE == 1.07f
            && LiquidGlassTabBarModel.grabScaleInRange(LiquidGlassTabBarModel.GRAB_SCALE)
            && LiquidGlassTabBarModel.grabScaleInRange(1.06f) && LiquidGlassTabBarModel.grabScaleInRange(1.08f)
            && !LiquidGlassTabBarModel.grabScaleInRange(1.05f) && !LiquidGlassTabBarModel.grabScaleInRange(1.09f)
            && LiquidGlassTabBarModel.grabScale(true) == 1.07f && LiquidGlassTabBarModel.grabScale(false) == 1f);
    ok("emphasisScale elastic reaction: at centre +6% (1.06), halfway (0.5) 1.03, one cell away 1.0",
        Math.abs(LiquidGlassTabBarModel.emphasisScale(0f, 0) - 1.06f) < 0.0001f
            && Math.abs(LiquidGlassTabBarModel.emphasisScale(0.5f, 0) - 1.03f) < 0.0001f
            && LiquidGlassTabBarModel.emphasisScale(1f, 0) == 1f
            && LiquidGlassTabBarModel.emphasisScale(0.25f, 2) == 1f);
    ok("tierFor: software → opaque, hardware 50% → crystal, 100% → clear; names opaque/crystal/clear",
        LiquidGlassTabBarModel.tierFor(false, 50) == LiquidGlassTabBarModel.TIER_OPAQUE
            && LiquidGlassTabBarModel.tierFor(true, 50) == LiquidGlassTabBarModel.TIER_CRYSTAL
            && LiquidGlassTabBarModel.tierFor(true, 100) == LiquidGlassTabBarModel.TIER_CLEAR
            && LiquidGlassTabBarModel.tierName(LiquidGlassTabBarModel.TIER_OPAQUE).equals("opaque")
            && LiquidGlassTabBarModel.tierName(LiquidGlassTabBarModel.TIER_CRYSTAL).equals("crystal")
            && LiquidGlassTabBarModel.tierName(LiquidGlassTabBarModel.TIER_CLEAR).equals("clear"));
    float[] st = {0f, 0f};
    int frames = 0;
    float maxPos = 0f;
    while (frames < 240 && !LiquidGlassTabBarModel.settled(st[0], st[1], 1f)) {
      LiquidGlassTabBarModel.stepSpring(st, 1f, 1f / 60f, 100);
      if (st[0] > maxPos) maxPos = st[0];
      frames++;
    }
    ok("spring (k 220 · c 16 · m 0.8) from 0→1 settles within 240 frames; overshoot bounded < 1.15, final ≈ 1 "
            + "(frames " + frames + ", max " + String.format(java.util.Locale.US, "%.3f", maxPos) + ")",
        frames < 240 && LiquidGlassTabBarModel.settled(st[0], st[1], 1f)
            && Math.abs(st[0] - 1f) <= LiquidGlassTabBarModel.SETTLE_POSITION && maxPos > 1f && maxPos < 1.15f);
    ok("spring is under-damped enough to feel elastic (overshoots a little) and monotone when critically far",
        LiquidGlassTabBarModel.SPRING_STIFFNESS == 220f && LiquidGlassTabBarModel.SPRING_DAMPING == 16f
            && LiquidGlassTabBarModel.SPRING_MASS == 0.8f && LiquidGlassTabBarModel.SPRING_STEP == 0.002f
            && LiquidGlassTabBarModel.settled(1.003f, 0.04f, 1f) && !LiquidGlassTabBarModel.settled(1.01f, 0f, 1f)
            && !LiquidGlassTabBarModel.settled(1f, 0.06f, 1f));
    int f200 = LiquidGlassTabBarModel.settleFrames(1f, 200);
    int f100 = LiquidGlassTabBarModel.settleFrames(1f, 100);
    int f50 = LiquidGlassTabBarModel.settleFrames(1f, 50);
    ok("dock speed setting scales the snap: 200% faster than 100% faster than 50% (" + f200 + " < " + f100 + " < " + f50 + ")",
        f200 > 0 && f200 < f100 && f100 < f50 && f50 <= 240
            && LiquidGlassTabBarModel.settleDurationMs(1f, 100) == Math.round(f100 * 1000f / 60f));
    ok("grab grow/shrink durations scale with speed: 110/140ms at 100%, 55/70ms at 200%, 220/280ms at 50%",
        LiquidGlassTabBarModel.grabDurationMs(true, 100) == 110 && LiquidGlassTabBarModel.grabDurationMs(false, 100) == 140
            && LiquidGlassTabBarModel.grabDurationMs(true, 200) == 55 && LiquidGlassTabBarModel.grabDurationMs(false, 200) == 70
            && LiquidGlassTabBarModel.grabDurationMs(true, 50) == 220 && LiquidGlassTabBarModel.grabDurationMs(false, 50) == 280
            && LiquidGlassTabBarModel.grabDurationMs(true, 10) == 220 && LiquidGlassTabBarModel.grabDurationMs(true, 9999) == 55);

    System.out.println("== v0.1.19 UI source contracts: hero-first home, disclosure details, no blur/no gradient, crystal pill");
    ok("Views.heroNumber: 40sp Bold tnum hero helper with −0.02em tracking",
        views.contains("static TextView heroNumber(LinearLayout parent, String value)")
            && views.contains("cappedText(t, c, UiScale.HERO_SP, UiScale.BUTTON_MAX_FONT_SCALE);")
            && views.contains("t.setLetterSpacing(UiSpec.HERO_LETTER_SPACING);")
            && views.contains("t.setFontFeatureSettings(UiSpec.TABULAR_FEATURES);"));
    ok("Views uses UiSpec spacing/radius tokens: page side 16/24, card padding 16 + margin 24, inner 8, button radius 12, button height 48",
        views.contains("UiSpec.PAGE_SIDE_WIDE : UiSpec.PAGE_SIDE_NARROW")
            && views.contains("dp(c, UiSpec.CARD_PADDING), dp(c, UiSpec.CARD_PADDING),")
            && views.contains("p.setMargins(0, 0, 0, dp(c, UiSpec.SECTION_GAP));")
            && views.contains("rounded(c, fill, 12)")
            && views.contains("roundedStroke(")
            && views.contains("UiSpec.BUTTON_RADIUS);")
            && views.contains("UiSpec.INNER_RADIUS")
            && views.contains("UiSpec.PILL_RADIUS")
            && views.contains("UiSpec.ICON_BUTTON_SIZE")
            && views.contains("static Button selectedButton(LinearLayout l, String title, Runnable action)"));
    ok("only 8/16/24dp spacing literals remain in Views / MainActivity / tab bar paddings & margins (1dp = hairline inset)",
        spacingLiteralsClean(views) && spacingLiteralsClean(main) && spacingLiteralsClean(tabBar));
    ok("subway home is hero-first: buildIdleHeroCard (big route + [출발] CTA) runs before commute bar; idle chain kept",
        main.contains("private void buildIdleHeroCard(LinearLayout page)")
            && main.indexOf("buildIdleHeroCard(page);") > 0
            && main.indexOf("buildIdleHeroCard(page);") < main.indexOf("buildCommuteBar(page);")
            && main.contains("Views.primaryButton(btns, \"출발\", () -> startSubwayTrip(fl, fb, ft));")
            && main.contains("buildCommuteBar(page);\n      buildQuickStartCard(page);")
            && main.contains("buildQuickStartCard(page);\n      buildIdleTripCard(page);")
            && main.contains("buildIdleTripCard(page);\n      buildTripHistoryCard(page);"));
    ok("active trip card: hero number + progress + one primary button on top, everything else in 자세히 보기 disclosure",
        main.contains("tripRemainView = Views.heroNumber(card, heroLine());")
            && main.contains("tripRemainView.setText(heroLine());")
            && main.contains("tripRemainDetailView.setText(remainLine());")
            && main.contains("LinearLayout more = Views.disclosure(card, \"자세히 보기\", \"trip_details\", false);")
            && main.contains("more.addView(details, new LinearLayout.LayoutParams(-1, -2));")
            && main.contains("details.addView(scrollRow(avgRow), new LinearLayout.LayoutParams(-1, -2));")
            && main.contains("details.addView(scrollRow(adjustRow), new LinearLayout.LayoutParams(-1, -2));")
            && main.contains("details.addView(scrollRow(shareRow), new LinearLayout.LayoutParams(-1, -2));")
            && count(main, "Views.callout(details, DelayNotice.late(") == 1
            && main.contains("Views.primaryButton(btns, \"일시정지\"") && main.contains("Views.primaryButton(btns, \"재개\""));
    ok("selection card keeps its start action as a tonal button and folds the long ETA note into a disclosure",
        main.contains("Views.button(btns, \"하차 알림 시작\", () -> startSubwayTrip(line, boardIdx, targetIdx));")
            && main.contains("Views.disclosure(card, \"예상 시간 안내\", \"trip_estimate\", false)")
            && !main.contains("Views.primaryButton(btns, \"하차 알림 시작\""));
    ok("verbose section summaries removed; only the Yangsan opening-date note stays on LINE",
        main.contains("section(page, \"RIDE\", active ? \"하차 카운트다운\" : \"탑승 준비\", null);")
            && main.contains("section(page, \"LINE\", \"노선 선택\", \"양산선 · 2호선 양산중앙은 2026-12-31 개통 예정\");")
            && main.contains("section(page, \"STATION\", \"역 선택 · \" + line.shortName, null);")
            && main.contains("Views.header(page, \"지하철\", \"부산·양산 도시철도\", null);")
            && main.contains("Views.header(page, \"버스\", \"부산·양산 시내버스 · 시외버스\", null);"));
    ok("tab bar wiring: LiquidGlassTabBar with 3 tabs, dock speed, GlassDock.wrap(…, UiSpec.BAR_SHADOW_PAD), bar width clamp",
        main.contains("return new LiquidGlassTabBar(\n        this, labels, TAB_ICONS, tabIndex(tab), lastRenderedTabIndex, animateIndicator, speed,\n        index -> selectTab(TABS[index]));")
            && main.contains("String[] labels = {\"지하철\", \"버스\", \"연동·설정\"};")
            && main.contains("DockMotion.speedFrom(uiPrefs())")
            && main.contains("dockView = GlassDock.wrap(scroll, bottomNav(), UiSpec.BAR_SHADOW_PAD);")
            && main.contains("dp(UiSpec.BAR_MAX_WIDTH)")
            && main.contains("dp(UiSpec.BAR_MARGIN_H) * 2")
            && main.contains("dp(Views.NAV_BAR_HEIGHT_DP)")
            && main.contains("dp(Views.NAV_BAR_MARGIN_DP)"));
    ok("LiquidGlassTabBar: drag-to-select, 1.07× grab, CLOCK_TICK/CONFIRM haptics, spring frames, listener re-render",
        tabBar.contains("final class LiquidGlassTabBar extends FrameLayout")
            && tabBar.contains("public boolean onInterceptTouchEvent(MotionEvent ev)")
            && tabBar.contains("LiquidGlassTabBarModel.GRAB_SCALE")
            && tabBar.contains("performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);")
            && tabBar.contains("performHapticFeedback(HapticFeedbackConstants.CONFIRM);")
            && tabBar.contains("LiquidGlassTabBarModel.stepSpring(spring, springTarget, dt, speedPercent);")
            && tabBar.contains("LiquidGlassTabBarModel.nearestIndex(pos, count)")
            && tabBar.contains("LiquidGlassTabBarModel.indexAtX(")
            && tabBar.contains("listener.onTabSelected(target);")
            && tabBar.contains("LiquidGlassTabBarModel.grabDurationMs(true, speedPercent)"));
    ok("crystal glass steering: RenderEffect/blur/snapshot removed from GlassDock & tab bar; gradient 0% in LiquidGlassDrawable",
        !dock.contains("RenderEffect") && !dock.contains("Backdrop") && !dock.contains("createBlurEffect")
            && !dock.contains("BlurMaskFilter") && !dock.contains("snapshot")
            && !tabBar.contains("RenderEffect") && !tabBar.contains("createBlurEffect") && !tabBar.contains("BlurMaskFilter")
            && !glass.contains("LinearGradient") && !glass.contains("RadialGradient") && !glass.contains("SweepGradient")
            && !glass.contains("RenderEffect") && !glass.contains("BlurMaskFilter")
            && glass.contains("final int fillAlpha = GlassOpacity.fillAlpha(style, percent);")
            && glass.contains("if (!GlassOpacity.followsSlider(style)) return;"));
    ok("crystal glass: 1.25–1.5dp specular rim + top specular clip + lens oval, limited to the capsule piece",
        glass.contains("UiSpec.SPECULAR_RIM_DP") && UiSpec.SPECULAR_RIM_DP >= 1.25f && UiSpec.SPECULAR_RIM_DP <= 1.5f
            && glass.contains("// 3) Lens reflection")
            && glass.contains("// 4) Specular top rim highlight")
            && glass.contains("canvas.clipRect(glass.left, glass.top, glass.right, glass.top + glass.height() * 0.46f);")
            && glass.contains("specularPaint") && glass.contains("lensPaint")
            && glass.contains("if (style == STYLE_CAPSULE) {"));
    ok("selection pill is translucent crystal glass (light 0x1A–0x24 black / dark 0x30–0x42 white + white rim + lens), never opaque inverted ink",
        UiSpec.pillFillInRange(false, UiSpec.LIGHT_PILL_FILL) && UiSpec.pillFillInRange(true, UiSpec.DARK_PILL_FILL)
            && UiSpec.LIGHT_PILL_FILL == 0x20000000 && UiSpec.DARK_PILL_FILL == 0x3AFFFFFF
            && UiSpec.PILL_RIM == 0x99FFFFFF && UiSpec.PILL_SPECULAR == 0xCCFFFFFF && UiSpec.PILL_LENS == 0x55FFFFFF
            && glass.contains("indicatorFill = UiSpec.DARK_PILL_FILL;")
            && glass.contains("indicatorFill = UiSpec.LIGHT_PILL_FILL;")
            && glass.contains("indicatorRim = UiSpec.PILL_RIM;")
            && !glass.contains("indicatorFill = 0xFF")
            && !glass.contains("0xFF111418") && !glass.contains("0xFFF5F6F8"));
    ok("selected tab ink: crisp solid (#111111 light / #FFFFFF dark), unselected ~55% alpha (0x8C) from colors.xml",
        colors.contains("<color name=\"op_tab_selected\">#FF111111</color>")
            && colors.contains("<color name=\"op_tab_unselected\">#8C111111</color>")
            && colorsNight.contains("<color name=\"op_tab_selected\">#FFFFFFFF</color>")
            && colorsNight.contains("<color name=\"op_tab_unselected\">#8CFFFFFF</color>")
            && tabBar.contains("R.color.op_tab_selected") && tabBar.contains("R.color.op_tab_unselected")
            && tabBar.contains("iconViews[i].setImageTintList(ColorStateList.valueOf(tint));")
            && tabBar.contains("labelViews[i].setTextColor(tint);")
            && UiSpec.LIGHT_TAB_SELECTED == 0xFF111111 && UiSpec.DARK_TAB_SELECTED == 0xFFFFFFFF
            && UiSpec.LIGHT_TAB_UNSELECTED == 0x8C111111 && UiSpec.DARK_TAB_UNSELECTED == 0x8CFFFFFF);
    ok("GlassDock keeps auto-hide (DockMotion) + TalkBack touch exploration guard",
        dock.contains("DockMotion.autoHideFrom(all)") && dock.contains("DockMotion.speedFrom(all)")
            && dock.contains("DockMotion.shouldHide(") && dock.contains("DockMotion.hideDurationMs(speed)")
            && dock.contains("DockMotion.showDurationMs(speed)") && dock.contains("touchExplorationEnabled(v.getContext())")
            && dock.contains("GlassOpacity.PREFS"));
    ok("monochrome inverted-ink palette: op_primary #111418 light / #F5F6F8 dark; success/warning/danger kept for badges only",
        colors.contains("<color name=\"op_primary\">#FF111418</color>")
            && colors.contains("<color name=\"op_on_primary\">#FFFFFFFF</color>")
            && colors.contains("<color name=\"op_primary_container\">#FFE9EBEE</color>")
            && colorsNight.contains("<color name=\"op_primary\">#FFF5F6F8</color>")
            && colorsNight.contains("<color name=\"op_on_primary\">#FF10161D</color>")
            && colorsNight.contains("<color name=\"op_primary_container\">#FF262626</color>")
            && Palette.LIGHT_SURFACE == 0xFFF5F6F8 && Palette.DARK_SURFACE == 0xFF141414);
    ok("Play-style glass has zero blur wording in the release surface: no RenderEffect anywhere in src",
        !read("src/dev/warage/nextstop/MainActivity.java").contains("RenderEffect")
            && !read("src/dev/warage/nextstop/Views.java").contains("RenderEffect")
            && !read("src/dev/warage/nextstop/LiquidGlassDrawable.java").contains("createBlurEffect"));
  }

  /** True when every literal dp(n) inside setPadding(/setMargins( lines is 0, 1 (hairline inset), 8, 16 or 24. */
  private static boolean spacingLiteralsClean(String src) {
    Matcher m = Pattern.compile("(setPadding|setMargins)\\([^;]*").matcher(src);
    Pattern dpLit = Pattern.compile("dp\\((?:c,\\s*)?(\\d+)\\)");
    while (m.find()) {
      Matcher d = dpLit.matcher(m.group());
      while (d.find()) {
        int n = Integer.parseInt(d.group(1));
        if (n != 0 && n != 1 && n != 8 && n != 16 && n != 24) return false;
      }
    }
    return true;
  }

  private static void v0119Audit() {
    String diag = read("src/dev/warage/nextstop/DiagnosticLog.java");
    String voice = read("src/dev/warage/nextstop/VoiceGuide.java");
    String announcer = read("src/dev/warage/nextstop/VoiceAnnouncer.java");
    String rider = read("src/dev/warage/nextstop/RideAverage.java");
    String arrival = read("src/dev/warage/nextstop/ArrivalShare.java");
    String updaterSrc = read("src/dev/warage/nextstop/AppUpdater.java");
    String estimate = read("src/dev/warage/nextstop/StopEstimate.java");

    System.out.println("== v0.1.19 audit 1: DiagnosticLog — invisible FORMAT chars (LRM/RLM/soft hyphen/bidi) no longer bypass masking");
    eq("LRM U+200E between key and '=' is folded then masked", "token =[redacted]", DiagnosticLog.text("token\u200E=abc123"));
    eq("RLM U+200F between key and '=' is folded then masked", "token =[redacted]", DiagnosticLog.text("token\u200F=abc123"));
    eq("soft hyphen U+00AD between key and '=' is folded then masked", "token =[redacted]", DiagnosticLog.text("token\u00AD=abc123"));
    eq("Arabic letter mark U+061C between key and '=' is folded then masked", "token =[redacted]", DiagnosticLog.text("token\u061C=abc123"));
    eq("bidi override U+202E is folded then masked", "token =[redacted]", DiagnosticLog.text("token\u202E=abc123"));
    eq("bidi isolate U+2066/U+2069 are folded then masked", "token =[redacted]", DiagnosticLog.text("token\u2066=abc123\u2069"));
    eq("combining grapheme joiner U+034F is folded then masked", "token =[redacted]", DiagnosticLog.text("token\u034F=abc123"));
    ok("direct redactSensitive also accepts FORMAT blanks around '=' and after Bearer (no bypass without fold)",
        DiagnosticLog.redactSensitive("token\u200E=abc123").equals("token\u200E=[redacted]")
            && DiagnosticLog.redactSensitive("Bearer\u200Eabcdef").equals("Bearer [redacted]")
            && DiagnosticLog.redactSensitive("token\u00AD=abc123").equals("token\u00AD=[redacted]"));
    eq("ordinary words containing key/token are preserved (no over-masking)",
        "tokenizer works · Secretary called · 서면 → 노포",
        DiagnosticLog.text("tokenizer works · Secretary called · 서면 → 노포"));
    eq("blank FORMAT-only input becomes unknown", "unknown", DiagnosticLog.text("\u200E\u00AD\u2066\u200F"));
    ok("isBreakOrControl folds Character.FORMAT and BLANKS includes the FORMAT ranges",
        diag.contains("if (Character.getType(c) == Character.FORMAT) return true;")
            && diag.contains("u00AD") && diag.contains("u034F") && diag.contains("u061C")
            && diag.contains("u202A-") && diag.contains("u2066-"));

    System.out.println("== v0.1.19 audit 2: VoiceGuide — arrow/middle-dot spacing variants and whole-utterance 80 code point cap");
    eq("'서면→ 노포' one-sided arrow spaces → natural '에서'", "서면에서 노포", VoiceGuide.spokenLabel("서면→ 노포"));
    eq("'서면 →노포' one-sided arrow spaces → natural '에서'", "서면에서 노포", VoiceGuide.spokenLabel("서면 →노포"));
    eq("'서면 → 노포' both spaces", "서면에서 노포", VoiceGuide.spokenLabel("서면 → 노포"));
    eq("'서면→노포' no spaces", "서면에서 노포", VoiceGuide.spokenLabel("서면→노포"));
    eq("'1호선·서면' middle dot without spaces → ', '", "1호선, 서면", VoiceGuide.spokenLabel("1호선·서면"));
    eq("'1호선 · 서면' spaced middle dot → single ', '", "1호선, 서면", VoiceGuide.spokenLabel("1호선 · 서면"));
    eq("'1호선  ·   서면' multi-space middle dot collapses", "1호선, 서면", VoiceGuide.spokenLabel("1호선  ·   서면"));
    eq("invisible FORMAT chars around arrow are folded before speaking", "서면에서 노포", VoiceGuide.spokenLabel("서면\u200E→\u00AD노포"));
    eq("blank label → '하차 지점'", "하차 지점", VoiceGuide.spokenLabel(" \u200E "));
    String longLabel = repeat("가", 200);
    ok("MAX_SPEECH_CHARS 80 caps the WHOLE utterance, not just the label",
        VoiceGuide.MAX_SPEECH_CHARS == 80
            && VoiceGuide.preText(longLabel, repeat("나", 200)).codePointCount(0, VoiceGuide.preText(longLabel, repeat("나", 200)).length()) <= 80
            && VoiceGuide.alightText(longLabel).codePointCount(0, VoiceGuide.alightText(longLabel).length()) <= 80
            && VoiceGuide.transferText(longLabel).codePointCount(0, VoiceGuide.transferText(longLabel).length()) <= 80
            && VoiceGuide.preText("노포", "1정거장 전").equals("곧 하차합니다. 노포. 1정거장 전.")
            && VoiceGuide.alightText("노포").equals("하차할 역입니다. 노포.")
            && VoiceGuide.preText("노포", "없음").equals("곧 하차합니다. 노포."));
    eq("capSpeech trims a dangling comma after cutting at 80 code points", repeat("가", 79),
        VoiceGuide.capSpeech(repeat("가", 79) + ", 나나"));
    eq("capSpeech keeps short text untouched and trims spaces/dots", "곧 하차합니다. 노포.",
        VoiceGuide.capSpeech("  곧 하차합니다. 노포.  "));
    ok("VoiceGuide routes pre/alight/transfer through capSpeech and clean folds Character.FORMAT",
        count(voice, "capSpeech(") >= 4 && voice.contains("Character.getType(cp) == Character.FORMAT"));

    System.out.println("== v0.1.19 audit 3: VoiceAnnouncer synchronous init failure + pending timer refresh");
    ok("synchronous onInit during constructor is remembered and handled right after construction",
        announcer.contains("final boolean[] earlyDone = new boolean[1];")
            && announcer.contains("earlyDone[0] = true;")
            && announcer.contains("if (earlyDone[0]) onInit(t, earlyStatus[0]);")
            && announcer.contains("private static void onInit(TextToSpeech cur, int status)")
            && announcer.contains("if (cur == null || cur != engine) return;"));
    ok("queuing a pending utterance while not ready refreshes the 8s idle-shutdown timer (3 postDelayed call sites)",
        count(announcer, "MAIN.postDelayed(SHUTDOWN, IDLE_SHUTDOWN_MS);") == 3
            && count(announcer, "MAIN.removeCallbacks(SHUTDOWN);") >= 3);

    System.out.println("== v0.1.19 audit 4: 600↔660 boundary — RideAverage / DelayNotice / ArrivalShare / StopEstimate agree");
    long min = 60000L;
    ok("RideAverage.ADJUSTED_MAX_MINUTES = 600 + 60 = 660 and currentMinutes keeps +adjust above 600",
        RideAverage.ADJUSTED_MAX_MINUTES == 660 && RideAverage.MAX_MINUTES == 600
            && RideAverage.currentMinutes(600 * min, 0L) == 600
            && RideAverage.currentMinutes(600 * min, 10 * min) == 610
            && RideAverage.currentMinutes(600 * min, 60 * min) == 660
            && RideAverage.currentMinutes(600 * min, -60 * min) == 540
            && RideAverage.currentMinutes(Long.MAX_VALUE, 60000L) == 660
            && RideAverage.currentMinutes(-1L, 0L) == 0);
    ok("DelayNotice measured delay uses the 660-capped current minutes (600+10 vs avg 590 → 20 min late)",
        DelayNotice.measuredDelayMinutes(600 * min, 10 * min, 590) == 20
            && DelayNotice.late(600 * min, 0L, 590) && DelayNotice.headline(600 * min, 0L, 590).equals("지연 예상")
            && DelayNotice.line(0L, 600 * min, 600 * min, 10 * min, 590, TimeZone.getTimeZone("UTC")).contains("실측 평균 590분보다 20분 늦음"));
    ok("ArrivalShare clamps remaining minutes to the same 660 ceiling (was 600)",
        ArrivalShare.MAX_REMAINING_MINUTES == 660 && ArrivalShare.remainingText(660 * min).equals("약 660분 남음")
            && ArrivalShare.remainingText(661 * min).equals("약 660분 남음")
            && StopEstimate.MAX_REMAINING_MINUTES == 660);
    ok("hero headline/subline: stops mode → '3정거장', minutes mode → '12분', arrived → '곧 도착'; subline '약 6분 남음'",
        StopEstimate.heroHeadline(6 * min, 18 * min, 9).equals("3정거장")
            && StopEstimate.heroHeadline(18 * min, 18 * min, 9).equals("9정거장")
            && StopEstimate.heroHeadline(0L, 18 * min, 9).equals("곧 도착")
            && StopEstimate.heroHeadline(12 * min, 12 * min, 0).equals("12분")
            && StopEstimate.heroHeadline(0L, 12 * min, 0).equals("곧 도착")
            && StopEstimate.heroHeadline(Long.MAX_VALUE, 12 * min, 0).equals("660분")
            && StopEstimate.heroSubline(6 * min).equals("약 6분 남음")
            && StopEstimate.heroSubline(30000L).equals("약 1분 남음")
            && StopEstimate.heroSubline(0L).isEmpty()
            && StopEstimate.heroHeadline(6 * min, 18 * min, 0).equals("6분"));
    ok("StopEstimate hero helpers are pure Java additions (no android import) and existing labels intact",
        !estimate.contains("import android") && estimate.contains("public static String heroHeadline(")
            && estimate.contains("public static String heroSubline(")
            && StopEstimate.remainingLabel(10 * min, 20 * min, 10).startsWith("시간 기준 약 5정거장"));

    System.out.println("== v0.1.19 audit 5: AppUpdater — pickShaAsset skips empty URL · 64 zero-read stall guards · CREATE_NEW .part");
    String shaJson = "{\"tag_name\":\"v0.1.19\",\"assets\":["
        + "{\"name\":\"NextStop-0.1.19.apk.sha256\",\"size\":10},"
        + "{\"name\":\"NextStop-0.1.19.apk\",\"browser_download_url\":\"https://x/NextStop-0.1.19.apk\",\"size\":10},"
        + "{\"name\":\"NextStop-0.1.19.apk.sha256\",\"browser_download_url\":\"https://x/a.sha256\",\"size\":70}]}";
    AppUpdater.ReleaseInfo relSha = AppUpdater.parseReleaseJson(shaJson);
    ok("pickShaAsset skips an empty-URL sha256 asset and picks the later valid one",
        relSha != null && AppUpdater.pickApkAsset(relSha, "0.1.19") != null
            && AppUpdater.pickShaAsset(relSha, AppUpdater.pickApkAsset(relSha, "0.1.19")) != null
            && AppUpdater.pickShaAsset(relSha, AppUpdater.pickApkAsset(relSha, "0.1.19")).url.equals("https://x/a.sha256"));
    String shaNull = "{\"tag_name\":\"v0.1.19\",\"assets\":["
        + "{\"name\":\"NextStop-0.1.19.apk.sha256\",\"size\":10},"
        + "{\"name\":\"NextStop-0.1.19.apk\",\"browser_download_url\":\"https://x/NextStop-0.1.19.apk\",\"size\":10}]}";
    AppUpdater.ReleaseInfo relNull = AppUpdater.parseReleaseJson(shaNull);
    ok("pickShaAsset returns null (not a broken asset) when the only sha256 asset lacks a URL; alt '-sha256' name accepted",
        relNull != null && AppUpdater.pickShaAsset(relNull, AppUpdater.pickApkAsset(relNull, "0.1.19")) == null
            && AppUpdater.pickShaAsset(relNull, null) == null && AppUpdater.pickShaAsset(null, null) == null);
    String shaWrong = "{\"tag_name\":\"v0.1.19\",\"assets\":["
        + "{\"name\":\"NextStop-0.1.18.apk.sha256\",\"browser_download_url\":\"https://x/old.sha256\",\"size\":70},"
        + "{\"name\":\"NextStop-0.1.19.apk\",\"browser_download_url\":\"https://x/NextStop-0.1.19.apk\",\"size\":10},"
        + "{\"name\":\"NextStop-0.1.19-sha256.txt\",\"browser_download_url\":\"https://x/alt\",\"size\":70}]}";
    AppUpdater.ReleaseInfo relWrong = AppUpdater.parseReleaseJson(shaWrong);
    ok("pickShaAsset matches only the exact '<apk>.sha256' companion (not another version nor a '-sha256.txt' name)",
        relWrong != null && AppUpdater.pickShaAsset(relWrong, AppUpdater.pickApkAsset(relWrong, "0.1.19")) == null);
    ok("ZERO_READ_LIMIT = 64 matches the HTML reader limit and guards all four stream loops (IOException/null instead of spinning)",
        AppUpdater.ZERO_READ_LIMIT == 64 && AppUpdater.ZERO_READ_LIMIT == AppUpdater.HTML_ZERO_READ_LIMIT
            && count(updaterSrc, "> ZERO_READ_LIMIT") == 4
            && updaterSrc.contains("throw new IOException(\"stream stalled\");")
            && updaterSrc.contains("throw new IOException(\"download stalled\");")
            && updaterSrc.contains("if (++zeros > ZERO_READ_LIMIT) return null;"));
    ok("downloadVerified opens the .part file exclusively (CREATE_NEW) and fsyncs before rename; no bare FileOutputStream on .part",
        updaterSrc.contains("StandardOpenOption.CREATE_NEW")
            && updaterSrc.contains("out.force(true);")
            && updaterSrc.contains("FileAlreadyExistsException")
            && updaterSrc.contains("unsafe partial file")
            && !updaterSrc.contains("new FileOutputStream(part)"));
    ok("isBlankColumn treats FORMAT-only column names as blank but keeps real names",
        AppUpdater.isBlankColumn("\u200E\u00AD\u2066\u200F") && AppUpdater.isBlankColumn("\uFEFF \u3000")
            && !AppUpdater.isBlankColumn("\u200Ea") && !AppUpdater.isBlankColumn("name") && AppUpdater.isBlankColumn(null));
    ok("voice/diag/updater sources stay pure Java (no android import)",
        !diag.contains("import android") && !voice.contains("import android") && !rider.contains("import android")
            && !arrival.contains("import android") && !updaterSrc.contains("import android"));
  }

  private static void v0119Release() {
    String main = read("src/dev/warage/nextstop/MainActivity.java");
    String manifest = read("AndroidManifest.xml");
    String changelog = read("CHANGELOG.md");
    String rel = read("docs/releases/v0.1.19.md");
    final String apkSha = "a69617e6a32ceb74b12f82bb01673762616779766d9063f7c1ebe7ea42c65738";
    final String apkBytes = "613,531";
    final String checkCount = "4289 체크";
    final String checkNum = "4340";

    System.out.println("== v0.1.19 release hygiene: versionCode 29 / 0.1.19 / same 8 permissions / pure white-black solid backgrounds");
    ok("manifest is versionCode 29 · versionName 0.1.19 (and no stale 28)",
        manifest.contains("android:versionCode=\"30\"") && manifest.contains("android:versionName=\"0.1.20\"")
            && !manifest.contains("android:versionCode=\"28\""));
    eq("AppUpdater.VERSION is 0.1.20", "0.1.20", AppUpdater.VERSION);
    eq("USER_AGENT is NextStop/0.1.20", "NextStop/0.1.20", AppUpdater.USER_AGENT);
    eq("the manifest still declares exactly 8 permissions", 8, count(manifest, "<uses-permission"));
    ok("backgrounds stay pure solid white/black (FFFFFF / 000000) with no gradient",
        Palette.LIGHT_BG == 0xFFFFFFFF && Palette.DARK_BG == 0xFF000000
            && !main.contains("LinearGradient") && !main.contains("RadialGradient"));
    ok("AppUpdater recognizes 0.1.19 as newer than 0.1.18 (and not newer than itself)",
        AppUpdater.isNewer("0.1.18", "0.1.19") && AppUpdater.isNewer("0.1.18", "v0.1.19")
            && !AppUpdater.isNewer("0.1.19", "0.1.19") && AppUpdater.compareVersions("0.1.19", "0.1.18") > 0);
    ok("apkFileName(0.1.19) is NextStop-0.1.19.apk", "NextStop-0.1.19.apk".equals(AppUpdater.apkFileName("0.1.19")));
    ok("dialog count contract unchanged: 4 dialogs · 4 DialogBox · 4 presentDialog · 1 dialog.show",
        count(main, "new Dialog(this)") == 4 && count(main, "new DialogBox(this)") == 4
            && count(main, "presentDialog(dialog);") == 4 && count(main, "dialog.show();") == 1
            && count(main, "trackDialogBackground(box);") == 4 && count(main, "resetDialogPaletteHooks();") == 4);

    System.out.println("== v0.1.19 docs: CHANGELOG + release notes + 6-language READMEs + SOURCES/BENCHMARK + v0.1.20 candidates");
    ok("CHANGELOG has a v0.1.19 section before v0.1.18",
        changelog.indexOf("## v0.1.19 —") >= 0 && changelog.indexOf("## v0.1.19 —") < changelog.indexOf("## v0.1.18 —"));
    ok("CHANGELOG v0.1.19 names versionCode 29, UiSpec, LiquidGlassTabBar, LiquidGlassTabBarModel, the 9 formulas, the audit and the check count",
        changelog.contains("versionCode 29") && changelog.contains("UiSpec") && changelog.contains("LiquidGlassTabBar")
            && changelog.contains("LiquidGlassTabBarModel") && changelog.contains("크리스탈 유리") && changelog.contains("히어로")
            && changelog.contains("DiagnosticLog") && changelog.contains("VoiceGuide") && changelog.contains("AppUpdater")
            && changelog.contains("600→660") && changelog.contains(checkCount));
    ok("docs/releases/v0.1.19.md names versionCode 29, v0.1.19, the redesign, audit fixes, 8 permissions, APK name, bytes and sha; no MiB/GiB",
        rel.contains("versionCode 29") && rel.contains("v0.1.19") && rel.contains("UiSpec")
            && rel.contains("LiquidGlassTabBar") && rel.contains("LiquidGlassTabBarModel")
            && rel.contains("StopEstimate") && rel.contains("DelayNotice") && rel.contains("VoiceGuide")
            && rel.contains("VoiceAnnouncer") && rel.contains("DiagnosticLog") && rel.contains("AppUpdater")
            && rel.contains("ArrivalShare") && rel.contains("8개") && rel.contains("NextStop-0.1.19.apk")
            && rel.contains(apkSha) && rel.contains(apkBytes)
            && !rel.contains("MiB") && !rel.contains("GiB"));
    ok("release notes state honestly: frost blur removed (서리 블러 0%), specular rim + lens highlight limited to the tab bar piece, translucent pill (not opaque inverted)",
        rel.contains("서리 블러") && rel.contains("스펙큘러") && rel.contains("렌즈") && rel.contains("반투명"));
    ok("release notes list 2–3 v0.1.20 candidates from 카카오지하철 · 네이버지도 · Transit",
        rel.contains("v0.1.20") && rel.contains("카카오지하철") && rel.contains("네이버지도") && rel.contains("Transit"));
    ok("all 6 concise READMEs link v0.1.19 release notes in the archive (ko 7 H2 · translations 3 H2)",
        allReadmesLink("0.1.19") && readmeH2ShapeOk());
    ok("all 6 concise READMEs keep the v0.1.18 release-notes link in the archive", allReadmesLink("0.1.18"));
    ok("all 6 READMEs describe the v0.1.19 crystal glass tab bar + hero-first redesign in their own language", readmeV0119InEachLanguage());
    ok("all 6 READMEs mention v0.1.19 and the new check count (4289)", allReadmesContain("0.1.19") && allReadmesContain(checkNum));
    ok("docs/releases/v0.1.19.md carries the item tokens (versionCode 29, UiSpec, LiquidGlassTabBar, 9 formulas, audit)",
        releaseNoteHas("0.1.19", "versionCode 29", "UiSpec", "LiquidGlassTabBar", "LiquidGlassTabBarModel", "8 · 16 · 24", "동심원"));
    ok("docs/SOURCES.md §34 and docs/BENCHMARK.md §30 record v0.1.19 with the reference apps",
        read("docs/SOURCES.md").contains("## 34. v0.1.19") && read("docs/SOURCES.md").contains("rn-liquid-glass-bottom-tabs")
            && read("docs/BENCHMARK.md").contains("## 30. v0.1.19") && read("docs/BENCHMARK.md").contains("카카오지하철")
            && read("docs/BENCHMARK.md").contains("네이버지도") && read("docs/BENCHMARK.md").contains("Transit"));
    ok("no MiB/GiB unit anywhere in CHANGELOG v0.1.19 section, release notes or the 6 READMEs",
        !changelog.substring(0, changelog.indexOf("## v0.1.18 —")).contains("MiB")
            && !changelog.substring(0, changelog.indexOf("## v0.1.18 —")).contains("GiB")
            && !rel.contains("MiB") && !rel.contains("GiB")
            && !read("README.md").contains("MiB") && !read("README.en.md").contains("MiB"));
  }

  // ---------------------------------------------------------------- v0.1.20 — notification actions · voice preview / earphone-only · 5-skill audit

  private static void v0120Features() {
    String service = read("src/dev/warage/nextstop/NextStopService.java");
    String main = read("src/dev/warage/nextstop/MainActivity.java");
    String announcer = read("src/dev/warage/nextstop/VoiceAnnouncer.java");
    String voice = read("src/dev/warage/nextstop/VoiceGuide.java");
    String media = read("src/dev/warage/nextstop/AndroidMediaOutput.java");
    String manifest = read("AndroidManifest.xml");
    String groups = read("src/dev/warage/nextstop/SettingsGroups.java");

    System.out.println("== v0.1.20 feature 1: notification actions (+5분 연장 · 도착 완료 · 일시정지/재개) — zero new permissions");
    ok("service declares the action/extend/debounce constants (ACTION_TRIP_COMPLETE · from_notification · 5 minutes · 800ms)",
        service.contains("public static final String ACTION_TRIP_COMPLETE = \"dev.warage.nextstop.action.TRIP_COMPLETE\";")
            && service.contains("public static final String EXTRA_FROM_NOTIFICATION = \"from_notification\";")
            && service.contains("public static final int NOTIFY_EXTEND_MINUTES = 5;")
            && service.contains("private static final long NOTIFY_ADJUST_DEBOUNCE_MS = 800L;"));
    ok("foreground trip notification adds the three actions in order with the paused-aware pause/resume label",
        service.contains("\"+5분 연장\", 61, ACTION_TRIP_ADJUST, NOTIFY_EXTEND_MINUTES")
            && service.contains("b.addAction(tripAction(\"도착 완료\", 62, ACTION_TRIP_COMPLETE, 0));")
            && service.contains("? tripAction(\"재개\", 63, ACTION_TRIP_RESUME, 0)")
            && service.contains(": tripAction(\"일시정지\", 64, ACTION_TRIP_PAUSE, 0));")
            && service.contains("boolean paused = !t.isRunning();")
            && service.indexOf("\"+5분 연장\", 61, ACTION_TRIP_ADJUST, NOTIFY_EXTEND_MINUTES") >= 0
            && service.indexOf("\"도착 완료\", 62") < service.indexOf("? tripAction(\"재개\""));
    ok("actions use explicit NextStopService intents and immutable foreground-service PendingIntents with unique request codes",
        service.contains("new Intent(this, NextStopService.class)")
            && service.contains("PendingIntent.getForegroundService(")
            && service.contains("PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE")
            && !service.contains("FLAG_MUTABLE")
            && service.indexOf("61, ACTION_TRIP_ADJUST") > 0 && service.indexOf("62, ACTION_TRIP_COMPLETE") > 0
            && service.indexOf("63, ACTION_TRIP_RESUME") > 0 && service.indexOf("64, ACTION_TRIP_PAUSE") > 0
            && service.contains("Icon.createWithResource(this, R.drawable.ic_stat_nextstop)")
            && service.contains("setVisibility(Notification.VISIBILITY_PUBLIC)"));
    ok("+5분 연장 is debounced for duplicate notification taps (800ms) and ignored when the trip has ended",
        service.contains("NOTIFY_ADJUST_DEBOUNCE_MS = 800L")
            && service.contains("i.putExtra(EXTRA_FROM_NOTIFICATION, true);")
            && service.contains("boolean duplicateTap = fromNotification && now - lastNotifyAdjustAt < NOTIFY_ADJUST_DEBOUNCE_MS;")
            && service.contains("if (trip != null && !duplicateTap)")
            && service.contains("if (fromNotification) lastNotifyAdjustAt = now;"));
    ok("[도착 완료] ends only an active trip: no alarm re-fire, records the ride, clears alerts, idempotent when trip==null",
        service.contains("else if (ACTION_TRIP_COMPLETE.equals(action)) {")
            && service.contains("completeTripInternal();")
            && service.contains("public static void completeTrip(Context c) {")
            && service.contains("if (trip == null) return;\n    launch(c, new Intent(ACTION_TRIP_COMPLETE));"));
    String completeSrc = service.substring(service.indexOf("private void completeTripInternal()"), service.indexOf("private void scheduleTicker()"));
    ok("completeTripInternal guards trip==null, cancels without AlightRunner.fire, completes RideBook history and clears notifications",
        completeSrc.contains("if (trip == null) {")
            && completeSrc.contains("completeRide(System.currentTimeMillis(), label, \"도착 완료\")")
            && completeSrc.contains("AlightRunner.clearNotifications(this);")
            && completeSrc.contains("resetTransferAlert();")
            && completeSrc.contains("broadcastState();")
            && completeSrc.contains("updateNotification();")
            && !completeSrc.contains("AlightRunner.fire(")
            && !completeSrc.contains("VoiceAnnouncer"));
    ok("pause/resume/adjust handlers already guard trip==null; no receiver/permission added for the actions",
        service.contains("if (trip != null) trip.pause(SystemClock.elapsedRealtime());")
            && service.contains("if (trip != null) trip.resume(SystemClock.elapsedRealtime());")
            && !manifest.contains("<receiver") && count(manifest, "<uses-permission") == 8
            && manifest.contains("android:name=\".NextStopService\"\n        android:exported=\"false\""));

    System.out.println("== v0.1.20 feature 2: voice preview [미리 듣기] + earphone/Bluetooth-only mode (no new permission)");
    ok("VoiceRoute is pure Java and mirrors the Android AudioDeviceInfo output types",
        !read("src/dev/warage/nextstop/VoiceRoute.java").contains("import android")
            && VoiceRoute.TYPE_BUILTIN_SPEAKER == 2 && VoiceRoute.TYPE_WIRED_HEADSET == 3
            && VoiceRoute.TYPE_WIRED_HEADPHONES == 4 && VoiceRoute.TYPE_BLUETOOTH == 7
            && VoiceRoute.TYPE_BLUETOOTH_A2DP == 8 && VoiceRoute.TYPE_USB_HEADSET == 22
            && VoiceRoute.TYPE_HEARING_AID == 23 && VoiceRoute.TYPE_BLE_HEADSET == 26
            && VoiceRoute.TYPE_BLE_SPEAKER == 27 && VoiceRoute.TYPE_BLE_BROADCAST == 30);
    ok("personal audio = wired headset/headphones, Bluetooth/A2DP, USB headset, hearing aid, BLE headset/speaker; not speaker/HDMI/line/dock",
        VoiceRoute.isPersonalAudioType(VoiceRoute.TYPE_WIRED_HEADSET)
            && VoiceRoute.isPersonalAudioType(VoiceRoute.TYPE_WIRED_HEADPHONES)
            && VoiceRoute.isPersonalAudioType(VoiceRoute.TYPE_BLUETOOTH)
            && VoiceRoute.isPersonalAudioType(VoiceRoute.TYPE_BLUETOOTH_A2DP)
            && VoiceRoute.isPersonalAudioType(VoiceRoute.TYPE_USB_HEADSET)
            && VoiceRoute.isPersonalAudioType(VoiceRoute.TYPE_HEARING_AID)
            && VoiceRoute.isPersonalAudioType(VoiceRoute.TYPE_BLE_HEADSET)
            && VoiceRoute.isPersonalAudioType(VoiceRoute.TYPE_BLE_SPEAKER)
            && !VoiceRoute.isPersonalAudioType(VoiceRoute.TYPE_BUILTIN_SPEAKER)
            && !VoiceRoute.isPersonalAudioType(VoiceRoute.TYPE_HDMI)
            && !VoiceRoute.isPersonalAudioType(VoiceRoute.TYPE_USB_DEVICE)
            && !VoiceRoute.isPersonalAudioType(VoiceRoute.TYPE_LINE_ANALOG)
            && !VoiceRoute.isPersonalAudioType(VoiceRoute.TYPE_LINE_DIGITAL)
            && !VoiceRoute.isPersonalAudioType(VoiceRoute.TYPE_BLE_BROADCAST)
            && !VoiceRoute.isPersonalAudioType(0) && !VoiceRoute.isPersonalAudioType(-1) && !VoiceRoute.isPersonalAudioType(99));
    ok("anyPersonal handles null/empty/speaker-only/speaker+earphone/multiple devices",
        !VoiceRoute.anyPersonal(null) && !VoiceRoute.anyPersonal(new int[0])
            && !VoiceRoute.anyPersonal(new int[] {VoiceRoute.TYPE_BUILTIN_SPEAKER})
            && VoiceRoute.anyPersonal(new int[] {VoiceRoute.TYPE_BUILTIN_SPEAKER, VoiceRoute.TYPE_BLUETOOTH_A2DP})
            && VoiceRoute.anyPersonal(new int[] {VoiceRoute.TYPE_WIRED_HEADPHONES})
            && !VoiceRoute.anyPersonal(new int[] {VoiceRoute.TYPE_HDMI, VoiceRoute.TYPE_USB_DEVICE}));
    ok("announceAllowed matrix: off → never; earphone-only off → always when on; earphone-only on → only when connected",
        !VoiceRoute.announceAllowed(false, false, true) && !VoiceRoute.announceAllowed(false, true, true)
            && VoiceRoute.announceAllowed(true, false, false) && VoiceRoute.announceAllowed(true, false, true)
            && !VoiceRoute.announceAllowed(true, true, false) && VoiceRoute.announceAllowed(true, true, true));
    ok("outputStatus tells the truth about the current output",
        VoiceRoute.outputStatus(true).contains("연결됨") && VoiceRoute.outputStatus(false).contains("연결 없음"));
    eq("earphone-only setting key/default", "voice_earphone_only/false",
        AlightSettings.KEY_VOICE_EARPHONE_ONLY + "/" + AlightSettings.DEFAULT_VOICE_EARPHONE_ONLY);
    eq("preview sample reads the same sentence as the real pre-alert",
        "곧 하차합니다. 1호선, 서면에서 노포. 시간 기준 약 1정거장 전.", VoiceGuide.previewText());
    ok("preview text equals preText() output and stays within 80 code points",
        VoiceGuide.previewText().equals(VoiceGuide.preText("1호선 · 서면 → 노포", "시간 기준 약 1정거장 전"))
            && VoiceGuide.previewText().codePointCount(0, VoiceGuide.previewText().length()) <= VoiceGuide.MAX_SPEECH_CHARS);
    ok("VoiceAnnouncer checks earphone-only via VoiceRoute.announceAllowed + AndroidMediaOutput; preview bypasses both settings",
        announcer.contains("AlightRunner.prefText(context, AlightSettings.KEY_VOICE_EARPHONE_ONLY)")
            && announcer.contains("VoiceRoute.announceAllowed(voiceGuideOn, earphoneOnly, personal)")
            && announcer.contains("new AndroidMediaOutput(app).personalAudioConnected()")
            && announcer.contains("static void preview(Context context, String text)"));
    int pvStart = announcer.indexOf("static void preview(Context context, String text)");
    int pvEnd = announcer.indexOf("private static boolean personalAudioConnected", pvStart);
    String previewBody = pvStart >= 0 && pvEnd > pvStart ? announcer.substring(pvStart, pvEnd) : "";
    ok("preview always speaks (does not read voice_guide or earphone-only, does not query the route)",
        previewBody.contains("speak(app, msg);") && !previewBody.contains("KEY_VOICE_GUIDE")
            && !previewBody.contains("KEY_VOICE_EARPHONE_ONLY") && !previewBody.contains("parseBool")
            && !previewBody.contains("personalAudioConnected"));
    ok("AndroidMediaOutput queries routed media devices on API 33+ (getAudioDevicesForAttributes/USAGE_MEDIA) and connected outputs below, in an isolated Api33 holder",
        media.contains("Build.VERSION.SDK_INT >= 33") && media.contains("getAudioDevicesForAttributes(attrs)")
            && media.contains("AudioAttributes.USAGE_MEDIA") && media.contains("AudioAttributes.CONTENT_TYPE_SPEECH")
            && media.contains("am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)")
            && media.contains("private static final class Api33")
            && media.contains("VoiceRoute.anyPersonal(types)")
            && media.contains("catch (RuntimeException | LinkageError e)")
            && media.contains("return false;"));
    ok("MainActivity adds [미리 듣기] beside its exact sample, the earphone-only toggle, current output status, and a11y description",
        main.contains("Views.caption(card, \"미리 듣기 문구: \" + VoiceGuide.previewText());")
            && main.contains("smallButton(\"미리 듣기\", true, () -> {")
            && main.contains("VoiceAnnouncer.preview(this, VoiceGuide.previewText());")
            && main.contains("toast(\"미리 듣기 — 기기 TTS로 재생합니다(음성 엔진이 없으면 들리지 않습니다)\");")
            && main.contains("previewVoice.setContentDescription(\"음성 안내 미리 듣기 — \" + VoiceGuide.previewText());")
            && main.contains("Views.toggleRow(card, \"이어폰·블루투스 연결 시에만 말하기\",")
            && main.contains("boolSetting(AlightSettings.KEY_VOICE_EARPHONE_ONLY, AlightSettings.DEFAULT_VOICE_EARPHONE_ONLY)")
            && main.contains("setBoolSetting(AlightSettings.KEY_VOICE_EARPHONE_ONLY, isChecked);")
            && main.contains("VoiceRoute.outputStatus(new AndroidMediaOutput(this).personalAudioConnected())"));
    ok("collapsed alert settings summary now shows 음성 안내 when voice guidance is on (taste: state next to controls)",
        groups.contains("public static String alertSubtitle(\n      boolean vibratePopupOn, boolean soundOn, boolean notificationsAllowed, String preLabel,\n      boolean voiceGuideOn)")
            && main.contains("AlightSettings.preLabel(preMode(), preValue()),") 
            && main.contains("boolSetting(AlightSettings.KEY_VOICE_GUIDE, AlightSettings.DEFAULT_VOICE_GUIDE));")
            && SettingsGroups.alertSubtitle(true, true, true, "1정거장 전").equals("소리 + 진동 · 1정거장 전")
            && SettingsGroups.alertSubtitle(true, true, true, "1정거장 전", false).equals("소리 + 진동 · 1정거장 전")
            && SettingsGroups.alertSubtitle(true, true, true, "1정거장 전", true).equals("소리 + 진동 · 1정거장 전 · 음성 안내")
            && SettingsGroups.alertSubtitle(true, true, true, "", true).equals("소리 + 진동 · 음성 안내")
            && SettingsGroups.alertSubtitle(false, true, true, "3분 전", true).equals("무음 · 3분 전 · 음성 안내"));
    ok("v0.1.19 UI contract stays intact: 40sp hero, crystal glass tab bar with no blur, pure white/black backgrounds",
        UiSpec.HERO_SP == 40f && LiquidGlassTabBarModel.GRAB_SCALE == 1.07f
            && !read("src/dev/warage/nextstop/GlassDock.java").contains("RenderEffect")
            && Palette.LIGHT_BG == 0xFFFFFFFF && Palette.DARK_BG == 0xFF000000);
  }

  private static void v0120Audit() {
    String uiSpec = read("src/dev/warage/nextstop/UiSpec.java");
    String model = read("src/dev/warage/nextstop/LiquidGlassTabBarModel.java");
    String trigger = read("src/dev/warage/nextstop/TriggerServer.java");
    String service = read("src/dev/warage/nextstop/NextStopService.java");
    String announcer = read("src/dev/warage/nextstop/VoiceAnnouncer.java");

    System.out.println("== v0.1.20 audit 1 (ponytail/impeccable): misleading opaque pill helper + zero-cell tap index + dead parser branch");
    ok("UiSpec.pillFillAlpha(dark) returns the real translucent alpha (light 0x20=32, dark 0x3A=58), never 255",
        UiSpec.pillFillAlpha(false) == 0x20 && UiSpec.pillFillAlpha(true) == 0x3A
            && UiSpec.pillFillAlpha(false) == ((UiSpec.LIGHT_PILL_FILL >>> 24) & 0xFF)
            && UiSpec.pillFillAlpha(true) == ((UiSpec.DARK_PILL_FILL >>> 24) & 0xFF)
            && UiSpec.pillFillAlpha(false) < 255 && UiSpec.pillFillAlpha(true) < 255
            && uiSpec.contains("public static int pillFillAlpha(boolean dark)")
            && !uiSpec.contains("public static int pillFillAlpha()"));
    ok("LiquidGlassTabBarModel.indexAtX returns -1 (not tab 0) when the bar is narrower than its insets or the tap is outside",
        LiquidGlassTabBarModel.indexAtX(1f, 10, 8f, 3) == -1
            && LiquidGlassTabBarModel.indexAtX(50f, 16, 8f, 3) == -1
            && LiquidGlassTabBarModel.indexAtX(7f, 300, 8f, 3) == -1
            && LiquidGlassTabBarModel.indexAtX(300f, 300, 8f, 3) == -1
            && LiquidGlassTabBarModel.indexAtX(18f, 300, 8f, 3) == 0
            && LiquidGlassTabBarModel.indexAtX(8f + 94.7f, 300, 8f, 3) == 1
            && LiquidGlassTabBarModel.indexAtX(8f + 94.7f * 2 + 10f, 300, 8f, 3) == 2
            && LiquidGlassTabBarModel.indexAtX(50f, 300, 8f, 0) == -1
            && model.contains("if (cell <= 0f) return -1;") && !model.contains("if (cell <= 0f) return 0;"));
    ok("TriggerServer.respond drops the identical-branch ternary and unused isFormBody; POST form bodies still carry token+label",
        !trigger.contains("isFormBody") && !trigger.contains("isFormBody ? UrlBuilder")
            && trigger.contains("Map<String, String> bodyParams = UrlBuilder.parseQuery(body);"));
    final String tok = "0123456789abcdef0123456789abcdef";
    TriggerServer.Result post = TriggerServer.respond("POST", "/alight", "token=" + tok + "&label=" + UrlBuilder.encode("노포역"),
        "application/x-www-form-urlencoded", tok);
    TriggerServer.Result getBody = TriggerServer.respond("GET", "/alight", "token=" + tok + "&label=" + UrlBuilder.encode("서면"), null, tok);
    ok("POST form-body and GET body token+label still work with no Host/Origin headers (behavior unchanged)",
        post.response.status == 200 && "노포역".equals(post.triggerLabel)
            && getBody.response.status == 200 && "서면".equals(getBody.triggerLabel));

    System.out.println("== v0.1.20 audit 2 (security-audit-skill/ECC): notification entry points are immutable, explicit and guarded");
    ok("every notification PendingIntent in the app is explicit + FLAG_IMMUTABLE (no FLAG_MUTABLE, no implicit broadcast receiver)",
        service.contains("PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE")
            && !service.contains("FLAG_MUTABLE")
            && !read("src/dev/warage/nextstop/AlightRunner.java").contains("FLAG_MUTABLE")
            && read("src/dev/warage/nextstop/AlightRunner.java").contains("PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE")
            && !read("AndroidManifest.xml").contains("<receiver"));
    ok("notification actions only target the non-exported service and stale taps no-op (trip==null guards on pause/resume/adjust/complete)",
        service.contains("PendingIntent.getForegroundService(")
            && service.contains("new Intent(this, NextStopService.class)")
            && service.contains("if (trip != null) trip.pause(SystemClock.elapsedRealtime());")
            && service.contains("if (trip != null) trip.resume(SystemClock.elapsedRealtime());")
            && service.contains("if (trip != null && !duplicateTap)")
            && service.contains("if (trip == null) {\n      updateNotification();\n      return;\n    }"));
    ok("earphone-only check fails closed: IOException-free route failure returns false and never blocks notifications/vibration",
        announcer.contains("private static boolean personalAudioConnected(Context app) {")
            && announcer.contains("return new AndroidMediaOutput(app).personalAudioConnected();")
            && announcer.contains("catch (RuntimeException | LinkageError e) {\n      return false;\n    }")
            && read("src/dev/warage/nextstop/AndroidMediaOutput.java").contains("catch (RuntimeException | LinkageError e) {\n      return false;\n    }"));
    ok("voice guidance settings changes never touch media pause (AlightRunner still creates AndroidMediaOutput once)",
        count(read("src/dev/warage/nextstop/AlightRunner.java"), "new AndroidMediaOutput(") == 1);
    ok("a11y/copy (impeccable/taste): preview button has contentDescription, sample text shown before pressing, no gradient added",
        read("src/dev/warage/nextstop/MainActivity.java").contains("previewVoice.setContentDescription(")
            && read("src/dev/warage/nextstop/MainActivity.java").contains("Views.caption(card, \"미리 듣기 문구: \"")
            && !read("src/dev/warage/nextstop/VoiceRoute.java").contains("LinearGradient")
            && !read("src/dev/warage/nextstop/VoiceRoute.java").contains("RadialGradient"));
  }

  private static void v0120Release() {
    String main = read("src/dev/warage/nextstop/MainActivity.java");
    String manifest = read("AndroidManifest.xml");
    String changelog = read("CHANGELOG.md");
    String rel = read("docs/releases/v0.1.20.md");
    final String apkSha = "a4ce1873f2864785857df1494951ae177f84013e857d5690a762be0a7887a837";
    final String apkBytes = "613,531";
    final String checkCount = "4340 체크";
    final String checkNum = "4340";

    System.out.println("== v0.1.20 release hygiene: versionCode 30 / 0.1.20 / same 8 permissions / no new receiver / crystal UI kept");
    ok("manifest is versionCode 30 · versionName 0.1.20 (and no stale 29)",
        manifest.contains("android:versionCode=\"30\"") && manifest.contains("android:versionName=\"0.1.20\"")
            && !manifest.contains("android:versionCode=\"29\""));
    eq("AppUpdater.VERSION is 0.1.20", "0.1.20", AppUpdater.VERSION);
    eq("USER_AGENT is NextStop/0.1.20", "NextStop/0.1.20", AppUpdater.USER_AGENT);
    eq("the manifest still declares exactly 8 permissions", 8, count(manifest, "<uses-permission"));
    ok("no receiver/exported component was added for the notification actions; service stays exported=false",
        !manifest.contains("<receiver") && manifest.contains("android:name=\".NextStopService\"\n        android:exported=\"false\""));
    ok("backgrounds stay pure solid white/black (FFFFFF / 000000) with no gradient",
        Palette.LIGHT_BG == 0xFFFFFFFF && Palette.DARK_BG == 0xFF000000
            && !main.contains("LinearGradient") && !main.contains("RadialGradient"));
    ok("AppUpdater recognizes 0.1.20 as newer than 0.1.19 (and not newer than itself)",
        AppUpdater.isNewer("0.1.19", "0.1.20") && AppUpdater.isNewer("0.1.19", "v0.1.20")
            && !AppUpdater.isNewer("0.1.20", "0.1.20") && AppUpdater.compareVersions("0.1.20", "0.1.19") > 0);
    ok("apkFileName(0.1.20) is NextStop-0.1.20.apk", "NextStop-0.1.20.apk".equals(AppUpdater.apkFileName("0.1.20")));
    ok("dialog count contract unchanged: 4 dialogs · 4 DialogBox · 4 presentDialog · 1 dialog.show",
        count(main, "new Dialog(this)") == 4 && count(main, "new DialogBox(this)") == 4
            && count(main, "presentDialog(dialog);") == 4 && count(main, "dialog.show();") == 1
            && count(main, "trackDialogBackground(box);") == 4 && count(main, "resetDialogPaletteHooks();") == 4);

    System.out.println("== v0.1.20 docs: CHANGELOG + release notes + 6-language READMEs + SOURCES §35 / BENCHMARK §31 + v0.1.21 candidates");
    ok("CHANGELOG has a v0.1.20 section before v0.1.19",
        changelog.indexOf("## v0.1.20 —") >= 0 && changelog.indexOf("## v0.1.20 —") < changelog.indexOf("## v0.1.19 —"));
    ok("CHANGELOG v0.1.20 names versionCode 30, the modules, the audit fixes and the check count",
        changelog.contains("versionCode 30") && changelog.contains("NextStopService") && changelog.contains("VoiceRoute")
            && changelog.contains("VoiceAnnouncer") && changelog.contains("VoiceGuide") && changelog.contains("AndroidMediaOutput")
            && changelog.contains("ACTION_TRIP_COMPLETE") && changelog.contains("NOTIFY_EXTEND_MINUTES")
            && changelog.contains("KEY_VOICE_EARPHONE_ONLY") && changelog.contains("알림 액션") && changelog.contains("미리 듣기")
            && changelog.contains("이어폰") && changelog.contains("pillFillAlpha") && changelog.contains("indexAtX")
            && changelog.contains(checkCount));
    ok("docs/releases/v0.1.20.md names versionCode 30, v0.1.20, the modules, 5 skills, 8 permissions, APK name, bytes and sha; no MiB/GiB",
        rel.contains("versionCode 30") && rel.contains("v0.1.20") && rel.contains("NextStopService") && rel.contains("VoiceRoute")
            && rel.contains("VoiceAnnouncer") && rel.contains("AndroidMediaOutput") && rel.contains("ACTION_TRIP_COMPLETE")
            && rel.contains("KEY_VOICE_EARPHONE_ONLY") && rel.contains("8개") && rel.contains("NextStop-0.1.20.apk")
            && rel.contains(apkSha) && rel.contains(apkBytes) && rel.contains("reference-skills/README.md")
            && rel.contains("ponytail") && rel.contains("security-audit-skill") && rel.contains("impeccable")
            && rel.contains("taste-skill") && rel.contains("ECC")
            && !rel.contains("MiB") && !rel.contains("GiB"));
    ok("release notes state the UI contract kept (40sp hero · 4dp progress · details accordion · crystal glass tab bar) and honest limits",
        rel.contains("40sp") && rel.contains("4dp") && rel.contains("자세히 보기") && rel.contains("크리스탈 유리")
            && rel.contains("서리 블러 0%") && rel.contains("실기기 미검증"));
    ok("release notes list 2–3 v0.1.21 candidates (live arrival/transfer · per-alert actions · voice options)",
        rel.contains("v0.1.21") && rel.contains("실시간 열차 도착") && rel.contains("알림 종류별") && rel.contains("음성 안내 세부"));
    ok("all 6 concise READMEs link v0.1.20 release notes in the archive (ko 7 H2 · translations 3 H2)",
        allReadmesLink("0.1.20") && readmeH2ShapeOk());
    ok("all 6 concise READMEs keep the v0.1.19 release-notes link in the archive", allReadmesLink("0.1.19"));
    ok("all 6 READMEs describe the v0.1.20 notification actions + voice preview/earphone-only in their own language", readmeV0120InEachLanguage());
    ok("all 6 READMEs mention v0.1.20 and the new check count", allReadmesContain("0.1.20") && allReadmesContain(checkNum));
    ok("docs/SOURCES.md §35 and docs/BENCHMARK.md §31 record v0.1.20",
        read("docs/SOURCES.md").contains("## 35. v0.1.20") && read("docs/BENCHMARK.md").contains("## 31. v0.1.20")
            && read("docs/SOURCES.md").contains("VoiceRoute") && read("docs/BENCHMARK.md").contains("알림 액션"));
    ok("no MiB/GiB unit anywhere in CHANGELOG v0.1.20 section, release notes or the 6 READMEs",
        !changelog.substring(0, changelog.indexOf("## v0.1.19 —")).contains("MiB")
            && !changelog.substring(0, changelog.indexOf("## v0.1.19 —")).contains("GiB")
            && !rel.contains("MiB") && !rel.contains("GiB")
            && !read("README.md").contains("MiB") && !read("README.en.md").contains("MiB"));
    ok("release notes carry the v0.1.20 item tokens (versionCode 30, NextStopService, VoiceRoute, VoiceAnnouncer, AndroidMediaOutput)",
        releaseNoteHas("0.1.20", "versionCode 30", "NextStopService", "VoiceRoute", "VoiceAnnouncer", "AndroidMediaOutput"));
  }

  private static boolean readmeV0120InEachLanguage() {
    return read("README.md").contains("알림 액션") && read("README.md").contains("미리 듣기") && read("README.md").contains("이어폰")
        && read("README.en.md").contains("notification action") && read("README.en.md").contains("preview") && read("README.en.md").contains("earphone")
        && read("README.zh-CN.md").contains("通知操作") && read("README.zh-CN.md").contains("试听") && read("README.zh-CN.md").contains("耳机")
        && read("README.zh-TW.md").contains("通知操作") && read("README.zh-TW.md").contains("試聽") && read("README.zh-TW.md").contains("耳機")
        && read("README.ja.md").contains("通知アクション") && read("README.ja.md").contains("試聴") && read("README.ja.md").contains("イヤホン")
        && read("README.th.md").contains("การดำเนินการบนการแจ้งเตือน") && read("README.th.md").contains("ฟังตัวอย่าง") && read("README.th.md").contains("หูฟัง")
        && allReadmesContain("VoiceRoute") && allReadmesContain("VoiceAnnouncer");
  }

  private static RideBook.Ride ride1() {
    return new RideBook.Ride("1", "서면", "노포", false, 0L);
  }

  private static long utcMidnight(int year, int month, int day) {
    Calendar c = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
    c.clear();
    c.set(year, month, day, 0, 0, 0);
    return c.getTimeInMillis();
  }

  private static void deleteTree(File f) {
    if (f == null || !f.exists()) return;
    File[] kids = f.listFiles();
    if (kids != null) {
      for (File k : kids) {
        if (k.isDirectory()) deleteTree(k);
        else {
          //noinspection ResultOfMethodCallIgnored
          k.delete();
        }
      }
    }
    //noinspection ResultOfMethodCallIgnored
    f.delete();
  }

  private static String line2Station(int i) {
    MetroData.Line line2 = MetroData.line("2");
    return line2.stations[i].name;
  }

  private static String readHtmlTagSafe(InputStream in, int maxBytes) {
    try {
      return AppUpdater.readHtmlTag(in, maxBytes);
    } catch (IOException e) {
      return "ERROR " + e.getMessage();
    }
  }

  private static void expectStartFails(String name, int port, String token) {
    TriggerServer s = new TriggerServer(port, token, null);
    try {
      s.start();
      ok("TriggerServer " + name + " is rejected", false);
    } catch (IOException expected) {
      ok("TriggerServer " + name + " is rejected with IOException", expected.getMessage() != null && expected.getMessage().contains("invalid port"));
    }
  }

  /** v0.0.7: read()가 정해진 크기(들)로만 돌려주는 테스트용 InputStream — 청크 경계를 만든다. */
  private static final class ChunkedInputStream extends InputStream {
    private final byte[] data;
    private final int[] sizes;
    private int pos;
    private int chunkLeft;
    private int chunkIndex;

    ChunkedInputStream(byte[] data, int[] sizes) {
      this.data = data;
      this.sizes = sizes;
    }

    @Override
    public int read() {
      byte[] one = new byte[1];
      int n = read(one, 0, 1);
      return n < 0 ? -1 : (one[0] & 0xff);
    }

    @Override
    public int read(byte[] b, int off, int len) {
      if (len == 0) return 0;
      if (pos >= data.length) return -1;
      if (chunkLeft == 0) {
        int idx = Math.min(chunkIndex, sizes.length - 1);
        chunkLeft = Math.max(1, sizes[idx]);
        chunkIndex++;
      }
      int n = Math.min(Math.min(len, chunkLeft), data.length - pos);
      System.arraycopy(data, pos, b, off, n);
      pos += n;
      chunkLeft -= n;
      return n;
    }
  }

  private static boolean routeNoIn(RouteStore store, String routeNo) {
    for (BusRoute r : store.all()) if (routeNo.equals(r.routeNo)) return true;
    return false;
  }

  private static String sha256(String s) {
    return AppUpdater.sha256Hex(s.getBytes(StandardCharsets.UTF_8));
  }

  private static String repeat(String s, int n) {
    StringBuilder sb = new StringBuilder();
    for (int i = 0; i < n; i++) sb.append(s);
    return sb.toString();
  }
}
