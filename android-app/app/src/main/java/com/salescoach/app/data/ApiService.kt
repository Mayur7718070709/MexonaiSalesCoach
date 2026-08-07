package com.salescoach.app.data

import okhttp3.MultipartBody
import retrofit2.Response
import retrofit2.http.*

interface ApiService {

    @POST("auth/login")
    suspend fun login(@Body request: LoginRequest): Response<TokenResponse>

    @Multipart
    @POST("calls/upload")
    suspend fun uploadCall(
        @Header("Authorization") token: String,
        @Part file: MultipartBody.Part,
    ): Response<UploadResponse>

    @GET("calls")
    suspend fun listCalls(@Header("Authorization") token: String): Response<List<CallSummary>>

    @GET("calls/{callId}")
    suspend fun getCall(
        @Header("Authorization") token: String,
        @Path("callId") callId: String,
    ): Response<CallDetail>

    @POST("calls/{callId}/analyze")
    suspend fun analyzeCall(
        @Header("Authorization") token: String,
        @Path("callId") callId: String,
    ): Response<CallDetail>

    @GET("dashboard/summary")
    suspend fun getDashboardSummary(
        @Header("Authorization") token: String,
    ): Response<DashboardSummary>
}
