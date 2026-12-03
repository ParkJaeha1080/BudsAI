package com.parkjaeha.budsai

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.concurrent.Executors
import org.json.JSONArray
import org.json.JSONObject

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private val executor = Executors.newSingleThreadExecutor()
    private lateinit var apiKeyInput: EditText
    private lateinit var status: TextView
    private lateinit var conversation: TextView
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var waitingForSpeech = false
    private val speechRequest = 4102
    private val permissionRequest = 4103

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this, this)
        buildUi()
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 28, 24, 20)
            setBackgroundColor(0xFF10141C.toInt())
        }
        val title = TextView(this).apply {
            text = "BudsAI"
            textSize = 30f
            setTextColor(0xFFFFFFFF.toInt())
        }
        val subtitle = TextView(this).apply {
            text = "Galaxy Buds 음성 AI · 초기 테스트 버전"
            textSize = 14f
            setTextColor(0xFFB9C3D2.toInt())
        }
        apiKeyInput = EditText(this).apply {
            hint = "Gemini API 키 입력"
            textSize = 15f
            setSingleLine(true)
            setTextColor(0xFFFFFFFF.toInt())
            setHintTextColor(0xFF9AA6B5.toInt())
            inputType = 0x00000081
        }
        status = TextView(this).apply {
            text = "상태: 준비됨"
            textSize = 14f
            setTextColor(0xFF9FE3B0.toInt())
            setPadding(0, 12, 0, 12)
        }
        val speakButton = Button(this).apply {
            text = "🎙️ 말하기"
            setOnClickListener { startSpeechInput() }
        }
        val scroll = ScrollView(this)
        conversation = TextView(this).apply {
            text = "Gemini API 키를 입력한 뒤 말하기를 눌러보세요.\n\n현재 버전은 버튼을 눌러 말하는 방식입니다. '헤이 BudsAI' 상시 호출어 감지는 아직 연결되지 않았습니다."
            textSize = 16f
            setTextColor(0xFFE8EDF5.toInt())
            setPadding(0, 16, 0, 16)
        }
        scroll.addView(conversation)
        root.addView(title)
        root.addView(subtitle)
        root.addView(apiKeyInput, LinearLayout.LayoutParams(-1, 58).apply { topMargin = 18 })
        root.addView(status)
        root.addView(speakButton, LinearLayout.LayoutParams(-1, 56))
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun startSpeechInput() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), permissionRequest)
            return
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ko-KR")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "BudsAI에게 말해보세요")
        }
        try {
            waitingForSpeech = true
            startActivityForResult(intent, speechRequest)
        } catch (_: Exception) {
            waitingForSpeech = false
            status.text = "상태: 음성 인식 서비스를 사용할 수 없습니다."
        }
    }

    @Deprecated("Deprecated by Android, retained for broad device compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == speechRequest) {
            waitingForSpeech = false
            if (resultCode == RESULT_OK) {
                val spoken = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull().orEmpty()
                if (spoken.isNotBlank()) askGemini(spoken)
            } else status.text = "상태: 음성 입력이 취소되었습니다."
        }
    }

    private fun askGemini(prompt: String) {
        val key = apiKeyInput.text.toString().trim()
        if (key.isBlank()) {
            status.text = "상태: 먼저 Gemini API 키를 입력하세요."
            return
        }
        appendText("나: $prompt\n")
        status.text = "상태: Gemini 응답 생성 중…"
        executor.execute {
            try {
                val endpoint = URL("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=" + key)
                val connection = (endpoint.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 15000
                    readTimeout = 30000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=utf-8")
                }
                val body = JSONObject().put(
                    "contents",
                    JSONArray().put(JSONObject().put("parts", JSONArray().put(JSONObject().put("text", prompt))))
                ).toString()
                connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
                val code = connection.responseCode
                val stream = if (code in 200..299) connection.inputStream else connection.errorStream
                val response = stream.bufferedReader().use { it.readText() }
                connection.disconnect()
                if (code !in 200..299) throw IllegalStateException("Gemini API 오류 ($code): $response")
                val json = JSONObject(response)
                val answer = json.getJSONArray("candidates").getJSONObject(0)
                    .getJSONObject("content").getJSONArray("parts").getJSONObject(0).getString("text")
                runOnUiThread {
                    appendText("BudsAI: $answer\n\n")
                    status.text = "상태: 응답 완료"
                    if (ttsReady) tts?.speak(answer, TextToSpeech.QUEUE_FLUSH, null, "budsai-answer")
                }
            } catch (e: Exception) {
                runOnUiThread {
                    status.text = "상태: 요청 실패"
                    appendText("오류: ${e.message ?: "알 수 없는 오류"}\n\n")
                }
            }
        }
    }

    private fun appendText(value: String) {
        conversation.append("\n$value")
    }

    override fun onInit(statusCode: Int) {
        ttsReady = statusCode == TextToSpeech.SUCCESS
        if (ttsReady) tts?.language = Locale.KOREAN
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        executor.shutdown()
        super.onDestroy()
    }
}
