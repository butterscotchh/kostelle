package org.umn.utsmap.data.remote

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.serializer.KotlinXSerializer
import io.github.jan.supabase.storage.Storage
import io.ktor.client.engine.okhttp.OkHttp
import kotlinx.serialization.json.Json
import org.umn.utsmap.BuildConfig
import java.util.concurrent.TimeUnit
import kotlin.time.Duration.Companion.seconds

object SupabaseConfig {
    const val STORAGE_BUCKET = "kostella-media"

    val supabaseUrl: String
        get() = BuildConfig.SUPABASE_URL.trim()

    val supabaseAnonKey: String
        get() = BuildConfig.SUPABASE_ANON_KEY.trim()

    val isConfigured: Boolean
        get() = isValidConfig(supabaseUrl, supabaseAnonKey)

    val jsonConfig: Json by lazy {
        Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
            isLenient = true
        }
    }

    val clientOrNull: SupabaseClient? by lazy {
        if (!isConfigured) {
            null
        } else {
            runCatching {
                createSupabaseClient(
                    supabaseUrl = supabaseUrl,
                    supabaseKey = supabaseAnonKey
                ) {
                    defaultSerializer = KotlinXSerializer(jsonConfig)
                    requestTimeout = 30.seconds
                    httpEngine = OkHttp.create {
                        config {
                            retryOnConnectionFailure(true)
                            connectTimeout(20, TimeUnit.SECONDS)
                            readTimeout(30, TimeUnit.SECONDS)
                            writeTimeout(30, TimeUnit.SECONDS)
                        }
                    }
                    install(Auth) {
                        autoLoadFromStorage = true
                        alwaysAutoRefresh = true
                    }
                    install(Postgrest)
                    install(Storage)
                }
            }.getOrNull()
        }
    }

    internal fun isValidConfig(url: String, anonKey: String): Boolean {
        val cleanUrl = url.trim()
        val cleanKey = anonKey.trim()
        return cleanUrl.startsWith("https://") &&
            !cleanUrl.contains("your-project", ignoreCase = true) &&
            cleanKey.isNotEmpty() &&
            !cleanKey.contains("your_supabase", ignoreCase = true)
    }
}
