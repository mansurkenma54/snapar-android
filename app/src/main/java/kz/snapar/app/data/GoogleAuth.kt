package kz.snapar.app.data

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kz.snapar.app.BuildConfig

/**
 * Google Sign-In — Credential Manager арқылы.
 *
 * Веб-клиент id [BuildConfig.GOOGLE_WEB_CLIENT_ID] gradle қасиетінен келеді
 * (`SNAPAR_GOOGLE_WEB_CLIENT_ID`). Ол құпия емес: сервер ID token-ның `aud` өрісін
 * соған салыстырады. Бос болса — [isAvailable] false, қосымша құрылғы аккаунтымен
 * жұмысын жалғастырады.
 */
object GoogleAuth {

    val isAvailable: Boolean get() = BuildConfig.GOOGLE_WEB_CLIENT_ID.isNotBlank()

    /**
     * Google есептік жазбасын таңдату және ID token алу.
     *
     * @param context activity контексі (Credential Manager UI шығарады)
     * @param filterByAuthorizedAccounts true болса, бұрын кірген аккаунттар ғана —
     *   алдымен үнсіз кіруге тырысу үшін пайдалы.
     */
    suspend fun idToken(
        context: Context,
        filterByAuthorizedAccounts: Boolean = false,
    ): Result<String> = runCatching {
        check(isAvailable) { "GOOGLE_WEB_CLIENT_ID is not configured" }

        val option = GetGoogleIdOption.Builder()
            .setServerClientId(BuildConfig.GOOGLE_WEB_CLIENT_ID)
            .setFilterByAuthorizedAccounts(filterByAuthorizedAccounts)
            .setAutoSelectEnabled(filterByAuthorizedAccounts)
            .build()

        val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
        val response = CredentialManager.create(context).getCredential(context, request)
        GoogleIdTokenCredential.createFrom(response.credential.data).idToken
    }
}
