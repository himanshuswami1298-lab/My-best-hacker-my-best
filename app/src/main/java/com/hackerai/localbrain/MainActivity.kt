package com.hackerai.localbrain

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.widget.*
import android.content.Intent
import android.provider.Settings
import android.net.Uri
import android.graphics.Color
import android.Manifest
import android.content.pm.PackageManager
import android.speech.SpeechRecognizer
import android.speech.RecognizerIntent
import android.speech.RecognitionListener
import android.speech.tts.TextToSpeech
import android.os.Build
import java.util.Locale

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private external fun nativeLoadModel(path: String): Boolean
    private external fun nativeIsModelLoaded(): Boolean
    private external fun nativeGenerate(prompt: String): String
    init { System.loadLibrary("hackerai") }
    private lateinit var transcript: TextView
    private lateinit var speaker: TextToSpeech
    private var recognizer: SpeechRecognizer? = null
    private var modelUri: Uri? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        speaker = TextToSpeech(this, this)

        window.statusBarColor = Color.rgb(3, 12, 28)
        window.navigationBarColor = Color.rgb(3, 12, 28)

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20, 24, 20, 16)
            setBackgroundColor(Color.rgb(3, 12, 28))
        }

        val title = TextView(this).apply {
            text = "H A C K E R   A I\nPERSONAL ASSISTANT"
            textSize = 22f
            setTextColor(Color.rgb(76, 210, 255))
            gravity = Gravity.CENTER
        }
        page.addView(title)

        val enable = Button(this).apply {
            text = "ENABLE TOUCH CONTROL"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        }
        page.addView(enable)

        transcript = TextView(this).apply {
            text = "HACKER AI तैयार है।\n\nकमांड:\nback | home | scroll\ntap 300 500\nswipe 300 800 300 200\ntype Hello\nopen chrome\nopen youtube\nopen settings\n\nमाइक बटन से बोलकर कमांड दो।"
            textSize = 15f
            setTextColor(Color.WHITE)
            setPadding(14, 14, 14, 14)
            setBackgroundColor(Color.rgb(8, 27, 48))
        }

        val scrollView = ScrollView(this)
        scrollView.addView(transcript)
        page.addView(scrollView, LinearLayout.LayoutParams(-1, 0, 1f))

        val choose = Button(this).apply {
            text = "CHOOSE GGUF MODEL"
            setOnClickListener {
                val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = "*/*"
                }
                startActivityForResult(intent, 41)
            }
        }
        page.addView(choose)

        val input = EditText(this).apply {
            hint = "कमांड लिखो..."
            setHintTextColor(Color.LTGRAY)
            setTextColor(Color.WHITE)
        }
        page.addView(input)

        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        val send = Button(this).apply {
            text = "EXECUTE"
            setOnClickListener {
                val command = input.text.toString().trim()
                if (command.isNotEmpty()) {
                    executeCommand(command)
                    input.setText("")
                }
            }
        }
        controls.addView(send, LinearLayout.LayoutParams(0, -2, 1f))

        val mic = Button(this).apply {
            text = "🎤 SPEAK"
            setOnClickListener { startVoiceInput() }
        }
        controls.addView(mic, LinearLayout.LayoutParams(0, -2, 1f))
        page.addView(controls)

        setContentView(page)
    }

    private fun startVoiceInput() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            say("इस फोन में Speech Recognition उपलब्ध नहीं है।")
            return
        }

        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 52)
            return
        }

        recognizer?.destroy()
        recognizer = SpeechRecognizer.createSpeechRecognizer(this)

        recognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: android.os.Bundle?) {
                transcript.append("\n\nHACKER AI: सुन रहा हूँ...")
            }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {
                transcript.append("\nHACKER AI: आवाज़ मिली, समझ रहा हूँ...")
            }
            override fun onError(error: Int) {
                transcript.append("\nHACKER AI: आवाज़ पहचानने में समस्या हुई। फिर कोशिश करो।")
            }
            override fun onResults(results: android.os.Bundle?) {
                val words = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                if (!words.isNullOrBlank()) {
                    transcript.append("\nYOU (VOICE): $words")
                    executeCommand(words)
                }
            }
            override fun onPartialResults(partialResults: android.os.Bundle?) {}
            override fun onEvent(eventType: Int, params: android.os.Bundle?) {}
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "hi-IN")
        }
        recognizer?.startListening(intent)
    }

    private fun executeCommand(command: String) {
        val parts = command.trim().split(Regex("\\s+"))

        if (parts[0].equals("open", true)) {
            if (parts.size < 2) {
                say("ऐप का नाम बताओ।")
                return
            }
            openApp(parts.drop(1).joinToString(" "))
            return
        }

        val service = HackerAccessibilityService.instance
        if (service == null) {
            say("पहले Touch Control चालू करो।")
            return
        }

        val success = when (parts[0].lowercase()) {
            "back" -> service.goBack()
            "home" -> service.goHome()
            "scroll" -> service.scrollForward()
            "type" -> {
                val value = command.substringAfter(" ", "")
                if (value.isNotBlank()) service.typeText(value) else false
            }
            "tap" -> {
                if (parts.size == 3) {
                    service.tap(parts[1].toFloatOrNull() ?: return, parts[2].toFloatOrNull() ?: return)
                } else false
            }
            "swipe" -> {
                if (parts.size == 5) {
                    service.swipe(
                        parts[1].toFloatOrNull() ?: return,
                        parts[2].toFloatOrNull() ?: return,
                        parts[3].toFloatOrNull() ?: return,
                        parts[4].toFloatOrNull() ?: return
                    )
                } else false
            }
            else -> {
                say("यह कमांड अभी उपलब्ध नहीं है।")
                return
            }
        }

        val message = if (success) "कमांड भेज दी गई।" else "कमांड पूरी नहीं हो सकी।"
        transcript.append("\nHACKER AI: $message")
        say(message)
    }

    private fun openApp(name: String) {
        val packages = mapOf(
            "chrome" to "com.android.chrome",
            "youtube" to "com.google.android.youtube",
            "settings" to "com.android.settings",
            "phone" to "com.google.android.dialer",
            "whatsapp" to "com.whatsapp"
        )

        val packageName = packages[name.lowercase()]
        if (packageName == null) {
            say("यह ऐप अभी सूची में नहीं है।")
            return
        }

        val launchIntent = packageManager.getLaunchIntentForPackage(packageName)
        if (launchIntent != null) {
            startActivity(launchIntent)
            say("$name खोल रहा हूँ।")
        } else {
            say("यह ऐप फोन में नहीं मिला।")
        }
    }

    private fun say(message: String) {
        transcript.append("\nHACKER AI: $message")
        if (::speaker.isInitialized) {
            speaker.speak(message, TextToSpeech.QUEUE_FLUSH, null, "hacker_ai_reply")
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            speaker.language = Locale("hi", "IN")
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 52 && grantResults.isNotEmpty() &&
            grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            startVoiceInput()
        }
    }

    @Deprecated("Deprecated in Android API")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 41 && resultCode == RESULT_OK) {
            modelUri = data?.data
            transcript.append("\nMODEL FILE SELECTED: ${modelUri?.lastPathSegment}\nअभी मॉडल लोड नहीं हुआ है।")
        }
    }

    override fun onDestroy() {
        recognizer?.destroy()
        speaker.stop()
        speaker.shutdown()
        super.onDestroy()
    }
}
