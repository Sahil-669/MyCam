package com.example.mycam.screens

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.core.graphics.scale
import androidx.core.graphics.createBitmap

enum class FilterType(val title: String) {
    ORIGINAL("Normal"),
    GLITCH("Cyber Glitch"),
    POSTERIZE("8-Bit"),
    ISOLATE("Red Isolate")
}

@Composable
fun PhotoPreviewScreen(bitmap: Bitmap, onDiscard: () -> Unit) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var activeFilter by remember { mutableStateOf(FilterType.ORIGINAL) }
    var isProcessing by remember { mutableStateOf(false) }

    var thumbOriginal by remember { mutableStateOf<Bitmap?>(null) }
    var thumbGlitch by remember { mutableStateOf<Bitmap?>(null) }
    var thumbPosterize by remember { mutableStateOf<Bitmap?>(null) }
    var thumbIsolate by remember { mutableStateOf<Bitmap?>(null) }
    var displayBitmap by remember { mutableStateOf(bitmap) }

    LaunchedEffect(bitmap) {
        withContext(Dispatchers.Default) {
            val  ratio = 400f / maxOf(bitmap.width, bitmap.height)
            val thumbWidth = (bitmap.width * ratio).toInt()
            val thumbHeight = (bitmap.height * ratio).toInt()
            val baseThumb = bitmap.scale(thumbWidth, thumbHeight)
            thumbOriginal = baseThumb

            val rawPixels = IntArray(thumbWidth * thumbHeight)
            baseThumb.getPixels(rawPixels, 0, thumbWidth, 0, 0, thumbWidth, thumbHeight)

            val glitchPixels = IntArray(rawPixels.size)
            val posterizePixels = IntArray(rawPixels.size)
            val isolatePixels = IntArray(rawPixels.size)

            for (i in rawPixels.indices) {
                val pixel = rawPixels[i]

                val a = (pixel shr 24) and 0xFF
                val r = (pixel shr 16) and 0xFF
                val g = (pixel shr 8) and 0xFF
                val b = pixel and 0xFF

                val noise = (0..60).random()
                val glitchR = (r + 30).coerceAtMost(255)
                val glitchG = (g xor noise) and 0xFF
                val glitchB = (b xor noise) and 0xFF
                glitchPixels[i] = (a shl 24) or (glitchR shl 16) or (glitchG shl 8) or glitchB

                val posterizeR = r and 0xE0
                val posterizeG = g and 0xE0
                val posterizeB = b and 0xE0
                posterizePixels[i] = (a shl 24) or (posterizeR shl 16) or (posterizeG shl 8) or posterizeB

                val luminance = (r * 0.299 + g * 0.587 + b * 0.114).toInt()
                val isRed = r > luminance + 40 && g < 100 && b < 100
                val isolateR = if (isRed) r else luminance
                val isolateG = if (isRed) g else luminance
                val isolateB = if (isRed) b else luminance
                isolatePixels[i] = (a shl 24) or (isolateR shl 16) or (isolateG shl 8) or isolateB
            }
            thumbGlitch = createBitmap(thumbWidth, thumbHeight).apply {
                setPixels(glitchPixels, 0, thumbWidth, 0, 0, thumbWidth, thumbHeight)
            }
            thumbPosterize = createBitmap(thumbWidth, thumbHeight).apply {
                setPixels(posterizePixels, 0, thumbWidth, 0, 0, thumbWidth, thumbHeight)
            }
            thumbIsolate = createBitmap(thumbWidth, thumbHeight).apply {
                setPixels(isolatePixels, 0, thumbWidth, 0, 0, thumbWidth, thumbHeight)
            }
        }
    }
    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        if (isProcessing) {
            Text("Developing in the Darkroom...", modifier = Modifier.align(Alignment.Center))
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
            ) {
                Image(
                    bitmap = displayBitmap.asImageBitmap(),
                    contentDescription = "Filtered Photo",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(bottom = 32.dp)
                ) {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        contentPadding = PaddingValues(horizontal = 24.dp)
                    ) {
                        val filterOptions = listOf(
                            Pair(FilterType.ORIGINAL, thumbOriginal),
                            Pair(FilterType.GLITCH, thumbGlitch),
                            Pair(FilterType.POSTERIZE, thumbPosterize),
                            Pair(FilterType.ISOLATE, thumbIsolate)
                        )
                        items(filterOptions.size) { index ->
                            val (type, thumb) = filterOptions[index]
                            val isSelected = activeFilter == type

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.clickable {
                                    if (thumb != null && !isProcessing && activeFilter != type) {
                                        activeFilter = type
                                        isProcessing = true

                                        coroutineScope.launch(Dispatchers.Default) {
                                            displayBitmap = applyFilterMath(bitmap, type)
                                            isProcessing = false
                                        }
                                    }
                                }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(72.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .border(if (isSelected) 3.dp else 0.dp, Color.White,
                                            RoundedCornerShape(12.dp))
                                ) {
                                    if (thumb != null) {
                                        Image(thumb.asImageBitmap(), contentDescription = type.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                    } else {
                                        Box(modifier = Modifier.fillMaxSize().background(Color.DarkGray))
                                    }
                                }
                                Text(text = type.title, color = if (isSelected) Color.White else Color.Gray, modifier = Modifier.padding(top = 8.dp))
                            }
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ){
                        IconButton(
                            onClick = onDiscard,
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(0.5f)),
                        ) {
                            Icon(Icons.Default.Close,
                                contentDescription = "Discard",
                                tint = Color.Black,
                                modifier = Modifier
                                    .size(32.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                coroutineScope.launch(Dispatchers.IO) {
                                    saveBitmap(context, displayBitmap)
                                }
                            },
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                        ) {
                            Icon(Icons.Default.SaveAlt,
                                contentDescription = "Save",
                                tint = Color.Black,
                                modifier = Modifier
                                    .size(32.dp)
                            )
                        }
                    }
                }

            }
        }
    }
}

