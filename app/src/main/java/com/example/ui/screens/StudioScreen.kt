package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.BackdropConfig
import com.example.engine.BackdropType
import com.example.engine.StudioPreset
import com.example.ui.components.BeforeAfterSlider
import com.example.ui.components.GlassCard
import com.example.ui.components.TouchCanvas
import com.example.ui.theme.DarkCanvas
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceVariant
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.SoftPink
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletAccent
import com.example.viewmodel.MainViewModel

@Composable
fun StudioScreen(
    viewModel: MainViewModel,
    onBackClick: () -> Unit
) {
    val context = LocalContext.current

    val sourceBitmap by viewModel.sourceBitmap.collectAsState()
    val compositeBitmap by viewModel.compositeBitmap.collectAsState()
    val isProcessing by viewModel.isProcessingImage.collectAsState()
    val featherRadius by viewModel.featherRadius.collectAsState()
    val edgeShift by viewModel.edgeShift.collectAsState()
    val backdropConfig by viewModel.backdropConfig.collectAsState()
    val brushRadius by viewModel.brushRadius.collectAsState()
    val isBrushMode by viewModel.isBrushMode.collectAsState()
    val isTouchUpActive by viewModel.isTouchUpActive.collectAsState()
    val isBeforeAfterActive by viewModel.isBeforeAfterActive.collectAsState()
    val activeModel by viewModel.activeModelDetails.collectAsState()
    val exportMessage by viewModel.exportMessage.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) }

    val backdropPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            try {
                val stream = context.contentResolver.openInputStream(it)
                val bgBmp = android.graphics.BitmapFactory.decodeStream(stream)
                stream?.close()
                if (bgBmp != null) {
                    viewModel.updateBackdrop(
                        backdropConfig.copy(
                            type = BackdropType.CUSTOM_IMAGE,
                            customImage = bgBmp
                        )
                    )
                }
            } catch (e: Exception) {
                Toast.makeText(context, "Failed to load custom backdrop", Toast.LENGTH_SHORT).show()
            }
        }
    }

    LaunchedEffect(exportMessage) {
        exportMessage?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            viewModel.clearExportMessage()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkCanvas)
            .testTag("studio_screen")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBackClick,
                    modifier = Modifier.testTag("studio_back_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = "Back",
                        tint = TextPrimary
                    )
                }
                Text(
                    text = "Photo Studio",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = activeModel?.fileName ?: "Smart Algo",
                    style = MaterialTheme.typography.labelSmall,
                    color = NeonCyan,
                    modifier = Modifier
                        .background(NeonCyan.copy(alpha = 0.15f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                )

                IconButton(
                    onClick = { viewModel.processCurrentPhoto() },
                    modifier = Modifier.testTag("studio_reset_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.RestartAlt,
                        contentDescription = "Reset",
                        tint = TextSecondary
                    )
                }

                Button(
                    onClick = { viewModel.exportResultImage(isPng = true) },
                    colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("export_hd_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Download,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Export HD", fontSize = 12.sp, color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(12.dp)
                .background(DarkSurface, RoundedCornerShape(16.dp))
                .border(1.dp, GlassBorder, RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (sourceBitmap != null && compositeBitmap != null) {
                if (isBeforeAfterActive) {
                    BeforeAfterSlider(
                        beforeBitmap = sourceBitmap!!,
                        afterBitmap = compositeBitmap!!,
                        modifier = Modifier.fillMaxSize()
                    )
                } else if (isTouchUpActive) {
                    TouchCanvas(
                        displayBitmap = compositeBitmap!!,
                        isEditToolActive = true,
                        isBrushMode = isBrushMode,
                        brushRadius = brushRadius,
                        onTouchDraw = { x, y, w, h ->
                            viewModel.applyTouchUpAt(x, y, w, h)
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Image(
                        bitmap = compositeBitmap!!.asImageBitmap(),
                        contentDescription = "Processed Cutout",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp)
                    )
                }
            }

            if (isProcessing) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.5f)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = NeonCyan)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Processing Tensor...", color = Color.White, fontSize = 12.sp)
                    }
                }
            }

            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp)
                    .background(Color.Black.copy(alpha = 0.7f), RoundedCornerShape(24.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ModeChip(
                    label = "Compare",
                    icon = Icons.Default.Compare,
                    isActive = isBeforeAfterActive,
                    onClick = { viewModel.toggleBeforeAfterMode() }
                )

                ModeChip(
                    label = "Touch-Up",
                    icon = Icons.Default.Brush,
                    isActive = isTouchUpActive,
                    onClick = { viewModel.toggleTouchUpMode() }
                )
            }
        }

        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(DarkSurfaceVariant)
                ) {
                    StudioTabItem("Backdrop", selectedTab == 0) { selectedTab = 0 }
                    StudioTabItem("Edge Tuning", selectedTab == 1) { selectedTab = 1 }
                    StudioTabItem("Touch-Up", selectedTab == 2) { selectedTab = 2 }
                    StudioTabItem("Export", selectedTab == 3) { selectedTab = 3 }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    when (selectedTab) {
                        0 -> BackdropControls(
                            currentConfig = backdropConfig,
                            onUpdateConfig = { viewModel.updateBackdrop(it) },
                            onPickCustomImage = { backdropPicker.launch("image/*") }
                        )
                        1 -> EdgeTuningControls(
                            featherValue = featherRadius,
                            edgeShiftValue = edgeShift,
                            onFeatherChange = { viewModel.updateFeathering(it) },
                            onShiftChange = { viewModel.updateEdgeShift(it) }
                        )
                        2 -> TouchUpControls(
                            isBrush = isBrushMode,
                            brushRadius = brushRadius,
                            onToggleMode = { viewModel.setBrushMode(it) },
                            onRadiusChange = { viewModel.setBrushRadius(it) }
                        )
                        3 -> ExportControls(
                            onExportPng = { viewModel.exportResultImage(isPng = true) },
                            onExportJpeg = { viewModel.exportResultImage(isPng = false) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ModeChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isActive: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(if (isActive) IndigoPrimary else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (isActive) Color.White else TextSecondary,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (isActive) Color.White else TextSecondary,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun StudioTabItem(
    title: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .background(if (isSelected) DarkCanvas else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = if (isSelected) NeonCyan else TextMuted,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@Composable
private fun BackdropControls(
    currentConfig: BackdropConfig,
    onUpdateConfig: (BackdropConfig) -> Unit,
    onPickCustomImage: () -> Unit
) {
    Column {
        Text("SELECT BACKDROP MODE", style = MaterialTheme.typography.labelSmall, color = TextMuted)
        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BackdropChip("Transparent", currentConfig.type == BackdropType.TRANSPARENT) {
                onUpdateConfig(currentConfig.copy(type = BackdropType.TRANSPARENT))
            }
            BackdropChip("Solid Color", currentConfig.type == BackdropType.SOLID_COLOR) {
                onUpdateConfig(currentConfig.copy(type = BackdropType.SOLID_COLOR))
            }
            BackdropChip("Presets", currentConfig.type == BackdropType.STUDIO_PRESET) {
                onUpdateConfig(currentConfig.copy(type = BackdropType.STUDIO_PRESET))
            }
            BackdropChip("Custom BG", currentConfig.type == BackdropType.CUSTOM_IMAGE) {
                if (currentConfig.customImage == null) {
                    onPickCustomImage()
                } else {
                    onUpdateConfig(currentConfig.copy(type = BackdropType.CUSTOM_IMAGE))
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        when (currentConfig.type) {
            BackdropType.SOLID_COLOR -> {
                val colorPresets = listOf(
                    AndroidColor.WHITE,
                    AndroidColor.BLACK,
                    AndroidColor.parseColor("#38BDF8"),
                    AndroidColor.parseColor("#EF4444"),
                    AndroidColor.parseColor("#10B981"),
                    AndroidColor.parseColor("#F59E0B"),
                    AndroidColor.parseColor("#8B5CF6")
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(colorPresets) { c ->
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color(c))
                                .border(
                                    2.dp,
                                    if (currentConfig.solidColor == c) NeonCyan else Color.Transparent,
                                    CircleShape
                                )
                                .clickable {
                                    onUpdateConfig(currentConfig.copy(solidColor = c))
                                }
                        )
                    }
                }
            }
            BackdropType.STUDIO_PRESET -> {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(StudioPreset.entries.toTypedArray()) { preset ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (currentConfig.preset == preset) IndigoPrimary else DarkSurfaceVariant)
                                .clickable { onUpdateConfig(currentConfig.copy(preset = preset)) }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(preset.name.replace("_", " "), fontSize = 12.sp, color = TextPrimary)
                        }
                    }
                }
            }
            BackdropType.CUSTOM_IMAGE -> {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Backdrop Blur Radius", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        Text("${currentConfig.blurRadius.toInt()} px", style = MaterialTheme.typography.bodySmall, color = NeonCyan)
                    }
                    Slider(
                        value = currentConfig.blurRadius,
                        onValueChange = { onUpdateConfig(currentConfig.copy(blurRadius = it)) },
                        valueRange = 0f..25f,
                        colors = SliderDefaults.colors(thumbColor = NeonCyan, activeTrackColor = NeonCyan)
                    )
                    Button(
                        onClick = onPickCustomImage,
                        colors = ButtonDefaults.buttonColors(containerColor = DarkSurfaceVariant)
                    ) {
                        Icon(imageVector = Icons.Default.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Change Custom Background Photo", fontSize = 12.sp, color = TextPrimary)
                    }
                }
            }
            else -> {}
        }
    }
}

@Composable
private fun BackdropChip(title: String, isSelected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(if (isSelected) IndigoPrimary else DarkSurfaceVariant)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(title, fontSize = 12.sp, color = if (isSelected) Color.White else TextSecondary)
    }
}

@Composable
private fun EdgeTuningControls(
    featherValue: Float,
    edgeShiftValue: Float,
    onFeatherChange: (Float) -> Unit,
    onShiftChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Edge Feathering / Smoothing", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            Text("${featherValue.toInt()} px", style = MaterialTheme.typography.bodySmall, color = NeonCyan)
        }
        Slider(
            value = featherValue,
            onValueChange = onFeatherChange,
            valueRange = 0f..20f,
            colors = SliderDefaults.colors(thumbColor = NeonCyan, activeTrackColor = NeonCyan)
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Edge Shift (Contract / Expand)", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            Text("${edgeShiftValue.toInt()} px", style = MaterialTheme.typography.bodySmall, color = VioletAccent)
        }
        Slider(
            value = edgeShiftValue,
            onValueChange = onShiftChange,
            valueRange = -10f..10f,
            colors = SliderDefaults.colors(thumbColor = VioletAccent, activeTrackColor = VioletAccent)
        )
    }
}

