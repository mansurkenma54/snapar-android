-- Snapar D1 схемасы.
-- Трилингвальды мәтіндер (LocalText) тіл сайын бөлек бағанда сақталады — SQLite-та
-- JSON бағанын іздеу/сүзу json_extract талап етеді, ал LocalText тұрақты 3 өрісті.

-- Пайдаланушылар. Қазір құрылғы аккаунты (device_id) арқылы, кейін Google қосылады.
CREATE TABLE IF NOT EXISTS users (
  id TEXT PRIMARY KEY,
  device_id TEXT UNIQUE,          -- анонимді құрылғы аккаунты
  google_sub TEXT UNIQUE,         -- кейін Google Sign-In қосылғанда толтырылады
  email TEXT,
  display_name TEXT NOT NULL,
  avatar_url TEXT,
  account_type TEXT NOT NULL DEFAULT 'traveler',  -- traveler | business
  created_at INTEGER NOT NULL
);

CREATE TABLE IF NOT EXISTS sessions (
  token TEXT PRIMARY KEY,
  user_id TEXT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  created_at INTEGER NOT NULL,
  expires_at INTEGER NOT NULL
);

-- Орындар каталогы. id 1..12 — қосымшадағы SampleData-мен сәйкес (Place.id: Int сақталады).
CREATE TABLE IF NOT EXISTS places (
  id INTEGER PRIMARY KEY,
  name_kk TEXT NOT NULL, name_ru TEXT NOT NULL, name_en TEXT NOT NULL,
  region_kk TEXT, region_ru TEXT, region_en TEXT,
  description_kk TEXT, description_ru TEXT, description_en TEXT,
  image_url TEXT NOT NULL DEFAULT '',
  rating REAL, trust_score INTEGER,
  distance_km INTEGER, travel_minutes INTEGER, average_cost INTEGER,
  best_season_kk TEXT, best_season_ru TEXT, best_season_en TEXT,
  difficulty_kk TEXT, difficulty_ru TEXT, difficulty_en TEXT,
  recommendation_kk TEXT, recommendation_ru TEXT, recommendation_en TEXT,
  latitude REAL, longitude REAL,
  w_temperature INTEGER,
  w_condition_kk TEXT, w_condition_ru TEXT, w_condition_en TEXT,
  w_humidity INTEGER, w_wind_kmh INTEGER, w_pressure INTEGER,
  w_sunrise TEXT, w_sunset TEXT
);

CREATE TABLE IF NOT EXISTS place_tags (
  place_id INTEGER NOT NULL REFERENCES places(id) ON DELETE CASCADE,
  position INTEGER NOT NULL,
  kk TEXT, ru TEXT, en TEXT,
  PRIMARY KEY (place_id, position)
);

CREATE TABLE IF NOT EXISTS place_images (
  place_id INTEGER NOT NULL REFERENCES places(id) ON DELETE CASCADE,
  position INTEGER NOT NULL,
  url TEXT NOT NULL,
  PRIMARY KEY (place_id, position)
);

-- Маршруттар. owner_id NULL = курстық (редакция жасаған), әйтпесе пайдаланушы құрған.
CREATE TABLE IF NOT EXISTS routes (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  owner_id TEXT REFERENCES users(id) ON DELETE CASCADE,
  title_kk TEXT, title_ru TEXT, title_en TEXT,
  image_url TEXT NOT NULL DEFAULT '',
  days INTEGER, rating REAL, trust INTEGER, price INTEGER, distance_km INTEGER,
  interests TEXT,                  -- үтірмен бөлінген: 'nature,photo'
  transport_kk TEXT, transport_ru TEXT, transport_en TEXT,
  lodging_kk TEXT, lodging_ru TEXT, lodging_en TEXT,
  pace_kk TEXT, pace_ru TEXT, pace_en TEXT,
  departure_date TEXT,
  created_at INTEGER NOT NULL
);

CREATE TABLE IF NOT EXISTS route_days (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  route_id INTEGER NOT NULL REFERENCES routes(id) ON DELETE CASCADE,
  day INTEGER NOT NULL,
  title_kk TEXT, title_ru TEXT, title_en TEXT
);

CREATE TABLE IF NOT EXISTS route_stops (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  day_id INTEGER NOT NULL REFERENCES route_days(id) ON DELETE CASCADE,
  position INTEGER NOT NULL,
  time TEXT,
  title_kk TEXT, title_ru TEXT, title_en TEXT,
  note_kk TEXT, note_ru TEXT, note_en TEXT,
  cost INTEGER
);

