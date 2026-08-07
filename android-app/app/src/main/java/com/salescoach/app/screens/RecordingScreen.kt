package com.salescoach.app.screens

import android.media.MediaRecorder
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.work.*
import com.salescoach.app.workers.UploadCallWorker
import kotlinx.coroutines.delay
import java.io.File
import java.util.UUID
import java.util.concurrent.TimeUnit

/**
 * Screen 3 — Recording Screen. Per SRD: Timer, Stop Button.
 * Implements Feature 1 (Call Recording) using Android's MediaRecorder API,
 * per the SRD's specified tech: "Android MediaRecorder API (Free)".
 *
 * NOTE: RECORD_AUDIO runtime permission must already be granted before
 * this screen is shown — handle the permission request at the Home screen
 * or app entry point using ActivityResultContracts.RequestPermission().
 */
@Composable
fun RecordingScreen(onRecordingComplete: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var elapsedSeconds by remember { mutableStateOf(0) }
    var isRecording by remember { mutableStateOf(false) }
    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var outputFile by remember { mutableStateOf<File?>(null) }
    val callId = remember { UUID.randomUUID().toString() }

    // Consent notice per SRD: "Record the salesperson's conversation with the
    // customer for later analysis" — user must acknowledge before recording starts.
    var consentGiven by remember { mutableStateOf(false) }

    LaunchedEffect(isRecording) {
        while (isRecording) {
            delay(1000)
            elapsedSeconds += 1
        }
    }

    fun startRecording() {
        val file = File(context.getExternalFilesDir(null), "meeting_$callId.mp3")
        outputFile = file
        recorder = MediaRecorder().apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setOutputFile(file.absolutePath)
            prepare()
            start()
        }
        isRecording = true
    }

    fun stopRecordingAndUpload() {
        recorder?.apply {
            stop()
            release()
        }
        recorder = null
        isRecording = false

        outputFile?.let { file ->
            val uploadRequest = OneTimeWorkRequestBuilder<UploadCallWorker>()
                .setInputData(workDataOf("audio_path" to file.absolutePath))
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build()
                )
                .setBackoffCriteria(
                    BackoffPolicy.EXPONENTIAL,
                    WorkRequest.MIN_BACKOFF_MILLIS,
                    TimeUnit.MILLISECONDS,
                )
                .build()
            WorkManager.getInstance(context).enqueue(uploadRequest)
        }

        onRecordingComplete()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (!consentGiven) {
            Text(
                "This call will be recorded for coaching analysis. " +
                    "Make sure the customer has consented before continuing.",
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(onClick = { consentGiven = true; startRecording() }) {
                Text("I confirm consent — Start Recording")
            }
        } else {
            val minutes = elapsedSeconds / 60
            val seconds = elapsedSeconds % 60
            Text(
                String.format("%02d:%02d", minutes, seconds),
                style = MaterialTheme.typography.displayLarge,
            )
            Spacer(modifier = Modifier.height(32.dp))
            Button(onClick = { stopRecordingAndUpload() }) {
                Text("Stop")
            }
        }
    }
}
