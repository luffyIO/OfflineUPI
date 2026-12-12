package com.offlineupi.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import com.offlineupi.data.CommandAction
import com.offlineupi.data.ParsedCommand
import com.offlineupi.data.VoiceCommand
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.*
import java.util.regex.Pattern

class VoiceCommandProcessor(private val context: Context) {
    
    private var speechRecognizer: SpeechRecognizer? = null
    private var textToSpeech: TextToSpeech? = null
    private var isListening = false
    
    private val _commandState = MutableStateFlow<VoiceCommandState>(VoiceCommandState.Idle)
    val commandState: StateFlow<VoiceCommandState> = _commandState
    
    private val amountPatterns = listOf(
        Pattern.compile("(\\d+(?:\\.\\d{1,2})?)\\s*(?:rupees?|rs?|₹)", Pattern.CASE_INSENSITIVE),
        Pattern.compile("(?:pay|send|transfer)\\s+(\\d+(?:\\.\\d{1,2})?)", Pattern.CASE_INSENSITIVE),
        Pattern.compile("(\\d+(?:\\.\\d{1,2})?)\\s*(?:hundred|thousand|lakh|crore)", Pattern.CASE_INSENSITIVE)
    )
    
    private val hindiNumbers = mapOf(
        "एक" to 1, "दो" to 2, "तीन" to 3, "चार" to 4, "पांच" to 5,
        "छह" to 6, "सात" to 7, "आठ" to 8, "नौ" to 9, "दस" to 10,
        "पचास" to 50, "सौ" to 100, "हजार" to 1000, "लाख" to 100000
    )
    
    init {
        initializeTextToSpeech()
    }
    
