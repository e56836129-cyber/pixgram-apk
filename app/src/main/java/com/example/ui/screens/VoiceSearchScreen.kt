package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.ui.theme.PixgramTheme
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VoiceSearchScreen(
    onResult: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onDismiss)

    val context = LocalContext.current
    val palette = PixgramTheme.palette

    val speechAvailable = remember(context) {
        runCatching { SpeechRecognizer.isRecognitionAvailable(context) }.getOrDefault(false)
    }

    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        )
    }
    var isListening by remember { mutableStateOf(false) }
    var statusLabel by remember { mutableStateOf("Speak now") }
    var partialTranscript by remember { mutableStateOf("") }
    var recognizerSessionKey by remember { mutableStateOf(0) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasAudioPermission = granted
        if (granted) {
            recognizerSessionKey += 1
        } else {
            isListening = false
            statusLabel = context.getString(R.string.voice_permission_needed)
        }
    }

    LaunchedEffect(Unit) {
        if (!hasAudioPermission) {
            runCatching { permissionLauncher.launch(Manifest.permission.RECORD_AUDIO) }
        }
    }

    DisposableEffect(hasAudioPermission, speechAvailable, recognizerSessionKey) {
        var isDisposed = false
        if (!hasAudioPermission || !speechAvailable) {
            isListening = false
            statusLabel = if (!speechAvailable) {
                context.getString(R.string.voice_speak_now)
            } else {
                context.getString(R.string.voice_permission_needed)
            }
            return@DisposableEffect onDispose { isDisposed = true }
        }

        val recognizer = runCatching { SpeechRecognizer.createSpeechRecognizer(context) }.getOrNull()
        if (recognizer == null) {
            isListening = false
            statusLabel = "Tap mic or choose a voice prompt below."
            return@DisposableEffect onDispose { isDisposed = true }
        }
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                if (isDisposed) return
                isListening = true
                statusLabel = context.getString(R.string.voice_speak_now)
            }

            override fun onBeginningOfSpeech() {
                if (isDisposed) return
                statusLabel = context.getString(R.string.voice_listening)
            }

            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}

            override fun onEndOfSpeech() {
                if (isDisposed) return
                isListening = false
            }

            override fun onError(error: Int) {
                if (isDisposed) return
                isListening = false
                statusLabel = when (error) {
                    SpeechRecognizer.ERROR_AUDIO -> "Audio recording error. Tap mic to retry."
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                        context.getString(R.string.voice_permission_needed)
                    SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                        "Didn't catch that. Tap mic to try again."
                    else -> "Voice input unavailable right now. Tap mic to retry."
                }
            }

            override fun onResults(results: Bundle?) {
                if (isDisposed) return
                isListening = false
                val spoken = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                if (!spoken.isNullOrBlank()) {
                    onResult(spoken)
                } else {
                    statusLabel = "Didn't catch that. Tap mic to try again."
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                if (isDisposed) return
                val spoken = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                if (!spoken.isNullOrBlank()) {
                    partialTranscript = spoken
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }
        runCatching {
            recognizer.startListening(intent)
        }.onFailure {
            if (!isDisposed) {
                isListening = false
                statusLabel = "Tap mic or choose a voice prompt below."
            }
        }

        onDispose {
            isDisposed = true
            runCatching { recognizer.cancel() }
            runCatching { recognizer.destroy() }
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "voicePulse")
    val outerScale by pulseTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = if (isListening) 1.14f else 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "outerRingScale"
    )
    val innerScale by pulseTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = if (isListening) 1.07f else 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "innerRingScale"
    )

    val quickPrompts = remember {
        listOf("Amalfi Coast", "Tokyo neon", "Matcha Milan", "Studio Solis")
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = palette.canvas
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top-left Close button matching IMG_0771
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp)
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("voice_search_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.cd_close),
                        tint = palette.ink
                    )
                }
            }

            // "Speak now" header matching IMG_0771
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 32.dp, vertical = 28.dp)
            ) {
                Text(
                    text = if (partialTranscript.isNotBlank()) partialTranscript else statusLabel,
                    style = MaterialTheme.typography.headlineMedium.copy(fontSize = 26.sp),
                    color = palette.mutedInk
                )
            }

            if (!hasAudioPermission) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 32.dp)
                ) {
                    Button(
                        onClick = { runCatching { permissionLauncher.launch(Manifest.permission.RECORD_AUDIO) } },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.ink,
                            contentColor = palette.canvas
                        ),
                        modifier = Modifier.testTag("voice_allow_mic_button")
                    ) {
                        Text(stringResource(R.string.voice_allow_mic))
                    }
                }
            } else if (!speechAvailable) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.voice_unavailable),
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.mutedInk
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        quickPrompts.forEach { prompt ->
                            SuggestionChip(
                                onClick = { onResult(prompt) },
                                label = { Text(prompt) }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // Bottom Concentric Ripple Rings + Red Mic Button matching IMG_0771
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 44.dp),
                contentAlignment = Alignment.Center
            ) {
                // Outer light concentric circle
                Box(
                    modifier = Modifier
                        .size(230.dp)
                        .scale(outerScale)
                        .clip(CircleShape)
                        .background(palette.surfaceElevated.copy(alpha = 0.55f))
                )
                // Inner soft circle
                Box(
                    modifier = Modifier
                        .size(164.dp)
                        .scale(innerScale)
                        .clip(CircleShape)
                        .background(palette.surfaceElevated)
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.voice_try_saying),
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.mutedInk,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = stringResource(R.string.voice_sample_prompt),
                        style = MaterialTheme.typography.bodyLarge.copy(fontStyle = FontStyle.Italic),
                        color = palette.mutedInk,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onResult("Amalfi Coast") }
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .clip(CircleShape)
                            .background(palette.badgeRed)
                            .clickable {
                                if (!hasAudioPermission) {
                                    runCatching { permissionLauncher.launch(Manifest.permission.RECORD_AUDIO) }
                                } else {
                                    recognizerSessionKey += 1
                                }
                            }
                            .testTag("voice_mic_trigger_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Mic,
                            contentDescription = stringResource(R.string.cd_voice_search),
                            tint = palette.overlayText,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
            }
        }
    }
}
