package com.nnok.magic8ball

import android.content.Intent

/**
 * Debug builds only. The emulator cannot be shaken and answers are random, so the
 * screenshot script can start the activity with:
 *
 *   demo_answer  index into the answers array to show at once
 */
object DemoHook {
    fun apply(activity: MainActivity, intent: Intent?) {
        val index = intent?.getIntExtra("demo_answer", -1) ?: -1
        if (index < 0) return
        val ball = activity.findViewById<EightBallView>(R.id.ball)
        ball.post { ball.showAnswer(index) }
    }
}