-- GeoSnap посттары. author_id NULL = seed (редакция) посты.
CREATE TABLE IF NOT EXISTS posts (
  id TEXT PRIMARY KEY,
  author_id TEXT REFERENCES users(id) ON DELETE CASCADE,
  place_id INTEGER REFERENCES places(id),
  image_url TEXT NOT NULL,
  location_kk TEXT, location_ru TEXT, location_en TEXT,
  caption_kk TEXT, caption_ru TEXT, caption_en TEXT,
  is_360 INTEGER NOT NULL DEFAULT 0,
  verified_gps INTEGER NOT NULL DEFAULT 1,
  media_type TEXT NOT NULL DEFAULT 'image',
  seed_likes INTEGER NOT NULL DEFAULT 0,
  created_at INTEGER NOT NULL
);

CREATE TABLE IF NOT EXISTS post_comments (
  id TEXT PRIMARY KEY,
  post_id TEXT NOT NULL REFERENCES posts(id) ON DELETE CASCADE,
  author_id TEXT REFERENCES users(id) ON DELETE SET NULL,
  author_label TEXT,
  body TEXT NOT NULL,
  created_at INTEGER NOT NULL
);

CREATE TABLE IF NOT EXISTS post_likes (
  post_id TEXT NOT NULL REFERENCES posts(id) ON DELETE CASCADE,
  user_id TEXT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  created_at INTEGER NOT NULL,
  PRIMARY KEY (post_id, user_id)
);

CREATE TABLE IF NOT EXISTS reviews (
  id TEXT PRIMARY KEY,
  place_id INTEGER NOT NULL REFERENCES places(id) ON DELETE CASCADE,
  author_id TEXT REFERENCES users(id) ON DELETE SET NULL,
  author_label TEXT,
  rating REAL NOT NULL,
  text_kk TEXT, text_ru TEXT, text_en TEXT,
  gps_verified INTEGER NOT NULL DEFAULT 0,
  helpful INTEGER NOT NULL DEFAULT 0,
  created_at INTEGER NOT NULL
);

CREATE TABLE IF NOT EXISTS bookings (
  id TEXT PRIMARY KEY,
  user_id TEXT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  place_id INTEGER NOT NULL REFERENCES places(id),
  slot_date TEXT NOT NULL,
  guests INTEGER NOT NULL DEFAULT 1,
  price INTEGER,
  status TEXT NOT NULL DEFAULT 'confirmed',
  created_at INTEGER NOT NULL
);

-- Пайдаланушы мен орын арасындағы қатынас: saved | visited | liked | disliked
CREATE TABLE IF NOT EXISTS user_places (
  user_id TEXT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  place_id INTEGER NOT NULL REFERENCES places(id) ON DELETE CASCADE,
  relation TEXT NOT NULL,
  created_at INTEGER NOT NULL,
  PRIMARY KEY (user_id, place_id, relation)
);

CREATE TABLE IF NOT EXISTS user_routes (
  user_id TEXT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  route_id INTEGER NOT NULL REFERENCES routes(id) ON DELETE CASCADE,
  created_at INTEGER NOT NULL,
  PRIMARY KEY (user_id, route_id)
);

-- Бизнес аккаунт жариялайтын орындар.
CREATE TABLE IF NOT EXISTS venues (
  id TEXT PRIMARY KEY,
  owner_id TEXT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  name TEXT NOT NULL,
  category TEXT,
  address TEXT,
  average_price INTEGER,
  description TEXT,
  status TEXT NOT NULL DEFAULT 'review',   -- review | approved | rejected
  image_url TEXT,
  created_at INTEGER NOT NULL
);

CREATE TABLE IF NOT EXISTS notifications (
  id TEXT PRIMARY KEY,
  user_id TEXT REFERENCES users(id) ON DELETE CASCADE,  -- NULL = баршаға
  title_kk TEXT, title_ru TEXT, title_en TEXT,
  message_kk TEXT, message_ru TEXT, message_en TEXT,
  created_at INTEGER NOT NULL
);

CREATE TABLE IF NOT EXISTS notification_reads (
  notification_id TEXT NOT NULL,
  user_id TEXT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  read_at INTEGER NOT NULL,
  PRIMARY KEY (notification_id, user_id)
);

CREATE INDEX IF NOT EXISTS idx_posts_created ON posts(created_at DESC);
CREATE INDEX IF NOT EXISTS idx_reviews_place ON reviews(place_id);
CREATE INDEX IF NOT EXISTS idx_routes_owner ON routes(owner_id);
CREATE INDEX IF NOT EXISTS idx_user_places_user ON user_places(user_id);
CREATE INDEX IF NOT EXISTS idx_sessions_user ON sessions(user_id);
CREATE INDEX IF NOT EXISTS idx_venues_owner ON venues(owner_id);
