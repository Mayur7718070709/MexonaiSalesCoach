package com.salescoach.app.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import okhttp3.OkHttpClient

/**
 * Base URL notes:
 * - Android emulator talking to a backend on the same dev machine: http://10.0.2.2:8000/
 * - Physical device on the same Wi-Fi as your dev machine: http://<your-machine-lan-ip>:8000/
 * - Production: https://<your-vps-domain>/
 * Swap this per README instructions before building each variant.
 */
private const val BASE_URL = "http://10.0.2.2:8000/"

object NetworkModule {
    val apiService: ApiService by lazy {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }
        val client = OkHttpClient.Builder()
            .addInterceptor(logging)
            .build()

        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
    }
}

private val Context.dataStore by preferencesDataStore(name = "auth_prefs")
private val TOKEN_KEY = stringPreferencesKey("access_token")

class AuthTokenStore(private val context: Context) {
    val tokenFlow: Flow<String?> = context.dataStore.data.map { it[TOKEN_KEY] }

    suspend fun saveToken(token: String) {
        context.dataStore.edit { it[TOKEN_KEY] = token }
    }

    suspend fun clearToken() {
        context.dataStore.edit { it.remove(TOKEN_KEY) }
    }
}
