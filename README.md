# go — Blind Box Walk

**go** is an Android app that turns "where should I go today?" into a fun lucky draw.
Based on your current location, it randomly picks a nearby place of interest (POI)
from Amap (Gaode Maps), and launches turn-by-turn navigation to it in one tap.

## Features

- **Blind-box draw** — nearby POIs are fetched in batches into a local pool, then
  drawn locally at random. Redrawing costs zero network requests.
- **Distance bands** — presets 500 m / 1 km / 2 km / 3 km / 5 km, plus a custom
  radius (draw range = X/2–X, input limited to 500–5,000 m).
- **Themes** — Random / Food / Parks / Culture / Shopping / Daily services.
- **Honest fallback** — if the target band has no POIs at all (e.g. sea or
  undeveloped area), the nearest available place is drawn with an explicit notice.
- **Result screen** — POI photo background, distance, one-tap navigation
  (`amapuri://route/plan`, destination pre-filled).
- **History** — Room-powered journey list with GPS-based arrival detection.
- **Map** — Amap 3D SDK home preview (gesture-locked) and a full-screen map.
- **Location** — Amap fused location (GPS-first) with accuracy display and
  manual refresh; reverse-geocoded address.
- **Theme** — light / dark / follow-system, Material 3 blue accent.

## Tech Stack

- Java (View/XML, no Compose), minSdk 24, arm64-v8a
- Amap Android 3D Map SDK 10.0.600 (map + built-in fused location)
- Amap Web Service API: Place Around, Regeo (Retrofit + Gson)
- Room (journey history), SharedPreferences (user preferences)

## Refill Algorithm

A single Amap around-search returns at most the nearest 200 POIs, which dense
urban areas exhaust within ~1 km. To reach farther bands the engine:

1. Uses page 1 (distance-sorted) as a density calibration ruler;
2. Jumps to an extrapolated target page, corrects via measured density slope,
   and retreats half a page on overshoot;
3. Relays across two random broad categories (food, shopping, parks, ...);
4. Caps each refill at 8 API calls, then filters candidates strictly to the
   selected band before shuffling into the pool.

See `app/src/main/java/com/example/go/logic/DrawEngine.java`.

## Building

1. Open the project in Android Studio.
2. Get free API keys at [lbs.amap.com](https://lbs.amap.com) (Android SDK key +
   Web Service key, both bound to the debug keystore SHA1 included in
   `app/go-debug.keystore`).
3. Add to `local.properties` (do **not** commit):
   ```
   AMAP_KEY=<your web service key>
   AMAP_ANDROID_KEY=<your android sdk key>
   ```
4. Run on an arm64 device or emulator.

## License

Course project for CS210. Third-party services and libraries are credited to
their respective owners (Amap, AndroidX, Material Components, Retrofit, Gson,
Room, Glide).
