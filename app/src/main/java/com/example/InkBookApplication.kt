package com.example

import android.app.Application
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader

class InkBookApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // Initialize PDFBox resource loader once at application startup
        PDFBoxResourceLoader.init(applicationContext)
    }
}
