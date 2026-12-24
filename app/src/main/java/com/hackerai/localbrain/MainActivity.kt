package com.hackerai.localbrain

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.content.Intent
import android.net.Uri
import android.graphics.Color

class MainActivity : Activity() {
    private lateinit var transcript: TextView
    private var modelUri: Uri? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(3, 12, 28)
        window.navigationBarColor = Color.rgb(3, 12, 28)

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20, 24, 20, 16)
            setBackgroundColor(Color.rgb(3, 12, 28))
        }
        val title = TextView(this).apply {
            text = "H A C K E R   A I\nLOCAL BRAIN • OFFLINE"
            textSize = 22f
            setTextColor(Color.rgb(76, 210, 255))
            gravity = Gravity.CENTER
        }
        page.addView(title, LinearLayout.LayoutParams(-1, -2))

        val status = TextView(this).apply {
            text = "MODEL: NOT LOADED  |  ENGINE: NOT CONNECTED"
            textSize = 11f
            setTextColor(Color.rgb(255, 190, 80))
            setPadding(0, 18, 0, 14)
        }
        page.addView(status)

        transcript = TextView(this).apply {
            text = "नमस्ते! मैं HACKER AI का Local Brain interface हूँ.\n\nअभी यह starter UI है। असली offline जवाबों के लिए llama.cpp Android engine जोड़ना बाकी है।"
            textSize = 16f
            setTextColor(Color.WHITE)
            setPadding(14, 14, 14, 14)
            setBackgroundColor(Color.rgb(8, 27, 48))
        }
        val scroll = ScrollView(this).apply { addView(transcript) }
        page.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        val choose = Button(this).apply {
            text = "CHOOSE GGUF MODEL"
            setOnClickListener {
                val i = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = "*/*"
                }
                startActivityForResult(i, 41)
            }
        }
        page.addView(choose, LinearLayout.LayoutParams(-1, -2))

        val input = EditText(this).apply {
            hint = "अपना सवाल लिखो..."
            setHintTextColor(Color.LTGRAY)
            setTextColor(Color.WHITE)
            setSingleLine(false)
        }
        page.addView(input, LinearLayout.LayoutParams(-1, -2))
        val send = Button(this).apply {
            text = "SEND"
            setOnClickListener {
                val q = input.text.toString().trim()
                if (q.isNotEmpty()) {
                    transcript.append("\n\nYOU: $q\nHACKER AI: Local inference अभी चालू नहीं है। पहले llama.cpp Android binding integrate करना होगा.")
                    input.setText("")
                }
            }
        }
        page.addView(send, LinearLayout.LayoutParams(-1, -2))
        setContentView(page)
    }

    @Deprecated("Deprecated in Android API, retained for starter compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 41 && resultCode == RESULT_OK) {
            modelUri = data?.data
            transcript.append("\n\nMODEL FILE SELECTED: ${modelUri?.lastPathSegment}\nNote: model loading needs llama.cpp engine integration.")
        }
    }
}
