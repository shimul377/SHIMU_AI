package com.shimu.ai

import android.app.Activity
import android.os.Bundle
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.view.View
import android.widget.*
import android.net.Uri
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.content
import kotlinx.coroutines.*

class MainActivity : Activity() {

    private lateinit var chatBox: LinearLayout
    private lateinit var input: EditText
    private lateinit var scroll: ScrollView
    private lateinit var sendButton: Button
    private lateinit var modelStatus: TextView

    private var selectedImage: Bitmap? = null
    private var chat: Any? = null
    private var tts: TextToSpeech? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private val bg = Color.rgb(12, 15, 30)
    private val purple = Color.rgb(145, 110, 255)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.statusBarColor = bg
        window.navigationBarColor = bg

        tts = TextToSpeech(this) { }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16, 16, 16, 12)
            setBackgroundColor(bg)
        }

        val title = TextView(this).apply {
            text = "✦ SHIMU AI"
            textSize = 27f
            setTextColor(purple)
            gravity = Gravity.CENTER
            setPadding(8, 12, 8, 4)
        }

        modelStatus = TextView(this).apply {
            text = "তোমার AI Assistant"
            textSize = 13f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
            setPadding(4, 4, 4, 12)
        }

        scroll = ScrollView(this)
        chatBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(4, 8, 4, 8)
        }

        scroll.addView(chatBox)
        scroll.layoutParams = LinearLayout.LayoutParams(
            -1, 0, 1f
        )

        val tools = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }

        val imageButton = Button(this).apply {
            text = "ছবি"
            setOnClickListener { chooseImage() }
        }

        val voiceButton = Button(this).apply {
            text = "🎤 কথা বলো"
            setOnClickListener { startVoice() }
        }

        tools.addView(imageButton, LinearLayout.LayoutParams(0, -2, 1f))
        tools.addView(voiceButton, LinearLayout.LayoutParams(0, -2, 1f))

        val bottom = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        input = EditText(this).apply {
            hint = "এখানে মেসেজ লেখো..."
            setHintTextColor(Color.GRAY)
            setTextColor(Color.WHITE)
            textSize = 16f
            setSingleLine(false)
            maxLines = 3
        }

        sendButton = Button(this).apply {
            text = "পাঠাও"
            setOnClickListener { sendMessage() }
        }

        bottom.addView(input, LinearLayout.LayoutParams(0, -2, 1f))
        bottom.addView(sendButton)

        root.addView(title)
        root.addView(modelStatus)
        root.addView(scroll)
        root.addView(tools)
        root.addView(bottom)

        setContentView(root)

        addMessage("SHIMU AI", "আসসালামু আলাইকুম! আমি শিমু। আমাকে যেকোনো প্রশ্ন করতে পারো।")
        initializeAI()
    }

    private fun initializeAI() {
        try {
            val model = Firebase.ai(backend = 
                GenerativeBackend.googleAI()
            ).generativeModel("gemini-4-hydrogen")

            chat = model.startChat()
            modelStatus.text = "Gemini AI প্রস্তুত"
        } catch (e: Exception) {
            modelStatus.text = "AI চালু হয়নি: ${e.message}"
        }
    }

    private fun addMessage(sender: String, message: String) {
        val text = TextView(this).apply {
            this.text = "$sender\n$message"
            textSize = 16f
            setTextColor(Color.WHITE)
            setPadding(16, 12, 16, 12)
            setBackgroundColor(
                if (sender == "তুমি")
                    Color.rgb(48, 43, 83)
                else
                    Color.rgb(32, 36, 57)
            )
        }

        val params = LinearLayout.LayoutParams(
            -1, -2
        )
        params.setMargins(0, 7, 0, 7)
        chatBox.addView(text, params)
        scroll.post { scroll.fullScroll(View.FOCUS_DOWN) }
    }

    private fun sendMessage() {
        val message = input.text.toString().trim()

        if (message.isEmpty() && selectedImage == null) {
            Toast.makeText(this, "একটি মেসেজ লেখো", Toast.LENGTH_SHORT).show()
            return
        }

        val image = selectedImage
        selectedImage = null
        input.text.clear()

        addMessage("তুমি", message.ifEmpty { "এই ছবিটি দেখো।" })
        if (image != null) addMessage("ছবি", "ছবি AI-কে পাঠানো হচ্ছে...")

        sendButton.isEnabled = false
        modelStatus.text = "শিমু ভাবছে..."

        scope.launch {
            try {
                val activeChat = chat
                    ?: throw Exception("AI সংযুক্ত হয়নি। Firebase সেটআপ পরীক্ষা করো।")

                val response = if (image != null) {
                    val prompt = content {
                        image(image)
                        text(message.ifEmpty { "এই ছবিতে কী আছে? বাংলায় বুঝিয়ে বলো।" })
                    }
                    (activeChat as com.google.firebase.ai.Chat).sendMessage(prompt)
                } else {
                    (activeChat as com.google.firebase.ai.Chat).sendMessage(message)
                }

                val answer = response.text ?: "দুঃখিত, কোনো উত্তর পাওয়া যায়নি।"
                addMessage("SHIMU AI", answer)

                tts?.speak(answer, TextToSpeech.QUEUE_FLUSH, null, "shimu_answer")
                modelStatus.text = "Gemini AI সংযুক্ত"

            } catch (e: Exception) {
                addMessage("সমস্যা", e.localizedMessage ?: "AI উত্তর দিতে পারেনি।")
                modelStatus.text = "সংযোগ পরীক্ষা করো"
            } finally {
                sendButton.isEnabled = true
            }
        }
    }

    private fun chooseImage() {
        val intent = Intent(Intent.ACTION_GET_CONTENT)
        intent.type = "image/*"
        startActivityForResult(intent, 101)
    }

    private fun startVoice() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            Toast.makeText(this, "এই ফোনে Voice Recognition পাওয়া যাচ্ছে না", Toast.LENGTH_LONG).show()
            return
        }

        if (ContextCompat.checkSelfPermission(
                this, Manifest.permission.RECORD_AUDIO
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.RECORD_AUDIO),
                102
            )
            return
        }

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        intent.putExtra(
            RecognizerIntent.EXTRA_LANGUAGE_MODEL,
            RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
        )
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "bn-BD")
        intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "কথা বলো")

        try {
            startActivityForResult(intent, 103)
        } catch (e: Exception) {
            Toast.makeText(this, "মাইক্রোফোন চালু করা যায়নি", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 102 &&
            grantResults.isNotEmpty() &&
            grantResults[0] == PackageManager.PERMISSION_GRANTED
        ) {
            startVoice()
        }
    }

    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(requestCode, resultCode, data)

        if (resultCode != RESULT_OK || data == null) return

        if (requestCode == 101) {
            val uri: Uri = data.data ?: return
            try {
                contentResolver.openInputStream(uri).use { stream ->
                    selectedImage = BitmapFactory.decodeStream(stream)
                }
                Toast.makeText(this, "ছবি যোগ হয়েছে। এখন প্রশ্ন লেখো।", Toast.LENGTH_LONG).show()
            } catch (e: Exception) {
                Toast.makeText(this, "ছবি খোলা যায়নি", Toast.LENGTH_SHORT).show()
            }
        }

        if (requestCode == 103) {
            val spoken = data.getStringArrayListExtra(
                RecognizerIntent.EXTRA_RESULTS
            )?.firstOrNull()

            if (!spoken.isNullOrBlank()) {
                input.setText(spoken)
                sendMessage()
            }
        }
    }

    override fun onDestroy() {
        scope.cancel()
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}
