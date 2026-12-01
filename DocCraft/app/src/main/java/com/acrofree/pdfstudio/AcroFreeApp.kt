package com.acrofree.pdfstudio

import android.app.Application
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader

class AcroFreeApp : Application() {
    override fun onCreate() {
        super.onCreate()
        runCatching {
            PDFBoxResourceLoader.init(applicationContext)
        }
    }
}
