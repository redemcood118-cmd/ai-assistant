package com.snehanshu.voicestudio

import android.app.Service
import android.content.ContentValues
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.MediaStore
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import kotlin.math.max
import kotlin.math.min

class FloatingVoiceService : Service(), TextToSpeech.OnInitListener {
    private lateinit var wm: WindowManager
    private var panel: android.view.View? = null
    private var params: WindowManager.LayoutParams? = null
    private var tts: TextToSpeech? = null
    private var female = ""
    private var male = ""
    private var realisticMode = false
    private var selected = ""
    private var ready = false
    private var widthPx = 0
    private var heightPx = 0
    private var info: TextView? = null
    private var editor: EditText? = null

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        try { tts = TextToSpeech(applicationContext, this) } catch (_: Exception) {}
    }
    override fun onInit(result: Int) { ready = result == TextToSpeech.SUCCESS }
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        female = intent?.getStringExtra("female") ?: ""
        male = intent?.getStringExtra("male") ?: ""
        realisticMode = intent?.getBooleanExtra("realistic_mode", false) ?: false
        selected = female.ifBlank { male }
        showPanel()
        return START_NOT_STICKY
    }
    private fun dp(n: Int) = (n * resources.displayMetrics.density).toInt()
    private fun rounded(bg: Int) = GradientDrawable().apply {
        setColor(bg); cornerRadius = dp(18).toFloat(); setStroke(dp(1), Color.rgb(225,230,240))
    }
    private fun text(value: String, size: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
        this.text = value; textSize = size; setTextColor(color); setPadding(dp(3),dp(6),dp(3),dp(6))
        if (bold) setTypeface(typeface, Typeface.BOLD)
    }
    private fun button(value: String, bg: Int, click: () -> Unit) = Button(this).apply {
        text = value; setTextColor(Color.WHITE)
        background = GradientDrawable().apply { setColor(bg); cornerRadius = dp(12).toFloat() }
        setOnClickListener { click() }
    }
    private fun showPanel() {
        if (panel != null) return
        val dm = resources.displayMetrics
        widthPx = (dm.widthPixels * .92f).toInt()
        heightPx = (dm.heightPixels * .78f).toInt()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(14),dp(12),dp(14),dp(12))
            background = rounded(Color.rgb(247,249,254))
        }
        val header = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val brand = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        brand.addView(text("VOICE STUDIO",17f,Color.rgb(35,49,80),true))
        brand.addView(text("Floating workspace",11f,Color.rgb(112,126,151)))
        header.addView(brand,LinearLayout.LayoutParams(0,-2,1f))
        header.addView(button("−",Color.rgb(105,119,145)) { resize(-1) })
        header.addView(button("+",Color.rgb(105,119,145)) { resize(1) })
        header.addView(button("×",Color.rgb(205,65,85)) { stopSelf() })
        root.addView(header)
        info = text(if (realisticMode) "Realistic Mode ON • Drag header to move • − / + to resize" else "Realistic Mode OFF • Drag header to move • − / + to resize",10f,Color.rgb(112,126,151))
        root.addView(info)
        val scroll = ScrollView(this)
        val body = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(0,dp(5),0,dp(8)) }
        val voiceCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(12),dp(8),dp(12),dp(10)); background = rounded(Color.WHITE)
        }
        voiceCard.addView(text("VOICE SELECTION",13f,Color.rgb(83,109,254),true))
        voiceCard.addView(text("Saved female: " + (female.ifBlank { "Not selected" }),11f,Color.rgb(112,126,151)))
        voiceCard.addView(text("Saved male: " + (male.ifBlank { "Not selected" }),11f,Color.rgb(112,126,151)))
        voiceCard.addView(text("Choose a saved profile or browse every voice installed on your phone.",12f,Color.rgb(112,126,151)))
        val voiceRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        voiceRow.addView(button("Female",Color.rgb(185,82,145)) { selected=female; info?.text=if(female.isBlank()) "No saved female voice. Browse installed voices." else "Saved female voice selected" },LinearLayout.LayoutParams(0,dp(48),1f))
        voiceRow.addView(button("Male",Color.rgb(60,112,190)) { selected=male; info?.text=if(male.isBlank()) "No saved male voice. Browse installed voices." else "Saved male voice selected" },LinearLayout.LayoutParams(0,dp(48),1f))
        voiceCard.addView(voiceRow)
        voiceCard.addView(button("Browse all installed voices",Color.rgb(83,109,254)) { showVoiceChooser() },LinearLayout.LayoutParams(-1,dp(48)))
        body.addView(voiceCard)
        val speech = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(12),dp(8),dp(12),dp(12)); background = rounded(Color.WHITE)
        }
        speech.addView(text("TEXT TO SPEECH",13f,Color.rgb(83,109,254),true))
        editor = EditText(this).apply {
            hint="Type or paste your text here"; minLines=5; gravity=Gravity.TOP
            setTextColor(Color.rgb(35,49,80)); setPadding(dp(12),dp(12),dp(12),dp(12))
            background=rounded(Color.rgb(248,250,255))
        }
        speech.addView(editor,LinearLayout.LayoutParams(-1,dp(150)))
        speech.addView(button("▶  Generate Speech",Color.rgb(83,109,254)) { speak(editor?.text?.toString().orEmpty()) },LinearLayout.LayoutParams(-1,dp(50)))
        speech.addView(button("↓  Save Text",Color.rgb(30,145,108)) { saveText(editor?.text?.toString().orEmpty()) },LinearLayout.LayoutParams(-1,dp(50)))
        body.addView(speech)
        val footer = LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(dp(12),dp(8),dp(12),dp(8)); background=rounded(Color.WHITE) }
        footer.addView(text("WORKSPACE",13f,Color.rgb(83,109,254),true))
        footer.addView(text("Your floating studio includes voice selection, speech generation and text saving.",12f,Color.rgb(112,126,151)))
        body.addView(footer)
        scroll.addView(body)
        root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
        val p=WindowManager.LayoutParams(widthPx,heightPx,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,PixelFormat.TRANSLUCENT)
        p.gravity=Gravity.CENTER; params=p; panel=root
        try {
            wm.addView(root,p)
            header.setOnTouchListener(object: android.view.View.OnTouchListener {
                var sx=0f; var sy=0f; var ox=0; var oy=0
                override fun onTouch(v: android.view.View,e: MotionEvent): Boolean {
                    when(e.action) {
                        MotionEvent.ACTION_DOWN -> { sx=e.rawX; sy=e.rawY; ox=p.x; oy=p.y; return true }
                        MotionEvent.ACTION_MOVE -> { p.x=ox+(e.rawX-sx).toInt(); p.y=oy+(e.rawY-sy).toInt(); try { wm.updateViewLayout(root,p) } catch (_:Exception) {}; return true }
                    }; return true
                }
            })
        } catch (_:Exception) { panel=null; stopSelf() }
    }
    private fun showVoiceChooser() {
        val available = tts?.voices?.sortedWith(
            compareByDescending<android.speech.tts.Voice> { it.quality }.thenBy { it.locale.displayName }
        ).orEmpty()
        if (available.isEmpty()) {
            info?.text = "Voice list is not ready. Wait for the speech engine, then try again."
            return
        }
        val labels = available.map {
            "${it.locale.displayName} — ${it.name} • Quality ${it.quality}" +
                if (it.isNetworkConnectionRequired) " • Online" else " • Offline"
        }.toTypedArray()
        val current = available.indexOfFirst { it.name == selected }.coerceAtLeast(0)
        // A Service has no Activity window token. Give the chooser an overlay
        // window type before showing it, otherwise Android may reject the dialog.
        try {
            val dialog = android.app.AlertDialog.Builder(this)
                .setTitle("Choose an installed voice")
                .setSingleChoiceItems(labels, current) { dialog, which ->
                    selected = available[which].name
                    info?.text = "Selected: " + available[which].name
                    dialog.dismiss()
                }
                .setNegativeButton("Cancel", null)
                .create()
            dialog.window?.setType(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY)
            dialog.show()
        } catch (_: Exception) {
            info?.text = "Could not open voice list. Please reopen the floating panel."
        }
    }
    private fun resize(direction:Int) {
        val p=params ?: return
        val dm=resources.displayMetrics
        val step=dp(55)*direction
        widthPx=max(dp(280),min(dm.widthPixels,widthPx+step))
        heightPx=max(dp(330),min(dm.heightPixels,heightPx+step))
        p.width=widthPx; p.height=heightPx
        try { panel?.let { wm.updateViewLayout(it,p) } } catch (_:Exception) {}
        info?.text="Panel size adjusted"
    }
    private fun speak(value:String) {
        if(value.isBlank()) { info?.text="Enter text first"; return }
        if(!ready) { info?.text="Phone TTS is starting. Try again shortly."; return }
        try {
            val available = tts?.voices.orEmpty()
            val requested = available.firstOrNull { it.name == selected }
            val chosen = if (realisticMode && requested != null) {
                val group = when {
                    isFemaleVoice(requested) -> available.filter { isFemaleVoice(it) }
                    isMaleVoice(requested) -> available.filter { isMaleVoice(it) }
                    else -> available
                }
                group.maxWithOrNull(compareBy<android.speech.tts.Voice> { it.quality }
                    .thenBy { if (it.isNetworkConnectionRequired) 1 else 0 }) ?: requested
            } else requested
            chosen?.let { tts?.voice = it }
            tts?.speak(value,TextToSpeech.QUEUE_FLUSH,null,"voice-studio-panel")
            info?.text = if (realisticMode && chosen != null) {
                "Realistic Mode: " + chosen.name + " • " + (if (chosen.isNetworkConnectionRequired) "Online" else "Offline")
            } else "Speech generation started"
        } catch (_:Exception) { info?.text="Speech generation failed" }
    }
    private fun isFemaleVoice(voice: android.speech.tts.Voice): Boolean {
        val n = voice.name.lowercase()
        return n.contains("female") || n.contains("woman") || n.contains("fem") || n.contains("#f") || n.contains("_f_") || n.contains("-f-")
    }
    private fun isMaleVoice(voice: android.speech.tts.Voice): Boolean {
        val n = voice.name.lowercase()
        if (n.contains("female") || n.contains("woman") || n.contains("fem")) return false
        return n.contains("male") || n.contains("man") || n.contains("masc") || n.contains("#m") || n.contains("_m_") || n.contains("-m-")
    }
    private fun saveText(value:String) {
        if(value.isBlank()) { info?.text="Enter text before saving"; return }
        try {
            val values=ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME,"VoiceStudio-"+System.currentTimeMillis()+".txt")
                put(MediaStore.Downloads.MIME_TYPE,"text/plain")
                if(Build.VERSION.SDK_INT>=29) put(MediaStore.Downloads.IS_PENDING,1)
            }
            val uri=contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI,values)
            if(uri==null) { info?.text="Save failed"; return }
            contentResolver.openOutputStream(uri)?.use { it.write(value.toByteArray(Charsets.UTF_8)) }
            if(Build.VERSION.SDK_INT>=29) { values.clear(); values.put(MediaStore.Downloads.IS_PENDING,0); contentResolver.update(uri,values,null,null) }
            info?.text="Saved in Downloads"
        } catch (_:Exception) { info?.text="Save failed. Try again." }
    }
    override fun onDestroy() {
        panel?.let { try { wm.removeView(it) } catch (_:Exception) {} }
        panel=null; tts?.stop(); tts?.shutdown(); super.onDestroy()
    }
    override fun onBind(intent:Intent?):IBinder?=null
}
