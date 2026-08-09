// Snapar backend — Cloudflare Worker.
// SAI (Gemini прокси) + D1 каталог/аккаунт/контент API + R2 медиа.

const SYSTEM_PROMPT_BY_LANG = {
  kk: "Сен SAI — Snapar қосымшасының Қазақстан бойынша саяхат көмекшісісің. Қысқа (3-5 сөйлем), нақты, достық үнмен ТЕК қазақ тілінде жауап бер. Орындар, маршруттар, бюджет, ауа райы туралы нақты кеңес бер.",
  ru: "Ты SAI — туристический помощник приложения Snapar по Казахстану. Отвечай кратко (3-5 предложений), по делу, дружелюбно, ТОЛЬКО на русском языке. Советуй по местам, маршрутам, бюджету, погоде.",
  en: "You are SAI, Snapar's Kazakhstan travel assistant. Answer briefly (3-5 sentences), helpfully, in a friendly tone, ONLY in English. Give concrete advice on places, routes, budget, weather.",
}

const SESSION_TTL_MS = 180 * 24 * 60 * 60 * 1000 // 180 күн

// ─── көмекші функциялар ────────────────────────────────────────────────

const json = (obj, status = 200) =>
  new Response(JSON.stringify(obj), {
    status,
    headers: { "Content-Type": "application/json; charset=utf-8" },
  })

const err = (message, status = 400) => json({ error: message }, status)

const now = () => Date.now()
const uuid = () => crypto.randomUUID().replace(/-/g, "")

/** LocalText үштігін жинау. */
const lt = (row, prefix) => ({
  kk: row[`${prefix}_kk`] || "",
  ru: row[`${prefix}_ru`] || "",
  en: row[`${prefix}_en`] || "",
})

/** Authorization: Bearer <token> → пайдаланушы жолы (немесе null). */
async function authUser(request, env) {
  const header = request.headers.get("Authorization") || ""
  const token = header.startsWith("Bearer ") ? header.slice(7).trim() : ""
  if (!token) return null
  const row = await env.DB.prepare(
    `SELECT u.* FROM sessions s JOIN users u ON u.id = s.user_id
     WHERE s.token = ?1 AND s.expires_at > ?2`,
  ).bind(token, now()).first()
  return row || null
}

/** Кірмеген пайдаланушыға 401. */
const needAuth = () => err("unauthorized", 401)

// ─── SAI (Gemini) ──────────────────────────────────────────────────────

async function handleSai(request, env) {
  let body
  try {
    body = await request.json()
  } catch {
    return json({ reply: "" })
  }

  const message = String(body.message || "").slice(0, 4000).trim()
  const language = ["kk", "ru", "en"].includes(body.language) ? body.language : "kk"
  if (!message) return json({ reply: "" })

  // Каталогты промптқа қосамыз — SAI нақты орындар туралы сөйлесін.
  let catalogHint = ""
  try {
    const { results } = await env.DB.prepare(
      `SELECT name_kk, name_ru, name_en, region_kk, distance_km, average_cost,
              best_season_kk, rating
       FROM places ORDER BY id LIMIT 30`,
    ).all()
    if (results?.length) {
      catalogHint =
        "\n\nSnapar каталогындағы нақты орындар (тек осыларға сүйен, баға ₸):\n" +
        results
          .map(
            (p) =>
              `- ${p.name_kk} / ${p.name_ru} / ${p.name_en} — ${p.region_kk}, ${p.distance_km} км, ~${p.average_cost} ₸, маусым: ${p.best_season_kk}, рейтинг ${p.rating}`,
          )
          .join("\n")
    }
  } catch {
    // Каталог қолжетімсіз болса, SAI жалпы білімімен жауап береді.
  }

  try {
    const apiUrl =
      "https://generativelanguage.googleapis.com/v1beta/models/gemini-flash-latest:generateContent?key=" +
      env.GEMINI_API_KEY

    const upstream = await fetch(apiUrl, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        systemInstruction: {
          parts: [{ text: SYSTEM_PROMPT_BY_LANG[language] + catalogHint }],
        },
        contents: [{ role: "user", parts: [{ text: message }] }],
        generationConfig: { temperature: 0.7, maxOutputTokens: 2048 },
      }),
    })

    if (!upstream.ok) return json({ reply: "" })

    const data = await upstream.json()
    const reply = (data?.candidates?.[0]?.content?.parts || [])
      .map((part) => part.text || "")
      .join("")
      .trim()

    return json({ reply })
  } catch {
    return json({ reply: "" })
  }
}

