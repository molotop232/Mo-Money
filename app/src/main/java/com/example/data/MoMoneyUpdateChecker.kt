package com.example.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.BuildConfig
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.CacheControl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class RemoteVersionManifest(
    val version: String = "1.0.0",
    val versionCode: Int = 1,
    val schemaVersion: Int = MoMoneyStateMigration.CURRENT_SCHEMA_VERSION,
    val buildDate: String = "",
    val notes: String = "",
    val androidDownloadUrl: String = "",
    val pcCompanionVersion: String = "1.0.0"
)

sealed interface UpdateCheckResult {
    data object Idle : UpdateCheckResult
    data object Checking : UpdateCheckResult
    data class NoManifestConfigured(
        val localVersion: String,
        val localCode: Int
    ) : UpdateCheckResult

    data class UpToDate(
        val localVersion: String,
        val localCode: Int,
        val buildDate: String
    ) : UpdateCheckResult

    data class UpdateAvailable(
        val localVersion: String,
        val manifest: RemoteVersionManifest
    ) : UpdateCheckResult

    data class Error(val message: String) : UpdateCheckResult
}

/**
 * Checks a hosted version.json manifest to detect newer Mo Money releases.
 * Keeps updates Play-Policy compliant by opening the store or release page via browser
 * instead of executing external binaries at runtime.
 */
object MoMoneyUpdateChecker {
    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .build()
    }

    private val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    private val manifestAdapter by lazy { moshi.adapter(RemoteVersionManifest::class.java) }

    fun currentVersionName(): String = BuildConfig.VERSION_NAME
    fun currentVersionCode(): Int = BuildConfig.VERSION_CODE
    fun apkDisplayFileName(version: String): String = "Mo-Money-v${version.removePrefix("v")}.apk"

    suspend fun checkForUpdates(manifestUrl: String): UpdateCheckResult = withContext(Dispatchers.IO) {
        val trimmed = manifestUrl.trim()
        val localName = currentVersionName()
        val localCode = currentVersionCode()
        if (trimmed.isBlank()) {
            return@withContext UpdateCheckResult.NoManifestConfigured(localName, localCode)
        }
        if (!trimmed.startsWith("https://") && !trimmed.startsWith("http://")) {
            return@withContext UpdateCheckResult.Error("La URL de version.json debe empezar con https://")
        }

        return@withContext try {
            val sep = if (trimmed.contains("?")) "&" else "?"
            val cacheBustedUrl = "$trimmed${sep}t=${System.currentTimeMillis()}"
            val request = Request.Builder()
                .url(cacheBustedUrl)
                .cacheControl(CacheControl.FORCE_NETWORK)
                .header("Accept", "application/json")
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext UpdateCheckResult.Error("No se pudo consultar (${response.code})")
                }
                val body = response.body?.string().orEmpty()
                val manifest = manifestAdapter.fromJson(body)
                    ?: return@withContext UpdateCheckResult.Error("Formato de version.json inválido")

                val newerByCode = manifest.versionCode > localCode
                val newerBySemver = compareSemver(manifest.version, localName) > 0
                if (newerByCode || newerBySemver) {
                    UpdateCheckResult.UpdateAvailable(localName, manifest)
                } else {
                    UpdateCheckResult.UpToDate(localName, localCode, manifest.buildDate)
                }
            }
        } catch (_: Exception) {
            UpdateCheckResult.Error("Sin conexión o servidor de versiones no disponible")
        }
    }

    fun openDownloadUrl(context: Context, url: String): Boolean {
        val trimmed = url.trim()
        if (!trimmed.startsWith("https://") && !trimmed.startsWith("http://")) return false
        return try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(trimmed)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun compareSemver(a: String, b: String): Int {
        val pa = a.removePrefix("v").split(".").map { it.toIntOrNull() ?: 0 }
        val pb = b.removePrefix("v").split(".").map { it.toIntOrNull() ?: 0 }
        val len = maxOf(pa.size, pb.size)
        for (i in 0 until len) {
            val va = pa.getOrElse(i) { 0 }
            val vb = pb.getOrElse(i) { 0 }
            if (va != vb) return va.compareTo(vb)
        }
        return 0
    }
}
