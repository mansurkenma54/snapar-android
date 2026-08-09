package kz.snapar.app.data

import kz.snapar.app.BuildConfig
import kz.snapar.app.model.AppNotification
import kz.snapar.app.model.CommunityPost
import kz.snapar.app.model.LocalText
import kz.snapar.app.model.Place
import kz.snapar.app.model.Review
import kz.snapar.app.model.RouteDay
import kz.snapar.app.model.RouteStop
import kz.snapar.app.model.TravelRoute
import kz.snapar.app.model.VenueListing
import kz.snapar.app.model.Weather
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** Серверден келген аккаунт. */
data class ApiUser(
    val id: String,
    val displayName: String,
    val email: String,
    val avatarUrl: String,
    val accountType: String,
    val linkedGoogle: Boolean,
)

/** `GET /v1/me` жауабы — профиль және пайдаланушының барлық қатынастары. */
data class ApiProfile(
    val user: ApiUser,
    val xp: Int,
    val level: Int,
    val traveledKm: Int,
    val publishedCount: Int,
    val routeCount: Int,
    val savedIds: Set<Int>,
    val visitedIds: Set<Int>,
    val likedIds: Set<Int>,
    val dislikedIds: Set<Int>,
    val savedRouteIds: Set<Int>,
    val likedPostIds: Set<String>,
)

data class ApiCatalog(
    val places: List<Place>,
    val routes: List<TravelRoute>,
)

/**
 * Snapar backend клиенті. Жобаның қолданыстағы үлгісін ұстанады —
 * [java.net.HttpURLConnection] + `org.json`, қосымша тәуелділіктерсіз.
 *
 * Барлық әдістер [Result] қайтарады: желі жоқ болса қосымша кэшпен жұмысын жалғастырады.
 */
class SnaparApi(private val baseUrl: String = BuildConfig.API_BASE_URL) {

    val isConfigured: Boolean get() = baseUrl.isNotBlank()

    // ─── Аккаунт ───────────────────────────────────────────────────────

    /** Құрылғы аккаунтымен кіру/тіркелу. Токен қайтарады. */
    suspend fun authDevice(deviceId: String, displayName: String): Result<Pair<String, ApiUser>> =
        request("POST", "/v1/auth/device", null, JSONObject().apply {
            put("deviceId", deviceId)
            put("displayName", displayName)
        }).mapCatching { body ->
            body.getString("token") to body.getJSONObject("user").toApiUser()
        }

    /**
     * Google ID token арқылы кіру. [currentToken] берілсе, ағымдағы құрылғы аккаунты
     * Google-ге байланады — жиналған деректер жаңа аккаунтқа көшеді.
     */
    suspend fun authGoogle(idToken: String, currentToken: String?): Result<Pair<String, ApiUser>> =
        request("POST", "/v1/auth/google", currentToken, JSONObject().apply {
            put("idToken", idToken)
        }).mapCatching { body ->
            body.getString("token") to body.getJSONObject("user").toApiUser()
        }

    suspend fun profile(token: String): Result<ApiProfile> =
        request("GET", "/v1/me", token).mapCatching { body ->
            val stats = body.getJSONObject("stats")
            ApiProfile(
                user = body.getJSONObject("user").toApiUser(),
                xp = stats.optInt("xp"),
                level = stats.optInt("level", 1),
                traveledKm = stats.optInt("traveledKm"),
                publishedCount = stats.optInt("publishedCount"),
                routeCount = stats.optInt("routeCount"),
                savedIds = body.intSet("savedIds"),
                visitedIds = body.intSet("visitedIds"),
                likedIds = body.intSet("likedIds"),
                dislikedIds = body.intSet("dislikedIds"),
                savedRouteIds = body.intSet("savedRouteIds"),
                likedPostIds = body.stringSet("likedPostIds"),
            )
        }

    suspend fun updateProfile(
        token: String,
        displayName: String? = null,
        email: String? = null,
        accountType: String? = null,
    ): Result<ApiUser> = request("PATCH", "/v1/me", token, JSONObject().apply {
        displayName?.let { put("displayName", it) }
        email?.let { put("email", it) }
        accountType?.let { put("accountType", it) }
    }).mapCatching { it.getJSONObject("user").toApiUser() }

    // ─── Каталог ───────────────────────────────────────────────────────

    suspend fun catalog(): Result<String> = requestRaw("GET", "/v1/catalog", null, null)

    suspend fun reviews(placeId: Int): Result<List<Review>> =
        request("GET", "/v1/places/$placeId/reviews", null).mapCatching { body ->
            body.getJSONArray("reviews").map { it.toReview() }
        }

    suspend fun addReview(token: String, placeId: Int, rating: Float, text: String, gpsVerified: Boolean) =
        request("POST", "/v1/places/$placeId/reviews", token, JSONObject().apply {
            put("rating", rating)
            put("text", text)
            put("gpsVerified", gpsVerified)
        }).map { Unit }

