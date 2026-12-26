package com.example.walk2lose.social

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.example.walk2lose.data.ProfilePhotoHelper

/**
 * Generates crisp offscreen MapLibre marker bitmaps for a friend's live location
 * showing either their circular profile photo or coral gradient initials plus a
 * high-contrast name pill that stays readable on both Light and Dark 3D maps.
 */
object DuelMapMarkerHelper {

    fun createOpponentPinBitmap(
        displayName: String,
        initials: String,
        photoBase64: String
    ): Bitmap {
        val width = 144
        val height = 168
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val cx = width / 2f
        val cy = 54f
        val outerRadius = 43f
        val innerRadius = 37f

        // Soft drop shadow behind circle
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#3D000000")
        }
        canvas.drawCircle(cx, cy + 4f, outerRadius, shadowPaint)

        // Coral pointer triangle anchoring the bottom tip near (72, 124)
        val pointerPath = Path().apply {
            moveTo(cx - 16f, cy + 31f)
            lineTo(cx + 16f, cy + 31f)
            lineTo(cx, 124f)
            close()
        }
        val coralPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#EA580C")
        }
        canvas.drawPath(pointerPath, coralPaint)

        // White border ring + coral rim
        val whiteRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        canvas.drawCircle(cx, cy, outerRadius, coralPaint)
        canvas.drawCircle(cx, cy, outerRadius - 4f, whiteRingPaint)

        // Avatar photo or coral gradient initials inside circle
        val avatarBitmap = ProfilePhotoHelper.decodeAvatarBitmap(photoBase64)
        if (avatarBitmap != null) {
            val clipPath = Path().apply { addCircle(cx, cy, innerRadius, Path.Direction.CW) }
            canvas.save()
            canvas.clipPath(clipPath)
            val dst = RectF(cx - innerRadius, cy - innerRadius, cx + innerRadius, cy + innerRadius)
            canvas.drawBitmap(
                avatarBitmap,
                null,
                dst,
                Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            )
            canvas.restore()
        } else {
            val gradPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    cx - innerRadius, cy - innerRadius,
                    cx + innerRadius, cy + innerRadius,
                    Color.parseColor("#EA580C"),
                    Color.parseColor("#FB923C"),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawCircle(cx, cy, innerRadius, gradPaint)
            val initialsText = initials.ifBlank { displayName.take(1) }.take(2).uppercase()
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 28f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val fm = textPaint.fontMetrics
            val baseline = cy - (fm.ascent + fm.descent) / 2f
            canvas.drawText(initialsText, cx, baseline, textPaint)
        }

        // High-contrast dark pill label underneath pin
        val shortName = displayName.trim().substringBefore(" ").ifBlank { "Rakip" }.take(11)
        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E60F172A")
        }
        val pillBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#80FB923C")
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 18f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val textWidth = namePaint.measureText(shortName)
        val pillHalfW = (textWidth / 2f + 16f).coerceIn(34f, 68f)
        val pillRect = RectF(cx - pillHalfW, 130f, cx + pillHalfW, 162f)
        canvas.drawRoundRect(pillRect, 16f, 16f, pillPaint)
        canvas.drawRoundRect(pillRect, 16f, 16f, pillBorder)
        val nfm = namePaint.fontMetrics
        val nameBaseline = pillRect.centerY() - (nfm.ascent + nfm.descent) / 2f
        canvas.drawText(shortName, cx, nameBaseline, namePaint)

        return bitmap
    }
}
