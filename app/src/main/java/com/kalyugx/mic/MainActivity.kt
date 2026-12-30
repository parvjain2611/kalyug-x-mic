package com.kalyugx.mic

import android.Manifest
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.media.audiofx.Equalizer
import android.media.audiofx.BassBoost
import android.media.audiofx.LoudnessEnhancer
import android.os.Bundle
import android.widget.*
import android.view.Gravity
import android.graphics.Color
import android.app.Activity
import android.media.AudioManager
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.NoiseSuppressor

class MainActivity : Activity() {

    private var audioRecord: AudioRecord? = null
    private var isRunning = false

    private var bassBoost: BassBoost? = null
    private var equalizer: Equalizer? = null
    private var loudness: LoudnessEnhancer? = null

    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.statusBarColor = Color.BLACK
        window.navigationBarColor = Color.BLACK

        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(
                arrayOf(Manifest.permission.RECORD_AUDIO),
                100
            )
        }

        createUI()
    }

    private fun createUI() {

        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.setPadding(25, 25, 25, 25)
        layout.setBackgroundColor(Color.rgb(5, 5, 5))

        val title = TextView(this)
        title.text = "🎙️ KALYUG X MIC PRO"
        title.textSize = 25f
        title.setTextColor(Color.GREEN)
        title.gravity = Gravity.CENTER
        layout.addView(title)

        status = TextView(this)
        status.text = "MIC OFF"
        status.textSize = 18f
        status.setTextColor(Color.WHITE)
        status.gravity = Gravity.CENTER
        layout.addView(status)

        val start = Button(this)
        start.text = "START MIC"
        start.setOnClickListener {
            startMic()
        }
        layout.addView(start)

        val stop = Button(this)
        stop.text = "STOP MIC"
        stop.setOnClickListener {
            stopMic()
        }
        layout.addView(stop)

        addSlider(layout, "Bass Boost", 0, 100) {
            bassBoost?.setStrength(it.toShort())
        }

        addSlider(layout, "Loudness", 0, 1000) {
            loudness?.setTargetGain(it)
        }

        addSlider(layout, "Equalizer", 0, 100) {
            equalizer?.let { eq ->
                val bands = eq.numberOfBands
                for (i in 0 until bands) {
                    val range = eq.bandLevelRange
                    val level = range[0] +
                        ((range[1] - range[0]) * it / 100)
                    eq.setBandLevel(i.toShort(), level.toShort())
                }
            }
        }

        val info = TextView(this)
        info.text =
            "Android 16 Compatible UI\nSnapchat call effects are not guaranteed."
        info.setTextColor(Color.LTGRAY)
        info.gravity = Gravity.CENTER
        layout.addView(info)

        setContentView(layout)
    }

    private fun addSlider(
        layout: LinearLayout,
        name: String,
        min: Int,
        max: Int,
        action: (Int) -> Unit
    ) {
        val label = TextView(this)
        label.text = name
        label.setTextColor(Color.GREEN)
        layout.addView(label)

        val seekBar = SeekBar(this)
        seekBar.max = max - min
        seekBar.progress = 0

        seekBar.setOnSeekBarChangeListener(
            object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(
                    seekBar: SeekBar?,
                    progress: Int,
                    fromUser: Boolean
                ) {
                    action(progress + min)
                }

                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            }
        )

        layout.addView(seekBar)
    }

    private fun startMic() {

        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(
                arrayOf(Manifest.permission.RECORD_AUDIO),
                100
            )
            return
        }

        try {
            val sampleRate = 44100

            val bufferSize = AudioRecord.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )

            audioRecord = AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                bufferSize
            )

            audioRecord?.startRecording()

            isRunning = true

            val sessionId = audioRecord!!.audioSessionId

            bassBoost = BassBoost(0, sessionId)
            bassBoost?.enabled = true

            equalizer = Equalizer(0, sessionId)
            equalizer?.enabled = true

            loudness = LoudnessEnhancer(sessionId)
            loudness?.enabled = true

            status.text = "MIC ON"

            Thread {
                val buffer = ShortArray(bufferSize / 2)

                while (isRunning) {
                    audioRecord?.read(
                        buffer,
                        0,
                        buffer.size
                    )
                }
            }.start()

        } catch (e: Exception) {
            status.text = "Mic Error: ${e.message}"
        }
    }

    private fun stopMic() {

        isRunning = false

        try {
            audioRecord?.stop()
            audioRecord?.release()
        } catch (_: Exception) {}

        audioRecord = null

        bassBoost?.release()
        equalizer?.release()
        loudness?.release()

        bassBoost = null
        equalizer = null
        loudness = null

        status.text = "MIC OFF"
    }

    override fun onDestroy() {
        stopMic()
        super.onDestroy()
    }
}
