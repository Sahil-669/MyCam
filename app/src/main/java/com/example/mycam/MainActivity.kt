package com.example.mycam

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.mycam.screens.CameraViewfinderScreen
import com.example.mycam.screens.PhotoPreviewScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: CamViewModel = viewModel()
            if (viewModel.capturedBitmap == null) {
                CameraViewfinderScreen(
                    onPhotoCaught = { caughtBitmap ->
                        viewModel.setBitmap(caughtBitmap)
                    }
                )
            } else {
                PhotoPreviewScreen(
                    bitmap = viewModel.capturedBitmap!!,
                    onDiscard = { viewModel.clearBitmap() }
                )
            }
        }
    }
}
