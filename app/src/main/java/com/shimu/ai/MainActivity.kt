package com.shimu.ai

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.widget.*

class MainActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.statusBarColor = Color.rgb(8, 10, 25)
        window.navigationBarColor = Color.rgb(8, 10, 25)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(28, 32, 28, 32)
            setBackgroundColor(Color.rgb(8, 10, 25))
        }

        val title = TextView(this).apply {
            text = "SHIMU AI"
            textSize = 34f
            setTextColor(Color.rgb(170, 145, 255))
            gravity = Gravity.CENTER
        }

        val subtitle = TextView(this).apply {
            text = "YOUR PERSONAL AI ASSISTANT"
            textSize = 12f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
        }

        val status = TextView(this).apply {
            text = "\nআমি শিমু। তোমার AI Assistant.\n\nবাংলায় কথা বলতে প্রস্তুত।"
            textSize = 18f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }

        val input = EditText(this).apply {
            hint = "এখানে কিছু লিখো..."
            setHintTextColor(Color.GRAY)
            setTextColor(Color.WHITE)
            textSize = 16f
            setSingleLine(true)
        }

        val button = Button(this).apply {
            text = "SEND MESSAGE"
        }

        button.setOnClickListener {
            val message = input.text.toString().trim()
            if (message.isNotEmpty()) {
                status.text = "তোমার মেসেজ:\n$message\n\nAI Brain সংযুক্তির অপেক্ষায়।"
                input.text.clear()
            }
        }

        root.addView(title)
        root.addView(subtitle)
        root.addView(status)

        root.addView(input, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            topMargin = 35
        })

        root.addView(button)

        setContentView(root)
    }
}
