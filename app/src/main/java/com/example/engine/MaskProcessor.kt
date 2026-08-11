package com.example.engine

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.Shader
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class BackdropType {
    TRANSPARENT,
    SOLID_COLOR,
    STUDIO_PRESET,
    CUSTOM_IMAGE
}

enum class StudioPreset {
    LIGHT_STUDIO,
    DARK_NEON,
    SUNSET_GLOW,
    URBAN_BOKEH,
    PASTEL_GRADIENT
}

data class BackdropConfig(
    val type: BackdropType = BackdropType.TRANSPARENT,
    val solidColor: Int = Color.WHITE,
    val preset: StudioPreset = StudioPreset.LIGHT_STUDIO,
    val customImage: Bitmap? = null,
    val blurRadius: Float = 0f
)

object MaskProcessor {

    suspend fun applyEdgeTuningAndTouchUp(
        maskBitmap: Bitmap,
        featherRadius: Float,
        edgeShift: Float
    ): Bitmap = withContext(Dispatchers.Default) {
        var processed = maskBitmap

        if (edgeShift != 0f) {
            processed = shiftEdges(processed, edgeShift)
        }

        if (featherRadius > 0.5f) {
            processed = blurAlphaChannel(processed, featherRadius)
        }

        return@withContext processed
    }

    private fun blurAlphaChannel(src: Bitmap, radius: Float): Bitmap {
        val width = src.width
        val height = src.height
        val output = src.copy(Bitmap.Config.ARGB_8888, true)

        val pixels = IntArray(width * height)
        output.getPixels(pixels, 0, width, 0, 0, width, height)

        val r = radius.roundToInt().coerceIn(1, 25)
        fastBlurAlpha(pixels, width, height, r)

        output.setPixels(pixels, 0, width, 0, 0, width, height)
        return output
    }

    private fun fastBlurAlpha(pixels: IntArray, w: Int, h: Int, radius: Int) {
        val wm = w - 1
        val hm = h - 1
        val wh = w * h
        val div = radius + radius + 1

        val a = IntArray(wh)
        var vmin = IntArray(max(w, h))

        var divsum = (div + 1) shr 1
        divsum *= divsum
        val dv = IntArray(256 * divsum)
        for (i in 0 until 256 * divsum) {
            dv[i] = (i / divsum)
        }

        var yw = 0
        var yi = 0

        val stack = IntArray(div)
        var stackpointer: Int
        var stackstart: Int
        var rbs: Int
        val r1 = radius + 1

        for (y in 0 until h) {
            var asum = 0
            for (i in -radius..radius) {
                val p = pixels[yi + min(wm, max(i, 0))]
                val alpha = (p shr 24) and 0xFF
                val r1i = r1 - Math.abs(i)
                asum += alpha * r1i
                if (i >= 0) stack[i] = alpha
            }

            for (x in 0 until w) {
                a[yi] = dv[asum]

                asum -= stack[0]
                stackstart = radius - 0 + 1
                if (stackstart >= div) stackstart -= div

                val p = pixels[yw + min(x + radius + 1, wm)]
                val alpha = (p shr 24) and 0xFF
                stack[0] = alpha

                asum += alpha * r1

                yw++
                yi++
            }
            yw += w - w
        }

        for (x in 0 until w) {
            var asum = 0
            yp = -radius * w
            for (i in -radius..radius) {
                yi = max(0, yp) + x
                val alpha = a[yi]
                val r1i = r1 - Math.abs(i)
                asum += alpha * r1i
                if (i >= 0) stack[i] = alpha
                yp += w
            }
            yi = x
            for (y in 0 until h) {
                val origColor = pixels[yi]
                val newAlpha = dv[asum]
                pixels[yi] = (newAlpha shl 24) or (origColor and 0x00FFFFFF)

                asum -= stack[0]
                val p = a[min(yi + r1 * w, wh - 1)]
                stack[0] = p

                asum += p * r1
                yi += w
            }
        }
    }

    private var yp = 0

    private fun shiftEdges(src: Bitmap, shiftValue: Float): Bitmap {
        val width = src.width
        val height = src.height
        val output = src.copy(Bitmap.Config.ARGB_8888, true)

        val srcPixels = IntArray(width * height)
        val dstPixels = IntArray(width * height)
        src.getPixels(srcPixels, 0, width, 0, 0, width, height)

        val radius = Math.abs(shiftValue).roundToInt().coerceIn(1, 15)
        val isExpand = shiftValue > 0

        for (y in 0 until height) {
            for (x in 0 until width) {
                val idx = y * width + x
                val currentAlpha = (srcPixels[idx] shr 24) and 0xFF

                var targetAlpha = currentAlpha
                for (dy in -radius..radius) {
                    val ny = (y + dy).coerceIn(0, height - 1)
                    for (dx in -radius..radius) {
                        val nx = (x + dx).coerceIn(0, width - 1)
                        val neighborAlpha = (srcPixels[ny * width + nx] shr 24) and 0xFF

                        targetAlpha = if (isExpand) {
                            max(targetAlpha, neighborAlpha)
                        } else {
                            min(targetAlpha, neighborAlpha)
                        }
                    }
                }
                dstPixels[idx] = (targetAlpha shl 24) or (srcPixels[idx] and 0x00FFFFFF)
            }
        }

        output.setPixels(dstPixels, 0, width, 0, 0, width, height)
        return output
    }

