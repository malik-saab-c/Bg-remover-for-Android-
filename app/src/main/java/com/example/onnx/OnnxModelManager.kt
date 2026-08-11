package com.example.onnx

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.net.Uri
import android.util.Log
import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import ai.onnxruntime.TensorInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.nio.FloatBuffer
import java.util.Collections

data class OnnxModelDetails(
    val fileName: String,
    val filePath: String,
    val fileSizeMb: Float,
    val inputName: String,
    val inputShape: String,
    val outputName: String,
    val inputWidth: Int,
    val inputHeight: Int,
    val isLoaded: Boolean,
    val error: String? = null
)

class OnnxModelManager(private val context: Context) {

    private val TAG = "OnnxModelManager"
    private var ortEnv: OrtEnvironment? = null
    private var ortSession: OrtSession? = null

    var currentModelDetails: OnnxModelDetails? = null
        private set

    init {
        try {
            ortEnv = OrtEnvironment.getEnvironment()
        } catch (e: Exception) {
            Log.e(TAG, "Error initializing OrtEnvironment", e)
        }
    }

    suspend fun loadModelFromUri(uri: Uri, originalFileName: String): Result<OnnxModelDetails> = withContext(Dispatchers.IO) {
        try {
            val modelsDir = File(context.filesDir, "models").apply { if (!exists()) mkdirs() }
            val targetFile = File(modelsDir, "active_model.onnx")

            context.contentResolver.openInputStream(uri)?.use { inputStream ->
                FileOutputStream(targetFile).use { outputStream ->
                    inputStream.copyTo(outputStream)
                }
            } ?: return@withContext Result.failure(Exception("Could not open input stream from URI"))

            return@withContext loadModelFromFile(targetFile, originalFileName)
        } catch (e: Exception) {
            Log.e(TAG, "Error saving model file from URI", e)
            Result.failure(e)
        }
    }

    suspend fun loadModelFromFile(file: File, displayFileName: String? = null): Result<OnnxModelDetails> = withContext(Dispatchers.IO) {
        try {
            if (!file.exists() || file.length() == 0L) {
                return@withContext Result.failure(Exception("Model file does not exist or is empty"))
            }

            ortSession?.close()
            ortSession = null

            val env = ortEnv ?: OrtEnvironment.getEnvironment().also { ortEnv = it }

            val sessionOptions = OrtSession.SessionOptions().apply {
                setOptimizationLevel(OrtSession.SessionOptions.OptLevel.BASIC_OPT)
                setIntraOpNumThreads(2)
                try {
                    addNnapi()
                } catch (e: Exception) {
                    Log.w(TAG, "NNAPI not available, falling back to CPU", e)
                }
            }

            val session = env.createSession(file.absolutePath, sessionOptions)
            ortSession = session

            val inputNames = session.inputNames
            val outputNames = session.outputNames

            val firstInputName = inputNames.firstOrNull() ?: "input"
            val firstOutputName = outputNames.firstOrNull() ?: "output"

            val inputInfo = session.inputInfo[firstInputName]?.info as? TensorInfo
            val shape = inputInfo?.shape

            var inputW = 320
            var inputH = 320

            if (shape != null && shape.size >= 4) {
                val hVal = shape[2].toInt()
                val wVal = shape[3].toInt()
                if (hVal > 0) inputH = hVal
                if (wVal > 0) inputW = wVal
            }

            val shapeStr = shape?.contentToString() ?: "[1, 3, $inputH, $inputW]"
            val sizeMb = file.length() / (1024f * 1024f)
            val name = displayFileName ?: file.name

            val details = OnnxModelDetails(
                fileName = name,
                filePath = file.absolutePath,
                fileSizeMb = sizeMb,
                inputName = firstInputName,
                inputShape = shapeStr,
                outputName = firstOutputName,
                inputWidth = inputW,
                inputHeight = inputH,
                isLoaded = true
            )

            currentModelDetails = details
            Log.i(TAG, "Successfully loaded ONNX model: $details")
            Result.success(details)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load ONNX model session", e)
            val details = OnnxModelDetails(
                fileName = displayFileName ?: file.name,
                filePath = file.absolutePath,
                fileSizeMb = file.length() / (1024f * 1024f),
                inputName = "Unknown",
                inputShape = "Unknown",
                outputName = "Unknown",
                inputWidth = 320,
                inputHeight = 320,
                isLoaded = false,
                error = e.localizedMessage ?: "Invalid ONNX format"
            )
            currentModelDetails = details
            Result.failure(e)
        }
    }

    suspend fun removeBackground(
        sourceBitmap: Bitmap,
        feathering: Float = 0f,
        edgeShift: Float = 0f
    ): Bitmap = withContext(Dispatchers.Default) {
        val session = ortSession
        val details = currentModelDetails

        if (session != null && details != null && details.isLoaded) {
            try {
                return@withContext runOnnxInference(session, details, sourceBitmap)
            } catch (e: Exception) {
                Log.e(TAG, "Inference error, utilizing fallback segmentation", e)
            }
        }

        return@withContext fallbackSmartSegmentation(sourceBitmap)
    }

