package com.example.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.AppPreferences
import com.example.data.EditHistoryEntity
import com.example.engine.BackdropConfig
import com.example.engine.BackdropType
import com.example.engine.MaskProcessor
import com.example.onnx.OnnxModelDetails
import com.example.onnx.OnnxModelManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.io.InputStream

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val TAG = "MainViewModel"
    private val appPrefs = AppPreferences(application)
    private val database = AppDatabase.getDatabase(application)
    private val modelManager = OnnxModelManager(application)

    private val _activeModelDetails = MutableStateFlow<OnnxModelDetails?>(null)
    val activeModelDetails: StateFlow<OnnxModelDetails?> = _activeModelDetails.asStateFlow()

    private val _isLoadingModel = MutableStateFlow(false)
    val isLoadingModel: StateFlow<Boolean> = _isLoadingModel.asStateFlow()

    private val _sourceBitmap = MutableStateFlow<Bitmap?>(null)
    val sourceBitmap: StateFlow<Bitmap?> = _sourceBitmap.asStateFlow()

    private val _rawMaskBitmap = MutableStateFlow<Bitmap?>(null)

    private val _processedMaskBitmap = MutableStateFlow<Bitmap?>(null)
    val processedMaskBitmap: StateFlow<Bitmap?> = _processedMaskBitmap.asStateFlow()

    private val _compositeBitmap = MutableStateFlow<Bitmap?>(null)
    val compositeBitmap: StateFlow<Bitmap?> = _compositeBitmap.asStateFlow()

    private val _featherRadius = MutableStateFlow(0f)
    val featherRadius: StateFlow<Float> = _featherRadius.asStateFlow()

    private val _edgeShift = MutableStateFlow(0f)
    val edgeShift: StateFlow<Float> = _edgeShift.asStateFlow()

    private val _backdropConfig = MutableStateFlow(BackdropConfig())
    val backdropConfig: StateFlow<BackdropConfig> = _backdropConfig.asStateFlow()

    private val _isProcessingImage = MutableStateFlow(false)
    val isProcessingImage: StateFlow<Boolean> = _isProcessingImage.asStateFlow()

    private val _brushRadius = MutableStateFlow(30f)
    val brushRadius: StateFlow<Float> = _brushRadius.asStateFlow()

    private val _isBrushMode = MutableStateFlow(true)
    val isBrushMode: StateFlow<Boolean> = _isBrushMode.asStateFlow()

    private val _isTouchUpActive = MutableStateFlow(false)
    val isTouchUpActive: StateFlow<Boolean> = _isTouchUpActive.asStateFlow()

    private val _isBeforeAfterActive = MutableStateFlow(false)
    val isBeforeAfterActive: StateFlow<Boolean> = _isBeforeAfterActive.asStateFlow()

    private val _recentEdits = MutableStateFlow<List<EditHistoryEntity>>(emptyList())
    val recentEdits: StateFlow<List<EditHistoryEntity>> = _recentEdits.asStateFlow()

    private val _exportMessage = MutableStateFlow<String?>(null)
    val exportMessage: StateFlow<String?> = _exportMessage.asStateFlow()

    init {
        viewModelScope.launch(Dispatchers.IO) {
            database.editHistoryDao().getAllHistory().collect { historyList ->
                _recentEdits.value = historyList
            }
        }
        restoreSavedModel()
    }

    private fun restoreSavedModel() {
        val savedPath = appPrefs.getSavedModelPath()
        val savedName = appPrefs.getSavedModelName()
        if (savedPath != null) {
            val file = File(savedPath)
            if (file.exists()) {
                viewModelScope.launch {
                    _isLoadingModel.value = true
                    val result = modelManager.loadModelFromFile(file, savedName)
                    _activeModelDetails.value = modelManager.currentModelDetails
                    _isLoadingModel.value = false
                }
            }
        }
    }

    fun loadModelFromUri(uri: Uri, name: String) {
        viewModelScope.launch {
            _isLoadingModel.value = true
            val result = modelManager.loadModelFromUri(uri, name)
            result.onSuccess { details ->
                appPrefs.saveModelDetails(
                    path = details.filePath,
                    fileName = details.fileName,
                    sizeMb = details.fileSizeMb,
                    shapeStr = details.inputShape
                )
                _activeModelDetails.value = details
                _exportMessage.value = "ONNX Model loaded: ${details.fileName}"
            }.onFailure { err ->
                _activeModelDetails.value = modelManager.currentModelDetails
                _exportMessage.value = "Failed to load ONNX model: ${err.message}"
            }
            _isLoadingModel.value = false
        }
    }

    fun setSourceImage(bitmap: Bitmap) {
        _sourceBitmap.value = bitmap
        _featherRadius.value = 0f
        _edgeShift.value = 0f
        _backdropConfig.value = BackdropConfig(type = BackdropType.TRANSPARENT)
        _isTouchUpActive.value = false
        _isBeforeAfterActive.value = false
        processCurrentPhoto()
    }

    fun setSourceImageFromUri(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val context = getApplication<Application>()
                val inputStream: InputStream? = context.contentResolver.openInputStream(uri)
                val options = BitmapFactory.Options().apply {
                    inJustDecodeBounds = true
                }
                BitmapFactory.decodeStream(inputStream, null, options)
                inputStream?.close()

                val maxDim = 1600
                var sampleSize = 1
                if (options.outHeight > maxDim || options.outWidth > maxDim) {
                    val heightRatio = Math.round(options.outHeight.toFloat() / maxDim.toFloat())
                    val widthRatio = Math.round(options.outWidth.toFloat() / maxDim.toFloat())
                    sampleSize = if (heightRatio > widthRatio) heightRatio else widthRatio
                }

                val decodeOptions = BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                }
                val freshStream = context.contentResolver.openInputStream(uri)
                val bitmap = BitmapFactory.decodeStream(freshStream, null, decodeOptions)
                freshStream?.close()

                if (bitmap != null) {
                    launch(Dispatchers.Main) {
                        setSourceImage(bitmap)
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to load image from URI", e)
            }
        }
    }

    fun processCurrentPhoto() {
        val src = _sourceBitmap.value ?: return
        viewModelScope.launch {
            _isProcessingImage.value = true
            val mask = modelManager.removeBackground(src)
            _rawMaskBitmap.value = mask
            updateMaskAndComposite()
            _isProcessingImage.value = false
        }
    }

    fun updateFeathering(value: Float) {
        _featherRadius.value = value
        updateMaskAndComposite()
    }

    fun updateEdgeShift(value: Float) {
        _edgeShift.value = value
        updateMaskAndComposite()
    }

    fun updateBackdrop(config: BackdropConfig) {
        _backdropConfig.value = config
        updateCompositeOnly()
    }

    fun setBrushRadius(radius: Float) {
        _brushRadius.value = radius
    }

    fun setBrushMode(isBrush: Boolean) {
        _isBrushMode.value = isBrush
    }

    fun toggleTouchUpMode() {
        _isTouchUpActive.value = !_isTouchUpActive.value
        if (_isTouchUpActive.value) {
            _isBeforeAfterActive.value = false
        }
    }

    fun toggleBeforeAfterMode() {
        _isBeforeAfterActive.value = !_isBeforeAfterActive.value
        if (_isBeforeAfterActive.value) {
            _isTouchUpActive.value = false
        }
    }

    fun applyTouchUpAt(touchX: Float, touchY: Float, canvasW: Int, canvasH: Int) {
        val currentMask = _processedMaskBitmap.value ?: return
        viewModelScope.launch(Dispatchers.Default) {
            val maskW = currentMask.width.toFloat()
            val maskH = currentMask.height.toFloat()

            val scaleX = maskW / canvasW.toFloat()
            val scaleY = maskH / canvasH.toFloat()

            val actualX = touchX * scaleX
            val actualY = touchY * scaleY
            val actualRadius = _brushRadius.value * scaleX

            val updatedMask = MaskProcessor.applyTouchUpDraw(
                maskBitmap = currentMask,
                isBrush = _isBrushMode.value,
                touchX = actualX,
                touchY = actualY,
                brushRadius = actualRadius
            )

            _processedMaskBitmap.value = updatedMask
            updateCompositeOnly()
        }
    }

    private fun updateMaskAndComposite() {
        val rawMask = _rawMaskBitmap.value ?: return
        val src = _sourceBitmap.value ?: return

        viewModelScope.launch(Dispatchers.Default) {
            val tunedMask = MaskProcessor.applyEdgeTuningAndTouchUp(
                maskBitmap = rawMask,
                featherRadius = _featherRadius.value,
                edgeShift = _edgeShift.value
            )
            _processedMaskBitmap.value = tunedMask

            val comp = MaskProcessor.createCompositeImage(
                originalBitmap = src,
                maskBitmap = tunedMask,
                config = _backdropConfig.value
            )
            _compositeBitmap.value = comp
        }
    }

    private fun updateCompositeOnly() {
        val mask = _processedMaskBitmap.value ?: return
        val src = _sourceBitmap.value ?: return

        viewModelScope.launch(Dispatchers.Default) {
            val comp = MaskProcessor.createCompositeImage(
                originalBitmap = src,
                maskBitmap = mask,
                config = _backdropConfig.value
            )
            _compositeBitmap.value = comp
        }
    }

    fun exportResultImage(isPng: Boolean = true) {
        val comp = _compositeBitmap.value ?: return
        viewModelScope.launch {
            _isProcessingImage.value = true
            val uri = MaskProcessor.saveImageToGallery(
                context = getApplication(),
                bitmap = comp,
                isPng = isPng
            )

            if (uri != null) {
                _exportMessage.value = "Saved to Gallery!"
                val modelName = _activeModelDetails.value?.fileName ?: "Smart Segmentation"
                database.editHistoryDao().insertHistory(
                    EditHistoryEntity(
                        title = "Cutout ${System.currentTimeMillis() % 10000}",
                        imageUri = uri.toString(),
                        timestamp = System.currentTimeMillis(),
                        modelName = modelName,
                        backdropType = _backdropConfig.value.type.name
                    )
                )
            } else {
                _exportMessage.value = "Export failed"
            }
            _isProcessingImage.value = false
        }
    }

    fun clearExportMessage() {
        _exportMessage.value = null
    }

    override fun onCleared() {
        super.onCleared()
        modelManager.close()
    }
}
