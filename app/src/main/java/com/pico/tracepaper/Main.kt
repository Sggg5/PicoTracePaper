package com.pico.tracepaper

import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.foundation.dsl.DefaultWindowContainer
import com.pico.spatial.ui.foundation.dsl.SpatialAppScope
import com.pico.spatial.ui.foundation.dsl.Stage
import com.pico.spatial.ui.platform.ability.UpperLimbRenderMode
import com.pico.tracepaper.content.HomePage
import com.pico.tracepaper.stage.DESK_PROJECTION_STAGE_ID
import com.pico.tracepaper.stage.DeskProjectionStage

fun mainApp(scope: SpatialAppScope) =
    with(scope) {
        DefaultWindowContainer {
            PicoTheme {
                HomePage()
            }
        }
        Stage(
            id = DESK_PROJECTION_STAGE_ID,
            upperLimbRenderMode = UpperLimbRenderMode.Visible,
        ) {
            DeskProjectionStage()
        }
    }