suspend fun saveBitmap(context: Context, bitmap: Bitmap) {
    val contentResolver = context.contentResolver
    val contentValues = ContentValues().apply {
        put(MediaStore.MediaColumns.DISPLAY_NAME, "MyCam_${System.currentTimeMillis()}.jpg")
        put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
        put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/MyCam")
    }

    val imageUri = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
    if (imageUri != null) {
        try {
            contentResolver.openOutputStream(imageUri)?.use { outputStream ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 100, outputStream)
            }
            withContext(Dispatchers.Main) {
                Toast.makeText(context, "Saved to Gallery!", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            withContext(Dispatchers.Main) {
                Toast.makeText(context, "Failed to save", Toast.LENGTH_SHORT).show()
            }
        }
    }
}

suspend fun applyFilterMath(original: Bitmap, type: FilterType): Bitmap = withContext(Dispatchers.Default) {
    if (type == FilterType.ORIGINAL) return@withContext original

    val width = original.width
    val height = original.height
    val pixels = IntArray(width * height)
    original.getPixels(pixels, 0, width, 0, 0, width, height)

    for (i in pixels.indices) {
        val p = pixels[i]
        val a = (p shr 24) and 0xFF
        val r = (p shr 16) and 0xFF
        val g = (p shr 8) and 0xFF
        val b = p and 0xFF

        when(type) {
            FilterType.GLITCH -> {
                val noise = (0..60).random()
                val newR = (r + 30).coerceAtMost(255)
                val newG = (g xor noise) and 0xFF
                val newB = (b xor noise) and 0xFF
                pixels[i] = (a shl 24) or (newR shl 16) or (newG shl 8) or newB
            }
            FilterType.POSTERIZE -> {
                val newR = r and 0xE0
                val newG = g and 0xE0
                val newB = b and 0xE0
                pixels[i] = (a shl 24) or (newR shl 16) or (newG shl 8) or newB
            }
            FilterType.ISOLATE -> {
                val luminance = (r * 0.299 + g * 0.587 + b * 0.114).toInt()
                val isRed = r > luminance + 40 && g < 100 && b < 100
                val newR = if (isRed) r else luminance
                val newG = if (isRed) g else luminance
                val newB = if (isRed) b else luminance
                pixels[i] = (a shl 24) or (newR shl 16) or (newG shl 8) or newB
            }
        }
    }
    val resultBitmap = createBitmap(width, height)
    resultBitmap.setPixels(pixels, 0, width, 0, 0, width, height)
    return@withContext resultBitmap
}
