package com.flixora.nativetv

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

internal data class TvAccount(
    val userId: String,
    val email: String,
    val displayName: String,
    val avatarUrl: String
)

internal object TvAuthRepository {
    private const val BASE_URL = "https://vxqqmilgmfrdcndorhvz.supabase.co"
    private const val API_KEY = "sb_publishable_tHcvf0zW4xXg3YaklK2rwg_9FePm6MN"
    private const val SESSION_PREFS = "flixora_tv_secure_auth"
    private const val SESSION_KEY = "encrypted_session"

    private fun request(path: String, body: JSONObject? = null, token: String? = null): JSONObject {
        val connection = (URL("$BASE_URL$path").openConnection() as HttpURLConnection).apply {
            requestMethod = if (body == null) "GET" else "POST"
            connectTimeout = 15000
            readTimeout = 20000
            setRequestProperty("apikey", API_KEY)
            setRequestProperty("Content-Type", "application/json")
            if (token != null) setRequestProperty("Authorization", "Bearer $token")
            if (body != null) doOutput = true
        }
        try {
            if (body != null) connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val raw = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            val json = runCatching { JSONObject(raw) }.getOrElse { JSONObject() }
            if (code !in 200..299) {
                val message = json.optString("msg").ifBlank { json.optString("message") }
                    .ifBlank { json.optString("error_description") }.ifBlank { json.optString("error") }
                    .ifBlank { "FLIXORA account request failed ($code)." }
                throw TvAuthException(code, message)
            }
            return json
        } finally { connection.disconnect() }
    }

    suspend fun startPairing(): JSONObject = withContext(Dispatchers.IO) {
        request("/functions/v1/tv-pairing", JSONObject().put("action", "start"))
    }

    suspend fun pollPairing(sessionId: String, secret: String): JSONObject = withContext(Dispatchers.IO) {
        request("/functions/v1/tv-pairing", JSONObject().put("action", "poll")
            .put("session_id", sessionId).put("secret", secret))
    }

    suspend fun saveApprovedSession(context: Context, payload: JSONObject): TvAccount = withContext(Dispatchers.IO) {
        val session = payload.optJSONObject("session") ?: throw IllegalStateException("TV sign-in did not return a session.")
        val user = session.optJSONObject("user") ?: throw IllegalStateException("The approved account information is missing.")
        val access = session.optString("access_token")
        val refresh = session.optString("refresh_token")
        if (access.isBlank() || refresh.isBlank() || user.optString("id").isBlank()) {
            throw IllegalStateException("The approved TV session is incomplete.")
        }
        val saved = JSONObject(session.toString())
            .put("expires_at", System.currentTimeMillis() / 1000L + session.optLong("expires_in", 3600L))
        SecureSession.write(context, saved)
        accountFromUser(user)
    }

    suspend fun restore(context: Context): TvAccount? = withContext(Dispatchers.IO) {
        var session = SecureSession.read(context) ?: return@withContext null
        var access = session.optString("access_token")
        val expiry = session.optLong("expires_at")
        if (access.isBlank() || expiry <= System.currentTimeMillis() / 1000L + 90L) {
            val refresh = session.optString("refresh_token")
            if (refresh.isBlank()) {
                SecureSession.clear(context)
                return@withContext null
            }
            val refreshed = request("/auth/v1/token?grant_type=refresh_token",
                JSONObject().put("refresh_token", refresh))
            session = JSONObject(refreshed.toString())
                .put("expires_at", System.currentTimeMillis() / 1000L + refreshed.optLong("expires_in", 3600L))
            SecureSession.write(context, session)
            access = session.optString("access_token")
        }
        val user = request("/auth/v1/user", token = access)
        session.put("user", user)
        SecureSession.write(context, session)
        accountFromUser(user)
    }

    fun cachedAccount(context: Context): TvAccount? {
        val session = SecureSession.read(context) ?: return null
        val user = session.optJSONObject("user") ?: return null
        return accountFromUser(user)
    }

    fun logout(context: Context) = SecureSession.clear(context)

    private fun accountFromUser(user: JSONObject): TvAccount {
        val metadata = user.optJSONObject("user_metadata") ?: JSONObject()
        val email = user.optString("email")
        val display = metadata.optString("username").ifBlank {
            metadata.optString("full_name").ifBlank { email.substringBefore("@").ifBlank { "FLIXORA User" } }
        }
        return TvAccount(user.optString("id"), email, display, metadata.optString("avatar_url"))
    }

    private class TvAuthException(val status: Int, message: String) : IllegalStateException(message)

    private object SecureSession {
        private const val ALIAS = "flixora_tv_session_key"
        @Synchronized fun write(context: Context, value: JSONObject) {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key())
            val encrypted = cipher.doFinal(value.toString().toByteArray(Charsets.UTF_8))
            val combined = cipher.iv + encrypted
            context.getSharedPreferences(SESSION_PREFS, Context.MODE_PRIVATE).edit()
                .putString(SESSION_KEY, Base64.encodeToString(combined, Base64.NO_WRAP)).apply()
        }
        @Synchronized fun read(context: Context): JSONObject? {
            val encoded = context.getSharedPreferences(SESSION_PREFS, Context.MODE_PRIVATE)
                .getString(SESSION_KEY, null) ?: return null
            return runCatching {
                val bytes = Base64.decode(encoded, Base64.NO_WRAP)
                require(bytes.size > 12)
                val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, bytes.copyOfRange(0, 12)))
                JSONObject(String(cipher.doFinal(bytes.copyOfRange(12, bytes.size)), Charsets.UTF_8))
            }.getOrNull()
        }
        @Synchronized fun clear(context: Context) {
            context.getSharedPreferences(SESSION_PREFS, Context.MODE_PRIVATE).edit().clear().apply()
        }
        private fun key(): SecretKey {
            val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
            (store.getKey(ALIAS, null) as? SecretKey)?.let { return it }
            val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
            generator.init(KeyGenParameterSpec.Builder(ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true).build())
            return generator.generateKey()
        }
    }
}
