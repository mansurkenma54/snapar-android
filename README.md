<div align="center">

<img src="brand/banner.svg" alt="Snapar" width="100%" />

**Қазақстан бойынша сапар: ашу, бағыт, фото-ағын және прогресс — бір Android қосымшасында.**
*Discover, route, share and level up your Kazakhstan trip — one native Android app.*

[![Try it live](https://img.shields.io/badge/▶_Браузерден_тексеру-Appetize.io-F2A65A?style=for-the-badge&labelColor=10262B)](https://appetize.io/app/b_lexdwexkpy24ijt2gh24keuuwy)
[![Platform](https://img.shields.io/badge/Android-SDK_26–35-2E9E9B?style=for-the-badge&labelColor=10262B)](#-іске-қосу)
[![License](https://img.shields.io/badge/license-MIT-FBF7F0?style=for-the-badge&labelColor=10262B)](LICENSE)

![Kotlin](https://img.shields.io/badge/Kotlin-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack_Compose-4285F4?logo=jetpackcompose&logoColor=white)
![Material 3](https://img.shields.io/badge/Material_3-757575?logo=materialdesign&logoColor=white)
![Cloudflare Workers](https://img.shields.io/badge/Cloudflare_Workers-F38020?logo=cloudflare&logoColor=white)
![Gemini](https://img.shields.io/badge/Gemini-8E75B2?logo=googlegemini&logoColor=white)

**[Қазақша](#қазақша) · [English](#english)**

</div>

---

## ▶️ Ештеңе орнатпай көру / Try it without installing

**[Appetize.io-да ашу →](https://appetize.io/app/b_lexdwexkpy24ijt2gh24keuuwy)**

Сілтемені ашып, «Tap to Start» басыңыз — қосымша браузердегі виртуалды Android телефонда (Pixel 7, Android 13) тікелей іске қосылады. APK жүктеудің де, эмулятордың да қажеті жоқ.

---

<div align="center">
<img src="docs/screenshots/discover-screen.png" alt="Snapar Discover экраны" width="320" />
</div>

---

# Қазақша

## 🎯 Мәселе → Шешім

**Мәселе.** Қазақстан бойынша саяхат жоспарлау шашыраңқы. Қайда барарыңды бір жерден, жолды екінші жерден, ауа райын үшіншіден, ал басқалардың нақты фотосын мүлдем басқа жерден іздейсің. Нәтижесінде адам ең танымал бес жерден әрі шықпайды.

**Шешім.** Snapar төртеуін бір қосымшаға жинайды: **ашу → бағыт → фото-ағын → прогресс**. Атаудың өзі осыдан: `snap` (фото) + **`сапар`**.

Прогресс бөлігі әдейі ойын түрінде: «Қазақстан паспорты» XP жинайды, картада қай өңірде болғаныңды белгілейді және жетістік береді — өйткені жоспарлауды жалғастыруға түрткі керек.

## ✨ Экрандар

| Экран | Не істейді |
|---|---|
| **Discover** | Іздеу, категориялар, ұсыныстар, лайк және сақтау |
| **Destination Detail** | Толық ақпарат, маусым, бюджет, SAI әрекеті |
| **Routes** + **Route Builder** | Бағыт карточкалары және AI арқылы маршрут құрастыру |
| **GeoSnap** | Community фото-ағын, телефоннан сурет таңдау |
| **Passport** | XP, Қазақстан картасы, статистика, жетістіктер |
| **SAI** | Gemini арқылы нақты AI сұхбат (Cloudflare Worker) + офлайн fallback |
| **Shorts** | Қысқа видео-ағын |
| **Booking** | Брондау ағыны |
| **Business** | Бизнес режимі — орын иесіне арналған |
| **Profile** | Статистика, тіл және хабарлама баптаулары |

Барлық экранда **тірі ауа райы** (Open-Meteo, 7 күндік болжам) қолжетімді.

## 🏗 Архитектура

```mermaid
flowchart TB
    subgraph app["Android · Kotlin + Jetpack Compose"]
        ui["ui/screens<br/>Discover · Routes · GeoSnap<br/>Passport · SAI · Shorts"]
        state["SnaparState<br/>Strings (kk/en)"]
        repo["data/<br/>SaiRepository · SnaparApi<br/>WeatherRepository"]
        cache["CacheStore · AppPreferences<br/>DataStore"]
        ui --> state --> repo --> cache
    end

    subgraph worker["backend/sai-worker · Cloudflare"]
        api["Worker · src/index.js"]
        d1[("D1 · schema.sql + seed.sql")]
        api --> d1
    end

    gemini["Google Gemini"]
    meteo["Open-Meteo"]
    gauth["Google Sign-In<br/>Credential Manager"]

    repo -->|"BuildConfig.API_BASE_URL"| api
    repo -->|"BuildConfig.SAI_BACKEND_URL"| api
    api --> gemini
    repo --> meteo
    repo --> gauth

    style app fill:#10262B,stroke:#F2A65A,color:#FBF7F0
    style worker fill:#0E5C63,stroke:#2E9E9B,color:#FBF7F0
```

**Маңызды шешім:** Gemini кілті **қосымшада емес, Worker-де** тұрады. APK-ны кез келген адам ашып қарай алады, сондықтан кілт сонда болса — ол жария кілт. SAI сұрауы Worker арқылы өтеді, ал backend URL бос болса қосымша офлайн жауаптарға түседі.

## 🛠 Технологиялар

| Қабат | Не қолданылады |
|---|---|
| **UI** | Kotlin · Jetpack Compose (BOM 2025.03) · Material 3 · Compose Animation |
| **Суреттер** | Coil 2.7 |
| **Күй / сақтау** | DataStore Preferences 1.1 · CacheStore |
| **Аутентификация** | Credential Manager + Google Identity *(Firebase емес — `google-services.json` қажет емес)* |
| **Backend** | Cloudflare Worker + D1 (`backend/sai-worker/`) |
| **AI** | Google Gemini (Worker арқылы) + офлайн fallback |
| **Ауа райы** | Open-Meteo |
| **Build** | Gradle 8.10.2 · Java 17 · compileSdk 35 · minSdk 26 |

## 🚀 Іске қосу

**Талап:** Android Studio (Ladybug немесе жаңарақ), JDK 17, Android SDK 35.

```bash
git clone https://github.com/mansurkenma54/snapar-android.git
cd snapar-android
cp local.properties.example local.properties
```

`local.properties` ішін толтырыңыз (бәрі міндетті емес — бос болса қосымша офлайн деректермен жұмыс істейді):

```properties
SNAPAR_SAI_BACKEND_URL=
SNAPAR_API_BASE_URL=
SNAPAR_GOOGLE_WEB_CLIENT_ID=
```

Жобаны Android Studio арқылы ашыңыз, немесе терминалдан:

```bash
./gradlew :app:assembleDebug          # Linux / macOS
.\gradlew.bat :app:assembleDebug      # Windows
```

Debug APK: `app/build/outputs/apk/debug/`

Телефонға орнату (USB debugging қосулы болуы керек):

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

> **Ескерту.** `gradle.properties` ішінде `org.gradle.java.home` әдейі жоқ — ол нақты компьютердің жолы болғандықтан басқа машинада build-ті сындырады. Gradle JDK-ны Android Studio баптауынан таңдаңыз немесе `JAVA_HOME` айнымалысын қойыңыз.

## ☁️ Backend деплой

```bash
cd backend/sai-worker
npx wrangler d1 execute snapar --file=sql/schema.sql
npx wrangler d1 execute snapar --file=sql/seed.sql
npx wrangler secret put GEMINI_API_KEY     # кілт тек осылай беріледі
npx wrangler deploy
```

Шыққан URL-ды `local.properties` ішіндегі `SNAPAR_API_BASE_URL` мен `SNAPAR_SAI_BACKEND_URL` өрістеріне қойыңыз.

## ✅ Тексеру

```bash
./gradlew :app:lintDebug :app:assembleDebug
```

CI әр PR-да осы екеуін жүргізеді және debug APK-ны артефакт ретінде жүктейді.

## 🗺 Roadmap

- [ ] **Тест жабыны** — қазір бірде-бір тест жоқ. Ең алдымен `SaiRepository` мен `WeatherRepository` үшін unit тест
- [ ] Офлайн режимді кеңейту — сақталған бағыттар интернетсіз де толық ашылуы
- [ ] Карта интеграциясы (қазір Passport картасы статикалық)
- [ ] GeoSnap модерациясы
- [ ] Play Store-ға шығаруға дайындық: release signing, ProGuard ережелері

## 👤 Автор

**[@mansurkenma54](https://github.com/mansurkenma54)**

- Telegram: [@abilmansurk](https://t.me/abilmansurk)
- Email: kenmamansur@gmail.com

[CONTRIBUTING.md](CONTRIBUTING.md) · [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md) · [SECURITY.md](SECURITY.md)

## 📄 Лицензия

[MIT](LICENSE)

---

# English

## 🎯 Problem → Solution

**Problem.** Planning a trip around Kazakhstan is scattered: destinations in one place, routes in another, weather in a third, and other travellers' actual photos somewhere else entirely. Most people never get past the same five famous spots.

**Solution.** Snapar puts four things in one app: **discover → route → photo feed → progress**. The name is the point: `snap` (photo) + **`сапар`**, Kazakh for *journey*.

The progress layer is deliberately game-shaped — a "Kazakhstan passport" collects XP, marks which regions you have visited on a map, and awards achievements, because planning needs a reason to continue.

## ✨ Screens

Discover · Destination Detail · Routes · Route Builder · GeoSnap · Passport · SAI · Shorts · Booking · Business · Profile — with live weather (Open-Meteo, 7-day forecast) available throughout.

## 🏗 Key architectural decision

The Gemini key lives **in the Cloudflare Worker, not in the app**. Anyone can unpack an APK, so a key shipped inside it is a public key. SAI requests go through the Worker; when the backend URL is empty the app falls back to offline answers.

## 🚀 Quick start

**Requires:** Android Studio, JDK 17, Android SDK 35.

```bash
git clone https://github.com/mansurkenma54/snapar-android.git
cd snapar-android
cp local.properties.example local.properties
./gradlew :app:assembleDebug
```

All three properties are optional — with none set, the app runs on offline sample data.

> `org.gradle.java.home` is intentionally absent from `gradle.properties`: it is a machine-specific path that breaks the build everywhere else. Pick the Gradle JDK in Android Studio, or set `JAVA_HOME`.

## ☁️ Backend deploy

```bash
cd backend/sai-worker
npx wrangler d1 execute snapar --file=sql/schema.sql
npx wrangler d1 execute snapar --file=sql/seed.sql
npx wrangler secret put GEMINI_API_KEY
npx wrangler deploy
```

## ✅ Verification

```bash
./gradlew :app:lintDebug :app:assembleDebug
```

## 👤 Author

**[@mansurkenma54](https://github.com/mansurkenma54)** — Telegram [@abilmansurk](https://t.me/abilmansurk) · kenmamansur@gmail.com

## 📄 Licence

[MIT](LICENSE)