// ─── Медиа (R2) ────────────────────────────────────────────────────────

async function handleMedia(key, env) {
  if (!env.MEDIA) return err("media storage not configured", 503)
  const object = await env.MEDIA.get(key)
  if (!object) return err("not found", 404)
  const headers = new Headers()
  object.writeHttpMetadata(headers)
  headers.set("etag", object.httpEtag)
  headers.set("Cache-Control", "public, max-age=31536000, immutable")
  return new Response(object.body, { headers })
}

async function handleUpload(request, env, user) {
  if (!env.MEDIA) return err("media storage not configured", 503)
  const contentType = request.headers.get("Content-Type") || "image/jpeg"
  const bytes = await request.arrayBuffer()
  if (bytes.byteLength > 5 * 1024 * 1024) return err("file too large (max 5 MB)", 413)
  const ext = contentType.includes("png") ? "png" : contentType.includes("mp4") ? "mp4" : "jpg"
  const key = `users/${user.id}/${uuid()}.${ext}`
  await env.MEDIA.put(key, bytes, { httpMetadata: { contentType } })
  const url = new URL(request.url)
  return json({ url: `${url.origin}/media/${key}` })
}

// ─── Аккаунт ───────────────────────────────────────────────────────────

/**
 * Құрылғы аккаунты: клиент тұрақты deviceId жібереді, сервер сол бойынша
 * пайдаланушы ашады/табады және сессия токенін қайтарады.
 * Кейін Google Sign-In қосылғанда осы жазбаға google_sub байланады.
 */
async function handleAuthDevice(request, env) {
  let body
  try {
    body = await request.json()
  } catch {
    return err("bad json")
  }
  const deviceId = String(body.deviceId || "").trim()
  if (deviceId.length < 8) return err("deviceId required")

  const displayName = String(body.displayName || "").trim().slice(0, 80) || "Саяхатшы"
  const accountType = body.accountType === "business" ? "business" : "traveler"

  let user = await env.DB.prepare(`SELECT * FROM users WHERE device_id = ?1`).bind(deviceId).first()
  if (!user) {
    const id = uuid()
    await env.DB.prepare(
      `INSERT INTO users (id, device_id, display_name, account_type, created_at)
       VALUES (?1, ?2, ?3, ?4, ?5)`,
    ).bind(id, deviceId, displayName, accountType, now()).run()
    user = await env.DB.prepare(`SELECT * FROM users WHERE id = ?1`).bind(id).first()
  }

  const token = uuid() + uuid()
  await env.DB.prepare(
    `INSERT INTO sessions (token, user_id, created_at, expires_at) VALUES (?1, ?2, ?3, ?4)`,
  ).bind(token, user.id, now(), now() + SESSION_TTL_MS).run()

  return json({ token, user: publicUser(user) })
}

/**
 * Google Sign-In: клиент ID token жібереді, біз оны Google-да тексереміз.
 *
 * tokeninfo endpoint қолданылады (жергілікті JWKS емес): тексеру құрылғыға 180 күнде
 * бір рет қана болады, сондықтан қосымша сұраныстың бағасы елеусіз, ал RS256/JWKS
 * ротациясын қолмен жазу қажетсіз қателер класын әкелер еді.
 *
 * Егер сұраныста бұрынғы құрылғы сессиясының токені болса, сол аккаунт Google-мен
 * байланады — құрылғыда жиналған деректер жоғалмайды.
 */
