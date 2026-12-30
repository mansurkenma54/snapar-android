<img src="docs/brand/logo.svg" width="72" alt="Snapar logo">

# Snapar

**Travelling Kazakhstan in one native Android app:** discovery, routes, a photo feed and a travel passport.

[Run it in the browser](https://appetize.io/app/b_lexdwexkpy24ijt2gh24keuuwy) | [Website](https://snapar-rust.vercel.app) | [Documentation in Kazakh](README.kk.md)

<img src="docs/screenshots/discover-screen.png" alt="Snapar Discover screen" width="280">

🏅 **Won an acceleration grant and an invitation to present at Digital Bridge.**

## What is inside

- **Discover:** search, categories, and destination pages with season and budget
- **Routes:** map, route cards and an AI route builder
- **GeoSnap:** community photo feed
- **Passport:** XP, a map of Kazakhstan and achievements
- **SAI assistant:** Gemini behind a Cloudflare Worker, so the API key never ships in the app. Without a connection it switches to an offline planner

## Build it

```bash
./gradlew :app:assembleDebug
```

Add `-PSNAPAR_SAI_BACKEND_URL=<your worker URL>` to connect the online assistant. The worker lives in `backend/sai-worker`.

**Stack:** Kotlin, Jetpack Compose, Material 3, Cloudflare Workers. Android 8.0 or newer.

## Team

Abilmansur Arystanbay, development. [Karakat Akbayeva](https://karakat-portfolio.vercel.app), UI/UX design.
