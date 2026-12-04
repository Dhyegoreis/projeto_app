package com.goianinho.medicina.ui

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.goianinho.medicina.ui.comum.visual.PreviewComponentes
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h844dp-xxhdpi", sdk = [35], application = android.app.Application::class)
class CapturasTest {
    @Test
    @Config(qualifiers = "w390dp-h2400dp-xxhdpi")
    fun componentes() = captureRoboImage("build/outputs/roborazzi/00-componentes.png") {
        PreviewComponentes()
    }
}