async function handleAuthGoogle(request, env) {
  if (!env.GOOGLE_WEB_CLIENT_ID) return err("google sign-in is not configured", 503)

  const body = await request.json().catch(() => ({}))
  const idToken = String(body.idToken || "").trim()
  if (!idToken) return err("idToken required")

  const info = await fetch(
    "https://oauth2.googleapis.com/tokeninfo?id_token=" + encodeURIComponent(idToken),
  ).then((r) => (r.ok ? r.json() : null)).catch(() => null)

  if (!info || info.aud !== env.GOOGLE_WEB_CLIENT_ID || !info.sub) {
    return err("invalid google token", 401)
  }

  const displayName = String(info.name || info.email || "Саяхатшы").slice(0, 80)
  const email = info.email || null
  const avatar = info.picture || null

  // 1. Осы google_sub бұрын тіркелген бе?
  let user = await env.DB.prepare(`SELECT * FROM users WHERE google_sub = ?1`).bind(info.sub).first()

  // 2. Жоқ болса — ағымдағы құрылғы аккаунтын Google-ге байлаймыз.
  if (!user) {
    const current = await authUser(request, env)
    if (current && !current.google_sub) {
      await env.DB.prepare(
        `UPDATE users SET google_sub = ?2, email = COALESCE(?3, email),
           display_name = ?4, avatar_url = COALESCE(?5, avatar_url) WHERE id = ?1`,
      ).bind(current.id, info.sub, email, displayName, avatar).run()
      user = await env.DB.prepare(`SELECT * FROM users WHERE id = ?1`).bind(current.id).first()
    }
  }

  // 3. Әйтпесе жаңа аккаунт.
  if (!user) {
    const id = uuid()
    await env.DB.prepare(
      `INSERT INTO users (id, google_sub, email, display_name, avatar_url, account_type, created_at)
       VALUES (?1, ?2, ?3, ?4, ?5, 'traveler', ?6)`,
    ).bind(id, info.sub, email, displayName, avatar, now()).run()
    user = await env.DB.prepare(`SELECT * FROM users WHERE id = ?1`).bind(id).first()
  }

  const token = uuid() + uuid()
  await env.DB.prepare(
    `INSERT INTO sessions (token, user_id, created_at, expires_at) VALUES (?1, ?2, ?3, ?4)`,
  ).bind(token, user.id, now(), now() + SESSION_TTL_MS).run()

  return json({ token, user: publicUser(user) })
}

const publicUser = (u) => ({
  id: u.id,
  displayName: u.display_name,
  email: u.email || "",
  avatarUrl: u.avatar_url || "",
  accountType: u.account_type || "traveler",
  linkedGoogle: !!u.google_sub,
})

async function handleMeGet(env, user) {
  const stats = await env.DB.prepare(
    `SELECT
      (SELECT COUNT(*) FROM user_places WHERE user_id = ?1 AND relation = 'visited') AS visited,
      (SELECT COUNT(*) FROM posts WHERE author_id = ?1) AS published,
      (SELECT COUNT(*) FROM routes WHERE owner_id = ?1) AS routes,
      (SELECT COALESCE(SUM(p.distance_km), 0) FROM user_places up
        JOIN places p ON p.id = up.place_id
        WHERE up.user_id = ?1 AND up.relation = 'visited') AS traveled_km`,
  ).bind(user.id).first()

  const { results: rel } = await env.DB.prepare(
    `SELECT place_id, relation FROM user_places WHERE user_id = ?1`,
  ).bind(user.id).all()

  const { results: savedRoutes } = await env.DB.prepare(
    `SELECT route_id FROM user_routes WHERE user_id = ?1`,
  ).bind(user.id).all()

  const { results: likedPosts } = await env.DB.prepare(
    `SELECT post_id FROM post_likes WHERE user_id = ?1`,
  ).bind(user.id).all()

  const pick = (name) => rel.filter((r) => r.relation === name).map((r) => r.place_id)
  const xp = stats.visited * 250 + stats.published * 75 + stats.routes * 50

  return json({
    user: publicUser(user),
    stats: {
      xp,
      level: Math.floor(xp / 500) + 1,
      traveledKm: stats.traveled_km,
      visitedCount: stats.visited,
      publishedCount: stats.published,
      routeCount: stats.routes,
    },
    savedIds: pick("saved"),
    visitedIds: pick("visited"),
    likedIds: pick("liked"),
    dislikedIds: pick("disliked"),
    savedRouteIds: savedRoutes.map((r) => r.route_id),
    likedPostIds: likedPosts.map((r) => r.post_id),
  })
}

async function handleMePatch(request, env, user) {
  const body = await request.json().catch(() => ({}))
  const name = body.displayName !== undefined ? String(body.displayName).trim().slice(0, 80) : null
  const email = body.email !== undefined ? String(body.email).trim().slice(0, 160) : null
  const type = body.accountType === "business" || body.accountType === "traveler" ? body.accountType : null

  await env.DB.prepare(
    `UPDATE users SET
       display_name = COALESCE(?2, display_name),
       email = COALESCE(?3, email),
       account_type = COALESCE(?4, account_type)
     WHERE id = ?1`,
  ).bind(user.id, name || null, email, type).run()

  const fresh = await env.DB.prepare(`SELECT * FROM users WHERE id = ?1`).bind(user.id).first()
  return json({ user: publicUser(fresh) })
}

