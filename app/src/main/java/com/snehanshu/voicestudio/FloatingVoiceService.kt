package com.snehanshu.voicestudio

import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.IBinder
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView

class FloatingVoiceService : Service(), TextToSpeech.OnInitListener {
    private lateinit var wm: WindowManager
    private var panel: android.view.View? = null
    private var tts: TextToSpeech? = null
    private var female = ""
    private var male = ""
    override fun onCreate() { super.onCreate(); wm = getSystemService(WINDOW_SERVICE) as WindowManager; tts = TextToSpeech(this, this) }
    override fun onInit(status: Int) {}
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        female = intent?.getStringExtra("female") ?: ""
        male = intent?.getStringExtra("male") ?: ""
        showPanel()
        return START_NOT_STICKY
    }
    private fun showPanel() {
        if (panel != null) return
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(20, 16, 20, 16); setBackgroundColor(Color.WHITE) }
        val heading = TextView(this).apply { text = "VOICE STUDIO  •  FLOATING"; textSize = 14f; setTextColor(Color.rgb(83,109,254)) }
        val input = EditText(this).apply { hint = "Type something to say"; setTextColor(Color.DKGRAY); minLines = 2 }
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val girl = Button(this).apply { text = "Female"; setOnClickListener { speak(input.text.toString(), female) } }
        val boy = Button(this).apply { text = "Male"; setOnClickListener { speak(input.text.toString(), male) } }
        val close = Button(this).apply { text = "Close"; setOnClickListener { stopSelf() } }
        row.addView(girl, LinearLayout.LayoutParams(0, -2, 1f)); row.addView(boy, LinearLayout.LayoutParams(0, -2, 1f))
        root.addView(heading); root.addView(input); root.addView(row); root.addView(close)
        val p = WindowManager.LayoutParams(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN, PixelFormat.TRANSLUCENT)
        p.gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL; p.y = 90; p.width = (resources.displayMetrics.widthPixels * .93f).toInt()
        panel = root
        try { wm.addView(root, p) } catch (_: Exception) { stopSelf() }
    }
    private fun speak(text: String, voiceName: String) {
        if (text.isBlank()) return
        tts?.voices?.firstOrNull { it.name == voiceName }?.let { tts?.voice = it }
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "floating-speech")
    }
    override fun onDestroy() { panel?.let { try { wm.removeView(it) } catch (_: Exception) {} }; panel = null; tts?.stop(); tts?.shutdown(); super.onDestroy() }
    override fun onBind(intent: Intent?): IBinder? = null
}