    private fun initializeTextToSpeech() {
        textToSpeech = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                textToSpeech?.language = Locale.getDefault()
            }
        }
    }
    
    fun startListening(language: String = "en-IN") {
        if (isListening) return
        
        _commandState.value = VoiceCommandState.Listening
        
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
            setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    _commandState.value = VoiceCommandState.Listening
                    speak("I'm listening. Please speak your command.")
                }
                
                override fun onBeginningOfSpeech() {}
                
                override fun onRmsChanged(rmsdB: Float) {}
                
                override fun onBufferReceived(buffer: ByteArray?) {}
                
                override fun onEndOfSpeech() {
                    _commandState.value = VoiceCommandState.Processing
                }
                
                override fun onError(error: Int) {
                    val errorMsg = when (error) {
                        SpeechRecognizer.ERROR_AUDIO -> "Audio error"
                        SpeechRecognizer.ERROR_CLIENT -> "Client error"
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Permission denied"
                        SpeechRecognizer.ERROR_NETWORK -> "Network error"
                        SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network timeout"
                        SpeechRecognizer.ERROR_NO_MATCH -> "No speech match"
                        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Recognizer busy"
                        SpeechRecognizer.ERROR_SERVER -> "Server error"
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech detected"
                        else -> "Unknown error"
                    }
                    _commandState.value = VoiceCommandState.Error(errorMsg)
                    speak("Sorry, I didn't catch that. Please try again.")
                }
                
                override fun onResults(results: Bundle?) {
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    if (!matches.isNullOrEmpty()) {
                        val bestMatch = matches[0]
                        processCommand(bestMatch)
                    } else {
                        _commandState.value = VoiceCommandState.Error("No speech recognized")
                    }
                }
                
                override fun onPartialResults(partialResults: Bundle?) {}
                
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
        }
        
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, language)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        }
        
        speechRecognizer?.startListening(intent)
        isListening = true
    }
    
    fun stopListening() {
        speechRecognizer?.stopListening()
        speechRecognizer?.destroy()
        speechRecognizer = null
        isListening = false
        _commandState.value = VoiceCommandState.Idle
    }
    
    private fun processCommand(speechText: String) {
        val parsedCommand = parseCommand(speechText)
        
        val voiceCommand = VoiceCommand(
            rawText = speechText,
            parsedCommand = parsedCommand,
            confidence = 0.85f
        )
        
        when (parsedCommand.action) {
            CommandAction.SEND_MONEY -> {
                if (parsedCommand.amount != null && parsedCommand.recipient != null) {
                    _commandState.value = VoiceCommandState.Confirming(voiceCommand)
                    speak("I understood: Send ${parsedCommand.amount} rupees to ${parsedCommand.recipient}. Say confirm to proceed or cancel to abort.")
                } else {
                    _commandState.value = VoiceCommandState.AwaitingDetails(voiceCommand, "missing_amount_or_recipient")
                    speak("I need more information. Please specify the amount and recipient.")
                }
            }
            
            CommandAction.CHECK_BALANCE -> {
                _commandState.value = VoiceCommandState.Success(voiceCommand)
                speak("Checking your balance via USSD.")
            }
            
            CommandAction.REQUEST_MONEY -> {
                _commandState.value = VoiceCommandState.Confirming(voiceCommand)
                speak("Requesting ${parsedCommand.amount} rupees from ${parsedCommand.recipient}. Confirm?")
            }
            
            CommandAction.EMERGENCY_PAYMENT -> {
                _commandState.value = VoiceCommandState.Confirming(voiceCommand)
                speak("Emergency payment mode activated. Sending ${parsedCommand.amount} rupees immediately. Confirm?")
            }
            
            else -> {
                _commandState.value = VoiceCommandState.Error("Command not recognized")
                speak("I didn't understand that command. You can say: Send money, Check balance, or Emergency payment.")
            }
        }
    }
    
    private fun parseCommand(text: String): ParsedCommand {
        val lowerText = text.lowercase()
        
        // Detect action
        val action = when {
            lowerText.contains("send") || lowerText.contains("pay") || 
            lowerText.contains("transfer") || lowerText.contains("दो") || 
            lowerText.contains("भेजो") -> CommandAction.SEND_MONEY
            
            lowerText.contains("balance") || lowerText.contains("check") ||
            lowerText.contains("बैलेंस") || lowerText.contains("चेक") -> CommandAction.CHECK_BALANCE
            
            lowerText.contains("request") || lowerText.contains("ask") ||
            lowerText.contains("मांगो") -> CommandAction.REQUEST_MONEY
            
            lowerText.contains("history") || lowerText.contains("transactions") -> CommandAction.SHOW_HISTORY
            
            lowerText.contains("analytics") || lowerText.contains("spending") ||
            lowerText.contains("report") -> CommandAction.SHOW_ANALYTICS
            
            lowerText.contains("emergency") || lowerText.contains("urgent") ||
            lowerText.contains(" emergency ") -> CommandAction.EMERGENCY_PAYMENT
            
            else -> CommandAction.UNKNOWN
        }
        
        // Extract amount
        val amount = extractAmount(text)
        
        // Extract recipient
        val recipient = extractRecipient(text)
        
        // Extract remarks
        val remarks = extractRemarks(text)
        
        return ParsedCommand(
            action = action,
            amount = amount,
            recipient = recipient,
            remarks = remarks
        )
    }
    
    private fun extractAmount(text: String): Double? {
        // Try English patterns
        for (pattern in amountPatterns) {
            val matcher = pattern.matcher(text)
            if (matcher.find()) {
                val amountStr = matcher.group(1)
                return amountStr?.toDoubleOrNull()
            }
        }
        
        // Try Hindi numbers
        var totalAmount = 0.0
        val words = text.split(" ")
        for (word in words) {
            val num = hindiNumbers[word]
            if (num != null) {
                totalAmount += num
            }
        }
        
        return if (totalAmount > 0) totalAmount else null
    }
    
    private fun extractRecipient(text: String): String? {
        // Common patterns
        val patterns = listOf(
            Pattern.compile("to\\s+(\\w+)", Pattern.CASE_INSENSITIVE),
            Pattern.compile("for\\s+(\\w+)", Pattern.CASE_INSENSITIVE),
            Pattern.compile("@([\\w.]+)", Pattern.CASE_INSENSITIVE),
            Pattern.compile("(?:mom|dad|mother|father|brother|sister|friend)", Pattern.CASE_INSENSITIVE)
        )
        
        for (pattern in patterns) {
            val matcher = pattern.matcher(text)
            if (matcher.find()) {
                return matcher.group()
            }
        }
        
        return null
    }
    
    private fun extractRemarks(text: String): String? {
        val remarkPatterns = listOf(
            Pattern.compile("for\\s+(.+)", Pattern.CASE_INSENSITIVE),
            Pattern.compile("(?:remark|note|purpose)\\s*(?::|is)?\\s*(.+)", Pattern.CASE_INSENSITIVE)
        )
        
        for (pattern in remarkPatterns) {
            val matcher = pattern.matcher(text)
            if (matcher.find()) {
                return matcher.group(1)?.trim()
            }
        }
        
        return null
    }
    
    fun speak(text: String) {
        if (textToSpeech?.isSpeaking == true) {
            textToSpeech?.stop()
        }
        textToSpeech?.speak(text, TextToSpeech.QUEUE_FLUSH, null, null)
    }
    
    fun confirmCommand() {
        val currentState = _commandState.value
        if (currentState is VoiceCommandState.Confirming) {
            _commandState.value = VoiceCommandState.Success(
                currentState.command.copy(isExecuted = true)
            )
            speak("Command confirmed and executed.")
        }
    }
    
    fun cancelCommand() {
        _commandState.value = VoiceCommandState.Idle
        speak("Command cancelled.")
    }
    
    fun destroy() {
        stopListening()
        textToSpeech?.stop()
        textToSpeech?.shutdown()
    }
}

sealed class VoiceCommandState {
    object Idle : VoiceCommandState()
    object Listening : VoiceCommandState()
    object Processing : VoiceCommandState()
    data class Confirming(val command: VoiceCommand) : VoiceCommandState()
    data class AwaitingDetails(val command: VoiceCommand, val missingField: String) : VoiceCommandState()
    data class Success(val command: VoiceCommand) : VoiceCommandState()
    data class Error(val message: String) : VoiceCommandState()
}