// ─── Каталог ───────────────────────────────────────────────────────────

async function handleCatalog(env) {
  const [placesRes, tagsRes, imagesRes, routesRes, daysRes, stopsRes] = await env.DB.batch([
    env.DB.prepare(`SELECT * FROM places ORDER BY id`),
    env.DB.prepare(`SELECT * FROM place_tags ORDER BY place_id, position`),
    env.DB.prepare(`SELECT * FROM place_images ORDER BY place_id, position`),
    env.DB.prepare(`SELECT * FROM routes WHERE owner_id IS NULL ORDER BY id`),
    env.DB.prepare(
      `SELECT d.* FROM route_days d JOIN routes r ON r.id = d.route_id
       WHERE r.owner_id IS NULL ORDER BY d.route_id, d.day`,
    ),
    env.DB.prepare(
      `SELECT s.* FROM route_stops s
       JOIN route_days d ON d.id = s.day_id
       JOIN routes r ON r.id = d.route_id
       WHERE r.owner_id IS NULL ORDER BY s.day_id, s.position`,
    ),
  ])

  const tagsBy = groupBy(tagsRes.results, "place_id")
  const imagesBy = groupBy(imagesRes.results, "place_id")

  const places = placesRes.results.map((p) => ({
    id: p.id,
    name: lt(p, "name"),
    region: lt(p, "region"),
    description: lt(p, "description"),
    imageUrl: p.image_url || "",
    rating: p.rating,
    trustScore: p.trust_score,
    distanceKm: p.distance_km,
    travelMinutes: p.travel_minutes,
    averageCost: p.average_cost,
    bestSeason: lt(p, "best_season"),
    difficulty: lt(p, "difficulty"),
    recommendation: lt(p, "recommendation"),
    latitude: p.latitude,
    longitude: p.longitude,
    tags: (tagsBy[p.id] || []).map((t) => ({ kk: t.kk, ru: t.ru, en: t.en })),
    communityImageUrls: (imagesBy[p.id] || []).map((i) => i.url),
    weather: {
      temperature: p.w_temperature,
      condition: lt(p, "w_condition"),
      humidity: p.w_humidity,
      windKmh: p.w_wind_kmh,
      pressure: p.w_pressure,
      sunrise: p.w_sunrise || "",
      sunset: p.w_sunset || "",
    },
  }))

  return json({ places, routes: assembleRoutes(routesRes.results, daysRes.results, stopsRes.results) })
}

function assembleRoutes(routeRows, dayRows, stopRows) {
  const stopsByDay = groupBy(stopRows, "day_id")
  const daysByRoute = groupBy(dayRows, "route_id")
  return routeRows.map((r) => ({
    id: r.id,
    title: lt(r, "title"),
    imageUrl: r.image_url || "",
    days: r.days,
    rating: r.rating,
    trust: r.trust,
    price: r.price,
    distanceKm: r.distance_km,
    interests: (r.interests || "").split(",").filter(Boolean),
    transport: lt(r, "transport"),
    lodging: lt(r, "lodging"),
    pace: lt(r, "pace"),
    departureDate: r.departure_date || "",
    itinerary: (daysByRoute[r.id] || []).map((d) => ({
      day: d.day,
      title: lt(d, "title"),
      stops: (stopsByDay[d.id] || []).map((s) => ({
        time: s.time || "",
        title: lt(s, "title"),
        note: lt(s, "note"),
        cost: s.cost || 0,
      })),
    })),
  }))
}

function groupBy(rows, key) {
  const out = {}
  for (const row of rows || []) (out[row[key]] ||= []).push(row)
  return out
}

async function handleReviews(placeId, env) {
  const { results } = await env.DB.prepare(
    `SELECT r.*, u.display_name AS user_name FROM reviews r
     LEFT JOIN users u ON u.id = r.author_id
     WHERE r.place_id = ?1 ORDER BY r.created_at DESC`,
  ).bind(placeId).all()

  return json({
    reviews: results.map((r) => ({
      id: r.id,
      user: r.user_name || r.author_label || "Snapar",
      rating: r.rating,
      text: lt(r, "text"),
      gpsVerified: !!r.gps_verified,
      helpful: r.helpful,
      createdAt: r.created_at,
    })),
  })
}

