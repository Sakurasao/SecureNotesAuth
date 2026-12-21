package com.example.securenotesauth.data

import com.example.securenotesauth.security.TokenManager
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

object RetrofitClient {
    private const val BASE_URL = "http://100.97.132.103:8088/server_auth_php/"
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val type = "application/json".toMediaType()

    // Access token habis (401) -> tukar refresh token, lalu ulangi request sekali
    private fun refresher(tm: TokenManager) = Authenticator { _, response ->
        val old = tm.getRefresh()
        if (old == null || response.priorResponse != null) return@Authenticator null
        val body = json.encodeToString(RefreshBody(old)).toRequestBody(type)
        OkHttpClient().newCall(Request.Builder().url(BASE_URL + "refresh").post(body).build()).execute().use {
            if (!it.isSuccessful) return@Authenticator null
            val s = json.decodeFromString<Session>(it.body!!.string())
            tm.saveToken(s.access)
            tm.saveRefresh(s.refresh)
            response.request.newBuilder().header("Authorization", "Bearer ${s.access}").build()
        }
    }

    fun createApi(tm: TokenManager): Api = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(OkHttpClient.Builder().addInterceptor(AuthInterceptor(tm)).authenticator(refresher(tm)).build())
        .addConverterFactory(json.asConverterFactory(type))
        .build()
        .create(Api::class.java)
}
