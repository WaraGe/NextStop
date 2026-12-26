// SPDX-License-Identifier: GPL-3.0-only
// NextStop — 사용자 저장 노선 CRUD + 영속화(저장소 인터페이스로 Android SharedPreferences와 분리) · 순수 Java.
package dev.warage.nextstop;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 저장 노선 목록을 읽고·추가·수정·삭제한다. 실제 저장은 {@link Storage}가 맡는다
 * (앱에서는 SharedPreferences, 테스트에서는 메모리 맵). 내용이 바뀔 때마다 즉시 저장한다.
 */
public final class RouteStore {
  /** 영속화 백엔드. */
  public interface Storage {
    String get(String key);
    void put(String key, String value);
  }

  public static final String KEY = "routes_v1";
  /** v0.0.2: 해석할 수 없는 저장 원문을 덮어쓰기 전에 보관하는 백업 키. */
  public static final String BACKUP_KEY = "routes_v1_backup";
  /** v0.0.5: 저장 노선 최대 개수(손상·복제된 저장소로 UI가 무한히 커지지 않게). */
  public static final int MAX_ROUTES = 100;

  private final Storage storage;
  private final List<BusRoute> routes = new ArrayList<>();

  public RouteStore(Storage storage) {
    this.storage = storage;
    load();
  }

  /**
   * v0.0.2: 저장소가 비정상 값·예외를 내도 앱이 죽지 않게 한다.
   *
   * <ul>
   *   <li>저장소 읽기 예외는 빈 목록으로 처리한다.
   *   <li>깨진 줄은 {@link RouteCodec#decode}가 건너뛰고, 살아 있는 줄은 그대로 살린다.
   *   <li>id가 겹치거나 같은 노선이 중복 저장된 경우 첫 항목만 남긴다.
   *   <li>원문이 비어 있지 않은데 해석된 노선이 하나도 없으면(전체 손상) 저장소를 비우기 전에
   *       원문을 {@link #BACKUP_KEY}에 백업해 둔다.
   * </ul>
   */
  private void load() {
    routes.clear();
    String raw = null;
    try {
      raw = storage == null ? null : storage.get(KEY);
    } catch (RuntimeException ignored) {
    }
    Set<String> ids = new HashSet<>();
    for (BusRoute r : RouteCodec.decode(raw)) {
      if (routes.size() >= MAX_ROUTES) break;
      if (r == null || r.id.isEmpty() || !ids.add(r.id)) continue;
      boolean duplicate = false;
      for (BusRoute kept : routes) {
        if (kept.sameRouteAs(r)) {
          duplicate = true;
          break;
        }
      }
      if (duplicate) continue;
      routes.add(r);
    }
    // v0.1.4: BOM(U+FEFF)만 있는 저장값은 공백과 같이 빈 값으로 본다 — 손상 원문으로 보관하지 않는다.
    if (raw != null && !BackupFiles.isBlankIgnoringBom(raw) && routes.isEmpty()) {
      try {
        if (storage != null) storage.put(BACKUP_KEY, raw);
      } catch (RuntimeException ignored) {
      }
    }
  }

  private void persist() {
    try {
      if (storage != null) storage.put(KEY, RouteCodec.encode(routes));
    } catch (RuntimeException ignored) {
    }
  }

  /** 마지막으로 보관된 손상 원문(진단·테스트용). 없으면 null. */
  public String backupRaw() {
    try {
      return storage == null ? null : storage.get(BACKUP_KEY);
    } catch (RuntimeException e) {
      return null;
    }
  }

  /** 저장된 노선 전체(읽기 전용 뷰). */
  public List<BusRoute> all() {
    return Collections.unmodifiableList(routes);
  }

  /** 저장된 노선 중 지역 필터(전체/null이면 전체). */
  public List<BusRoute> byRegion(String region) {
    if (region == null || region.isEmpty() || "전체".equals(region)) return all();
    String r = BusRoute.normalizeRegion(region);
    List<BusRoute> out = new ArrayList<>();
    for (BusRoute b : routes) if (b.region.equals(r)) out.add(b);
    return out;
  }

  public BusRoute find(String id) {
    if (id == null) return null;
    for (BusRoute b : routes) if (b.id.equals(id)) return b;
    return null;
  }

  /**
   * 새 노선을 추가하고 id를 붙여 돌려준다. 이미 같은 노선(지역·번호·승차·하차)이 있으면 null.
   * v0.0.4: 이미 쓰고 있는 id가 들어오면 그대로 덮어쓰지 않고 새 id({@link #newId()})를 붙인다.
   * 예전에는 같은 id의 노선 둘이 메모리에 함께 남았다가 다시 읽을 때 하나가 사라졌다.
   */
  public BusRoute add(BusRoute route) {
    if (route == null) return null;
    if (routes.size() >= MAX_ROUTES) return null;
    for (BusRoute b : routes) if (b.sameRouteAs(route)) return null;
    String id = route.id == null || route.id.isEmpty() || find(route.id) != null ? newId() : route.id;
    BusRoute created = route.withId(id);
    routes.add(created);
    persist();
    return created;
  }

  /** v0.0.5: 저장 노선이 최대 개수에 닿았는지. */
  public boolean isFull() {
    return routes.size() >= MAX_ROUTES;
  }

  /** 대표 노선을 내 노선에 복사(이미 있으면 null). */
  public BusRoute addFromCurated(BusRoute curated) {
    if (curated == null) return null;
    return add(new BusRoute(
        "", curated.region, curated.routeNo, curated.routeType, curated.boardingStop, curated.targetStop,
        curated.keyStops, curated.estMinutes, curated.alertBefore, curated.fare, curated.note, false));
  }

  /** 같은 id의 노선을 교체한다. 없으면 null. */
  public BusRoute update(BusRoute route) {
    if (route == null || route.id == null) return null;
    for (int i = 0; i < routes.size(); i++) {
      if (routes.get(i).id.equals(route.id)) {
        // 같은 노선이 다른 id로 중복되는 것도 막는다.
        for (int j = 0; j < routes.size(); j++) {
          if (j != i && routes.get(j).sameRouteAs(route)) return null;
        }
        routes.set(i, route);
        persist();
        return route;
      }
    }
    return null;
  }

  public boolean delete(String id) {
    if (id == null) return false;
    for (int i = 0; i < routes.size(); i++) {
      if (routes.get(i).id.equals(id)) {
        routes.remove(i);
        persist();
        return true;
      }
    }
    return false;
  }

  public int size() {
    return routes.size();
  }

  /** 겹치지 않는 새 id. */
  public String newId() {
    long n = System.currentTimeMillis();
    while (true) {
      String id = "u-" + Long.toString(n, 36);
      if (find(id) == null) return id;
      n++;
    }
  }
}