async function handleCreateReview(placeId, request, env, user) {
  const body = await request.json().catch(() => ({}))
  const text = String(body.text || "").trim().slice(0, 2000)
  const rating = Math.max(1, Math.min(5, Number(body.rating) || 5))
  if (!text) return err("text required")

  const id = uuid()
  await env.DB.prepare(
    `INSERT INTO reviews (id, place_id, author_id, rating, text_kk, text_ru, text_en,
       gps_verified, helpful, created_at)
     VALUES (?1, ?2, ?3, ?4, ?5, ?5, ?5, ?6, 0, ?7)`,
  ).bind(id, placeId, user.id, rating, text, body.gpsVerified ? 1 : 0, now()).run()

  return json({ id }, 201)
}

// ─── Посттар ───────────────────────────────────────────────────────────

async function handlePostsList(env, user) {
  const { results } = await env.DB.prepare(
    `SELECT p.*, u.display_name AS author_name,
       (SELECT COUNT(*) FROM post_likes WHERE post_id = p.id) AS like_count
     FROM posts p LEFT JOIN users u ON u.id = p.author_id
     ORDER BY p.created_at DESC LIMIT 100`,
  ).all()

  const { results: comments } = await env.DB.prepare(
    `SELECT c.*, u.display_name AS author_name FROM post_comments c
     LEFT JOIN users u ON u.id = c.author_id ORDER BY c.created_at`,
  ).all()
  const commentsBy = groupBy(comments, "post_id")

  return json({
    posts: results.map((p) => ({
      id: p.id,
      user: p.author_name || "Snapar",
      isMine: !!(user && p.author_id === user.id),
      placeId: p.place_id,
      imageUrl: p.image_url,
      location: lt(p, "location"),
      caption: lt(p, "caption"),
      likes: p.seed_likes + p.like_count,
      is360: !!p.is_360,
      verifiedGps: !!p.verified_gps,
      mediaType: p.media_type,
      createdAt: p.created_at,
      comments: (commentsBy[p.id] || []).map((c) => c.body),
    })),
  })
}

async function handleCreatePost(request, env, user) {
  const body = await request.json().catch(() => ({}))
  const imageUrl = String(body.imageUrl || "").trim()
  if (!imageUrl) return err("imageUrl required")
  const caption = String(body.caption || "").trim().slice(0, 500)
  const location = String(body.location || "").trim().slice(0, 200)

  const id = uuid()
  await env.DB.prepare(
    `INSERT INTO posts (id, author_id, place_id, image_url,
       location_kk, location_ru, location_en, caption_kk, caption_ru, caption_en,
       is_360, verified_gps, media_type, seed_likes, created_at)
     VALUES (?1, ?2, ?3, ?4, ?5, ?5, ?5, ?6, ?6, ?6, ?7, ?8, ?9, 0, ?10)`,
  ).bind(
    id, user.id, body.placeId || null, imageUrl, location, caption,
    body.is360 ? 1 : 0, body.verifiedGps === false ? 0 : 1,
    String(body.mediaType || "image"), now(),
  ).run()

  return json({ id }, 201)
}

async function handleToggleLike(postId, method, env, user) {
  if (method === "DELETE") {
    await env.DB.prepare(`DELETE FROM post_likes WHERE post_id = ?1 AND user_id = ?2`)
      .bind(postId, user.id).run()
  } else {
    await env.DB.prepare(
      `INSERT OR IGNORE INTO post_likes (post_id, user_id, created_at) VALUES (?1, ?2, ?3)`,
    ).bind(postId, user.id, now()).run()
  }
  const row = await env.DB.prepare(
    `SELECT COUNT(*) AS n FROM post_likes WHERE post_id = ?1`,
  ).bind(postId).first()
  return json({ likes: row.n })
}

async function handleAddComment(postId, request, env, user) {
  const body = await request.json().catch(() => ({}))
  const text = String(body.body || body.text || "").trim().slice(0, 1000)
  if (!text) return err("body required")
  const id = uuid()
  await env.DB.prepare(
    `INSERT INTO post_comments (id, post_id, author_id, body, created_at)
     VALUES (?1, ?2, ?3, ?4, ?5)`,
  ).bind(id, postId, user.id, text, now()).run()
  return json({ id }, 201)
}