    // ─── Посттар ───────────────────────────────────────────────────────

    suspend fun posts(token: String?): Result<String> = requestRaw("GET", "/v1/posts", token, null)

    suspend fun createPost(
        token: String,
        imageUrl: String,
        caption: String,
        location: String,
        placeId: Int?,
        is360: Boolean,
        verifiedGps: Boolean,
        mediaType: String,
    ): Result<String> = request("POST", "/v1/posts", token, JSONObject().apply {
        put("imageUrl", imageUrl)
        put("caption", caption)
        put("location", location)
        placeId?.let { put("placeId", it) }
        put("is360", is360)
        put("verifiedGps", verifiedGps)
        put("mediaType", mediaType)
    }).mapCatching { it.getString("id") }

    suspend fun likePost(token: String, postId: String, liked: Boolean) =
        request(if (liked) "POST" else "DELETE", "/v1/posts/$postId/like", token).map { Unit }

    suspend fun commentPost(token: String, postId: String, body: String) =
        request("POST", "/v1/posts/$postId/comments", token, JSONObject().put("body", body)).map { Unit }

    // ─── Орын қатынастары ──────────────────────────────────────────────

    /** relation: saved | visited | liked | disliked */
    suspend fun setPlaceRelation(token: String, placeId: Int, relation: String, on: Boolean) =
        request(if (on) "PUT" else "DELETE", "/v1/me/places/$placeId/$relation", token).map { Unit }

    suspend fun saveRoute(token: String, routeId: Int, on: Boolean) =
        request(if (on) "PUT" else "DELETE", "/v1/me/routes/$routeId", token).map { Unit }

    // ─── Брондау ───────────────────────────────────────────────────────

    suspend fun createBooking(token: String, placeId: Int, slotDate: String, guests: Int, price: Int) =
        request("POST", "/v1/me/bookings", token, JSONObject().apply {
            put("placeId", placeId)
            put("slotDate", slotDate)
            put("guests", guests)
            put("price", price)
        }).map { Unit }

    // ─── Маршруттар ────────────────────────────────────────────────────

    suspend fun createRoute(token: String, route: TravelRoute): Result<Int> =
        request("POST", "/v1/routes", token, route.toJson()).mapCatching { it.getInt("id") }

    suspend fun myRoutes(token: String): Result<List<TravelRoute>> =
        request("GET", "/v1/me/routes", token).mapCatching { body ->
            body.getJSONArray("routes").map { it.toRoute() }
        }

    // ─── Бизнес орындар ────────────────────────────────────────────────

    suspend fun venues(token: String): Result<List<VenueListing>> =
        request("GET", "/v1/venues", token).mapCatching { body ->
            body.getJSONArray("venues").map { v ->
                VenueListing(
                    id = v.getString("id"),
                    name = v.optString("name"),
                    category = v.optString("category"),
                    address = v.optString("address"),
                    averagePrice = v.optInt("averagePrice"),
                    description = v.optString("description"),
                    status = v.optString("status", "review"),
                    imageUri = v.optString("imageUrl"),
                )
            }
        }

    suspend fun upsertVenue(token: String, venue: VenueListing): Result<String> =
        request("POST", "/v1/venues/${venue.id}", token, JSONObject().apply {
            put("name", venue.name)
            put("category", venue.category)
            put("address", venue.address)
            put("averagePrice", venue.averagePrice)
            put("description", venue.description)
            put("imageUrl", venue.imageUri)
        }).mapCatching { it.optString("id", venue.id) }

    suspend fun deleteVenue(token: String, venueId: String) =
        request("DELETE", "/v1/venues/$venueId", token).map { Unit }

    // ─── Хабарламалар ──────────────────────────────────────────────────

    suspend fun notifications(token: String): Result<List<AppNotification>> =
        request("GET", "/v1/notifications", token).mapCatching { body ->
            body.getJSONArray("notifications").map { n ->
                AppNotification(
                    id = n.getString("id"),
                    title = n.toLocalText("title"),
                    message = n.toLocalText("message"),
                    time = LocalText("", "", ""),
                    isRead = n.optBoolean("isRead"),
                )
            }
        }

    suspend fun markNotificationsRead(token: String, ids: Set<String>) =
        request("POST", "/v1/notifications/read", token, JSONObject().apply {
            put("ids", JSONArray(ids.toList()))
        }).map { Unit }

    // ─── Медиа жүктеу ──────────────────────────────────────────────────

