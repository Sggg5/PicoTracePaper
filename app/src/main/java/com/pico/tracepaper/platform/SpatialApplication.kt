package com.pico.tracepaper.platform

import android.app.Application
import com.pico.spatial.ui.foundation.dsl.launch
import com.pico.tracepaper.data.HanziStrokeRepository
import com.pico.tracepaper.graphics.CopybookRenderer
import com.pico.tracepaper.mainApp

class SpatialApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        HanziStrokeRepository.init(this)
        CopybookRenderer.initFonts(assets)
        launch(::mainApp)
    }
}