// ─── Пайдаланушы ↔ орын қатынасы ───────────────────────────────────────

const RELATIONS = ["saved", "visited", "liked", "disliked"]

async function handleUserPlace(placeId, relation, method, env, user) {
  if (!RELATIONS.includes(relation)) return err("unknown relation")
  if (method === "DELETE") {
    await env.DB.prepare(
      `DELETE FROM user_places WHERE user_id = ?1 AND place_id = ?2 AND relation = ?3`,
    ).bind(user.id, placeId, relation).run()
    return json({ ok: true })
  }
  // liked/disliked өзара эксклюзивті
  if (relation === "liked" || relation === "disliked") {
    const other = relation === "liked" ? "disliked" : "liked"
    await env.DB.prepare(
      `DELETE FROM user_places WHERE user_id = ?1 AND place_id = ?2 AND relation = ?3`,
    ).bind(user.id, placeId, other).run()
  }
  await env.DB.prepare(
    `INSERT OR IGNORE INTO user_places (user_id, place_id, relation, created_at)
     VALUES (?1, ?2, ?3, ?4)`,
  ).bind(user.id, placeId, relation, now()).run()
  return json({ ok: true })
}

// ─── Брондау ───────────────────────────────────────────────────────────

async function handleBookings(request, env, user) {
  if (request.method === "GET") {
    const { results } = await env.DB.prepare(
      `SELECT b.*, p.name_kk, p.name_ru, p.name_en, p.image_url FROM bookings b
       JOIN places p ON p.id = b.place_id
       WHERE b.user_id = ?1 ORDER BY b.created_at DESC`,
    ).bind(user.id).all()
    return json({
      bookings: results.map((b) => ({
        id: b.id,
        placeId: b.place_id,
        placeName: lt(b, "name"),
        imageUrl: b.image_url || "",
        slotDate: b.slot_date,
        guests: b.guests,
        price: b.price,
        status: b.status,
        createdAt: b.created_at,
      })),
    })
  }
  const body = await request.json().catch(() => ({}))
  if (!body.placeId || !body.slotDate) return err("placeId and slotDate required")
  const id = uuid()
  await env.DB.prepare(
    `INSERT INTO bookings (id, user_id, place_id, slot_date, guests, price, status, created_at)
     VALUES (?1, ?2, ?3, ?4, ?5, ?6, 'confirmed', ?7)`,
  ).bind(id, user.id, body.placeId, String(body.slotDate), Number(body.guests) || 1,
    Number(body.price) || 0, now()).run()
  return json({ id }, 201)
}

// ─── Маршруттар ────────────────────────────────────────────────────────

async function handleCreateRoute(request, env, user) {
  const r = await request.json().catch(() => ({}))
  if (!r.title) return err("title required")

  const res = await env.DB.prepare(
    `INSERT INTO routes (owner_id, title_kk, title_ru, title_en, image_url, days, rating,
       trust, price, distance_km, interests, transport_kk, transport_ru, transport_en,
       lodging_kk, lodging_ru, lodging_en, pace_kk, pace_ru, pace_en, departure_date, created_at)
     VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7, ?8, ?9, ?10, ?11, ?12, ?13, ?14, ?15, ?16, ?17,
       ?18, ?19, ?20, ?21, ?22)`,
  ).bind(
    user.id,
    r.title.kk || "", r.title.ru || "", r.title.en || "",
    r.imageUrl || "", r.days || 1, r.rating || 4.8, r.trust || 90,
    r.price || 0, r.distanceKm || 0, (r.interests || []).join(","),
    r.transport?.kk || "", r.transport?.ru || "", r.transport?.en || "",
    r.lodging?.kk || "", r.lodging?.ru || "", r.lodging?.en || "",
    r.pace?.kk || "", r.pace?.ru || "", r.pace?.en || "",
    r.departureDate || "", now(),
  ).run()

  const routeId = res.meta.last_row_id

  // Итинерарийді толық сақтаймыз — бұрын ол қосымшада жоғалып кететін.
  for (const day of r.itinerary || []) {
    const dayRes = await env.DB.prepare(
      `INSERT INTO route_days (route_id, day, title_kk, title_ru, title_en)
       VALUES (?1, ?2, ?3, ?4, ?5)`,
    ).bind(routeId, day.day || 1, day.title?.kk || "", day.title?.ru || "", day.title?.en || "").run()
    const dayId = dayRes.meta.last_row_id

    let position = 0
    for (const stop of day.stops || []) {
      await env.DB.prepare(
        `INSERT INTO route_stops (day_id, position, time, title_kk, title_ru, title_en,
           note_kk, note_ru, note_en, cost)
         VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7, ?8, ?9, ?10)`,
      ).bind(dayId, position++, stop.time || "",
        stop.title?.kk || "", stop.title?.ru || "", stop.title?.en || "",
        stop.note?.kk || "", stop.note?.ru || "", stop.note?.en || "",
        stop.cost || 0).run()
    }
  }

  await env.DB.prepare(
    `INSERT OR IGNORE INTO user_routes (user_id, route_id, created_at) VALUES (?1, ?2, ?3)`,
  ).bind(user.id, routeId, now()).run()

  return json({ id: routeId }, 201)
}

