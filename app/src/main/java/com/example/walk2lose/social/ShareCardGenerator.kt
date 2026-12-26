package com.example.walk2lose.social

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.walk2lose.data.ProfilePhotoHelper
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ShareCardGenerator {

    fun shareWorkoutCard(
        context: Context,
        title: String,
        subtitle: String,
        steps: Int,
        calories: Int,
        duration: String,
        distanceKm: Double,
        userName: String = "",
        avatarBase64: String = ""
    ) {
        try {
            val bitmap = renderCardBitmap(
                title = title,
                subtitle = subtitle,
                steps = steps,
                calories = calories,
                duration = duration,
                distanceKm = distanceKm,
                userName = userName,
                avatarBase64 = avatarBase64
            )

            val sharedDir = File(context.cacheDir, "shared_cards").apply { mkdirs() }
            val imageFile = File(sharedDir, "walk2lose_share_${System.currentTimeMillis()}.png")
            FileOutputStream(imageFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            bitmap.recycle()

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                imageFile
            )

            val caption = buildString {
                append("Walk2Lose ile ")
                append("%,d adım yürüdüm".format(steps))
                if (distanceKm > 0.0) append(" (%.2f km)".format(distanceKm))
                append(" ve $calories kcal yaktım!")
                if (duration.isNotBlank()) append(" Süre: $duration")
                append(" #Walk2Lose #Yürüyüş")
            }

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, caption)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Sosyal Medyada Paylaş"))
        } catch (e: Exception) {
            Toast.makeText(
                context,
                "Paylaşım kartı oluşturulamadı: ${e.localizedMessage}",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun renderCardBitmap(
        title: String,
        subtitle: String,
        steps: Int,
        calories: Int,
        duration: String,
        distanceKm: Double,
        userName: String,
        avatarBase64: String
    ): Bitmap {
        val width = 1080
        val height = 1350
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Deep emerald-to-slate background gradient
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(
                    Color.parseColor("#042F2E"),
                    Color.parseColor("#064E3B"),
                    Color.parseColor("#0B1120")
                ),
                floatArrayOf(0f, 0.48f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Ambient emerald glow top-left
        val glowPaint1 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                180f, 220f, 520f,
                Color.parseColor("#4410B981"),
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(180f, 220f, 520f, glowPaint1)

        // Ambient coral glow bottom-right
        val glowPaint2 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                920f, 1120f, 500f,
                Color.parseColor("#33EA580C"),
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(920f, 1120f, 500f, glowPaint2)

        // Draw Walk2Lose emblem top-left
        val badgeRect = RectF(84f, 88f, 200f, 204f)
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                badgeRect.left, badgeRect.top, badgeRect.right, badgeRect.bottom,
                Color.parseColor("#059669"),
                Color.parseColor("#34D399"),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(badgeRect, 30f, 30f, badgePaint)

        val trailPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = 9f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val trail = Path().apply {
            moveTo(badgeRect.left + 26f, badgeRect.top + 52f)
            cubicTo(
                badgeRect.left + 32f, badgeRect.top + 86f,
                badgeRect.left + 44f, badgeRect.top + 86f,
                badgeRect.left + 52f, badgeRect.top + 62f
            )
            cubicTo(
                badgeRect.left + 58f, badgeRect.top + 48f,
                badgeRect.left + 66f, badgeRect.top + 48f,
                badgeRect.left + 72f, badgeRect.top + 64f
            )
            cubicTo(
                badgeRect.left + 78f, badgeRect.top + 82f,
                badgeRect.left + 86f, badgeRect.top + 78f,
                badgeRect.left + 90f, badgeRect.top + 54f
            )
        }
        canvas.drawPath(trail, trailPaint)

        val pinPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FB923C") }
        canvas.drawCircle(badgeRect.left + 90f, badgeRect.top + 38f, 12f, pinPaint)
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        canvas.drawCircle(badgeRect.left + 90f, badgeRect.top + 38f, 5f, dotPaint)

        // Brand wordmark
        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 54f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText("Walk2Lose", 228f, 152f, brandPaint)

        val dateStr = SimpleDateFormat("d MMMM yyyy", Locale.forLanguageTag("tr")).format(Date())
        val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#A7F3D0")
            textSize = 30f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        canvas.drawText(dateStr, 228f, 194f, datePaint)

        // Hero title
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 78f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText(title, 84f, 360f, titlePaint)

        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            textSize = 36f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        canvas.drawText(subtitle, 84f, 418f, subtitlePaint)

        // 2x2 Frosted Stat Grid
        val cardFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#1AFFFFFF") }
        val cardBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#33FFFFFF")
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }

        val stats = listOf(
            Triple("ADIM", "%,d".format(steps), "#34D399"),
            Triple("KALORİ", "$calories kcal", "#FB923C"),
            Triple("SÜRE", duration.ifBlank { "--" }, "#818CF8"),
            Triple("MESAFE", if (distanceKm > 0) "%.2f km".format(distanceKm) else "--", "#38BDF8")
        )

        val gap = 32f
        val leftX = 84f
        val topY = 500f
        val tileW = (width - 168f - gap) / 2f
        val tileH = 260f

        stats.forEachIndexed { i, (label, value, hex) ->
            val col = i % 2
            val row = i / 2
            val x = leftX + col * (tileW + gap)
            val y = topY + row * (tileH + gap)
            val rect = RectF(x, y, x + tileW, y + tileH)
            canvas.drawRoundRect(rect, 36f, 36f, cardFill)
            canvas.drawRoundRect(rect, 36f, 36f, cardBorder)

            val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor(hex)
                textSize = 28f
                letterSpacing = 0.08f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = if (value.length > 9) 50f else 64f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            canvas.drawText(label, x + 36f, y + 76f, labelPaint)
            canvas.drawText(value, x + 36f, y + 178f, valuePaint)
        }

        // Bottom walker footer pill
        val footerRect = RectF(84f, 1110f, width - 84f, 1236f)
        canvas.drawRoundRect(footerRect, 32f, 32f, cardFill)
        canvas.drawRoundRect(footerRect, 32f, 32f, cardBorder)

        val avatarBitmap = ProfilePhotoHelper.decodeAvatarBitmap(avatarBase64)
        val textStartX = if (avatarBitmap != null) {
            val avatarSize = 76f
            val avatarLeft = footerRect.left + 26f
            val avatarTop = footerRect.top + 25f
            val cx = avatarLeft + avatarSize / 2f
            val cy = avatarTop + avatarSize / 2f
            val radius = avatarSize / 2f
            val clipPath = Path().apply { addCircle(cx, cy, radius, Path.Direction.CW) }
            canvas.save()
            canvas.clipPath(clipPath)
            val destRect = RectF(avatarLeft, avatarTop, avatarLeft + avatarSize, avatarTop + avatarSize)
            canvas.drawBitmap(avatarBitmap, null, destRect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            canvas.restore()
            val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                style = Paint.Style.STROKE
                strokeWidth = 3f
            }
            canvas.drawCircle(cx, cy, radius, ringPaint)
            footerRect.left + 124f
        } else {
            footerRect.left + 40f
        }

        val walkerLabel = if (userName.isNotBlank()) userName else "Walk2Lose Topluluğu"
        val footerTitle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 36f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val footerSub = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#A7F3D0")
            textSize = 26f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        canvas.drawText(walkerLabel, textStartX, footerRect.top + 56f, footerTitle)
        canvas.drawText("Adım At • Keşfet • Yarış  —  #Walk2Lose", textStartX, footerRect.top + 98f, footerSub)

        return bitmap
    }
}
