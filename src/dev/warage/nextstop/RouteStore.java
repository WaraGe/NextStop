// SPDX-License-Identifier: GPL-3.0-only
// NextStop — 사용자 저장 노선 CRUD + 영속화(저장소 인터페이스로 Android SharedPreferences와 분리) · 순수 Java.
package dev.warage.nextstop;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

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

  private final Storage storage;
  private final List<BusRoute> routes = new ArrayList<>();

  public RouteStore(Storage storage) {
    this.storage = storage;
    load();
  }

  private void load() {
    routes.clear();
    String raw = storage.get(KEY);
    routes.addAll(RouteCodec.decode(raw));
  }

  private void persist() {
    storage.put(KEY, RouteCodec.encode(routes));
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

  /** 새 노선을 추가하고 id를 붙여 돌려준다. 이미 같은 노선(지역·번호·승차·하차)이 있으면 null. */
  public BusRoute add(BusRoute route) {
    if (route == null) return null;
    for (BusRoute b : routes) if (b.sameRouteAs(route)) return null;
    BusRoute created = route.withId(route.id == null || route.id.isEmpty() ? newId() : route.id);
    routes.add(created);
    persist();
    return created;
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
