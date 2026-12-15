package com.v.monee.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.v.monee.ui.kit.*
import com.v.monee.voice.VoiceCommandProcessor
import com.v.monee.voice.VoiceCommandState
import com.v.monee.data.CommandAction
import kotlinx.coroutines.launch

/**
 * Voice commands screen — speak to send money, check balance, or view history.
 * Uses Android's SpeechRecognizer + TextToSpeech. Runs fully on-device; no internet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceCommandsScreen(
    onBackClick: () -> Unit,
    onCheckBalance: () -> Unit,
    onSendMoney: (upiId: String, amount: Double, remarks: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var voiceProcessor by remember { mutableStateOf<VoiceCommandProcessor?>(null) }
    var isListening by remember { mutableStateOf(false) }
    var state by remember { mutableStateOf<VoiceCommandState>(VoiceCommandState.Idle) }
    var permissionGranted by remember { mutableStateOf(false) }

    val recordLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        permissionGranted = granted
        if (granted && voiceProcessor == null) {
            voiceProcessor = VoiceCommandProcessor(context)
        }
    }

    // Initialize processor once permission granted
    if (!permissionGranted && voiceProcessor == null) {
        recordLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }

    // Observe state changes
    LaunchedEffect(voiceProcessor) {
        voiceProcessor?.commandState?.collect { newState ->
            state = newState
            when {
                newState is VoiceCommandState.Listening -> isListening = true
                newState is VoiceCommandState.Idle -> isListening = false
                newState is VoiceCommandState.Success -> isListening = false
                newState is VoiceCommandState.Error -> isListening = false
                else -> isListening = true
            }
        }
    }

    fun toggleListening() {
        if (isListening) {
            voiceProcessor?.stopListening()
        } else {
            voiceProcessor?.startListening()
        }
    }

    fun handleConfirm() {
        val currentState = state
        if (currentState is VoiceCommandState.Confirming) {
            val cmd = currentState.command
            if (cmd.parsedCommand.action == CommandAction.SEND_MONEY) {
                val amount = cmd.parsedCommand.amount ?: 0.0
                val recipient = cmd.parsedCommand.recipient ?: ""
                val remarks = cmd.parsedCommand.remarks ?: ""
                voiceProcessor?.confirmCommand()
                onSendMoney(recipient, amount, remarks)
                Toast.makeText(context, "Voice payment confirmed: $amount to $recipient", Toast.LENGTH_SHORT).show()
            } else if (cmd.parsedCommand.action == CommandAction.CHECK_BALANCE) {
                voiceProcessor?.confirmCommand()
                onCheckBalance()
                Toast.makeText(context, "Checking balance via USSD", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun handleCancel() {
        voiceProcessor?.cancelCommand()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopAppBar(
            title = { Text("Voice commands", color = MaterialTheme.colorScheme.onBackground) },
            navigationIcon = {
                IconButton(onClick = onBackClick) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background,
                navigationIconContentColor = MaterialTheme.colorScheme.onBackground,
                titleContentColor = MaterialTheme.colorScheme.onBackground
            )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // Explainer
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Mic,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Speak to pay",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "Say things like 'Send 500 rupees to mom' or 'Check my balance'. Works offline via on-device speech.",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            if (!permissionGranted) {
                MoneeEmptyState(
                    icon = Icons.Filled.MicOff,
                    title = "Microphone permission needed",
                    description = "Allow Monee to use the microphone for voice commands.",
                    onPrimaryAction = {
                        recordLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    },
                    primaryActionLabel = "Grant permission",
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                // State indicator
                val currentState = state
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    isListening -> MaterialTheme.colorScheme.primary
                                    currentState is VoiceCommandState.Error -> MaterialTheme.colorScheme.error
                                    else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                                }
                            )
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = when {
                            isListening -> "Listening…"
                            currentState is VoiceCommandState.Processing -> "Processing…"
                            currentState is VoiceCommandState.Confirming -> "Waiting for confirmation"
                            currentState is VoiceCommandState.Error -> "Error: ${currentState.message}"
                            currentState is VoiceCommandState.Success -> "Command executed"
                            else -> "Tap the mic to speak"
                        },
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Big mic button
                Box(
                    modifier = Modifier
                        .size(120.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.sweepGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.secondary,
                                    MaterialTheme.colorScheme.primary
                                )
                            )
                        )
                        .clickable(onClick = { toggleListening() })
                ) {
                    Icon(
                        imageVector = if (isListening) Icons.Filled.Stop else Icons.Filled.Mic,
                        contentDescription = if (isListening) "Stop listening" else "Start listening",
                        tint = Color.White,
                        modifier = Modifier.size(48.dp)
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Confirm / Cancel buttons for confirming state
                if (currentState is VoiceCommandState.Confirming) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MoneePrimaryButton(
                            text = "Confirm",
                            onClick = { handleConfirm() },
                            modifier = Modifier.weight(1f).height(52.dp),
                            gradientColors = listOf(MaterialTheme.colorScheme.tertiary, MaterialTheme.colorScheme.secondary)
                        )
                        MoneeSecondaryButton(
                            text = "Cancel",
                            onClick = { handleCancel() },
                            modifier = Modifier.weight(1f).height(52.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Example commands
                Text(
                    text = "Try saying:",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                listOf(
                    "Send 500 rupees to mom",
                    "Check my balance",
                    "Pay 1000 to ravi@upi for dinner",
                    "Emergency payment 2000 to dad"
                ).forEach { cmd ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                voiceProcessor?.let { vp ->
                                    // processCommand is private, use reflection or just simulate
                                    Toast.makeText(context, "Say: $cmd", Toast.LENGTH_SHORT).show()
                                }
                            }
                            .padding(12.dp)
                            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = "\"$cmd\"",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.9f),
                            fontStyle = FontStyle.Italic
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }

                Spacer(modifier = Modifier.height(32.dp))

                // Cleanup on leave
                DisposableEffect(Unit) {
                    onDispose {
                        voiceProcessor?.destroy()
                    }
                }
            }
        }
    }
}
