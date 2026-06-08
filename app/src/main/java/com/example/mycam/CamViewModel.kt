package com.example.mycam

import android.graphics.Bitmap
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel

class CamViewModel: ViewModel() {
    var capturedBitmap by mutableStateOf<Bitmap?>(null)
        private set
    fun setBitmap(bitmap: Bitmap) {
        capturedBitmap = bitmap
    }
    fun clearBitmap() {
        capturedBitmap = null
    }
}