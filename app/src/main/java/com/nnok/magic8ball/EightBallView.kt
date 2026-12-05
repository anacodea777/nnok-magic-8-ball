package com.nnok.magic8ball

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.util.AttributeSet
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.view.animation.LinearInterpolator
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * The Magic 8-Ball, drawn on a Canvas.
 *
 * Idle: a white disc with an orange "8". [ask] shakes the ball, the disc gives way to
 * the dark answer window, then an orange triangle with the answer fades in.
 * Every shader and path is built in [onSizeChanged], so drawing allocates nothing.
 */
class EightBallView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {

    enum class State { IDLE, SHAKING, REVEALED }

    /** The answers to pick from, in the current language. */
    var answers: List<String> = emptyList()
        set(value) {
            field = value
            buildTextLayout()
            invalidate()
        }

    /** Index into [answers] of the answer shown, or -1 before the first question. */
    var answerIndex = -1
        private set

    var state = State.IDLE
        private set

    /** Called when the state changes, e.g. to update the hint under the ball. */
    var onStateChanged: ((State) -> Unit)? = null

    // Animation values.
    private var shakeX = 0f
    private var shakeRot = 0f
    private var discAlpha = 1f
    private var reveal = 0f
    private var tilt = 0f
    private var animator: ValueAnimator? = null

    // Geometry, set in onSizeChanged.
    private var cx = 0f
    private var cy = 0f
    private var radius = 0f
    private var windowR = 0f
    private var triR = 0f

