package com.github.mahendrafebrian.nusamartkasir.view

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.util.AttributeSet
import android.util.TypedValue
import android.view.View
import android.view.animation.DecelerateInterpolator

class NusaMartLogoView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var bagScale: Float = 0f
    private var textAlpha: Int = 0
    private var animator: ValueAnimator? = null

    private val bagBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#00897B") // NusaMart Teal
        style = Paint.Style.FILL
    }

    private val bagFoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#00695C") // Darker teal top cuff accent
        style = Paint.Style.FILL
    }

    private val bagHandlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#F57C00") // Warm retail accent handle
        style = Paint.Style.STROKE
        strokeWidth = dpToPx(6f)
        strokeCap = Paint.Cap.ROUND
    }

    private val eyeletPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.FILL
    }

    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#1E293B")
        textSize = spToPx()
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
        alpha = 0
    }

    private val bagPath = Path()
    private val cuffRect = RectF()
    private val handleRect = RectF()

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val desiredWidth = dpToPx(240f).toInt()
        val desiredHeight = dpToPx(220f).toInt()
        setMeasuredDimension(
            resolveSize(desiredWidth, widthMeasureSpec),
            resolveSize(desiredHeight, heightMeasureSpec)
        )
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val centerX = width / 2f
        val bagWidth = dpToPx(104f)
        val bagHeight = dpToPx(96f)
        val handleRadius = dpToPx(22f)

        // Position bag slightly above center to leave room for the wordmark below
        val bagTop = (height / 2f) - (bagHeight * 0.65f)
        val bagBottom = bagTop + bagHeight
        val bagLeft = centerX - (bagWidth / 2f)
        val bagRight = centerX + (bagWidth / 2f)
        val bagCenterY = (bagTop + bagBottom) / 2f

        // 1. Draw Shopping Bag scaled from 0% to 100% around bag center
        canvas.save()
        canvas.scale(bagScale, bagScale, centerX, bagCenterY)

        // Handle arc rising out of the bag top
        handleRect.set(
            centerX - handleRadius,
            bagTop - handleRadius,
            centerX + handleRadius,
            bagTop + handleRadius
        )
        canvas.drawArc(handleRect, 180f, 180f, false, bagHandlePaint)

        // Trapezoidal shopping bag body with rounded bottom corners
        val topInset = dpToPx(8f)
        val cornerRadius = dpToPx(12f)
        bagPath.reset()
        bagPath.moveTo(bagLeft + topInset, bagTop)
        bagPath.lineTo(bagRight - topInset, bagTop)
        bagPath.lineTo(bagRight, bagBottom - cornerRadius)
        bagPath.quadTo(bagRight, bagBottom, bagRight - cornerRadius, bagBottom)
        bagPath.lineTo(bagLeft + cornerRadius, bagBottom)
        bagPath.quadTo(bagLeft, bagBottom, bagLeft, bagBottom - cornerRadius)
        bagPath.close()
        canvas.drawPath(bagPath, bagBodyPaint)

        // Top fold cuff strip
        val cuffHeight = dpToPx(14f)
        cuffRect.set(
            bagLeft + topInset - dpToPx(1f),
            bagTop,
            bagRight - topInset + dpToPx(1f),
            bagTop + cuffHeight
        )
        canvas.drawRect(cuffRect, bagFoldPaint)

        // Handle attachment eyelets
        val eyeletY = bagTop + dpToPx(7f)
        val eyeletRadius = dpToPx(3f)
        canvas.drawCircle(centerX - handleRadius, eyeletY, eyeletRadius, eyeletPaint)
        canvas.drawCircle(centerX + handleRadius, eyeletY, eyeletRadius, eyeletPaint)

        canvas.restore()

        // 2. Draw "NusaMart" text fading in below the bag
        textPaint.alpha = textAlpha
        val textY = bagBottom + dpToPx(42f)
        canvas.drawText("NusaMart", centerX, textY, textPaint)
    }

    fun startSplashAnimation(onFinished: () -> Unit) {
        animator?.cancel()

        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 2000L
            interpolator = DecelerateInterpolator()

            addUpdateListener { animation ->
                val progress = animation.animatedValue as Float
                bagScale = progress
                textAlpha = (progress * 255f).toInt().coerceIn(0, 255)
                invalidate()
            }

            addListener(object : AnimatorListenerAdapter() {
                private var wasCanceled = false

                override fun onAnimationCancel(animation: Animator?) {
                    wasCanceled = true
                }

                override fun onAnimationEnd(animation: Animator?) {
                    if (!wasCanceled) {
                        onFinished()
                    }
                }
            })

            start()
        }
    }

    override fun onDetachedFromWindow() {
        animator?.cancel()
        super.onDetachedFromWindow()
    }

    private fun dpToPx(dp: Float): Float =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp, resources.displayMetrics)

    private fun spToPx(): Float =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 30.0F, resources.displayMetrics)
}