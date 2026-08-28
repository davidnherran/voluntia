package org.rise.app.ui.share

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import java.io.File
import java.io.FileOutputStream
import org.rise.app.R

/** Everything the share image needs — already localized by the caller. */
data class ShareStats(
    val name: String,
    val profession: String?,
    val photoPath: String?,
    val valueText: String,
    val valueLabel: String,
    val hours: String,
    val hoursLabel: String,
    val people: String,
    val peopleLabel: String,
    val interventions: String,
    val interventionsLabel: String,
    val score: Int,
    val reliabilityLabel: String,
    val tier: String,
    val badgesEarned: Int,
    val badgesTotal: Int,
    val badgesLabel: String,
    val tagline: String,
)

/**
 * Renders a polished, shareable "impact" image (Duolingo-style) to a PNG in the app cache and returns
 * the file. Pure android.graphics — no dependencies. Share it via FileProvider + ACTION_SEND image/png.
 */
object ImpactShareCard {
    private const val W = 1080
    private const val H = 1500

    fun render(context: Context, d: ShareStats): File {
        val bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.WHITE)

        val coral = Color.parseColor("#FF5A5F")
        val coralSoft = Color.parseColor("#FFE4E4")
        val valuePink = Color.parseColor("#FFE9E9")
        val ink = Color.parseColor("#222B31")
        val muted = Color.parseColor("#6B7683")
        val mist = Color.parseColor("#F3F4F6")

        val bold = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        val reg = Typeface.SANS_SERIF
        val cx = W / 2f
        val p = Paint(Paint.ANTI_ALIAS_FLAG)

        fun text(s: String, x: Float, y: Float, size: Float, color: Int, tf: Typeface, align: Paint.Align = Paint.Align.CENTER) {
            p.style = Paint.Style.FILL
            p.typeface = tf
            p.textSize = size
            p.color = color
            p.textAlign = align
            c.drawText(s, x, y, p)
        }

        // Logo lockup
        val logo = runCatching { BitmapFactory.decodeResource(context.resources, R.drawable.logo_voluntia) }.getOrNull()
        if (logo != null) {
            val lw = 300f
            val lh = lw * logo.height / logo.width
            c.drawBitmap(logo, null, RectF(cx - lw / 2, 70f, cx + lw / 2, 70f + lh), p)
        }

        // Avatar (photo or initials) in a coral-soft circle
        val avCy = 470f
        val r = 110f
        p.style = Paint.Style.FILL
        p.color = coralSoft
        c.drawCircle(cx, avCy, r, p)
        val photo = d.photoPath?.let { runCatching { BitmapFactory.decodeFile(it) }.getOrNull() }
        if (photo != null) {
            c.save()
            c.clipPath(Path().apply { addCircle(cx, avCy, r, Path.Direction.CW) })
            c.drawBitmap(photo, squareCrop(photo), RectF(cx - r, avCy - r, cx + r, avCy + r), p)
            c.restore()
        } else {
            text(d.name.take(2).uppercase(), cx, avCy + 28f, 78f, coral, bold)
        }

        // Name + profession
        text(d.name, cx, 660f, 64f, ink, bold)
        d.profession?.let { text(it, cx, 712f, 40f, muted, reg) }

        // Value banner
        val vTop = 772f
        p.style = Paint.Style.FILL
        p.color = coral
        c.drawRoundRect(RectF(80f, vTop, W - 80f, vTop + 168f), 40f, 40f, p)
        text(d.valueText, cx, vTop + 92f, 66f, Color.WHITE, bold)
        text(d.valueLabel, cx, vTop + 140f, 33f, valuePink, reg)

        // Three stats with light dividers
        val sy = 1055f
        val colX = floatArrayOf(W * 0.22f, W * 0.5f, W * 0.78f)
        val nums = arrayOf(d.hours, d.people, d.interventions)
        val labs = arrayOf(d.hoursLabel, d.peopleLabel, d.interventionsLabel)
        for (i in 0..2) {
            text(nums[i], colX[i], sy, 58f, ink, bold)
            text(labs[i], colX[i], sy + 44f, 29f, muted, reg)
        }
        p.color = mist
        p.strokeWidth = 2f
        c.drawLine(W * 0.36f, sy - 52f, W * 0.36f, sy + 30f, p)
        c.drawLine(W * 0.64f, sy - 52f, W * 0.64f, sy + 30f, p)

        // Reliability + badges pill
        p.style = Paint.Style.FILL
        p.color = mist
        c.drawRoundRect(RectF(80f, 1180f, W - 80f, 1306f), 30f, 30f, p)
        text("${d.reliabilityLabel}  ${d.score}/100  ·  ${d.tier}", cx, 1242f, 38f, ink, bold)
        text("${d.badgesEarned}/${d.badgesTotal}  ${d.badgesLabel}", cx, 1286f, 30f, muted, reg)

        // Tagline footer
        text(d.tagline, cx, 1404f, 42f, coral, bold)
        text("voluntia.app", cx, 1452f, 30f, muted, reg)

        val dir = File(context.cacheDir, "shared").apply { mkdirs() }
        val file = File(dir, "impacto.png")
        FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return file
    }

    private fun squareCrop(b: Bitmap): Rect =
        if (b.width > b.height) {
            val x = (b.width - b.height) / 2
            Rect(x, 0, x + b.height, b.height)
        } else {
            val y = (b.height - b.width) / 2
            Rect(0, y, b.width, y + b.width)
        }
}