    suspend fun uploadMedia(token: String, bytes: ByteArray, contentType: String): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val connection = (URL("$baseUrl/v1/uploads").openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 15_000
                    readTimeout = 60_000
                    doOutput = true
                    setRequestProperty("Content-Type", contentType)
                    setRequestProperty("Authorization", "Bearer $token")
                }
                try {
                    connection.outputStream.use { it.write(bytes) }
                    if (connection.responseCode !in 200..299) error("upload ${connection.responseCode}")
                    val text = connection.inputStream.bufferedReader().use { it.readText() }
                    JSONObject(text).getString("url")
                } finally {
                    connection.disconnect()
                }
            }
        }

    // ─── Төменгі деңгей ────────────────────────────────────────────────

    private suspend fun request(
        method: String,
        path: String,
        token: String? = null,
        body: JSONObject? = null,
    ): Result<JSONObject> = requestRaw(method, path, token, body).mapCatching { JSONObject(it) }

    private suspend fun requestRaw(
        method: String,
        path: String,
        token: String?,
        body: JSONObject?,
    ): Result<String> = withContext(Dispatchers.IO) {
        if (!isConfigured) return@withContext Result.failure(IllegalStateException("API base url is not set"))
        runCatching {
            val connection = (URL("$baseUrl$path").openConnection() as HttpURLConnection).apply {
                requestMethod = method
                connectTimeout = 10_000
                readTimeout = 20_000
                setRequestProperty("Accept", "application/json")
                token?.let { setRequestProperty("Authorization", "Bearer $it") }
                if (body != null) {
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=utf-8")
                }
            }
            try {
                body?.let { payload ->
                    connection.outputStream.bufferedWriter().use { it.write(payload.toString()) }
                }
                val code = connection.responseCode
                if (code !in 200..299) {
                    val detail = connection.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                    error("HTTP $code $detail")
                }
                connection.inputStream.bufferedReader().use { it.readText() }
            } finally {
                connection.disconnect()
            }
        }
    }

    companion object {
        // ─── Парсерлер (кэштен де, желіден де сол код қолданылады) ─────

        fun parseCatalog(raw: String): ApiCatalog {
            val root = JSONObject(raw)
            return ApiCatalog(
                places = root.getJSONArray("places").map { it.toPlace() },
                routes = root.getJSONArray("routes").map { it.toRoute() },
            )
        }

        fun parsePosts(raw: String): List<CommunityPost> =
            JSONObject(raw).getJSONArray("posts").map { it.toPost() }

        private fun JSONObject.toLocalText(key: String): LocalText {
            val obj = optJSONObject(key) ?: return LocalText("", "", "")
            return LocalText(obj.optString("kk"), obj.optString("ru"), obj.optString("en"))
        }

        private fun JSONObject.toApiUser() = ApiUser(
            id = optString("id"),
            displayName = optString("displayName"),
            email = optString("email"),
            avatarUrl = optString("avatarUrl"),
            accountType = optString("accountType", "traveler"),
            linkedGoogle = optBoolean("linkedGoogle"),
        )

        private fun JSONObject.intSet(key: String): Set<Int> {
            val array = optJSONArray(key) ?: return emptySet()
            return (0 until array.length()).map { array.getInt(it) }.toSet()
        }

        private fun JSONObject.stringSet(key: String): Set<String> {
            val array = optJSONArray(key) ?: return emptySet()
            return (0 until array.length()).map { array.getString(it) }.toSet()
        }

        private fun JSONObject.stringList(key: String): List<String> {
            val array = optJSONArray(key) ?: return emptyList()
            return (0 until array.length()).map { array.getString(it) }
        }

        private inline fun <T> JSONArray.map(transform: (JSONObject) -> T): List<T> =
            (0 until length()).map { transform(getJSONObject(it)) }

        /**
         * Серверден келген орын. `image`/`communityImages` — бумадағы drawable-дар,
         * олар сурет URL-і бос немесе қолжетімсіз болғанда fallback ретінде керек.
         * Сондықтан бірдей id-мен SampleData жазбасынан алынады.
         */
        private fun JSONObject.toPlace(): Place {
            val id = getInt("id")
            val bundled = SampleData.places.firstOrNull { it.id == id }
            val weatherObj = optJSONObject("weather")
            return Place(
                id = id,
                name = toLocalText("name"),
                region = toLocalText("region"),
                description = toLocalText("description"),
                image = bundled?.image ?: kz.snapar.app.R.drawable.kolsay,
                rating = optDouble("rating", bundled?.rating ?: 4.5),
                trustScore = optInt("trustScore", bundled?.trustScore ?: 90),
                weather = Weather(
                    temperature = weatherObj?.optInt("temperature") ?: bundled?.weather?.temperature ?: 18,
                    condition = weatherObj?.let {
                        LocalText(
                            it.optJSONObject("condition")?.optString("kk").orEmpty(),
                            it.optJSONObject("condition")?.optString("ru").orEmpty(),
                            it.optJSONObject("condition")?.optString("en").orEmpty(),
                        )
                    } ?: bundled?.weather?.condition ?: LocalText("", "", ""),
                    humidity = weatherObj?.optInt("humidity") ?: 40,
                    windKmh = weatherObj?.optInt("windKmh") ?: 5,
                    pressure = weatherObj?.optInt("pressure") ?: 730,
                    sunrise = weatherObj?.optString("sunrise").orEmpty(),
                    sunset = weatherObj?.optString("sunset").orEmpty(),
                ),
                distanceKm = optInt("distanceKm", bundled?.distanceKm ?: 0),
                travelMinutes = optInt("travelMinutes", bundled?.travelMinutes ?: 0),
                averageCost = optInt("averageCost", bundled?.averageCost ?: 0),
                bestSeason = toLocalText("bestSeason"),
                difficulty = toLocalText("difficulty"),
                tags = optJSONArray("tags")?.map {
                    LocalText(it.optString("kk"), it.optString("ru"), it.optString("en"))
                } ?: bundled?.tags.orEmpty(),
                recommendation = toLocalText("recommendation"),
                latitude = optDouble("latitude", bundled?.latitude ?: 0.0),
                longitude = optDouble("longitude", bundled?.longitude ?: 0.0),
                communityImages = bundled?.communityImages.orEmpty(),
                imageUrl = optString("imageUrl"),
                communityImageUrls = stringList("communityImageUrls"),
            )
        }

        private fun JSONObject.toRoute(): TravelRoute {
            val id = getInt("id")
            val bundled = SampleData.routes.firstOrNull { it.id == id } ?: SampleData.routes.first()
            return TravelRoute(
                id = id,
                title = toLocalText("title"),
                image = bundled.image,
                days = optInt("days", 1),
                rating = optDouble("rating", 4.8),
                trust = optInt("trust", 90),
                price = optInt("price"),
                distanceKm = optInt("distanceKm"),
                interests = stringList("interests").toSet(),
                itinerary = optJSONArray("itinerary")?.map { it.toRouteDay() } ?: bundled.itinerary,
                transport = toLocalText("transport"),
                lodging = toLocalText("lodging"),
                pace = toLocalText("pace"),
                departureDate = optString("departureDate"),
                imageUrl = optString("imageUrl"),
            )
        }

        private fun JSONObject.toRouteDay() = RouteDay(
            day = optInt("day", 1),
            title = toLocalText("title"),
            stops = optJSONArray("stops")?.map { stop ->
                RouteStop(
                    time = stop.optString("time"),
                    title = stop.toLocalText("title"),
                    note = stop.toLocalText("note"),
                    cost = stop.optInt("cost"),
                )
            }.orEmpty(),
        )

        private fun JSONObject.toPost(): CommunityPost {
            val id = getString("id")
            // Сурет URL-і бос болса (мысалы медиа қоймасы әлі қосылмаған), сол id-мен
            // бумадағы демо суретті аламыз — лента ешқашан бос кадрмен көрінбейді.
            val bundled = SampleData.posts.firstOrNull { it.id == id }
            val url = optString("imageUrl")
            return CommunityPost(
                id = id,
                user = optString("user", "Snapar"),
                location = toLocalText("location"),
                caption = toLocalText("caption"),
                image = url.ifBlank { null } ?: bundled?.image ?: url,
                likes = optInt("likes"),
                comments = stringList("comments"),
                is360 = optBoolean("is360"),
                verifiedGps = optBoolean("verifiedGps", true),
                mediaType = optString("mediaType", "image"),
            )
        }

        private fun JSONObject.toReview() = Review(
            id = getString("id"),
            user = optString("user", "Snapar"),
            rating = optDouble("rating", 5.0).toFloat(),
            text = toLocalText("text"),
            gpsVerified = optBoolean("gpsVerified"),
            date = LocalText("", "", ""),
            helpful = optInt("helpful"),
        )

        private fun TravelRoute.toJson(): JSONObject = JSONObject().apply {
            put("title", title.toJson())
            put("imageUrl", imageUrl)
            put("days", days)
            put("rating", rating)
            put("trust", trust)
            put("price", price)
            put("distanceKm", distanceKm)
            put("interests", JSONArray(interests.toList()))
            put("transport", transport.toJson())
            put("lodging", lodging.toJson())
            put("pace", pace.toJson())
            put("departureDate", departureDate)
            put("itinerary", JSONArray(itinerary.map { day ->
                JSONObject().apply {
                    put("day", day.day)
                    put("title", day.title.toJson())
                    put("stops", JSONArray(day.stops.map { stop ->
                        JSONObject().apply {
                            put("time", stop.time)
                            put("title", stop.title.toJson())
                            put("note", stop.note.toJson())
                            put("cost", stop.cost)
                        }
                    }))
                }
            }))
        }

        private fun LocalText.toJson() = JSONObject().apply {
            put("kk", kk); put("ru", ru); put("en", en)
        }
    }
}
