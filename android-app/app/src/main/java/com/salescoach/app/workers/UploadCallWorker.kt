package com.salescoach.app.workers

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.salescoach.app.data.AuthTokenStore
import com.salescoach.app.data.NetworkModule
import kotlinx.coroutines.flow.first
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File

/**
 * Feature 1 — Call Recording: background upload with retry, per the SRD flow
 * "The recording is sent for speech-to-text processing."
 *
 * Enqueue with WorkManager after Stop Recording is tapped, e.g.:
 *   val request = OneTimeWorkRequestBuilder<UploadCallWorker>()
 *       .setInputData(workDataOf("audio_path" to file.absolutePath))
 *       .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
 *       .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
 *       .build()
 *   WorkManager.getInstance(context).enqueue(request)
 */
class UploadCallWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val audioPath = inputData.getString("audio_path") ?: return Result.failure()
        val file = File(audioPath)
        if (!file.exists()) return Result.failure()

        val tokenStore = AuthTokenStore(applicationContext)
        val token = tokenStore.tokenFlow.first() ?: return Result.retry()

        return try {
            val requestFile = file.asRequestBody("audio/mpeg".toMediaTypeOrNull())
            val body = MultipartBody.Part.createFormData("file", file.name, requestFile)

            val response = NetworkModule.apiService.uploadCall("Bearer $token", body)
            if (response.isSuccessful) {
                val callId = response.body()?.call_id
                // Immediately trigger analysis once upload succeeds.
                if (callId != null) {
                    NetworkModule.apiService.analyzeCall("Bearer $token", callId)
                }
                Result.success()
            } else {
                Result.retry()
            }
        } catch (e: Exception) {
            Result.retry()
        }
    }
}