    fun applyTouchUpDraw(
        maskBitmap: Bitmap,
        isBrush: Boolean,
        touchX: Float,
        touchY: Float,
        brushRadius: Float
    ): Bitmap {
        val mutableMask = maskBitmap.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(mutableMask)

        val paint = Paint().apply {
            isAntiAlias = true
            style = Paint.Style.FILL
            if (isBrush) {
                color = Color.WHITE
                xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_OVER)
            } else {
                color = Color.TRANSPARENT
                xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
            }
        }

        canvas.drawCircle(touchX, touchY, brushRadius, paint)
        return mutableMask
    }

    suspend fun createCompositeImage(
        originalBitmap: Bitmap,
        maskBitmap: Bitmap,
        config: BackdropConfig
    ): Bitmap = withContext(Dispatchers.Default) {
        val width = originalBitmap.width
        val height = originalBitmap.height

        val cutOutForeground = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val fgCanvas = Canvas(cutOutForeground)

        fgCanvas.drawBitmap(originalBitmap, 0f, 0f, null)

        val maskPaint = Paint().apply {
            isAntiAlias = true
            xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
        }
        fgCanvas.drawBitmap(maskBitmap, 0f, 0f, maskPaint)

        val resultBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(resultBitmap)

        when (config.type) {
            BackdropType.TRANSPARENT -> {
                canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
            }
            BackdropType.SOLID_COLOR -> {
                canvas.drawColor(config.solidColor)
            }
            BackdropType.STUDIO_PRESET -> {
                drawPresetBackdrop(canvas, width, height, config.preset)
            }
            BackdropType.CUSTOM_IMAGE -> {
                config.customImage?.let { custom ->
                    var scaledBg = Bitmap.createScaledBitmap(custom, width, height, true)
                    if (config.blurRadius > 1f) {
                        scaledBg = blurBitmap(scaledBg, config.blurRadius)
                    }
                    canvas.drawBitmap(scaledBg, 0f, 0f, null)
                } ?: canvas.drawColor(Color.WHITE)
            }
        }

        canvas.drawBitmap(cutOutForeground, 0f, 0f, null)
        cutOutForeground.recycle()

        return@withContext resultBitmap
    }

    private fun drawPresetBackdrop(canvas: Canvas, width: Int, height: Int, preset: StudioPreset) {
        val paint = Paint().apply { isAntiAlias = true }
        val w = width.toFloat()
        val h = height.toFloat()

        when (preset) {
            StudioPreset.LIGHT_STUDIO -> {
                paint.shader = LinearGradient(0f, 0f, w, h, intArrayOf(Color.parseColor("#F3F4F6"), Color.parseColor("#E5E7EB"), Color.parseColor("#D1D5DB")), null, Shader.TileMode.CLAMP)
                canvas.drawRect(0f, 0f, w, h, paint)
            }
            StudioPreset.DARK_NEON -> {
                paint.shader = LinearGradient(0f, 0f, w, h, intArrayOf(Color.parseColor("#0F172A"), Color.parseColor("#1E1B4B"), Color.parseColor("#311042")), null, Shader.TileMode.CLAMP)
                canvas.drawRect(0f, 0f, w, h, paint)
            }
            StudioPreset.SUNSET_GLOW -> {
                paint.shader = LinearGradient(0f, 0f, w, h, intArrayOf(Color.parseColor("#FF7E5F"), Color.parseColor("#FEB47B"), Color.parseColor("#FF6A88")), null, Shader.TileMode.CLAMP)
                canvas.drawRect(0f, 0f, w, h, paint)
            }
            StudioPreset.URBAN_BOKEH -> {
                paint.shader = LinearGradient(0f, 0f, 0f, h, intArrayOf(Color.parseColor("#1F2937"), Color.parseColor("#111827"), Color.parseColor("#030712")), null, Shader.TileMode.CLAMP)
                canvas.drawRect(0f, 0f, w, h, paint)
            }
            StudioPreset.PASTEL_GRADIENT -> {
                paint.shader = LinearGradient(0f, 0f, w, h, intArrayOf(Color.parseColor("#A1C4FD"), Color.parseColor("#C2E9FB"), Color.parseColor("#E0C3FC")), null, Shader.TileMode.CLAMP)
                canvas.drawRect(0f, 0f, w, h, paint)
            }
        }
    }

    fun blurBitmap(src: Bitmap, radius: Float): Bitmap {
        val width = src.width
        val height = src.height
        val output = src.copy(Bitmap.Config.ARGB_8888, true)

        val pixels = IntArray(width * height)
        output.getPixels(pixels, 0, width, 0, 0, width, height)

        val r = radius.roundToInt().coerceIn(1, 25)
        fastBlurAlpha(pixels, width, height, r)

        output.setPixels(pixels, 0, width, 0, 0, width, height)
        return output
    }

    suspend fun saveImageToGallery(
        context: Context,
        bitmap: Bitmap,
        isPng: Boolean = true,
        folderName: String = "BGRemoverStudio"
    ): Uri? = withContext(Dispatchers.IO) {
        val fileName = "BGRemover_${System.currentTimeMillis()}.${if (isPng) "png" else "jpg"}"

        return@withContext if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val contentValues = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, if (isPng) "image/png" else "image/jpeg")
                put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/$folderName")
            }

            val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
            uri?.let { destinationUri ->
                context.contentResolver.openOutputStream(destinationUri)?.use { outputStream ->
                    val format = if (isPng) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
                    bitmap.compress(format, 100, outputStream)
                }
            }
            uri
        } else {
            val picturesDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
            val appDir = File(picturesDir, folderName).apply { if (!exists()) mkdirs() }
            val file = File(appDir, fileName)

            FileOutputStream(file).use { outputStream ->
                val format = if (isPng) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
                bitmap.compress(format, 100, outputStream)
            }
            Uri.fromFile(file)
        }
    }
}
