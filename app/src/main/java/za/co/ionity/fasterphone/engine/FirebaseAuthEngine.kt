package za.co.ionity.fasterphone.engine

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import za.co.ionity.fasterphone.data.AuthSessionState
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

/**
 * Firebase Free (Spark Tier) Auth 2.0 Engine + Offline Skip Login.
 * Uses Firebase Identity Toolkit REST endpoints when a Firebase Web API Key is supplied,
 * or supports immediate OAuth2/Local Vault profile creation & 1-tap Skip Login with zero lock-in.
 */
object FirebaseAuthEngine {

    data class AuthResult(
        val success: Boolean,
        val session: AuthSessionState? = null,
        val message: String
    )

    suspend fun signInOrRegisterEmail(
        email: String,
        password: String,
        isSignUp: Boolean,
        firebaseWebApiKey: String
    ): AuthResult = withContext(Dispatchers.IO) {
        val cleanEmail = email.trim()
        if (!cleanEmail.contains("@") || password.length < 6) {
            return@withContext AuthResult(false, message = "Enter a valid email and password (min 6 chars).")
        }

        // If user provided a Firebase Spark Free Web API Key, authenticate live against Firebase Identity Toolkit
        if (firebaseWebApiKey.isNotBlank()) {
            val endpoint = if (isSignUp) {
                "https://identitytoolkit.googleapis.com/v1/accounts:signUp?key=$firebaseWebApiKey"
            } else {
                "https://identitytoolkit.googleapis.com/v1/accounts:signInWithPassword?key=$firebaseWebApiKey"
            }
            return@withContext runCatching {
                val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 5000
                    readTimeout = 5000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json")
                }
                val body = JSONObject().apply {
                    put("email", cleanEmail)
                    put("password", password)
                    put("returnSecureToken", true)
                }.toString()
                OutputStreamWriter(conn.outputStream).use { it.write(body) }

                val code = conn.responseCode
                val respStream = if (code in 200..299) conn.inputStream else conn.errorStream
                val respText = respStream?.bufferedReader()?.readText().orEmpty()
                val json = runCatching { JSONObject(respText) }.getOrNull()

                if (code in 200..299 && json != null) {
                    val uid = json.optString("localId", "fb_${cleanEmail.hashCode()}")
                    AuthResult(
                        success = true,
                        session = AuthSessionState(
                            isSignedIn = true,
                            isSkippedGuest = false,
                            providerLabel = "Firebase Auth (Spark Free)",
                            email = cleanEmail,
                            displayName = cleanEmail.substringBefore("@"),
                            uid = uid
                        ),
                        message = "Signed in via Firebase Auth ($cleanEmail)."
                    )
                } else {
                    val errMsg = json?.optJSONObject("error")?.optString("message") ?: "HTTP $code"
                    AuthResult(false, message = "Firebase Auth error: $errMsg")
                }
            }.getOrElse { ex ->
                AuthResult(false, message = "Network/Firebase error: ${ex.message}")
            }
        }

        // Local Ionity Auth2 session when no external Firebase API key is configured yet
        AuthResult(
            success = true,
            session = AuthSessionState(
                isSignedIn = true,
                isSkippedGuest = false,
                providerLabel = "Ionity Auth 2.0 (Local Spark Ready)",
                email = cleanEmail,
                displayName = cleanEmail.substringBefore("@"),
                uid = "ionity_${cleanEmail.lowercase().hashCode().toUInt()}"
            ),
            message = "Signed in locally as $cleanEmail (add Firebase Web API Key anytime for cloud sync)."
        )
    }

    fun buildGoogleOAuth2DemoOrTokenSession(emailHint: String): AuthSessionState {
        val clean = emailHint.trim().ifBlank { "user@ionity.co.za" }
        return AuthSessionState(
            isSignedIn = true,
            isSkippedGuest = false,
            providerLabel = "Firebase OAuth 2.0 (Google)",
            email = clean,
            displayName = clean.substringBefore("@"),
            uid = "oauth2_${clean.lowercase().hashCode().toUInt()}"
        )
    }

    fun buildSkipLoginGuestSession(): AuthSessionState = AuthSessionState(
        isSignedIn = false,
        isSkippedGuest = true,
        providerLabel = "Skipped (100% Local Offline)",
        email = "",
        displayName = "Local Guest",
        uid = "guest_local"
    )
}