@Composable
private fun TouchUpControls(
    isBrush: Boolean,
    brushRadius: Float,
    onToggleMode: (Boolean) -> Unit,
    onRadiusChange: (Float) -> Unit
) {
    Column {
        Text("TOUCH-UP MANUAL TOOLS", style = MaterialTheme.typography.labelSmall, color = TextMuted)
        Spacer(modifier = Modifier.height(8.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = { onToggleMode(true) },
                colors = ButtonDefaults.buttonColors(containerColor = if (isBrush) IndigoPrimary else DarkSurfaceVariant)
            ) {
                Text("Brush (Restore)", color = Color.White)
            }
            Button(
                onClick = { onToggleMode(false) },
                colors = ButtonDefaults.buttonColors(containerColor = if (!isBrush) SoftPink else DarkSurfaceVariant)
            ) {
                Text("Eraser (Clean)", color = Color.White)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Tool Size", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            Text("${brushRadius.toInt()} dp", style = MaterialTheme.typography.bodySmall, color = NeonCyan)
        }
        Slider(
            value = brushRadius,
            onValueChange = onRadiusChange,
            valueRange = 10f..80f,
            colors = SliderDefaults.colors(thumbColor = NeonCyan, activeTrackColor = NeonCyan)
        )
    }
}

@Composable
private fun ExportControls(
    onExportPng: () -> Unit,
    onExportJpeg: () -> Unit
) {
    Column {
        Text("EXPORT FORMAT", style = MaterialTheme.typography.labelSmall, color = TextMuted)
        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = onExportPng,
                colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text("Export Transparent PNG")
            }

            Button(
                onClick = onExportJpeg,
                colors = ButtonDefaults.buttonColors(containerColor = VioletAccent),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text("Export JPEG")
            }
        }
    }
}