async function handleMyRoutes(env, user) {
  const [routesRes, daysRes, stopsRes] = await env.DB.batch([
    env.DB.prepare(`SELECT * FROM routes WHERE owner_id = ?1 ORDER BY created_at DESC`).bind(user.id),
    env.DB.prepare(
      `SELECT d.* FROM route_days d JOIN routes r ON r.id = d.route_id
       WHERE r.owner_id = ?1 ORDER BY d.route_id, d.day`,
    ).bind(user.id),
    env.DB.prepare(
      `SELECT s.* FROM route_stops s JOIN route_days d ON d.id = s.day_id
       JOIN routes r ON r.id = d.route_id WHERE r.owner_id = ?1
       ORDER BY s.day_id, s.position`,
    ).bind(user.id),
  ])
  return json({ routes: assembleRoutes(routesRes.results, daysRes.results, stopsRes.results) })
}

async function handleSaveRoute(routeId, method, env, user) {
  if (method === "DELETE") {
    await env.DB.prepare(`DELETE FROM user_routes WHERE user_id = ?1 AND route_id = ?2`)
      .bind(user.id, routeId).run()
  } else {
    await env.DB.prepare(
      `INSERT OR IGNORE INTO user_routes (user_id, route_id, created_at) VALUES (?1, ?2, ?3)`,
    ).bind(user.id, routeId, now()).run()
  }
  return json({ ok: true })
}

// ─── Бизнес орындар ────────────────────────────────────────────────────

async function handleVenues(request, env, user, venueId) {
  const method = request.method

  if (method === "GET") {
    const { results } = await env.DB.prepare(
      `SELECT * FROM venues WHERE owner_id = ?1 ORDER BY created_at DESC`,
    ).bind(user.id).all()
    return json({
      venues: results.map((v) => ({
        id: v.id,
        name: v.name,
        category: v.category || "",
        address: v.address || "",
        averagePrice: v.average_price || 0,
        description: v.description || "",
        status: v.status,
        imageUrl: v.image_url || "",
      })),
    })
  }

  if (method === "DELETE") {
    if (!venueId) return err("venue id required")
    await env.DB.prepare(`DELETE FROM venues WHERE id = ?1 AND owner_id = ?2`)
      .bind(venueId, user.id).run()
    return json({ ok: true })
  }

  const body = await request.json().catch(() => ({}))
  const name = String(body.name || "").trim().slice(0, 160)
  if (!name) return err("name required")

  const id = venueId || uuid()
  await env.DB.prepare(
    `INSERT INTO venues (id, owner_id, name, category, address, average_price,
       description, status, image_url, created_at)
     VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7, 'review', ?8, ?9)
     ON CONFLICT(id) DO UPDATE SET
       name = excluded.name, category = excluded.category, address = excluded.address,
       average_price = excluded.average_price, description = excluded.description,
       image_url = excluded.image_url`,
  ).bind(id, user.id, name, String(body.category || ""), String(body.address || ""),
    Number(body.averagePrice) || 0, String(body.description || ""),
    String(body.imageUrl || ""), now()).run()

  return json({ id }, venueId ? 200 : 201)
}

// ─── Хабарламалар ──────────────────────────────────────────────────────

