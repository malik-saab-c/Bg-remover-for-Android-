package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.NeonCyan

@Composable
fun BeforeAfterSlider(
    beforeBitmap: Bitmap,
    afterBitmap: Bitmap,
    modifier: Modifier = Modifier
) {
    var splitFraction by remember { mutableStateOf(0.5f) }

    val beforeImg = remember(beforeBitmap) { beforeBitmap.asImageBitmap() }
    val afterImg = remember(afterBitmap) { afterBitmap.asImageBitmap() }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .testTag("before_after_slider")
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, dragAmount ->
                    change.consume()
                    val newFraction = (splitFraction + (dragAmount / size.width)).coerceIn(0.05f, 0.95f)
                    splitFraction = newFraction
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height
            val splitX = width * splitFraction

            clipRect(left = 0f, top = 0f, right = splitX, bottom = height) {
                drawImage(
                    image = beforeImg,
                    dstSize = IntSize(width.toInt(), height.toInt())
                )
            }

            clipRect(left = splitX, top = 0f, right = width, bottom = height) {
                drawImage(
                    image = afterImg,
                    dstSize = IntSize(width.toInt(), height.toInt())
                )
            }

            drawLine(
                color = NeonCyan,
                start = Offset(splitX, 0f),
                end = Offset(splitX, height),
                strokeWidth = 3.dp.toPx()
            )

            drawCircle(
                color = NeonCyan,
                radius = 16.dp.toPx(),
                center = Offset(splitX, height / 2f)
            )
            drawCircle(
                color = Color.White,
                radius = 12.dp.toPx(),
                center = Offset(splitX, height / 2f)
            )
        }

        Text(
            text = "ORIGINAL",
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(12.dp)
                .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                .padding(horizontal = 8.dp, vertical = 4.dp),
            color = Color.White,
            fontSize = 10.sp,
            style = MaterialTheme.typography.labelSmall
        )

        Text(
            text = "EDITED",
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(12.dp)
                .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                .padding(horizontal = 8.dp, vertical = 4.dp),
            color = NeonCyan,
            fontSize = 10.sp,
            style = MaterialTheme.typography.labelSmall
        )
    }
}
