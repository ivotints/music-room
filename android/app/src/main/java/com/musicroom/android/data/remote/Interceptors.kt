package com.musicroom.android.data.remote

import android.content.Context
import android.os.Build
import com.musicroom.android.data.local.SettingsStore
import com.musicroom.android.data.local.TokenStore
import java.io.IOException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.Response

class BaseUrlInterceptor(private val settings: SettingsStore) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val base = runBlocking { settings.backendUrl.first() }.toHttpUrlOrNull()
            ?: throw IOException("Неверный Backend URL")
        val url = chain.request().url.newBuilder()
            .scheme(base.scheme).host(base.host).port(base.port).build()
        return chain.proceed(chain.request().newBuilder().url(url).build())
    }
}

class HeadersInterceptor(context: Context) : Interceptor {
    private val device = "${Build.MANUFACTURER} ${Build.MODEL}"
        .filter { it in ' '..'~' }.take(128)
    private val version = context.packageManager
        .getPackageInfo(context.packageName, 0).versionName.orEmpty()

    override fun intercept(chain: Interceptor.Chain): Response =
        chain.proceed(
            chain.request().newBuilder()
                .header("X-Platform", "Android")
                .header("X-Device", device)
                .header("X-App-Version", version)
                .build()
        )
}

private val publicPaths = listOf(
    "register", "verify-email", "resend-verification", "login", "refresh",
    "logout", "forgot-password", "reset-password", "google"
).map { "/api/v1/auth/$it" } + "/api/v1/health"

class JwtInterceptor(private val tokens: TokenStore) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        if (request.url.encodedPath in publicPaths) return chain.proceed(request)
        val token = runBlocking { tokens.accessToken() } ?: return chain.proceed(request)
        return chain.proceed(
            request.newBuilder().header("Authorization", "Bearer $token").build()
        )
    }
}