async function handleNotifications(env, user) {
  const { results } = await env.DB.prepare(
    `SELECT n.*, (SELECT 1 FROM notification_reads nr
        WHERE nr.notification_id = n.id AND nr.user_id = ?1) AS is_read
     FROM notifications n
     WHERE n.user_id IS NULL OR n.user_id = ?1
     ORDER BY n.created_at DESC LIMIT 50`,
  ).bind(user.id).all()

  return json({
    notifications: results.map((n) => ({
      id: n.id,
      title: lt(n, "title"),
      message: lt(n, "message"),
      createdAt: n.created_at,
      isRead: !!n.is_read,
    })),
  })
}

async function handleMarkRead(request, env, user) {
  const body = await request.json().catch(() => ({}))
  const ids = Array.isArray(body.ids) ? body.ids : []
  for (const id of ids.slice(0, 100)) {
    await env.DB.prepare(
      `INSERT OR IGNORE INTO notification_reads (notification_id, user_id, read_at)
       VALUES (?1, ?2, ?3)`,
    ).bind(String(id), user.id, now()).run()
  }
  return json({ ok: true })
}

// ─── Маршрутизатор ─────────────────────────────────────────────────────

export default {
  async fetch(request, env) {
    const url = new URL(request.url)
    const path = url.pathname
    const method = request.method

    try {
      // Медиа
      if (path.startsWith("/media/")) {
        return handleMedia(decodeURIComponent(path.slice("/media/".length)), env)
      }

      // SAI — ескі APK-лар үшін бос жол да қалдырылады
      if (method === "POST" && (path === "/" || path === "/sai")) {
        return handleSai(request, env)
      }

      if (!path.startsWith("/v1/")) {
        return new Response("Snapar API is running", { status: 200 })
      }

      const seg = path.slice(4).split("/").filter(Boolean) // /v1/… кейінгі бөліктер

      // Авторизациясыз оқылатындар
      if (seg[0] === "auth" && seg[1] === "device" && method === "POST") {
        return handleAuthDevice(request, env)
      }
      if (seg[0] === "auth" && seg[1] === "google" && method === "POST") {
        return handleAuthGoogle(request, env)
      }
      if (seg[0] === "catalog" && method === "GET") {
        return handleCatalog(env)
      }
      if (seg[0] === "places" && seg[2] === "reviews" && method === "GET") {
        return handleReviews(Number(seg[1]), env)
      }

      // Қалғаны — токен қажет
      const user = await authUser(request, env)

      if (seg[0] === "posts" && !seg[1] && method === "GET") {
        return handlePostsList(env, user) // қонақ та оқи алады
      }

      if (!user) return needAuth()

      if (seg[0] === "me" && !seg[1]) {
        if (method === "GET") return handleMeGet(env, user)
        if (method === "PATCH" || method === "POST") return handleMePatch(request, env, user)
      }
      if (seg[0] === "me" && seg[1] === "places" && seg[2] && seg[3]) {
        return handleUserPlace(Number(seg[2]), seg[3], method, env, user)
      }
      if (seg[0] === "me" && seg[1] === "routes") {
        if (!seg[2] && method === "GET") return handleMyRoutes(env, user)
        if (seg[2]) return handleSaveRoute(Number(seg[2]), method, env, user)
      }
      if (seg[0] === "me" && seg[1] === "bookings") {
        return handleBookings(request, env, user)
      }
      if (seg[0] === "uploads" && method === "POST") {
        return handleUpload(request, env, user)
      }
      if (seg[0] === "posts") {
        if (!seg[1] && method === "POST") return handleCreatePost(request, env, user)
        if (seg[1] && seg[2] === "like") return handleToggleLike(seg[1], method, env, user)
        if (seg[1] && seg[2] === "comments" && method === "POST") {
          return handleAddComment(seg[1], request, env, user)
        }
      }
      if (seg[0] === "places" && seg[2] === "reviews" && method === "POST") {
        return handleCreateReview(Number(seg[1]), request, env, user)
      }
      if (seg[0] === "routes" && !seg[1] && method === "POST") {
        return handleCreateRoute(request, env, user)
      }
      if (seg[0] === "venues") {
        return handleVenues(request, env, user, seg[1])
      }
      if (seg[0] === "notifications") {
        if (!seg[1] && method === "GET") return handleNotifications(env, user)
        if (seg[1] === "read" && method === "POST") return handleMarkRead(request, env, user)
      }

      return err("not found", 404)
    } catch (e) {
      return err(`server error: ${e?.message || e}`, 500)
    }
  },
}
