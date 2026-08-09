package kz.snapar.app.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.catch
import java.io.IOException
import java.util.UUID

private val Context.snaparCacheStore by preferencesDataStore(name = "snapar_cache")

/**
 * Серверден келген JSON жауаптарын сол күйінде сақтайтын кэш, әрі сессия деректері.
 *
 * Room алынбады: бір ғана каталог пен лента кэштеу үшін схема, KSP және миграция
 * тәуекелі артық — Worker жауабы мәтін күйінде сақталып, суық іске қосуда сол
 * парсермен ([SnaparApi.parseCatalog]) оқылады.
 */
class CacheStore(private val context: Context) {

    private object Keys {
        val catalogJson = stringPreferencesKey("catalog_json")
        val postsJson = stringPreferencesKey("posts_json")
        val deviceId = stringPreferencesKey("device_id")
        val sessionToken = stringPreferencesKey("session_token")
    }

    private suspend fun read(key: Preferences.Key<String>): String =
        context.snaparCacheStore.data
            .catch { error ->
                if (error is IOException) emit(androidx.datastore.preferences.core.emptyPreferences())
                else throw error
            }
            .first()[key].orEmpty()

    private suspend fun write(key: Preferences.Key<String>, value: String) {
        context.snaparCacheStore.edit { it[key] = value }
    }

    suspend fun catalogJson(): String = read(Keys.catalogJson)
    suspend fun setCatalogJson(value: String) = write(Keys.catalogJson, value)

    suspend fun postsJson(): String = read(Keys.postsJson)
    suspend fun setPostsJson(value: String) = write(Keys.postsJson, value)

    suspend fun sessionToken(): String = read(Keys.sessionToken)
    suspend fun setSessionToken(value: String) = write(Keys.sessionToken, value)

    /** Құрылғының тұрақты идентификаторы — аккаунт осыған байланады. */
    suspend fun deviceId(): String {
        val existing = read(Keys.deviceId)
        if (existing.isNotBlank()) return existing
        val generated = UUID.randomUUID().toString()
        write(Keys.deviceId, generated)
        return generated
    }
}
