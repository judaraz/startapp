package com.startio.adstudio

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import com.startio.adstudio.ui.StartIoApp
import com.startio.adstudio.ui.theme.StartIoAdStudioTheme

class MainActivity : ComponentActivity() {
    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val windowSizeClass = calculateWindowSizeClass(this)
            StartIoAdStudioTheme(darkTheme = isSystemInDarkTheme()) {
                StartIoApp(widthSizeClass = windowSizeClass.widthSizeClass)
            }
        }
    }
}
