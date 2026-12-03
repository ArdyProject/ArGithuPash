package com.argithupash.app.data.remote

import com.argithupash.app.data.local.TokenManager
import com.argithupash.app.data.model.CreateTreeEntry
import com.google.gson.GsonBuilder
import com.google.gson.JsonNull
import com.google.gson.JsonObject
import com.google.gson.JsonSerializer
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitClient {
    private const val BASE_URL = "https://api.github.com/"

    fun createService(tokenManager: TokenManager): GitHubApiService {
        val authInterceptor = Interceptor { chain ->
            val originalRequest = chain.request()
            val requestBuilder = originalRequest.newBuilder()
                .header("Accept", "application/vnd.github+json")
                .header("X-GitHub-Api-Version", "2022-11-28")

            if (originalRequest.header("Authorization") == null) {
                val token = tokenManager.getToken()
                if (!token.isNullOrBlank()) {
                    requestBuilder.header("Authorization", "Bearer $token")
                }
            }

            chain.proceed(requestBuilder.build())
        }

        val loggingInterceptor = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }

        val okHttpClient = OkHttpClient.Builder()
            .addInterceptor(authInterceptor)
            .addInterceptor(loggingInterceptor)
            .connectTimeout(25, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .writeTimeout(45, TimeUnit.SECONDS)
            .build()

        // Custom serializer ensures "sha": null is explicitly included in JSON when deleting files
        val treeEntrySerializer = JsonSerializer<CreateTreeEntry> { src, _, _ ->
            JsonObject().apply {
                addProperty("path", src.path)
                addProperty("mode", src.mode)
                addProperty("type", src.type)
                if (src.sha != null) {
                    addProperty("sha", src.sha)
                } else {
                    add("sha", JsonNull.INSTANCE)
                }
            }
        }

        val gson = GsonBuilder()
            .registerTypeAdapter(CreateTreeEntry::class.java, treeEntrySerializer)
            .create()

        return Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
            .create(GitHubApiService::class.java)
    }

    /**
     * Resolves GitHub's 302 redirect for artifact zip download into a pre-signed CDN URL
     * so Android DownloadManager can download it reliably without header stripping issues.
     */
    fun resolveArtifactRedirectUrl(archiveDownloadUrl: String, token: String): String {
        return try {
            val noRedirectClient = OkHttpClient.Builder()
                .followRedirects(false)
                .followSslRedirects(false)
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(15, TimeUnit.SECONDS)
                .build()

            val request = Request.Builder()
                .url(archiveDownloadUrl)
                .header("Accept", "application/vnd.github+json")
                .header("Authorization", "Bearer $token")
                .build()

            noRedirectClient.newCall(request).execute().use { response ->
                val location = response.header("Location")
                if (response.code in 300..399 && !location.isNullOrBlank()) {
                    location
                } else {
                    archiveDownloadUrl
                }
            }
        } catch (_: Exception) {
            archiveDownloadUrl
        }
    }
}