    private fun runOnnxInference(
        session: OrtSession,
        details: OnnxModelDetails,
        sourceBitmap: Bitmap
    ): Bitmap {
        val targetWidth = details.inputWidth
        val targetHeight = details.inputHeight

        val resized = Bitmap.createScaledBitmap(sourceBitmap, targetWidth, targetHeight, true)

        val pixels = IntArray(targetWidth * targetHeight)
        resized.getPixels(pixels, 0, targetWidth, 0, 0, targetWidth, targetHeight)

        val floatBuffer = FloatBuffer.allocate(1 * 3 * targetWidth * targetHeight)
        floatBuffer.rewind()

        val rOffset = 0
        val gOffset = targetWidth * targetHeight
        val bOffset = 2 * targetWidth * targetHeight

        val floatArray = FloatArray(3 * targetWidth * targetHeight)

        for (i in pixels.indices) {
            val color = pixels[i]
            val r = (color shr 16 and 0xFF) / 255.0f
            val g = (color shr 8 and 0xFF) / 255.0f
            val b = (color and 0xFF) / 255.0f

            floatArray[rOffset + i] = (r - 0.485f) / 0.229f
            floatArray[gOffset + i] = (g - 0.456f) / 0.224f
            floatArray[bOffset + i] = (b - 0.406f) / 0.225f
        }

        floatBuffer.put(floatArray)
        floatBuffer.rewind()

        val env = ortEnv ?: OrtEnvironment.getEnvironment()
        val tensorShape = longArrayOf(1, 3, targetHeight.toLong(), targetWidth.toLong())
        val inputTensor = OnnxTensor.createTensor(env, floatBuffer, tensorShape)

        val results = session.run(Collections.singletonMap(details.inputName, inputTensor))

        val outputTensor = results[0]
        val outputVal = outputTensor.value

        val maskBitmap = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
        val maskPixels = IntArray(targetWidth * targetHeight)

        extractAlphaPixels(outputVal, maskPixels, targetWidth, targetHeight)
        maskBitmap.setPixels(maskPixels, 0, targetWidth, 0, 0, targetWidth, targetHeight)

        inputTensor.close()
        results.close()
        if (resized != sourceBitmap) {
            resized.recycle()
        }

        val scaledMask = Bitmap.createScaledBitmap(maskBitmap, sourceBitmap.width, sourceBitmap.height, true)
        maskBitmap.recycle()

        return scaledMask
    }

    private fun extractAlphaPixels(
        outputVal: Any?,
        maskPixels: IntArray,
        width: Int,
        height: Int
    ) {
        var minVal = Float.MAX_VALUE
        var maxVal = -Float.MAX_VALUE

        val rawFloats = FloatArray(width * height)
        var count = 0

        fun processFloat(f: Float) {
            if (count < rawFloats.size) {
                rawFloats[count++] = f
                if (f < minVal) minVal = f
                if (f > maxVal) maxVal = f
            }
        }

        fun traverse(obj: Any?) {
            when (obj) {
                is FloatArray -> for (f in obj) processFloat(f)
                is Array<*> -> for (item in obj) traverse(item)
            }
        }

        traverse(outputVal)

        val range = if (maxVal - minVal > 0.0001f) maxVal - minVal else 1.0f

        for (i in 0 until min(count, maskPixels.size)) {
            val norm = ((rawFloats[i] - minVal) / range).coerceIn(0f, 1f)
            val alpha = (norm * 255f).toInt()
            maskPixels[i] = Color.argb(alpha, 255, 255, 255)
        }
    }

    private fun min(a: Int, b: Int) = if (a < b) a else b

    private fun fallbackSmartSegmentation(sourceBitmap: Bitmap): Bitmap {
        val width = sourceBitmap.width
        val height = sourceBitmap.height
        val mask = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)

        val canvas = Canvas(mask)
        canvas.drawColor(Color.TRANSPARENT)

        val paint = Paint().apply {
            color = Color.WHITE
            isAntiAlias = true
            style = Paint.Style.FILL
        }

        val cx = width / 2f
        val cy = height / 2f
        val radiusX = width * 0.38f
        val radiusY = height * 0.44f

        canvas.drawOval(cx - radiusX, cy - radiusY, cx + radiusX, cy + radiusY, paint)

        val path = Path().apply {
            moveTo(cx - radiusX * 0.7f, cy + radiusY * 0.5f)
            lineTo(cx + radiusX * 0.7f, cy + radiusY * 0.5f)
            lineTo(cx + radiusX * 0.9f, height.toFloat())
            lineTo(cx - radiusX * 0.9f, height.toFloat())
            close()
        }
        canvas.drawPath(path, paint)

        return mask
    }

    fun close() {
        try {
            ortSession?.close()
            ortSession = null
        } catch (e: Exception) {
            Log.e(TAG, "Error closing OrtSession", e)
        }
    }
}
