package com.nnok.magic8ball

import android.hardware.Sensor
import android.hardware.SensorManager
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.getSystemService
import androidx.core.os.LocaleListCompat
import com.google.android.material.appbar.MaterialToolbar

class MainActivity : AppCompatActivity() {

    private lateinit var ball: EightBallView
    private lateinit var hint: TextView

    private var sensorManager: SensorManager? = null
    private var accelerometer: Sensor? = null
    private val shakeDetector = ShakeDetector { ball.ask() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        setSupportActionBar(findViewById<MaterialToolbar>(R.id.toolbar))
        supportActionBar?.setDisplayShowTitleEnabled(false)

        ball = findViewById(R.id.ball)
        hint = findViewById(R.id.hint)

        ball.answers = resources.getStringArray(R.array.answers).toList()
        ball.onStateChanged = { updateHint(it) }
        // Keep the answer on screen across a language switch (the activity is recreated).
        val saved = savedInstanceState?.getInt(KEY_ANSWER, -1) ?: -1
        if (saved >= 0) ball.post { ball.showAnswer(saved) }
        updateHint(ball.state)

        sensorManager = getSystemService()
        accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (accelerometer == null) hint.setText(R.string.hint_idle_tap)

        // Debug builds can show a fixed answer for screenshots; release builds do nothing.
        DemoHook.apply(this, intent)
    }

    private fun updateHint(state: EightBallView.State) {
        val canShake = accelerometer != null
        hint.setText(
            when (state) {
                EightBallView.State.IDLE -> if (canShake) R.string.hint_idle else R.string.hint_idle_tap
                EightBallView.State.SHAKING -> R.string.hint_shaking
                EightBallView.State.REVEALED -> if (canShake) R.string.hint_again else R.string.hint_again_tap
            },
        )
    }

    override fun onResume() {
        super.onResume()
        accelerometer?.let { sensorManager?.registerListener(shakeDetector, it, SensorManager.SENSOR_DELAY_UI) }
    }

    override fun onPause() {
        sensorManager?.unregisterListener(shakeDetector)
        super.onPause()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        if (ball.state != EightBallView.State.IDLE) outState.putInt(KEY_ANSWER, ball.answerIndex)
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.main_menu, menu)
        return true
    }

    override fun onPrepareOptionsMenu(menu: Menu): Boolean {
        val current = AppCompatDelegate.getApplicationLocales()[0]?.language
            ?: resources.configuration.locales[0].language
        menu.findItem(if (current == "bn") R.id.lang_bn else R.id.lang_en)?.isChecked = true
        return super.onPrepareOptionsMenu(menu)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean = when (item.itemId) {
        R.id.lang_en -> { setLanguage("en"); true }
        R.id.lang_bn -> { setLanguage("bn"); true }
        else -> super.onOptionsItemSelected(item)
    }

    private fun setLanguage(tag: String) {
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))
    }

    companion object {
        private const val KEY_ANSWER = "answer"
    }
}
