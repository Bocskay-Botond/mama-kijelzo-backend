# Mama Kijelző – Android Widget

Samsung Galaxy A56 5G (Android 14) home screen widget.

## Mit tud

- **♥ Szeretlek gomb** – közvetlenül a widgetről elküldi az üzenetet anyukád kijelzőjére
- **Visszajelzés megjelenítés** – mutatja anyukád válaszát (pl. "Én is szeretlek!")
- **Értesítés** – push értesítést küld ha anyukád visszajelez (az ntfy.sh mellett)
- **Frissítés gomb (↻)** – kézzel frissíthető, automatikusan 15 percenként frissül

## Telepítés

### 1. Előfeltétel
- Android Studio (letöltés: https://developer.android.com/studio)
- Java 17+

### 2. Backend URL beállítása

Nyisd meg: `app/build.gradle`

Cseréld le a backend URL-t:
```groovy
buildConfigField "String", "DEFAULT_BACKEND_URL", '"https://CHANGE_ME.railway.app"'
```
→
```groovy
buildConfigField "String", "DEFAULT_BACKEND_URL", '"https://mama-kijelzo-valami.railway.app"'
```

### 3. Build

Android Studióban:
1. `File → Open` → válaszd az `android-widget` mappát
2. Várd meg a Gradle sync-et
3. `Build → Build Bundle(s) / APK(s) → Build APK(s)`
4. Az APK helye: `app/build/outputs/apk/debug/app-debug.apk`

### 4. Telepítés a telefonra

**USB-n keresztül:**
```bash
adb install app/build/outputs/apk/debug/app-debug.apk
```

**Vagy:** másold az APK-t a telefonra, és telepítsd fájlkezelőből
(Beállítások → Biztonság → Ismeretlen forrásból engedélyezés szükséges)

### 5. Widget hozzáadása

1. Nyisd meg az appot (beállítások megadása)
2. Írd be a backend URL-t és a neved
3. Mentés
4. Hosszan nyomj a kezdőképernyőn → **Widgetek**
5. Keresd meg: **Mama Kijelző**
6. Húzd a kívánt helyre (4×2 méret ajánlott)

## Működés

```
Te (widget) ──POST /send-love──► Backend ──► ESP8266 (anyuka kijelzője)
                                                    │
               ◄──értesítés (ntfy.sh)───────────────┘
               ◄──widget frissítés (15 perc)────────┘
               ◄──kézi frissítés (↻ gomb)───────────┘
```

## Konfiguráció módosítása

Az alkalmazáson belül (app drawer-ből megnyitva) bármikor módosíthatod
a backend URL-t és a neved.
