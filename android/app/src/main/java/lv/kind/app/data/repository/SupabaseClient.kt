package lv.kind.app.data.repository

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

/**
 * Lightweight Supabase PostgREST / RPC client.
 * Active only when SUPABASE_URL and SUPABASE_ANON_KEY are provided via BuildConfig.
 * Never embeds hardcoded secrets in the repository.
 */
class SupabaseClient(
    private val baseUrl: String,
    private val anonKey: String
) {
    val isConfigured: Boolean
        get() = baseUrl.isNotBlank() && anonKey.isNotBlank()

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    suspend fun getTable(table: String, query: String = "select=*"): Result<String> =
        withContext(Dispatchers.IO) {
            if (!isConfigured) return@withContext Result.failure(IllegalStateException("Supabase not configured"))
            runCatching {
                val cleanBase = baseUrl.trimEnd('/')
                val req = Request.Builder()
                    .url("$cleanBase/rest/v1/$table?$query")
                    .addHeader("apikey", anonKey)
                    .addHeader("Authorization", "Bearer $anonKey")
                    .addHeader("Accept", "application/json")
                    .get()
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) error("HTTP ${resp.code}: ${resp.message}")
                    resp.body?.string() ?: "[]"
                }
            }
        }

    suspend fun callRpc(functionName: String, payloadJson: String): Result<String> =
        withContext(Dispatchers.IO) {
            if (!isConfigured) return@withContext Result.failure(IllegalStateException("Supabase not configured"))
            runCatching {
                val cleanBase = baseUrl.trimEnd('/')
                val req = Request.Builder()
                    .url("$cleanBase/rest/v1/rpc/$functionName")
                    .addHeader("apikey", anonKey)
                    .addHeader("Authorization", "Bearer $anonKey")
                    .addHeader("Content-Type", "application/json")
                    .post(payloadJson.toRequestBody(jsonMediaType))
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) error("HTTP ${resp.code}: ${resp.message}")
                    resp.body?.string() ?: "{}"
                }
            }
        }
}
