package kz.snapar.app.ui

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kz.snapar.app.data.ApiUser
import kz.snapar.app.data.AppPreferences
import kz.snapar.app.data.CacheStore
import kz.snapar.app.data.GoogleAuth
import kz.snapar.app.data.SampleData
import kz.snapar.app.data.SnaparApi
import kz.snapar.app.data.WeatherRepository
import kz.snapar.app.model.AppLanguage
import kz.snapar.app.model.AppNotification
import kz.snapar.app.model.AppTheme
import kz.snapar.app.model.ChatMessage
import kz.snapar.app.model.CommunityPost
import kz.snapar.app.model.LiveWeather
import kz.snapar.app.model.LocalText
import kz.snapar.app.model.Place
import kz.snapar.app.model.TravelRoute
import kz.snapar.app.model.VenueListing
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Stable
class SnaparState(
    context: Context,
    private val scope: CoroutineScope,
) {
    private val preferences = AppPreferences(context.applicationContext)
    private val weatherRepository = WeatherRepository()
    private val cache = CacheStore(context.applicationContext)
    private val api = SnaparApi()

    var loaded by mutableStateOf(false)
        private set
    var onboardingDone by mutableStateOf(false)
        private set
    var language by mutableStateOf(AppLanguage.Kazakh)
        private set
    var likedIds by mutableStateOf(emptySet<Int>())
        private set
    var dislikedIds by mutableStateOf(emptySet<Int>())
        private set
    var savedIds by mutableStateOf(emptySet<Int>())
        private set
    var visitedIds by mutableStateOf(emptySet<Int>())
        private set
    var notificationsEnabled by mutableStateOf(true)
        private set
    var businessMode by mutableStateOf(false)
        private set
    var theme by mutableStateOf(AppTheme.System)
        private set
    var largeText by mutableStateOf(false)
        private set
    var reducedMotion by mutableStateOf(false)
        private set
    var publishedCount by mutableIntStateOf(0)
        private set
    var routeCount by mutableIntStateOf(0)
        private set
    var userName by mutableStateOf("")
        private set
    var userEmail by mutableStateOf("")
        private set

    /**
     * Орындар каталогы. Бастапқыда бумадағы [SampleData], кейін серверден жаңартылады —
     * экрандар тікелей SampleData-ны оқымауы үшін бәрі осы арқылы жүреді.
     */
    var places by mutableStateOf(SampleData.places)
        private set

    /** Курстық маршруттар каталогы. Пайдаланушы құрған маршруттар [generatedRoutes] ішінде. */
    var catalogRoutes by mutableStateOf(SampleData.routes)
        private set

    /** Серверден жаңарту жүріп жатыр. */
    var syncing by mutableStateOf(false)
        private set

    /** Соңғы жаңарту сәтсіз болды — экранда кэштелген/бумадағы деректер тұр. */
    var offline by mutableStateOf(false)
        private set

    /** Серверлік сессия токені (құрылғы аккаунты). Null — тек офлайн режим. */
    var sessionToken: String? by mutableStateOf(null)
        private set

    /** Серверлік аккаунт id-і. */
    var serverUserId by mutableStateOf("")
        private set

    /** traveler | business — екі аккаунт түрі. */
    var accountType by mutableStateOf("traveler")
        private set

    /** Серверде есептелген XP. 0 болса, жергілікті формула қолданылады. */
    var serverXp by mutableIntStateOf(0)
        private set

    /** Аккаунт Google-мен байланған. */
    var googleLinked by mutableStateOf(false)
        private set

    val sessionPosts = mutableStateListOf<CommunityPost>()

    /** Серверден келген қауымдастық лентасы (барлық пайдаланушылардың посттары). */
    val serverPosts = mutableStateListOf<CommunityPost>()

    /** Серверден келген хабарламалар. Бос болса, бумадағы [notificationCatalog] қолданылады. */
    val serverNotifications = mutableStateListOf<AppNotification>()

    val generatedRoutes = mutableStateListOf<TravelRoute>()
    val saiMessages = mutableStateListOf<ChatMessage>()
    val venues = mutableStateListOf<VenueListing>()
    var likedPostIds by mutableStateOf(emptySet<String>())
        private set
    var savedRouteIds by mutableStateOf(emptySet<Int>())
        private set
    var readNotificationIds by mutableStateOf(emptySet<String>())
        private set
    val postComments = mutableStateMapOf<String, List<String>>()
    val liveWeather = mutableStateMapOf<Int, LiveWeather>()
    var weatherLoadingIds by mutableStateOf(emptySet<Int>())
        private set
    val weatherErrors = mutableStateMapOf<Int, String>()

    val xp: Int get() = visitedIds.size * 250 + publishedCount * 75 + routeCount * 50
    val level: Int get() = (xp / 500) + 1
    val traveledKm: Int get() = places.filter { it.id in visitedIds }.sumOf { it.distanceKm }
    val notifications: List<AppNotification>
        get() = (serverNotifications.ifEmpty { notificationCatalog })
            .map { it.copy(isRead = it.id in readNotificationIds) }
    val unreadNotifications: Int get() = notifications.count { !it.isRead }

    /**
     * Экрандарға берілетін толық лента: осы сессияда жарияланғандар, содан кейін
     * серверден келгендер, соңында бумадағы демо посттар (сервер бос болса).
     */
    val feedPosts: List<CommunityPost>
        get() = sessionPosts + serverPosts.ifEmpty { SampleData.posts }

    init {
        // Серверден каталогты (кэш → желі) жүктеп, аккаунтты дайындаймыз.
        scope.launch { bootstrapServer() }
        scope.launch {
            preferences.values.collect { stored ->
                onboardingDone = stored.onboardingDone
                language = AppLanguage.entries.firstOrNull { it.code == stored.language } ?: AppLanguage.Kazakh
                likedIds = stored.likedIds.mapNotNull(String::toIntOrNull).toSet()
                dislikedIds = stored.dislikedIds.mapNotNull(String::toIntOrNull).toSet()
                savedIds = stored.savedIds.mapNotNull(String::toIntOrNull).toSet()
                visitedIds = stored.visitedIds.mapNotNull(String::toIntOrNull).toSet()
                notificationsEnabled = stored.notificationsEnabled
                businessMode = stored.businessMode
                theme = AppTheme.entries.firstOrNull { it.code == stored.theme } ?: AppTheme.System
                largeText = stored.largeText
                reducedMotion = stored.reducedMotion
                publishedCount = stored.publishedCount
                routeCount = stored.routeCount
                userName = stored.userName
                userEmail = stored.userEmail
                likedPostIds = stored.likedPostIds
                savedRouteIds = stored.savedRouteIds.mapNotNull(String::toIntOrNull).toSet()
                readNotificationIds = stored.readNotificationIds
                if (!loaded) {
                    stored.postComments.mapNotNull(::decodeComment).forEach { (postId, comment) ->
                        postComments[postId] = postComments[postId].orEmpty() + comment
                    }
                    sessionPosts += stored.publishedPosts.mapNotNull(::decodePost).sortedByDescending { it.id }
                    generatedRoutes += stored.generatedRoutes.mapNotNull(::decodeRoute)
                    venues += stored.venues.mapNotNull(::decodeVenue)
                }
                loaded = true
            }
        }
    }

    // ─── Сервер синхрондауы ────────────────────────────────────────────

    /**
     * Іске қосылғанда: кэштелген каталогты бірден көрсетеміз, содан кейін
     * серверден жаңартамыз. Желі жоқ болса — экранда бумадағы/кэштелген деректер
     * қалады, қосымша ешқашан бос болмайды.
     */
    private suspend fun bootstrapServer() {
        // 1. Кэш — суық іске қосуда лезде көрінеді.
        runCatching {
            val cached = cache.catalogJson()
            if (cached.isNotBlank()) applyCatalog(cached)
        }

        if (!api.isConfigured) return
        syncing = true

        // 2. Аккаунт: бар токенді қолданамыз, әйтпесе құрылғы аккаунтын ашамыз.
        runCatching {
            val existing = cache.sessionToken()
            if (existing.isNotBlank()) {
                sessionToken = existing
            } else {
                val deviceId = cache.deviceId()
                api.authDevice(deviceId, userName.ifBlank { "Саяхатшы" }).onSuccess { (token, user) ->
                    sessionToken = token
                    cache.setSessionToken(token)
                    applyServerUser(user)
                }
            }
        }

        // 3. Каталог.
        api.catalog()
            .onSuccess { raw ->
                android.util.Log.i("SnaparSync", "catalog ok: ${raw.length} bytes")
                applyCatalog(raw)
                cache.setCatalogJson(raw)
                offline = false
            }
            .onFailure {
                android.util.Log.w("SnaparSync", "catalog failed: " + it)
                offline = true
            }

        // 4. Профиль (серверде сақталған қатынастар).
        refreshProfile()

        // 5. Қауымдастық лентасы, бизнес орындар, хабарламалар.
        refreshFeed()
        refreshVenues()
        refreshNotifications()

        syncing = false
    }

    /** Серверлік GeoSnap лентасы (кэш → желі). */
    suspend fun refreshFeed() {
        runCatching {
            val cached = cache.postsJson()
            if (cached.isNotBlank() && serverPosts.isEmpty()) applyPosts(cached)
        }
        if (!api.isConfigured) return
        api.posts(sessionToken)
            .onSuccess { raw ->
                applyPosts(raw)
                cache.setPostsJson(raw)
            }
            .onFailure { offline = true }
    }

    private fun applyPosts(raw: String) {
        runCatching { SnaparApi.parsePosts(raw) }.onSuccess { posts ->
            serverPosts.clear()
            serverPosts += posts
        }
    }

    /** Бизнес аккаунттың серверде сақталған орындары. */
    suspend fun refreshVenues() {
        val token = sessionToken ?: return
        api.venues(token).onSuccess { list ->
            if (list.isNotEmpty()) {
                venues.clear()
                venues += list
            }
        }
    }

    /** Серверлік хабарламалар (бос болса, бумадағы каталог қолданылады). */
    suspend fun refreshNotifications() {
        val token = sessionToken ?: return
        api.notifications(token).onSuccess { list ->
            serverNotifications.clear()
            serverNotifications += list
        }
    }

    private fun applyCatalog(raw: String) {
        runCatching { SnaparApi.parseCatalog(raw) }
            .onSuccess { catalog ->
                android.util.Log.i(
                    "SnaparSync",
                    "parsed ${catalog.places.size} places, ${catalog.routes.size} routes",
                )
                if (catalog.places.isNotEmpty()) places = catalog.places
                if (catalog.routes.isNotEmpty()) catalogRoutes = catalog.routes
            }
            .onFailure { android.util.Log.w("SnaparSync", "catalog parse failed", it) }
    }

    private fun applyServerUser(user: ApiUser) {
        serverUserId = user.id
        accountType = user.accountType
        googleLinked = user.linkedGoogle
        if (user.displayName.isNotBlank() && userName.isBlank()) {
            userName = user.displayName
            scope.launch { preferences.setUserName(user.displayName) }
        }
    }

    /** Серверден профильді және сақталған қатынастарды жүктеу. */
    suspend fun refreshProfile() {
        val token = sessionToken ?: return
        api.profile(token)
            .onSuccess { profile ->
                applyServerUser(profile.user)
                // Серверде бар нәрсені жергіліктімен біріктіреміз — офлайн жасалған
                // әрекеттер жоғалмауы үшін (сервер әлі оларды білмеуі мүмкін).
                savedIds = savedIds + profile.savedIds
                visitedIds = visitedIds + profile.visitedIds
                likedIds = likedIds + profile.likedIds
                savedRouteIds = savedRouteIds + profile.savedRouteIds
                likedPostIds = likedPostIds + profile.likedPostIds
                serverXp = profile.xp
                offline = false
            }
            .onFailure { offline = true }
    }

    /** Экрандағы «жаңарту» әрекеті үшін. */
    fun refresh() {
        scope.launch { bootstrapServer() }
    }

    /** Google Sign-In қолжетімді ме (веб-клиент id берілген бе). */
    val googleSignInAvailable: Boolean get() = GoogleAuth.isAvailable

    /**
     * Google-мен кіру. Ағымдағы құрылғы аккаунты бар болса, сол аккаунт Google-ге
     * байланады — сақталған орындар, посттар мен XP жоғалмайды.
     *
     * @param onResult UI-ға нәтижені хабарлау (true — сәтті).
     */
    fun signInWithGoogle(context: Context, onResult: (Boolean) -> Unit = {}) {
        if (!GoogleAuth.isAvailable) {
            onResult(false)
            return
        }
        scope.launch {
            val idToken = GoogleAuth.idToken(context).getOrNull()
            if (idToken == null) {
                onResult(false)
                return@launch
            }
            api.authGoogle(idToken, sessionToken)
                .onSuccess { (token, user) ->
                    sessionToken = token
                    cache.setSessionToken(token)
                    applyServerUser(user)
                    if (user.displayName.isNotBlank()) {
                        userName = user.displayName
                        preferences.setUserName(user.displayName)
                    }
                    if (user.email.isNotBlank()) {
                        userEmail = user.email
                        preferences.setUserEmail(user.email)
                    }
                    googleLinked = true
                    refreshProfile()
                    onResult(true)
                }
                .onFailure { onResult(false) }
        }
    }

    /** Серверге жазу — қате болса үнсіз өтеді, жергілікті күй сақталады. */
    private fun push(block: suspend (String) -> Unit) {
        val token = sessionToken ?: return
        scope.launch { runCatching { block(token) }.onFailure { offline = true } }
    }

    fun finishOnboarding() {
        onboardingDone = true
        scope.launch { preferences.setOnboardingDone(true) }
    }

    fun completeRegistration(name: String, email: String) {
        userName = name.trim()
        userEmail = email.trim()
        scope.launch {
            preferences.setUserName(userName)
            preferences.setUserEmail(userEmail)
        }
        finishOnboarding()
    }

    fun updateLanguage(value: AppLanguage) {
        language = value
        scope.launch { preferences.setLanguage(value.code) }
    }

    fun toggleLike(id: Int) {
        val liked = id !in likedIds
        likedIds = if (liked) likedIds + id else likedIds - id
        dislikedIds = dislikedIds - id
        scope.launch {
            preferences.setLiked(likedIds.map(Int::toString).toSet())
            preferences.setDisliked(dislikedIds.map(Int::toString).toSet())
        }
        push { api.setPlaceRelation(it, id, "liked", liked) }
    }

    fun dislike(id: Int) {
        dislikedIds = dislikedIds + id
        likedIds = likedIds - id
        scope.launch {
            preferences.setLiked(likedIds.map(Int::toString).toSet())
            preferences.setDisliked(dislikedIds.map(Int::toString).toSet())
        }
        push { api.setPlaceRelation(it, id, "disliked", true) }
    }

    fun toggleSaved(id: Int) {
        val saved = id !in savedIds
        savedIds = if (saved) savedIds + id else savedIds - id
        scope.launch { preferences.setSaved(savedIds.map(Int::toString).toSet()) }
        push { api.setPlaceRelation(it, id, "saved", saved) }
    }

    fun checkIn(id: Int): Boolean {
        if (id in visitedIds) return false
        visitedIds = visitedIds + id
        scope.launch { preferences.setVisited(visitedIds.map(Int::toString).toSet()) }
        push { api.setPlaceRelation(it, id, "visited", true) }
        return true
    }

    /** Брондау — серверде сақталады, басқа құрылғыда да көрінеді. */
    fun createBooking(placeId: Int, slotDate: String, guests: Int, price: Int) {
        push { api.createBooking(it, placeId, slotDate, guests, price) }
    }

    /** Орынға пікір қалдыру. */
    fun addReview(placeId: Int, rating: Float, text: String, gpsVerified: Boolean) {
        push { api.addReview(it, placeId, rating, text, gpsVerified) }
    }

    /** Аккаунт түрін ауыстыру: traveler ↔ business. */
    fun updateAccountType(value: String) {
        accountType = value
        push { api.updateProfile(it, accountType = value) }
    }

    fun setNotifications(value: Boolean) {
        notificationsEnabled = value
        scope.launch { preferences.setNotifications(value) }
    }

    fun updateBusinessMode(value: Boolean) {
        businessMode = value
        scope.launch { preferences.setBusinessMode(value) }
    }

    fun updateTheme(value: AppTheme) {
        theme = value
        scope.launch { preferences.setTheme(value.code) }
    }

    fun updateLargeText(value: Boolean) {
        largeText = value
        scope.launch { preferences.setLargeText(value) }
    }

    fun updateReducedMotion(value: Boolean) {
        reducedMotion = value
        scope.launch { preferences.setReducedMotion(value) }
    }

    fun publish(post: CommunityPost) {
        sessionPosts.add(0, post)
        publishedCount += 1
        scope.launch {
            preferences.setPublishedCount(publishedCount)
            preferences.setPublishedPosts(sessionPosts.map(::encodePost).toSet())
        }
    }

    /**
     * Постты серверге жариялау: сурет R2-ге жүктеледі, содан кейін жазба құрылады.
     * Жергілікті тізімге бірден қосылады — пайдаланушы нәтижені күтпейді.
     */
    fun publishToServer(post: CommunityPost, imageBytes: ByteArray?, contentType: String) {
        publish(post)                       // жергілікті — бірден көрінеді
        val token = sessionToken ?: return
        scope.launch {
            runCatching {
                val url = if (imageBytes != null) {
                    api.uploadMedia(token, imageBytes, contentType).getOrNull()
                } else null
                api.createPost(
                    token = token,
                    imageUrl = url ?: post.image.toString(),
                    caption = post.caption.kk,
                    location = post.location.kk,
                    placeId = null,
                    is360 = post.is360,
                    verifiedGps = post.verifiedGps,
                    mediaType = post.mediaType,
                )
                refreshFeed()
            }.onFailure { offline = true }
        }
    }

    fun saveGeneratedRoute(route: TravelRoute) {
        if (generatedRoutes.none { it.id == route.id }) {
            generatedRoutes.add(0, route)
            routeCount += 1
        }
        scope.launch {
            preferences.setRouteCount(routeCount)
            preferences.setGeneratedRoutes(generatedRoutes.map(::encodeRoute).toSet())
        }
        // Серверде маршрут итинерарийімен толық сақталады — қосымша қайта
        // құрастырудың қажеті болмайды.
        push { token ->
            api.createRoute(token, route).onSuccess { serverId ->
                val index = generatedRoutes.indexOfFirst { it.id == route.id }
                if (index >= 0) generatedRoutes[index] = generatedRoutes[index].copy(id = serverId)
            }
        }
    }

    fun toggleRouteSaved(route: TravelRoute) {
        val saved = route.id !in savedRouteIds
        savedRouteIds = if (saved) savedRouteIds + route.id else savedRouteIds - route.id
        scope.launch { preferences.setSavedRouteIds(savedRouteIds.map(Int::toString).toSet()) }
        push { api.saveRoute(it, route.id, saved) }
    }

    fun togglePostLike(postId: String) {
        val liked = postId !in likedPostIds
        likedPostIds = if (liked) likedPostIds + postId else likedPostIds - postId
        scope.launch { preferences.setLikedPostIds(likedPostIds) }
        push { api.likePost(it, postId, liked) }
    }

    fun commentsFor(post: CommunityPost): List<String> = post.comments + postComments[post.id].orEmpty()

    fun addComment(postId: String, comment: String) {
        val clean = comment.trim()
        if (clean.isEmpty()) return
        postComments[postId] = postComments[postId].orEmpty() + clean
        push { api.commentPost(it, postId, clean) }
        scope.launch {
            preferences.setPostComments(
                postComments.flatMap { (id, comments) -> comments.map { encodeFields(id, it) } }.toSet(),
            )
        }
    }

    fun upsertVenue(venue: VenueListing) {
        val existing = venues.indexOfFirst { it.id == venue.id }
        if (existing >= 0) venues[existing] = venue else venues.add(0, venue)
        scope.launch { preferences.setVenues(venues.map(::encodeVenue).toSet()) }
        push { api.upsertVenue(it, venue) }
    }

    fun deleteVenue(id: String) {
        venues.removeAll { it.id == id }
        scope.launch { preferences.setVenues(venues.map(::encodeVenue).toSet()) }
        push { api.deleteVenue(it, id) }
    }

    fun markNotificationRead(id: String) {
        readNotificationIds = readNotificationIds + id
        scope.launch { preferences.setReadNotificationIds(readNotificationIds) }
    }

    fun markAllNotificationsRead() {
        readNotificationIds = notificationCatalog.map { it.id }.toSet()
        scope.launch { preferences.setReadNotificationIds(readNotificationIds) }
    }

    fun loadWeather(place: Place, force: Boolean = false) {
        val cached = liveWeather[place.id]
        if (!force && cached != null && System.currentTimeMillis() - cached.updatedAtMillis < 30 * 60 * 1000) return
        if (place.id in weatherLoadingIds) return
        weatherLoadingIds = weatherLoadingIds + place.id
        weatherErrors.remove(place.id)
        scope.launch {
            val result = withContext(Dispatchers.IO) { weatherRepository.fetch(place) }
            result.onSuccess { liveWeather[place.id] = it }
                .onFailure { weatherErrors[place.id] = it.message ?: "Weather unavailable" }
            weatherLoadingIds = weatherLoadingIds - place.id
        }
    }

    private fun encodePost(post: CommunityPost): String = encodeFields(
        post.id,
        post.user,
        post.location.kk,
        post.location.ru,
        post.location.en,
        post.caption.kk,
        post.caption.ru,
        post.caption.en,
        post.image.toString(),
        post.is360.toString(),
        post.verifiedGps.toString(),
        post.mediaType,
    )

    private fun decodePost(value: String): CommunityPost? {
        val f = decodeFields(value)
        if (f.size < 11) return null
        return CommunityPost(
            id = f[0],
            user = f[1],
            location = LocalText(f[2], f[3], f[4]),
            caption = LocalText(f[5], f[6], f[7]),
            image = f[8],
            likes = 0,
            comments = emptyList(),
            is360 = f[9].toBoolean(),
            verifiedGps = f[10].toBoolean(),
            mediaType = f.getOrElse(11) { "image" },
        )
    }

    private fun encodeRoute(route: TravelRoute): String = encodeFields(
        route.id.toString(),
        route.title.kk,
        route.title.ru,
        route.title.en,
        route.image.toString(),
        route.days.toString(),
        route.rating.toString(),
        route.trust.toString(),
        route.price.toString(),
        route.distanceKm.toString(),
        route.interests.joinToString(","),
        route.transport.kk,
        route.transport.ru,
        route.transport.en,
        route.lodging.kk,
        route.lodging.ru,
        route.lodging.en,
        route.pace.kk,
        route.pace.ru,
        route.pace.en,
        route.departureDate,
    )

    private fun decodeRoute(value: String): TravelRoute? {
        val f = decodeFields(value)
        if (f.size < 11) return null
        val image = f[4].toIntOrNull() ?: return null
        val days = f[5].toIntOrNull() ?: return null
        val base = SampleData.routes.firstOrNull { it.image == image } ?: SampleData.routes.first()
        val itinerary = (1..days).map { day ->
            base.itinerary[(day - 1) % base.itinerary.size].copy(day = day)
        }
        return base.copy(
            id = f[0].toIntOrNull() ?: return null,
            title = LocalText(f[1], f[2], f[3]),
            days = days,
            rating = f[6].toDoubleOrNull() ?: base.rating,
            trust = f[7].toIntOrNull() ?: base.trust,
            price = f[8].toIntOrNull() ?: base.price,
            distanceKm = f[9].toIntOrNull() ?: base.distanceKm,
            interests = f[10].split(",").filter(String::isNotBlank).toSet(),
            itinerary = itinerary,
            transport = if (f.size >= 14) LocalText(f[11], f[12], f[13]) else base.transport,
            lodging = if (f.size >= 17) LocalText(f[14], f[15], f[16]) else base.lodging,
            pace = if (f.size >= 20) LocalText(f[17], f[18], f[19]) else base.pace,
            departureDate = f.getOrElse(20) { "" },
        )
    }

    private fun encodeVenue(venue: VenueListing): String = encodeFields(
        venue.id,
        venue.name,
        venue.category,
        venue.address,
        venue.averagePrice.toString(),
        venue.description,
        venue.status,
        venue.imageUri,
    )

    private fun decodeVenue(value: String): VenueListing? {
        val f = decodeFields(value)
        if (f.size < 7) return null
        return VenueListing(
            f[0],
            f[1],
            f[2],
            f[3],
            f[4].toIntOrNull() ?: 0,
            f[5],
            f[6],
            f.getOrElse(7) { "" },
        )
    }

    private fun decodeComment(value: String): Pair<String, String>? {
        val f = decodeFields(value)
        return if (f.size >= 2) f[0] to f[1] else null
    }

    private fun encodeFields(vararg values: String): String = values.joinToString("|") { Uri.encode(it) }
    private fun decodeFields(value: String): List<String> = value.split("|").map(Uri::decode)

    private companion object {
        val notificationCatalog = listOf(
            AppNotification(
                "weather-kolsai",
                LocalText("Көлсайда күн ашық", "На Кольсае ясно", "Clear weather at Kolsai"),
                LocalText("Ертең серуенге қолайлы: +18°C, жел әлсіз.", "Завтра удобно для прогулки: +18°C, слабый ветер.", "Great for a walk tomorrow: 18°C and light wind."),
                LocalText("10 мин бұрын", "10 мин назад", "10 min ago"),
            ),
            AppNotification(
                "route-discount",
                LocalText("Маршрут бағасы түсті", "Цена маршрута снизилась", "Route price dropped"),
                LocalText("Көлсай + Қайыңды бағытына 12% жеңілдік пайда болды.", "На маршрут Кольсай + Каинды появилась скидка 12%.", "Kolsai + Kaindy now has a 12% discount."),
                LocalText("1 сағ бұрын", "1 ч назад", "1 hour ago"),
            ),
            AppNotification(
                "passport",
                LocalText("Passport тапсырмасы", "Задание Passport", "Passport challenge"),
                LocalText("Бір жаңа орынды белгіле де, 250 XP жина.", "Отметь новое место и получи 250 XP.", "Check in at a new place and earn 250 XP."),
                LocalText("Бүгін", "Сегодня", "Today"),
            ),
        )
    }
}
