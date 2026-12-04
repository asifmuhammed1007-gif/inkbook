package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.example.ui.library.DocumentLibraryScreen
import com.example.ui.reader.PdfReaderScreen
import com.example.ui.theme.InkBookTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            var themeSetting by remember { mutableStateOf("SYSTEM") }
            var currentDocumentId by remember { mutableStateOf<Long?>(null) }

            InkBookTheme(themeSetting = themeSetting) {
                Crossfade(
                    targetState = currentDocumentId,
                    label = "AppScreenTransition",
                    modifier = Modifier.fillMaxSize()
                ) { docId ->
                    if (docId == null) {
                        DocumentLibraryScreen(
                            onOpenDocument = { currentDocumentId = it },
                            currentThemeSetting = themeSetting,
                            onThemeSettingChanged = { themeSetting = it }
                        )
                    } else {
                        PdfReaderScreen(
                            documentId = docId,
                            onNavigateBack = { currentDocumentId = null }
                        )
                    }
                }
            }
        }
    }
}
