package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp

@Composable
fun TouchCanvas(
    displayBitmap: Bitmap,
    isEditToolActive: Boolean,
    isBrushMode: Boolean,
    brushRadius: Float,
    onTouchDraw: (touchX: Float, touchY: Float, canvasWidth: Int, canvasHeight: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var lastTouchPos by remember { mutableStateOf<Offset?>(null) }
    val imgBitmap = remember(displayBitmap) { displayBitmap.asImageBitmap() }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .testTag("touch_canvas")
            .pointerInput(isEditToolActive, displayBitmap) {
                if (isEditToolActive) {
                    detectTapGestures { offset ->
                        lastTouchPos = offset
                        onTouchDraw(offset.x, offset.y, size.width, size.height)
                    }
                }
            }
            .pointerInput(isEditToolActive, displayBitmap) {
                if (isEditToolActive) {
                    detectDragGestures { change, _ ->
                        change.consume()
                        lastTouchPos = change.position
                        onTouchDraw(change.position.x, change.position.y, size.width, size.height)
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height

            drawImage(
                image = imgBitmap,
                dstSize = IntSize(width.toInt(), height.toInt())
            )

            if (isEditToolActive && lastTouchPos != null) {
                drawCircle(
                    color = if (isBrushMode) Color.White.copy(alpha = 0.8f) else Color.Red.copy(alpha = 0.8f),
                    radius = brushRadius,
                    center = lastTouchPos!!
                )
                drawCircle(
                    color = Color.Black,
                    radius = brushRadius,
                    center = lastTouchPos!!,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx())
                )
            }
        }
    }
}
