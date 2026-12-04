package com.example.pdf

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

class AutosaveManager(private val scope: CoroutineScope) {
    private val _saveStatus = MutableStateFlow<SaveStatus>(SaveStatus.Idle)
    val saveStatus: StateFlow<SaveStatus> = _saveStatus.asStateFlow()

    private var debounceJob: Job? = null

    fun scheduleAutosave(
        file: File,
        strokesByPage: Map<Int, List<StrokeModel>>,
        textByPage: Map<Int, List<TextAnnotationModel>> = emptyMap(),
        shapesByPage: Map<Int, List<ShapeModel>> = emptyMap(),
        debounceMs: Long = 1200L,
        onSuccess: suspend () -> Unit
    ) {
        debounceJob?.cancel()
        debounceJob = scope.launch(Dispatchers.IO) {
            delay(debounceMs)
            performSave(file, strokesByPage, textByPage, shapesByPage, onSuccess)
        }
    }

    suspend fun saveNow(
        file: File,
        strokesByPage: Map<Int, List<StrokeModel>>,
        textByPage: Map<Int, List<TextAnnotationModel>> = emptyMap(),
        shapesByPage: Map<Int, List<ShapeModel>> = emptyMap(),
        onSuccess: suspend () -> Unit
    ) {
        debounceJob?.cancel()
        performSave(file, strokesByPage, textByPage, shapesByPage, onSuccess)
    }

    private suspend fun performSave(
        file: File,
        strokesByPage: Map<Int, List<StrokeModel>>,
        textByPage: Map<Int, List<TextAnnotationModel>>,
        shapesByPage: Map<Int, List<ShapeModel>>,
        onSuccess: suspend () -> Unit
    ) {
        _saveStatus.value = SaveStatus.Saving
        val success = PdfEngine.saveAnnotationsToPdf(file, strokesByPage, textByPage, shapesByPage)
        if (success) {
            _saveStatus.value = SaveStatus.Saved()
            onSuccess()
        } else {
            _saveStatus.value = SaveStatus.Error("Failed to save changes to PDF")
        }
    }
}
