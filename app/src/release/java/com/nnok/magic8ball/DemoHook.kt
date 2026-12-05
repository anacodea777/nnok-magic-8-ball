package com.nnok.magic8ball

import android.content.Intent

/** Release builds ignore the screenshot extras. See src/debug for the real hook. */
object DemoHook {
    @Suppress("UNUSED_PARAMETER")
    fun apply(activity: MainActivity, intent: Intent?) = Unit
}