    private val brandOrange = Color.rgb(0xEC, 0x6D, 0x02)
    private val brandRed = Color.rgb(0xD6, 0x10, 0x1A)

    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ballPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val shinePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val windowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val windowRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = Color.rgb(0x2A, 0x2A, 0x2E)
    }
    private val windowInnerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val discPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
    private val eightFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = brandOrange
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    private val eightStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = brandRed
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    private val triFill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val triStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
        color = brandRed
    }
    private val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    private val triPath = Path()
    private val shineRect = RectF()
    private var textLayout: StaticLayout? = null

    init {
        isClickable = true
        isFocusable = true
        isHapticFeedbackEnabled = true
        updateDescription()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        cx = w / 2f
        cy = h / 2f
        radius = min(w, h) * 0.40f
        windowR = radius * 0.58f
        triR = radius * 0.52f

        glowPaint.shader = RadialGradient(
            cx, cy, radius * 1.22f,
            intArrayOf(Color.argb(150, 0xD6, 0x10, 0x1A), Color.argb(70, 0xEC, 0x6D, 0x02), Color.TRANSPARENT),
            floatArrayOf(0.78f, 0.88f, 1f), Shader.TileMode.CLAMP,
        )
        ballPaint.shader = RadialGradient(
            cx - radius * 0.35f, cy - radius * 0.40f, radius * 1.55f,
            intArrayOf(Color.rgb(0x4A, 0x46, 0x46), Color.rgb(0x16, 0x14, 0x14), Color.BLACK),
            floatArrayOf(0f, 0.45f, 1f), Shader.TileMode.CLAMP,
        )
        rimPaint.strokeWidth = radius * 0.025f
        rimPaint.color = brandRed

        shineRect.set(cx - radius * 0.62f, cy - radius * 0.86f, cx + radius * 0.10f, cy - radius * 0.42f)
        shinePaint.shader = LinearGradient(
            0f, shineRect.top, 0f, shineRect.bottom,
            Color.argb(110, 255, 255, 255), Color.TRANSPARENT, Shader.TileMode.CLAMP,
        )

        windowPaint.shader = RadialGradient(
            cx, cy, windowR,
            intArrayOf(Color.rgb(0x1A, 0x14, 0x2A), Color.rgb(0x05, 0x04, 0x0A)),
            null, Shader.TileMode.CLAMP,
        )
        windowRingPaint.strokeWidth = radius * 0.06f
        windowInnerPaint.strokeWidth = radius * 0.012f
        windowInnerPaint.color = Color.argb(160, 0xD6, 0x10, 0x1A)

        eightFill.textSize = radius * 0.72f
        eightStroke.textSize = radius * 0.72f
        eightStroke.strokeWidth = radius * 0.05f

        // Equilateral triangle pointing up, centred on (0, 0); drawn translated to the centre.
        val s = sin(PI / 3).toFloat()
        triPath.reset()
        triPath.moveTo(0f, -triR)
        triPath.lineTo(triR * s, triR / 2f)
        triPath.lineTo(-triR * s, triR / 2f)
        triPath.close()
        triFill.shader = LinearGradient(
            0f, -triR, 0f, triR / 2f,
            Color.rgb(0xFF, 0x9A, 0x1F), Color.rgb(0xD9, 0x55, 0x00), Shader.TileMode.CLAMP,
        )
        triStroke.strokeWidth = radius * 0.03f

        buildTextLayout()
    }

    /** Fits the current answer into the triangle, shrinking the text until it does. */
    private fun buildTextLayout() {
        val text = answers.getOrNull(answerIndex)
        if (text == null || triR <= 0f) {
            textLayout = null
            return
        }
        val width = (triR * 0.98f).toInt()
        val maxHeight = triR * 0.78f
        var size = radius * 0.15f
        var layout: StaticLayout
        while (true) {
            textPaint.textSize = size
            layout = StaticLayout.Builder.obtain(text, 0, text.length, textPaint, width)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setIncludePad(false)
                .setLineSpacing(0f, 0.95f)
                .build()
            // Never split a word across lines: every word must fit the width on its own.
            val widestWord = text.split(' ').maxOf { textPaint.measureText(it) }
            if ((layout.height <= maxHeight && widestWord <= width) || size < radius * 0.06f) break
            size *= 0.92f
        }
        textLayout = layout
        updateDescription()
    }

    private fun updateDescription() {
        val answer = answers.getOrNull(answerIndex)
        contentDescription = if (state == State.REVEALED && answer != null) {
            context.getString(R.string.answer_desc, answer)
        } else {
            context.getString(R.string.ball_desc)
        }
    }

    override fun performClick(): Boolean {
        super.performClick()
        ask()
        return true
    }

    /** Shakes the ball and reveals a new random answer. Ignored while already shaking. */
    fun ask(): Boolean {
        if (state == State.SHAKING || answers.isEmpty()) return false
        var next = Random.nextInt(answers.size)
        if (answers.size > 1 && next == answerIndex) next = (next + 1 + Random.nextInt(answers.size - 1)) % answers.size

        animator?.cancel()
        setState(State.SHAKING)
        val startDisc = discAlpha
        val startReveal = reveal
        var lastTick = -1
        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = SHAKE_MS
            interpolator = LinearInterpolator()
            addUpdateListener {
                val t = it.animatedValue as Float
                val damp = 1f - t
                val wave = sin(t * PI * 8).toFloat()
                shakeX = wave * radius * 0.10f * damp
                shakeRot = wave * 7f * damp
                discAlpha = startDisc * (1f - (t / 0.3f).coerceAtMost(1f))
                reveal = startReveal * (1f - (t / 0.15f).coerceAtMost(1f))
                val tick = (t * 8).toInt()
                if (tick != lastTick && t < 0.75f) {
                    lastTick = tick
                    performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                }
                invalidate()
            }
            addListener(object : AnimatorListenerAdapter() {
                private var cancelled = false
                override fun onAnimationCancel(animation: Animator) { cancelled = true }
                override fun onAnimationEnd(animation: Animator) {
                    if (cancelled) return
                    shakeX = 0f
                    shakeRot = 0f
                    answerIndex = next
                    buildTextLayout()
                    startReveal()
                }
            })
            start()
        }
        return true
    }

    private fun startReveal() {
        tilt = if (Random.nextBoolean()) 24f else -24f
        setState(State.REVEALED)
        performHapticFeedback(
            if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.LONG_PRESS,
        )
        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = REVEAL_MS
            interpolator = DecelerateInterpolator(1.6f)
            addUpdateListener {
                reveal = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    /** Shows [index] at once, without animation (after a language switch or for screenshots). */
    fun showAnswer(index: Int) {
        if (index !in answers.indices) return
        animator?.cancel()
        answerIndex = index
        shakeX = 0f
        shakeRot = 0f
        discAlpha = 0f
        reveal = 1f
        buildTextLayout()
        setState(State.REVEALED)
        invalidate()
    }

    private fun setState(s: State) {
        state = s
        updateDescription()
        onStateChanged?.invoke(s)
    }

    override fun onDetachedFromWindow() {
        animator?.cancel()
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        if (radius <= 0f) return
        canvas.save()
        canvas.translate(shakeX, 0f)
        canvas.rotate(shakeRot, cx, cy)

        canvas.drawCircle(cx, cy, radius * 1.22f, glowPaint)
        canvas.drawCircle(cx, cy, radius, ballPaint)
        canvas.drawCircle(cx, cy, radius - rimPaint.strokeWidth / 2f, rimPaint)

        canvas.save()
        canvas.rotate(-28f, shineRect.centerX(), shineRect.centerY())
        canvas.drawOval(shineRect, shinePaint)
        canvas.restore()

        // Answer window.
        canvas.drawCircle(cx, cy, windowR, windowPaint)
        canvas.drawCircle(cx, cy, windowR, windowRingPaint)
        canvas.drawCircle(cx, cy, windowR - windowRingPaint.strokeWidth * 0.7f, windowInnerPaint)

        if (reveal > 0f) drawTriangle(canvas)

        if (discAlpha > 0f) {
            val a = (discAlpha * 255).toInt()
            discPaint.alpha = a
            eightFill.alpha = a
            eightStroke.alpha = a
            canvas.drawCircle(cx, cy, windowR, discPaint)
            val baseline = cy - (eightFill.descent() + eightFill.ascent()) / 2f
            canvas.drawText("8", cx, baseline, eightStroke)
            canvas.drawText("8", cx, baseline, eightFill)
        }
        canvas.restore()
    }

    private fun drawTriangle(canvas: Canvas) {
        val a = (reveal * 255).toInt()
        val scale = 0.82f + 0.18f * reveal
        canvas.save()
        canvas.translate(cx, cy + triR * 0.08f)
        canvas.rotate(tilt * (1f - reveal))
        canvas.scale(scale, scale)
        triFill.alpha = a
        triStroke.alpha = a
        canvas.drawPath(triPath, triFill)
        canvas.drawPath(triPath, triStroke)
        textLayout?.let { layout ->
            textPaint.alpha = a
            textPaint.setShadowLayer(radius * 0.02f, 0f, radius * 0.01f, Color.argb(a * 2 / 3, 90, 0, 0))
            // The triangle is widest at the bottom, so centre the text a little below the centroid.
            canvas.translate(-layout.width / 2f, triR * 0.12f - layout.height / 2f)
            layout.draw(canvas)
        }
        canvas.restore()
    }

    companion object {
        const val SHAKE_MS = 1100L
        const val REVEAL_MS = 900L
    }
}
