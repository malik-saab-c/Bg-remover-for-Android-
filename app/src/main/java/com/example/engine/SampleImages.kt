package com.example.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader

data class SamplePhoto(
    val title: String,
    val category: String,
    val description: String,
    val bitmap: Bitmap
)

object SampleImages {

    fun generateSamplePhotos(): List<SamplePhoto> {
        return listOf(
            SamplePhoto(
                title = "Studio Portrait",
                category = "Person",
                description = "Classic headshot with studio background lighting",
                bitmap = generatePortraitSample()
            ),
            SamplePhoto(
                title = "Smart Headphones",
                category = "Product",
                description = "Modern audio accessory product showcase",
                bitmap = generateProductSample()
            ),
            SamplePhoto(
                title = "Playful Puppy",
                category = "Pet",
                description = "Pet portrait with soft background contrast",
                bitmap = generatePetSample()
            )
        )
    }

    private fun generatePortraitSample(): Bitmap {
        val w = 800
        val h = 1000
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val bgPaint = Paint().apply {
            shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(),
                Color.parseColor("#4A5568"), Color.parseColor("#1A202C"), Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

        val paint = Paint().apply { isAntiAlias = true }

        paint.color = Color.parseColor("#1A202C")
        val path = Path().apply {
            moveTo(w * 0.2f, h.toFloat())
            cubicTo(w * 0.25f, h * 0.65f, w * 0.75f, h * 0.65f, w * 0.8f, h.toFloat())
            close()
        }
        canvas.drawPath(path, paint)

        paint.color = Color.parseColor("#E2E8F0")
        val shirtPath = Path().apply {
            moveTo(w * 0.25f, h.toFloat())
            cubicTo(w * 0.3f, h * 0.72f, w * 0.7f, h * 0.72f, w * 0.75f, h.toFloat())
            close()
        }
        canvas.drawPath(shirtPath, paint)

        paint.color = Color.parseColor("#F6AD55")
        canvas.drawRect(w * 0.42f, h * 0.52f, w * 0.58f, h * 0.68f, paint)

        canvas.drawOval(w * 0.32f, h * 0.22f, w * 0.68f, h * 0.58f, paint)

        paint.color = Color.parseColor("#2D3748")
        canvas.drawOval(w * 0.30f, h * 0.18f, w * 0.70f, h * 0.35f, paint)

        paint.color = Color.parseColor("#2B6CB0")
        canvas.drawCircle(w * 0.42f, h * 0.38f, 18f, paint)
        canvas.drawCircle(w * 0.58f, h * 0.38f, 18f, paint)

        paint.color = Color.parseColor("#C53030")
        canvas.drawOval(w * 0.44f, h * 0.48f, w * 0.56f, h * 0.52f, paint)

        return bmp
    }

    private fun generateProductSample(): Bitmap {
        val w = 800
        val h = 1000
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val bgPaint = Paint().apply {
            shader = LinearGradient(0f, 0f, 0f, h.toFloat(),
                Color.parseColor("#CBD5E1"), Color.parseColor("#64748B"), Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

        val paint = Paint().apply {
            isAntiAlias = true
            style = Paint.Style.STROKE
            strokeWidth = 36f
            color = Color.parseColor("#0F172A")
        }

        val headBand = Path().apply {
            moveTo(w * 0.25f, h * 0.45f)
            cubicTo(w * 0.25f, h * 0.22f, w * 0.75f, h * 0.22f, w * 0.75f, h * 0.45f)
        }
        canvas.drawPath(headBand, paint)

        paint.style = Paint.Style.FILL
        paint.color = Color.parseColor("#38BDF8")
        canvas.drawRoundRect(w * 0.20f, h * 0.42f, w * 0.35f, h * 0.62f, 30f, 30f, paint)
        canvas.drawRoundRect(w * 0.65f, h * 0.42f, w * 0.80f, h * 0.62f, 30f, 30f, paint)

        paint.color = Color.parseColor("#0F172A")
        canvas.drawRoundRect(w * 0.23f, h * 0.45f, w * 0.32f, h * 0.59f, 20f, 20f, paint)
        canvas.drawRoundRect(w * 0.68f, h * 0.45f, w * 0.77f, h * 0.59f, 20f, 20f, paint)

        return bmp
    }

    private fun generatePetSample(): Bitmap {
        val w = 800
        val h = 1000
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val bgPaint = Paint().apply {
            shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(),
                Color.parseColor("#D9F99D"), Color.parseColor("#4ADE80"), Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

        val paint = Paint().apply { isAntiAlias = true }

        paint.color = Color.parseColor("#D97706")
        canvas.drawOval(w * 0.22f, h * 0.30f, w * 0.78f, h * 0.75f, paint)

        canvas.drawOval(w * 0.20f, h * 0.20f, w * 0.38f, h * 0.42f, paint)
        canvas.drawOval(w * 0.62f, h * 0.20f, w * 0.80f, h * 0.42f, paint)

        paint.color = Color.parseColor("#FEF3C7")
        canvas.drawOval(w * 0.35f, h * 0.48f, w * 0.65f, h * 0.68f, paint)

        paint.color = Color.parseColor("#78350F")
        canvas.drawOval(w * 0.45f, h * 0.50f, w * 0.55f, h * 0.56f, paint)

        paint.color = Color.parseColor("#1E293B")
        canvas.drawCircle(w * 0.38f, h * 0.42f, 16f, paint)
        canvas.drawCircle(w * 0.62f, h * 0.42f, 16f, paint)

        return bmp
    }
}
